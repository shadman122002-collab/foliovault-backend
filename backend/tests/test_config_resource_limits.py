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


def test_master_encryption_key_requires_strict_base64_and_exact_256_bits():
    valid = "ERERERERERERERERERERERERERERERERERERERERERE="
    assert Settings(_env_file=None, MASTER_ENCRYPTION_KEY=valid).master_key_bytes == b"\x11" * 32
    with pytest.raises(ValueError, match="valid Base64"):
        Settings(_env_file=None, MASTER_ENCRYPTION_KEY="!" + valid).master_key_bytes
    with pytest.raises(ValueError, match="exactly 32 bytes"):
        Settings(_env_file=None, MASTER_ENCRYPTION_KEY="AQID").master_key_bytes


@pytest.mark.parametrize("value", ["x" * 31, "short"])
def test_production_activation_pepper_requires_at_least_256_bits(value):
    settings = Settings(_env_file=None, ENV="production", ACTIVATION_HMAC_PEPPER=value)
    with pytest.raises(ValueError, match="ACTIVATION_HMAC_PEPPER"):
        settings.activation_pepper_bytes


def test_production_activation_pepper_accepts_32_bytes():
    settings = Settings(_env_file=None, ENV="production", ACTIVATION_HMAC_PEPPER="p" * 32)
    assert len(settings.activation_pepper_bytes) == 32


@pytest.mark.parametrize("value", ["x" * 31, "short"])
def test_production_token_signing_key_requires_hs256_minimum(value):
    settings = Settings(_env_file=None, ENV="production", TOKEN_SIGNING_SECRET=value)
    with pytest.raises(ValueError, match="TOKEN_SIGNING_SECRET"):
        settings.token_signing_secret


def test_production_token_signing_key_accepts_at_least_256_bits():
    settings = Settings(_env_file=None, ENV="production", TOKEN_SIGNING_SECRET="t" * 32)
    assert len(settings.token_signing_secret.encode("utf-8")) >= 32


def test_production_configuration_treats_whitespace_wrapped_environment_as_production():
    from app.main import validate_production_configuration

    settings = Settings(
        _env_file=None,
        ENV=" Production ",
        DATABASE_URL="sqlite:///./should-not-be-accepted.db",
    )
    with pytest.raises(ValueError, match="durable PostgreSQL"):
        validate_production_configuration(settings)


@pytest.mark.parametrize(
    "placeholder",
    [
        "replace-with-production-token-signing-secret",
        "REPLACE-WITH-PRODUCTION-TOKEN-SIGNING-SECRET",
        "  Replace-With-production-token-signing-secret  ",
    ],
)
def test_production_secret_placeholder_is_rejected_case_insensitively(placeholder):
    settings = Settings(_env_file=None, ENV="production", TOKEN_SIGNING_SECRET=placeholder)
    with pytest.raises(ValueError, match="TOKEN_SIGNING_SECRET must be configured"):
        settings.token_signing_secret


def test_owner_bootstrap_configuration_rejects_malformed_argon2_hash():
    from app.security import validate_owner_bootstrap_configuration

    settings = Settings(
        _env_file=None,
        OWNER_BOOTSTRAP_SECRET_HASH="not-an-argon2-encoded-hash",
    )
    with pytest.raises(RuntimeError, match="bounded Argon2id v19 parameters"):
        validate_owner_bootstrap_configuration(settings)


def test_production_owner_bootstrap_passphrase_requires_minimum_length():
    from app.security import validate_owner_bootstrap_configuration

    settings = Settings(
        _env_file=None,
        ENV="production",
        OWNER_BOOTSTRAP_SECRET="too-short",
    )
    with pytest.raises(RuntimeError, match="at least 12 characters"):
        validate_owner_bootstrap_configuration(settings)


def test_production_owner_bootstrap_passphrase_accepts_long_passphrase():
    from app.security import validate_owner_bootstrap_configuration

    settings = Settings(
        _env_file=None,
        ENV="production",
        OWNER_BOOTSTRAP_SECRET="Owner-Bootstrap-Passphrase-2026!",
    )
    validate_owner_bootstrap_configuration(settings)


def test_owner_bootstrap_configuration_accepts_a_valid_argon2_hash():
    from app.crypto import hash_owner_secret
    from app.security import validate_owner_bootstrap_configuration

    settings = Settings(
        _env_file=None,
        OWNER_BOOTSTRAP_SECRET_HASH=hash_owner_secret("Owner-Bootstrap-Passphrase-2026!"),
    )
    validate_owner_bootstrap_configuration(settings)


@pytest.mark.parametrize(
    "package_name",
    [
        "foliovault",
        "com..folio",
        "com.1folio",
        "com.folio-app",
        "com.folio/app",
    ],
)
def test_required_android_attestation_rejects_invalid_application_id_syntax(package_name):
    settings = Settings(
        _env_file=None,
        ENV="production",
        ANDROID_KEY_ATTESTATION_PACKAGE_NAME=package_name,
        ANDROID_KEY_ATTESTATION_SIGNER_SHA256="11" * 32,
    )
    with pytest.raises(RuntimeError, match="ANDROID_KEY_ATTESTATION_PACKAGE_NAME"):
        validate_android_key_attestation_configuration(settings)


def test_owner_bootstrap_configuration_rejects_non_argon2id_hash():
    from argon2.low_level import Type, hash_secret
    from app.security import validate_owner_bootstrap_configuration

    legacy_hash = hash_secret(
        b"bootstrap-secret",
        b"0123456789abcdef",
        time_cost=1,
        memory_cost=8,
        parallelism=1,
        hash_len=16,
        type=Type.I,
    ).decode("ascii")
    settings = Settings(_env_file=None, OWNER_BOOTSTRAP_SECRET_HASH=legacy_hash)
    with pytest.raises(RuntimeError, match="Argon2id v19"):
        validate_owner_bootstrap_configuration(settings)


def test_owner_bootstrap_configuration_rejects_argon2id_hash_over_resource_budget():
    from argon2 import PasswordHasher

    from app.security import validate_owner_bootstrap_configuration

    generated = PasswordHasher(time_cost=3, memory_cost=65536, parallelism=2).hash(
        "bootstrap-secret"
    )
    oversized = generated.replace("m=65536", "m=262144", 1)
    settings = Settings(_env_file=None, OWNER_BOOTSTRAP_SECRET_HASH=oversized)
    with pytest.raises(RuntimeError, match="bounded Argon2id v19"):
        validate_owner_bootstrap_configuration(settings)


def test_owner_bootstrap_configuration_rejects_weak_argon2id_parameters():
    from argon2.low_level import Type, hash_secret
    from app.security import validate_owner_bootstrap_configuration

    weak_hash = hash_secret(
        b"bootstrap-secret",
        b"0123456789abcdef",
        time_cost=1,
        memory_cost=8,
        parallelism=1,
        hash_len=16,
        type=Type.ID,
    ).decode("ascii")
    settings = Settings(_env_file=None, OWNER_BOOTSTRAP_SECRET_HASH=weak_hash)
    with pytest.raises(RuntimeError, match="Argon2id v19"):
        validate_owner_bootstrap_configuration(settings)


def test_required_android_attestation_accepts_valid_application_id_syntax():
    settings = Settings(
        _env_file=None,
        ENV="production",
        ANDROID_KEY_ATTESTATION_PACKAGE_NAME="com.foliovault.app",
        ANDROID_KEY_ATTESTATION_SIGNER_SHA256="11" * 32,
    )
    validate_android_key_attestation_configuration(settings)


@pytest.mark.parametrize(
    "placeholder",
    [
        "replace-with-owner-mfa-enrollment-secret",
        "REPLACE-WITH-OWNER-MFA-ENROLLMENT-SECRET",
        "  Replace-With-owner-mfa-enrollment-secret  ",
    ],
)
def test_owner_mfa_enrollment_secret_rejects_placeholders(placeholder):
    settings = Settings(_env_file=None, OWNER_MFA_REQUIRED=True, OWNER_MFA_ENROLLMENT_SECRET=placeholder)
    assert settings.owner_mfa_enrollment_secret is None
    with pytest.raises(RuntimeError, match="OWNER_MFA_ENROLLMENT_SECRET"):
        validate_owner_mfa_enrollment_bootstrap(settings, mfa_enabled=False)


@pytest.mark.parametrize(
    "placeholder",
    [
        "replace-with-owner-bootstrap-passphrase",
        "REPLACE-WITH-OWNER-BOOTSTRAP-PASSPHRASE",
        "  Replace-With-owner-bootstrap-passphrase  ",
    ],
)
def test_owner_bootstrap_configuration_rejects_plaintext_placeholders(placeholder):
    from app.security import validate_owner_bootstrap_configuration

    settings = Settings(_env_file=None, ENV="production", OWNER_BOOTSTRAP_SECRET=placeholder)
    with pytest.raises(RuntimeError, match="must not use a placeholder"):
        validate_owner_bootstrap_configuration(settings)


@pytest.mark.parametrize(
    "environment",
    ["prod", "staging", "production-like", "development-like", ""],
)
def test_unknown_environment_labels_are_rejected(environment):
    with pytest.raises(ValueError, match="ENV must be one of"):
        Settings(_env_file=None, ENV=environment)


def test_environment_label_is_normalized_at_settings_construction():
    settings = Settings(_env_file=None, ENV="  PrOdUcTiOn  ")
    assert settings.ENV == "production"
    assert settings.normalized_environment == "production"



def test_staging_environment_is_supported_and_owner_mfa_cannot_be_disabled():
    staging = Settings(_env_file=None, ENV="  StAgInG  ", OWNER_MFA_REQUIRED=False)

    assert staging.normalized_environment == "staging"
    assert staging.owner_mfa_required is True


def test_staging_configuration_rejects_ephemeral_sqlite_database():
    staging = Settings(
        _env_file=None,
        ENV="staging",
        DATABASE_URL="sqlite:///./foliovault-staging.db",
    )

    with pytest.raises(ValueError, match="durable PostgreSQL"):
        _ = staging.normalized_database_url


def test_staging_configuration_rejects_local_object_storage():
    staging = Settings(_env_file=None, ENV="staging", STORAGE_BACKEND="local")

    with pytest.raises(ValueError, match="not permitted in staging"):
        staging.validated_storage_backend()


def test_staging_requires_owner_mfa_enrollment_bootstrap_before_startup():
    staging = Settings(_env_file=None, ENV="staging", OWNER_MFA_REQUIRED=False)

    assert staging.owner_mfa_required is True
    with pytest.raises(RuntimeError, match="OWNER_MFA_ENROLLMENT_SECRET"):
        validate_owner_mfa_enrollment_bootstrap(staging, mfa_enabled=False)


def test_staging_requires_explicit_durable_secret_material():
    staging = Settings(_env_file=None, ENV="staging", TOKEN_SIGNING_SECRET=None)

    with pytest.raises(ValueError, match="staging environment"):
        _ = staging.token_signing_secret
