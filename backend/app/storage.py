from abc import ABC, abstractmethod
from collections.abc import Mapping
import os
from pathlib import Path
import re
from urllib.parse import urlsplit

import boto3
from botocore.config import Config as BotoConfig

from app.config import Settings


_SAFE_KEY_RE = re.compile(r"^[A-Za-z0-9_./-]{1,200}$")


# Object-store requests must not hold a worker indefinitely when a remote
# S3-compatible endpoint stalls. Keep retries bounded and the connection pool
# small; the PDF renderer itself is already single-worker and resource-bounded.
def _validate_storage_endpoint(endpoint: str, environment: str, provider: str) -> None:
    """Require authenticated TLS for every hosted object-store connection."""
    normalized_environment = environment.strip().lower()
    if normalized_environment not in {"staging", "production"}:
        return
    try:
        parsed = urlsplit(endpoint)
        valid_endpoint = (
            parsed.scheme.lower() == "https"
            and bool(parsed.hostname)
            and parsed.username is None
            and parsed.password is None
        )
    except ValueError:
        valid_endpoint = False
    if not valid_endpoint:
        raise ValueError(
            f"{provider} endpoint must use HTTPS, include a valid hostname, "
            "and must not embed credentials in staging or production."
        )



def _s3_client_config(*, path_style: bool = False) -> BotoConfig:
    options = {
        "signature_version": "s3v4",
        "connect_timeout": 5,
        "read_timeout": 25,
        "retries": {"mode": "standard", "max_attempts": 3},
        "max_pool_connections": 4,
    }
    if path_style:
        options["s3"] = {"addressing_style": "path"}
    return BotoConfig(**options)


class EncryptedBlobStore(ABC):
    @abstractmethod
    def put_encrypted_blob(self, blob_key: str, ciphertext: bytes) -> None:
        raise NotImplementedError

    @abstractmethod
    def get_encrypted_blob(self, blob_key: str) -> bytes:
        raise NotImplementedError

    @abstractmethod
    def delete_encrypted_blob(self, blob_key: str) -> None:
        raise NotImplementedError

    @abstractmethod
    def get_inventory(self, prefixes: tuple[str, ...]) -> dict[str, tuple[int, int]]:
        """Return (object_count, stored_bytes) for each managed key prefix."""
        raise NotImplementedError


def _read_s3_object(client, bucket: str, blob_key: str) -> bytes:
    response = client.get_object(Bucket=bucket, Key=blob_key)
    body = response["Body"]
    try:
        return body.read()
    finally:
        # Always release the pooled HTTP connection, including partial-read errors.
        body.close()


def _s3_inventory(client, bucket: str, prefixes: tuple[str, ...]) -> dict[str, tuple[int, int]]:
    inventory: dict[str, tuple[int, int]] = {}
    for prefix in prefixes:
        object_count = 0
        stored_bytes = 0
        continuation_token: str | None = None
        seen_continuation_tokens: set[str] = set()
        while True:
            request = {"Bucket": bucket, "Prefix": prefix}
            if continuation_token:
                request["ContinuationToken"] = continuation_token
            page = client.list_objects_v2(**request)
            if not isinstance(page, Mapping):
                raise RuntimeError("Object storage returned a malformed inventory page.")
            contents = page.get("Contents", [])
            if not isinstance(contents, list):
                raise RuntimeError("Object storage returned a malformed inventory object list.")
            for item in contents:
                if not isinstance(item, Mapping):
                    raise RuntimeError("Object storage returned a malformed inventory object entry.")
                size = item.get("Size")
                if isinstance(size, bool) or not isinstance(size, int) or size < 0:
                    raise RuntimeError("Object storage returned an invalid inventory object size.")
                object_count += 1
                stored_bytes += size
            is_truncated = page.get("IsTruncated")
            if not isinstance(is_truncated, bool):
                raise RuntimeError("Object storage returned an invalid inventory pagination flag.")
            if not is_truncated:
                break
            next_token = page.get("NextContinuationToken")
            # A broken or incompatible S3 endpoint must not be able to keep
            # quota reconciliation in an endless pagination cycle.
            if (
                not isinstance(next_token, str)
                or not next_token
                or next_token in seen_continuation_tokens
            ):
                raise RuntimeError("Object storage returned an invalid inventory continuation token.")
            seen_continuation_tokens.add(next_token)
            continuation_token = next_token
        inventory[prefix] = (object_count, stored_bytes)
    return inventory


class LocalEncryptedBlobStore(EncryptedBlobStore):
    def __init__(self, base_dir: str) -> None:
        self.base_path = Path(base_dir).resolve()
        self.base_path.mkdir(parents=True, exist_ok=True)

    def _resolve_safe_path(self, blob_key: str) -> Path:
        if not _SAFE_KEY_RE.match(blob_key) or ".." in blob_key or blob_key.startswith("/"):
            raise ValueError("Invalid blob key.")
        target = (self.base_path / blob_key).resolve()
        if not str(target).startswith(str(self.base_path) + os.sep):
            raise ValueError("Path traversal blocked.")
        return target

    def put_encrypted_blob(self, blob_key: str, ciphertext: bytes) -> None:
        target = self._resolve_safe_path(blob_key)
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(ciphertext)

    def get_encrypted_blob(self, blob_key: str) -> bytes:
        target = self._resolve_safe_path(blob_key)
        if not target.is_file():
            raise FileNotFoundError("Encrypted document blob not found.")
        return target.read_bytes()

    def delete_encrypted_blob(self, blob_key: str) -> None:
        target = self._resolve_safe_path(blob_key)
        target.unlink(missing_ok=True)

    def get_inventory(self, prefixes: tuple[str, ...]) -> dict[str, tuple[int, int]]:
        totals = {prefix: [0, 0] for prefix in prefixes}
        for path in self.base_path.rglob("*"):
            if path.is_symlink() or not path.is_file():
                continue
            key = path.relative_to(self.base_path).as_posix()
            for prefix in prefixes:
                if key.startswith(prefix):
                    totals[prefix][0] += 1
                    totals[prefix][1] += path.stat().st_size
                    break
        return {prefix: (values[0], values[1]) for prefix, values in totals.items()}


class CloudflareR2BlobStore(EncryptedBlobStore):
    def __init__(self, settings: Settings) -> None:
        if not all([
            settings.R2_ENDPOINT_URL,
            settings.R2_BUCKET_NAME,
            settings.R2_ACCESS_KEY_ID,
            settings.R2_SECRET_ACCESS_KEY,
        ]):
            raise ValueError("Cloudflare R2 credentials are incomplete.")

        _validate_storage_endpoint(
            settings.R2_ENDPOINT_URL,
            getattr(settings, "ENV", "development"),
            "Cloudflare R2",
        )
        self.bucket = settings.R2_BUCKET_NAME
        self.client = boto3.client(
            "s3",
            endpoint_url=settings.R2_ENDPOINT_URL,
            aws_access_key_id=settings.R2_ACCESS_KEY_ID,
            aws_secret_access_key=settings.R2_SECRET_ACCESS_KEY,
            region_name=settings.R2_REGION,
            config=_s3_client_config(),
        )

    def put_encrypted_blob(self, blob_key: str, ciphertext: bytes) -> None:
        self.client.put_object(
            Bucket=self.bucket,
            Key=blob_key,
            Body=ciphertext,
            ContentType="application/octet-stream",
        )

    def get_encrypted_blob(self, blob_key: str) -> bytes:
        return _read_s3_object(self.client, self.bucket, blob_key)

    def delete_encrypted_blob(self, blob_key: str) -> None:
        self.client.delete_object(Bucket=self.bucket, Key=blob_key)

    def get_inventory(self, prefixes: tuple[str, ...]) -> dict[str, tuple[int, int]]:
        return _s3_inventory(self.client, self.bucket, prefixes)


class NeonObjectBlobStore(EncryptedBlobStore):
    """Private Neon Object Storage adapter via S3-compatible boto3 (path-style + SigV4 required)."""

    def __init__(self, settings: Settings) -> None:
        if not all([
            settings.AWS_ENDPOINT_URL_S3,
            settings.NEON_STORAGE_BUCKET,
            settings.AWS_ACCESS_KEY_ID,
            settings.AWS_SECRET_ACCESS_KEY,
        ]):
            raise ValueError(
                "Neon Object Storage credentials are incomplete "
                "(expected AWS_ENDPOINT_URL_S3, AWS_ACCESS_KEY_ID, AWS_SECRET_ACCESS_KEY, and NEON_STORAGE_BUCKET)."
            )

        _validate_storage_endpoint(
            settings.AWS_ENDPOINT_URL_S3,
            getattr(settings, "ENV", "development"),
            "Neon Object Storage",
        )
        self.bucket = settings.NEON_STORAGE_BUCKET
        self.client = boto3.client(
            "s3",
            endpoint_url=settings.AWS_ENDPOINT_URL_S3,
            aws_access_key_id=settings.AWS_ACCESS_KEY_ID,
            aws_secret_access_key=settings.AWS_SECRET_ACCESS_KEY,
            region_name=settings.AWS_REGION or "us-east-2",
            config=_s3_client_config(path_style=True),
        )

    def put_encrypted_blob(self, blob_key: str, ciphertext: bytes) -> None:
        self.client.put_object(
            Bucket=self.bucket,
            Key=blob_key,
            Body=ciphertext,
            ContentType="application/octet-stream",
        )

    def get_encrypted_blob(self, blob_key: str) -> bytes:
        return _read_s3_object(self.client, self.bucket, blob_key)

    def delete_encrypted_blob(self, blob_key: str) -> None:
        self.client.delete_object(Bucket=self.bucket, Key=blob_key)

    def get_inventory(self, prefixes: tuple[str, ...]) -> dict[str, tuple[int, int]]:
        return _s3_inventory(self.client, self.bucket, prefixes)


def get_blob_store(settings: Settings) -> EncryptedBlobStore:
    backend = settings.validated_storage_backend()
    if backend in {"neon", "neon_object_storage", "object-storage"}:
        return NeonObjectBlobStore(settings)
    if backend == "r2":
        return CloudflareR2BlobStore(settings)
    if backend == "local":
        return LocalEncryptedBlobStore(settings.LOCAL_STORAGE_DIR)
    # validated_storage_backend() rejects unknown values; retain an explicit
    # defensive branch in case the supported backend list changes independently.
    raise ValueError("Unsupported STORAGE_BACKEND.")
