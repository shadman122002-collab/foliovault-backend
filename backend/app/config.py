import base64
import binascii
import os
import re
import secrets
from functools import lru_cache
from typing import Optional

from pydantic import Field, field_validator
from pydantic_settings import BaseSettings, SettingsConfigDict


_EPHEMERAL_DEV_SECRETS: dict[str, str] = {}


def _dev_secret(name: str, length_bytes: int = 32) -> str:
    if name not in _EPHEMERAL_DEV_SECRETS:
        if name == "MASTER_ENCRYPTION_KEY":
            _EPHEMERAL_DEV_SECRETS[name] = base64.b64encode(os.urandom(32)).decode("ascii")
        else:
            _EPHEMERAL_DEV_SECRETS[name] = secrets.token_urlsafe(length_bytes)
    return _EPHEMERAL_DEV_SECRETS[name]


class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=(".env", ".env.local", "../.env", "../.env.local"),
        env_file_encoding="utf-8",
        extra="ignore",
    )

    ENV: str = "development"

    @field_validator("ENV", mode="before")
    @classmethod
    def validate_environment_label(cls, value: object) -> str:
        if not isinstance(value, str):
            raise ValueError("ENV must be one of: development, test, staging, production.")
        normalized = value.strip().lower()
        if normalized not in {"development", "test", "staging", "production"}:
            raise ValueError("ENV must be one of: development, test, staging, production.")
        return normalized
    OWNER_BOOTSTRAP_SECRET: Optional[str] = None
    OWNER_BOOTSTRAP_SECRET_HASH: Optional[str] = None
    OWNER_MFA_REQUIRED: bool = False
    OWNER_MFA_ENROLLMENT_SECRET: Optional[str] = None
    ANDROID_KEY_ATTESTATION_REQUIRED: bool = False
    ANDROID_KEY_ATTESTATION_PACKAGE_NAME: Optional[str] = None
    ANDROID_KEY_ATTESTATION_SIGNER_SHA256: Optional[str] = None
    ANDROID_KEY_ATTESTATION_MIN_VERSION: int = Field(default=1, ge=1, le=2_147_483_647)
    ATTESTATION_VERIFIER_CLASSPATH: str = "/opt/foliovault-attestation/lib/*"
    MASTER_ENCRYPTION_KEY: Optional[str] = None
    ACTIVATION_HMAC_PEPPER: Optional[str] = None
    TOKEN_SIGNING_SECRET: Optional[str] = None

    # Optional managed challenge verification. Disabled by default until an
    # owner-approved Turnstile widget and Android client flow are configured.
    TURNSTILE_ENABLED: bool = False
    TURNSTILE_SECRET_KEY: Optional[str] = None
    TURNSTILE_EXPECTED_HOSTNAME: Optional[str] = None

    DATABASE_URL: str = "sqlite:///./foliovault_dev.db"
    STORAGE_BACKEND: str = "local"
    LOCAL_STORAGE_DIR: str = "./encrypted_blobs"

    R2_ENDPOINT_URL: Optional[str] = None
    R2_BUCKET_NAME: Optional[str] = None
    R2_ACCESS_KEY_ID: Optional[str] = None
    R2_SECRET_ACCESS_KEY: Optional[str] = None
    R2_REGION: str = "auto"

    NEON_STORAGE_BUCKET: str = "uploads"
    AWS_ENDPOINT_URL_S3: Optional[str] = None
    AWS_ACCESS_KEY_ID: Optional[str] = None
    AWS_SECRET_ACCESS_KEY: Optional[str] = None
    AWS_REGION: str = "us-east-2"

    MAX_PDF_UPLOAD_BYTES: int = Field(default=20_971_520, ge=1, le=20_971_520)  # hard 20 MiB ceiling
    MAX_PDF_PAGES: int = Field(default=100, ge=1, le=100)
    # Keep managed object storage below Neon Free's documented 5 GB/project limit,
    # leaving 1 GB headroom for untracked objects and provider-side overhead.
    MAX_MANAGED_STORAGE_BYTES: int = Field(default=4_000_000_000, ge=1_048_576, le=4_000_000_000)
    RENDER_MAX_CONCURRENCY: int = Field(default=1, ge=1, le=1)
    RENDER_TIMEOUT_SECONDS: int = Field(default=25, ge=1, le=25)
    RENDER_WORKER_MEMORY_MB: int = Field(default=512, ge=64, le=512)
    RENDER_WORKER_CPU_SECONDS: int = Field(default=15, ge=1, le=15)
    RENDER_DPI: int = Field(default=150, ge=72, le=150)
    RENDER_MAX_DIMENSION_PX: int = Field(default=3508, ge=256, le=3508)

    TOKEN_TTL_SECONDS: int = Field(default=86_400, ge=60, le=86_400)  # Recipient access token: at most 24 hours
    CHALLENGE_TTL_SECONDS: int = Field(default=120, ge=30, le=120)
    REQUEST_POP_WINDOW_SECONDS: int = Field(default=60, ge=1, le=60)
    REQUEST_NONCE_TTL_SECONDS: int = Field(default=180, ge=60, le=3_600)
    CORS_ORIGINS: str = ""
    RATE_LIMIT_ENABLED: bool = True

    @property
    def normalized_database_url(self) -> str:
        url = self.DATABASE_URL.strip()
        if self._requires_durable_services() and url.lower().startswith("sqlite"):
            raise ValueError(
                "DATABASE_URL must use durable PostgreSQL in staging or production; "
                "SQLite files are not persistent on ephemeral service storage."
            )
        if not url:
            raise ValueError("DATABASE_URL must not be blank.")
        if url.startswith("postgres://"):
            return url.replace("postgres://", "postgresql+psycopg://", 1)
        if url.startswith("postgresql://") and "+psycopg" not in url:
            return url.replace("postgresql://", "postgresql+psycopg://", 1)
        return url

    @property
    def normalized_environment(self) -> str:
        """Normalize the environment label before any security or deployment policy decision."""
        return self.ENV.strip().lower()

    def _is_production(self) -> bool:
        return self.normalized_environment == "production"

    def _requires_durable_services(self) -> bool:
        """Staging and production must never silently fall back to ephemeral resources."""
        return self.normalized_environment in {"staging", "production"}

    @property
    def owner_mfa_required(self) -> bool:
        # Hosted deployments cannot disable Owner MFA through an environment mistake.
        return self._requires_durable_services() or self.OWNER_MFA_REQUIRED

    @property
    def owner_mfa_enrollment_secret(self) -> str | None:
        value = (self.OWNER_MFA_ENROLLMENT_SECRET or "").strip()
        if len(value) < 32 or value.casefold().startswith("replace-with-"):
            return None
        return value

    @property
    def android_key_attestation_required(self) -> bool:
        return self._is_production() or self.ANDROID_KEY_ATTESTATION_REQUIRED

    @property
    def android_key_attestation_package_name(self) -> str | None:
        value = (self.ANDROID_KEY_ATTESTATION_PACKAGE_NAME or "").strip()
        if not re.fullmatch(r"[A-Za-z][A-Za-z0-9_]*(?:\.[A-Za-z][A-Za-z0-9_]*)+", value):
            return None
        return value

    @property
    def android_key_attestation_signer_bytes(self) -> bytes | None:
        value = (self.ANDROID_KEY_ATTESTATION_SIGNER_SHA256 or "").strip()
        if len(value) != 64 or any(ch not in "0123456789abcdefABCDEF" for ch in value):
            return None
        return bytes.fromhex(value)

    @property
    def android_key_attestation_ready(self) -> bool:
        return self.android_key_attestation_package_name is not None and self.android_key_attestation_signer_bytes is not None

    @property
    def rate_limiting_enabled(self) -> bool:
        # Rate limiting may be disabled for isolated test suites, but a
        # production environment must never be able to turn it off through
        # an environment-variable mistake.
        return self._is_production() or self.RATE_LIMIT_ENABLED

    @property
    def turnstile_enabled(self) -> bool:
        return self.TURNSTILE_ENABLED

    @property
    def turnstile_secret_key(self) -> str | None:
        value = (self.TURNSTILE_SECRET_KEY or "").strip()
        if not value or value.casefold().startswith("replace-with-"):
            return None
        return value

    @property
    def turnstile_expected_hostname(self) -> str | None:
        from app.turnstile import is_valid_turnstile_hostname

        value = (self.TURNSTILE_EXPECTED_HOSTNAME or "").strip().lower()
        return value if is_valid_turnstile_hostname(value) else None

    def validated_storage_backend(self) -> str:
        """Return the configured storage backend or fail closed for invalid production settings."""
        backend = self.STORAGE_BACKEND.strip().lower()
        supported = {"local", "neon", "neon_object_storage", "object-storage", "r2"}
        if backend not in supported:
            raise ValueError("Unsupported STORAGE_BACKEND. Use 'neon', 'r2', or 'local'.")
        if self._requires_durable_services() and backend == "local":
            raise ValueError(
                "STORAGE_BACKEND=local is not permitted in staging or production because the service filesystem may be ephemeral. "
                "Configure a private S3-compatible object store."
            )
        return backend

    def _require_secret(self, name: str, value: Optional[str]) -> str:
        candidate = (value or "").strip()
        if candidate and not candidate.casefold().startswith("replace-with-"):
            return candidate
        if self._requires_durable_services():
            raise ValueError(f"{name} must be configured in {self.normalized_environment} environment.")
        return _dev_secret(name)

    @property
    def master_key_bytes(self) -> bytes:
        raw = self._require_secret("MASTER_ENCRYPTION_KEY", self.MASTER_ENCRYPTION_KEY)
        try:
            decoded = base64.b64decode(raw, validate=True)
        except (binascii.Error, ValueError) as exc:
            raise ValueError("MASTER_ENCRYPTION_KEY must be valid Base64.") from exc
        if len(decoded) != 32:
            raise ValueError("MASTER_ENCRYPTION_KEY must decode to exactly 32 bytes (AES-256).")
        return decoded

    @property
    def activation_pepper_bytes(self) -> bytes:
        raw = self._require_secret("ACTIVATION_HMAC_PEPPER", self.ACTIVATION_HMAC_PEPPER)
        encoded = raw.encode("utf-8")
        if self._requires_durable_services() and len(encoded) < 32:
            raise ValueError("ACTIVATION_HMAC_PEPPER must contain at least 32 bytes in staging or production.")
        return encoded

    @property
    def token_signing_secret(self) -> str:
        raw = self._require_secret("TOKEN_SIGNING_SECRET", self.TOKEN_SIGNING_SECRET)
        if self._requires_durable_services() and len(raw.encode("utf-8")) < 32:
            raise ValueError("TOKEN_SIGNING_SECRET must contain at least 32 bytes for HS256 in staging or production.")
        return raw


def validate_owner_mfa_enrollment_bootstrap(settings: Settings, *, mfa_enabled: bool) -> None:
    """Fail startup when mandatory Owner MFA cannot be enrolled by an existing Owner."""
    if settings.owner_mfa_required and not mfa_enabled and settings.owner_mfa_enrollment_secret is None:
        raise RuntimeError(
            "OWNER_MFA_ENROLLMENT_SECRET must be provisioned before startup while mandatory Owner MFA is not enrolled."
        )


def validate_android_key_attestation_configuration(settings: Settings) -> None:
    """Fail startup when device activation is required but release identity is unconfigured."""
    if settings.android_key_attestation_required and not settings.android_key_attestation_ready:
        raise RuntimeError(
            "ANDROID_KEY_ATTESTATION_PACKAGE_NAME and ANDROID_KEY_ATTESTATION_SIGNER_SHA256 "
            "must identify the approved release app before startup."
        )


@lru_cache
def get_settings() -> Settings:
    return Settings()
