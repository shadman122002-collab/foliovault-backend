import pytest
from pydantic import ValidationError

from app.config import Settings


@pytest.mark.parametrize(
    ("setting_name", "excess_value"),
    [
        ("MAX_PDF_UPLOAD_BYTES", "20971521"),
        ("MAX_PDF_PAGES", "101"),
        ("RENDER_MAX_CONCURRENCY", "2"),
        ("RENDER_TIMEOUT_SECONDS", "26"),
        ("RENDER_WORKER_MEMORY_MB", "513"),
        ("RENDER_WORKER_CPU_SECONDS", "16"),
        ("RENDER_DPI", "151"),
        ("RENDER_MAX_DIMENSION_PX", "3509"),
        ("TOKEN_TTL_SECONDS", "86401"),
        ("CHALLENGE_TTL_SECONDS", "121"),
        ("REQUEST_POP_WINDOW_SECONDS", "61"),
        ("REQUEST_NONCE_TTL_SECONDS", "3601"),
    ],
)
def test_environment_cannot_raise_pdf_or_renderer_resource_ceilings(
    monkeypatch,
    setting_name,
    excess_value,
):
    monkeypatch.setenv(setting_name, excess_value)
    with pytest.raises(ValidationError):
        Settings(_env_file=None)


def test_pdf_and_renderer_resource_defaults_respect_product_ceilings():
    settings = Settings(_env_file=None)
    assert settings.MAX_PDF_UPLOAD_BYTES == 20_971_520
    assert settings.MAX_PDF_PAGES == 100
    assert settings.RENDER_MAX_CONCURRENCY == 1
    assert settings.RENDER_TIMEOUT_SECONDS == 25
    assert settings.RENDER_WORKER_MEMORY_MB == 512
    assert settings.RENDER_WORKER_CPU_SECONDS == 15
    assert settings.RENDER_DPI == 150
    assert settings.RENDER_MAX_DIMENSION_PX == 3508
    assert settings.TOKEN_TTL_SECONDS == 86_400
    assert settings.CHALLENGE_TTL_SECONDS == 120
    assert settings.REQUEST_POP_WINDOW_SECONDS == 60
    assert settings.REQUEST_NONCE_TTL_SECONDS == 180


def test_production_rate_limiting_cannot_be_disabled_by_environment():
    production = Settings(_env_file=None, ENV="production", RATE_LIMIT_ENABLED=False)
    development = Settings(_env_file=None, ENV="development", RATE_LIMIT_ENABLED=False)

    assert production.rate_limiting_enabled is True
    assert development.rate_limiting_enabled is False


def test_production_configuration_rejects_ephemeral_sqlite_database():
    production = Settings(_env_file=None, ENV="production", DATABASE_URL="sqlite:///./foliovault.db")
    with pytest.raises(ValueError, match="durable PostgreSQL"):
        _ = production.normalized_database_url


def test_production_configuration_normalizes_durable_postgres_url():
    production = Settings(_env_file=None, ENV="production", DATABASE_URL="postgres://db.example/folio")
    assert production.normalized_database_url == "postgresql+psycopg://db.example/folio"
