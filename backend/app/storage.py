from abc import ABC, abstractmethod
from dataclasses import dataclass
from datetime import datetime, timezone
import os
from pathlib import Path
import re

import boto3
from botocore.config import Config as BotoConfig

from app.config import Settings


_SAFE_KEY_RE = re.compile(r"^[A-Za-z0-9_.\\-/]{1,200}$")


@dataclass(frozen=True, slots=True)
class StoredObject:
    key: str
    size_bytes: int
    last_modified: datetime | None = None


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
    def list_objects(self, prefix: str = "") -> list[StoredObject]:
        """Return object metadata without downloading object bodies."""
        raise NotImplementedError


class LocalEncryptedBlobStore(EncryptedBlobStore):
    def __init__(self, base_dir: str) -> None:
        self.base_path = Path(base_dir).resolve()
        self.base_path.mkdir(parents=True, exist_ok=True)

    def _resolve_safe_path(self, blob_key: str) -> Path:
        if not _SAFE_KEY_RE.fullmatch(blob_key) or ".." in blob_key or blob_key.startswith("/"):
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

    def list_objects(self, prefix: str = "") -> list[StoredObject]:
        objects: list[StoredObject] = []
        for path in self.base_path.rglob("*"):
            if not path.is_file():
                continue
            try:
                resolved = path.resolve()
                if not str(resolved).startswith(str(self.base_path) + os.sep):
                    continue
                key = path.relative_to(self.base_path).as_posix()
                if prefix and not key.startswith(prefix):
                    continue
                stat = path.stat()
            except (OSError, ValueError):
                continue
            objects.append(
                StoredObject(
                    key=key,
                    size_bytes=stat.st_size,
                    last_modified=datetime.fromtimestamp(stat.st_mtime, tz=timezone.utc),
                )
            )
        return sorted(objects, key=lambda item: item.key)


def _list_s3_objects(client, bucket: str, prefix: str = "") -> list[StoredObject]:
    objects: list[StoredObject] = []
    paginator = client.get_paginator("list_objects_v2")
    for page in paginator.paginate(Bucket=bucket, Prefix=prefix):
        for item in page.get("Contents") or []:
            key = item.get("Key")
            if not isinstance(key, str):
                continue
            objects.append(
                StoredObject(
                    key=key,
                    size_bytes=max(0, int(item.get("Size") or 0)),
                    last_modified=item.get("LastModified"),
                )
            )
    return sorted(objects, key=lambda item: item.key)


class CloudflareR2BlobStore(EncryptedBlobStore):
    def __init__(self, settings: Settings) -> None:
        if not all([
            settings.R2_ENDPOINT_URL,
            settings.R2_BUCKET_NAME,
            settings.R2_ACCESS_KEY_ID,
            settings.R2_SECRET_ACCESS_KEY,
        ]):
            raise ValueError("Cloudflare R2 credentials are incomplete.")

        self.bucket = settings.R2_BUCKET_NAME
        self.client = boto3.client(
            "s3",
            endpoint_url=settings.R2_ENDPOINT_URL,
            aws_access_key_id=settings.R2_ACCESS_KEY_ID,
            aws_secret_access_key=settings.R2_SECRET_ACCESS_KEY,
            region_name=settings.R2_REGION,
            config=BotoConfig(signature_version="s3v4"),
        )

    def put_encrypted_blob(self, blob_key: str, ciphertext: bytes) -> None:
        self.client.put_object(
            Bucket=self.bucket,
            Key=blob_key,
            Body=ciphertext,
            ContentType="application/octet-stream",
        )

    def get_encrypted_blob(self, blob_key: str) -> bytes:
        obj = self.client.get_object(Bucket=self.bucket, Key=blob_key)
        return obj["Body"].read()

    def delete_encrypted_blob(self, blob_key: str) -> None:
        self.client.delete_object(Bucket=self.bucket, Key=blob_key)

    def list_objects(self, prefix: str = "") -> list[StoredObject]:
        return _list_s3_objects(self.client, self.bucket, prefix)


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

        self.bucket = settings.NEON_STORAGE_BUCKET
        self.client = boto3.client(
            "s3",
            endpoint_url=settings.AWS_ENDPOINT_URL_S3,
            aws_access_key_id=settings.AWS_ACCESS_KEY_ID,
            aws_secret_access_key=settings.AWS_SECRET_ACCESS_KEY,
            region_name=settings.AWS_REGION or "us-east-2",
            config=BotoConfig(
                signature_version="s3v4",
                s3={"addressing_style": "path"},
            ),
        )

    def put_encrypted_blob(self, blob_key: str, ciphertext: bytes) -> None:
        self.client.put_object(
            Bucket=self.bucket,
            Key=blob_key,
            Body=ciphertext,
            ContentType="application/octet-stream",
        )

    def get_encrypted_blob(self, blob_key: str) -> bytes:
        obj = self.client.get_object(Bucket=self.bucket, Key=blob_key)
        return obj["Body"].read()

    def delete_encrypted_blob(self, blob_key: str) -> None:
        self.client.delete_object(Bucket=self.bucket, Key=blob_key)

    def list_objects(self, prefix: str = "") -> list[StoredObject]:
        return _list_s3_objects(self.client, self.bucket, prefix)


def get_blob_store(settings: Settings) -> EncryptedBlobStore:
    backend = settings.STORAGE_BACKEND.lower()
    if backend in {"neon", "neon_object_storage", "object-storage"}:
        return NeonObjectBlobStore(settings)
    if backend == "r2":
        return CloudflareR2BlobStore(settings)
    if backend == "local":
        return LocalEncryptedBlobStore(settings.LOCAL_STORAGE_DIR)
    raise ValueError(
        "Unsupported STORAGE_BACKEND. Use 'neon', 'r2', or 'local'."
    )
