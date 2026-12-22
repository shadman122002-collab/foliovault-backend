from logging.config import fileConfig

from alembic import context
from alembic.script import ScriptDirectory
from sqlalchemy import engine_from_config, pool

from app.config import get_settings
from app.database import Base
from app.migration_preflight import verify_supported_database_lineage
from app import models  # noqa: F401
from app import chat_models  # noqa: F401

config = context.config

if config.config_file_name is not None:
    fileConfig(config.config_file_name)

target_metadata = Base.metadata


def get_url() -> str:
    return get_settings().normalized_database_url


def run_migrations_offline() -> None:
    url = get_url()
    context.configure(
        url=url,
        target_metadata=target_metadata,
        literal_binds=True,
        dialect_opts={"paramstyle": "named"},
    )
    with context.begin_transaction():
        context.run_migrations()


def run_migrations_online() -> None:
    configuration = config.get_section(config.config_ini_section, {})
    configuration["sqlalchemy.url"] = get_url()
    connectable = engine_from_config(
        configuration,
        prefix="sqlalchemy.",
        poolclass=pool.NullPool,
    )
    with connectable.connect() as connection:
        # Refuse unknown lineages and populated legacy RecipientGrant histories
        # before Alembic applies any DDL. The old 0005 branch is now represented
        # in this graph, but non-empty production data still requires its reviewed
        # object+SQL bridge and restore rehearsal before schema upgrades proceed.
        verify_supported_database_lineage(
            connection,
            ScriptDirectory.from_config(config),
            version_table=config.get_main_option("version_table") or "alembic_version",
        )
        # The read-only lineage check opens an autobegin transaction; close it
        # before Alembic starts its migration transaction on this connection.
        connection.commit()
        context.configure(connection=connection, target_metadata=target_metadata)
        with context.begin_transaction():
            context.run_migrations()


if context.is_offline_mode():
    run_migrations_offline()
else:
    run_migrations_online()
