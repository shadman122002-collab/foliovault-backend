import base64
import os
import secrets
from functools import lru_cache
from typing import Optional

from pydantic import field_validator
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
    OWNER_BOOTSTRAP_SECRET: Optional[str] = None
    OWNER_BOOTSTRAP_SECRET_HASH: Optional[str] = None
    MASTER_ENCRYPTION_KEY: Optional[str] = None
    ACTIVATION_HMAC_PEPPER: Optional[str] = None
    TOKEN_SIGNING_SECRET: Optional[str] = None

    DATABASE_URL: str = "sqlite:///./foliovault_dev.db"
    STORAGE_BACKEND: str = "local"
    LOCAL_STORAGE_DIR: str = "./encrypted_blobs"

    R2_ENDPOINT_URL: Optional[str] = None
    R2_BUCKET_NAME: Optional[str] = None
    R2_ACCESS_KEY_ID: Optional[str] = None
    R2_SECRET_ACCESS_KEY: Optional[str] = None
    R2_REGION: str = "auto"

    NEON_STORAGE_BUCKET: str = "uploads"
    OBJECT_STORAGE_QUOTA_BYTES: Optional[int] = None  # Optional owner-console quota override
    AWS_ENDPOINT_URL_S3: Optional[str] = None
    AWS_ACCESS_KEY_ID: Optional[str] = None
    AWS_SECRET_ACCESS_KEY: Optional[str] = None
    AWS_REGION: str = "us-east-2"

    MAX_PDF_UPLOAD_BYTES: int = 20_971_520  # 20 MB
    MAX_PDF_PAGES: int = 100
    RENDER_MAX_CONCURRENCY: int = 1
    RENDER_TIMEOUT_SECONDS: int = 25
    RENDER_WORKER_MEMORY_MB: int = 320
    RENDER_WORKER_CPU_SECONDS: int = 15
    RENDER_DPI: int = 150
    RENDER_MAX_DIMENSION_PX: int = 2800

    TOKEN_TTL_SECONDS: int = 86_400  # 24 hours
    OWNER_SESSION_TTL_SECONDS: int = 86_400  # 24 hours
    CHALLENGE_TTL_SECONDS: int = 120
    REQUEST_POP_WINDOW_SECONDS: int = 60
    REQUEST_NONCE_TTL_SECONDS: int = 180
    ACTIVATION_CODE_TTL_HOURS: int = 168  # 7 days
    CORS_ORIGINS: str = ""
    RATE_LIMIT_ENABLED: bool = True
    # Owner may choose 3 or 7 days for the second confirmed capture-policy event.
    CAPTURE_TEMPORARY_BAN_DAYS: int = 3

    # Firebase service-account JSON is supplied as a secret environment variable; never commit it.
    FCM_PROJECT_ID: Optional[str] = None
    FCM_SERVICE_ACCOUNT_JSON: Optional[str] = None

    @field_validator("CAPTURE_TEMPORARY_BAN_DAYS")
    @classmethod
    def validate_capture_temporary_ban_days(cls, value: int) -> int:
        if value not in (3, 7):
            raise ValueError("CAPTURE_TEMPORARY_BAN_DAYS must be either 3 or 7.")
        return value

    @property
    def normalized_database_url(self) -> str:
        url = self.DATABASE_URL.strip()
        if url.startswith("postgres://"):
            return url.replace("postgres://", "postgresql+psycopg://", 1)
        if url.startswith("postgresql://") and "+psycopg" not in url:
            return url.replace("postgresql://", "postgresql+psycopg://", 1)
        return url

    def _is_production(self) -> bool:
        return self.ENV.lower() == "production"

    def _require_secret(self, name: str, value: Optional[str]) -> str:
        if value and not value.startswith("replace-with-"):
            return value
        if self._is_production():
            raise ValueError(f"{name} must be configured in production environment.")
        return _dev_secret(name)

    @property
    def master_key_bytes(self) -> bytes:
        raw = self._require_secret("MASTER_ENCRYPTION_KEY", self.MASTER_ENCRYPTION_KEY)
        decoded = base64.b64decode(raw)
        if len(decoded) != 32:
            raise ValueError("MASTER_ENCRYPTION_KEY must decode to exactly 32 bytes (AES-256).")
        return decoded

    @property
    def activation_pepper_bytes(self) -> bytes:
        raw = self._require_secret("ACTIVATION_HMAC_PEPPER", self.ACTIVATION_HMAC_PEPPER)
        return raw.encode("utf-8")

    @property
    def token_signing_secret(self) -> str:
        return self._require_secret("TOKEN_SIGNING_SECRET", self.TOKEN_SIGNING_SECRET)


@lru_cache
def get_settings() -> Settings:
    return Settings()
