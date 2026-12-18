import pytest
from pydantic import ValidationError

from app.config import Settings, validate_android_key_attestation_configuration, validate_owner_mfa_enrollment_bootstrap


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


def test_production_owner_mfa_cannot_be_disabled_by_environment():
    production = Settings(
        _env_file=None,
        ENV="production",
        OWNER_MFA_REQUIRED=False,
    )
    development = Settings(
        _env_file=None,
        ENV="development",
        OWNER_MFA_REQUIRED=False,
    )
    assert production.owner_mfa_required is True
    assert development.owner_mfa_required is False


def test_owner_mfa_enrollment_secret_requires_at_least_32_characters():
    assert Settings(
        _env_file=None,
        OWNER_MFA_ENROLLMENT_SECRET="too-short",
    ).owner_mfa_enrollment_secret is None
    assert Settings(
        _env_file=None,
        OWNER_MFA_ENROLLMENT_SECRET="0123456789abcdef0123456789abcdef",
    ).owner_mfa_enrollment_secret == "0123456789abcdef0123456789abcdef"


@pytest.mark.parametrize("secret", [None, "too-short"])
def test_mandatory_owner_mfa_prevents_startup_without_valid_enrollment_bootstrap(secret):
    settings = Settings(
        _env_file=None,
        ENV="production",
        OWNER_MFA_ENROLLMENT_SECRET=secret,
    )
    with pytest.raises(RuntimeError, match="OWNER_MFA_ENROLLMENT_SECRET"):
        validate_owner_mfa_enrollment_bootstrap(settings, mfa_enabled=False)


def test_enrolled_owner_can_start_without_enrollment_bootstrap_secret():
    settings = Settings(_env_file=None, ENV="production")
    validate_owner_mfa_enrollment_bootstrap(settings, mfa_enabled=True)


def test_optional_owner_mfa_does_not_require_enrollment_bootstrap_secret():
    settings = Settings(_env_file=None, ENV="development", OWNER_MFA_REQUIRED=False)
    validate_owner_mfa_enrollment_bootstrap(settings, mfa_enabled=False)


@pytest.mark.parametrize(
    ("package_name", "signer"),
    [
        (None, "11" * 32),
        ("com.example.folio", None),
        ("com.example.folio", "not-a-sha256-digest"),
        ("", "11" * 32),
    ],
)
def test_required_android_attestation_blocks_startup_without_release_identity(package_name, signer):
    settings = Settings(
        _env_file=None,
        ENV="production",
        ANDROID_KEY_ATTESTATION_PACKAGE_NAME=package_name,
        ANDROID_KEY_ATTESTATION_SIGNER_SHA256=signer,
    )
    with pytest.raises(RuntimeError, match="ANDROID_KEY_ATTESTATION_PACKAGE_NAME"):
        validate_android_key_attestation_configuration(settings)


def test_required_android_attestation_accepts_configured_release_identity():
    settings = Settings(
        _env_file=None,
        ENV="production",
        ANDROID_KEY_ATTESTATION_PACKAGE_NAME="com.example.folio",
        ANDROID_KEY_ATTESTATION_SIGNER_SHA256="11" * 32,
    )
    validate_android_key_attestation_configuration(settings)


def test_optional_android_attestation_does_not_require_release_identity():
    settings = Settings(_env_file=None, ENV="development", ANDROID_KEY_ATTESTATION_REQUIRED=False)
    validate_android_key_attestation_configuration(settings)


def test_environment_name_normalizes_whitespace_and_case_before_security_policy():
    settings = Settings(_env_file=None, ENV=" Production ")
    assert settings.normalized_environment == "production"
    assert settings.owner_mfa_required is True
    assert settings.android_key_attestation_required is True


def test_development_environment_normalization_is_explicit():
    settings = Settings(_env_file=None, ENV="  DeVeLoPmEnT  ")
    assert settings.normalized_environment == "development"
    assert settings.owner_mfa_required is False
    assert settings.android_key_attestation_required is False
