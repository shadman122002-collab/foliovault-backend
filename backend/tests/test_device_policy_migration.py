import base64
import hashlib
import importlib.util
from datetime import datetime, timezone
from pathlib import Path

import sqlalchemy as sa


def _load_migration():
    migration_path = (
        Path(__file__).parents[1]
        / "alembic"
        / "versions"
        / "0013_device_policy_state.py"
    )
    spec = importlib.util.spec_from_file_location("migration_0013_device_policy_state", migration_path)
    assert spec is not None and spec.loader is not None
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def test_migration_backfills_legacy_fingerprints_and_combines_cross_grant_strikes():
    migration = _load_migration()
    engine = sa.create_engine("sqlite+pysqlite:///:memory:")
    metadata = sa.MetaData()

    device_bindings = sa.Table(
        "device_bindings",
        metadata,
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("public_key_spki_b64", sa.Text, nullable=False),
        sa.Column("key_fingerprint", sa.String(64), nullable=False),
    )
    chat_states = sa.Table(
        "chat_moderation_states",
        metadata,
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("device_key_fingerprint", sa.String(64)),
        sa.Column("violation_count", sa.Integer, nullable=False),
        sa.Column("permanently_banned", sa.Boolean, nullable=False),
        sa.Column("last_violation_at", sa.DateTime(timezone=True)),
    )
    policy_states = sa.Table(
        "device_policy_states",
        metadata,
        sa.Column("id", sa.String(36), primary_key=True),
        sa.Column("key_fingerprint", sa.String(64), nullable=False, unique=True),
        sa.Column("violation_count", sa.Integer, nullable=False),
        sa.Column("permanently_banned", sa.Boolean, nullable=False),
        sa.Column("last_violation_at", sa.DateTime(timezone=True)),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False),
    )
    metadata.create_all(engine)

    spki_der = b"legacy-android-keystore-spki-fixture"
    encoded_spki = base64.b64encode(spki_der).decode("ascii")
    full_fingerprint = hashlib.sha256(spki_der).hexdigest().upper()
    old_fingerprint = full_fingerprint[:16]
    last_seen = datetime.now(timezone.utc)

    with engine.begin() as connection:
        connection.execute(
            device_bindings.insert(),
            {
                "id": "device-1",
                "public_key_spki_b64": encoded_spki,
                "key_fingerprint": old_fingerprint,
            },
        )
        connection.execute(
            chat_states.insert(),
            [
                {
                    "id": "grant-state-1",
                    "device_key_fingerprint": old_fingerprint,
                    "violation_count": 1,
                    "permanently_banned": False,
                    "last_violation_at": last_seen,
                },
                {
                    "id": "grant-state-2",
                    "device_key_fingerprint": old_fingerprint,
                    "violation_count": 1,
                    "permanently_banned": False,
                    "last_violation_at": last_seen,
                },
            ],
        )

        migration._backfill_legacy_device_policy_fingerprints(connection)

        migrated_binding = connection.execute(
            sa.select(device_bindings.c.key_fingerprint).where(device_bindings.c.id == "device-1")
        ).scalar_one()
        migrated_chat = connection.execute(
            sa.select(chat_states.c.device_key_fingerprint)
        ).scalars().all()
        migrated_policy = connection.execute(sa.select(policy_states)).mappings().one()

    assert migrated_binding == full_fingerprint
    assert migrated_chat == [full_fingerprint, full_fingerprint]
    assert migrated_policy["key_fingerprint"] == full_fingerprint
    assert migrated_policy["violation_count"] == 2
    assert migrated_policy["permanently_banned"] is True
