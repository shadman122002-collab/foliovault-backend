from __future__ import annotations

import builtins
import os
from pathlib import Path
from urllib.parse import urlsplit, urlunsplit

import psycopg
import pytest
from psycopg import sql

from scripts import backup_database


@pytest.mark.integration
def test_encrypted_backup_restores_postgres_data_into_a_new_empty_database(
    tmp_path: Path,
    monkeypatch: pytest.MonkeyPatch,
):
    source_url = os.environ.get("FOLIOVAULT_BACKUP_TEST_DATABASE_URL")
    if not source_url:
        pytest.skip("Disposable PostgreSQL backup-test service is not configured.")
    if not backup_database.shutil.which("pg_dump") or not backup_database.shutil.which("pg_restore"):
        pytest.skip("PostgreSQL client tools are not installed.")

    source_parts = urlsplit(source_url)
    target_database = "foliovault_restore_test"
    admin_url = urlunsplit(
        (source_parts.scheme, source_parts.netloc, "/postgres", source_parts.query, "")
    )
    target_url = urlunsplit(
        (source_parts.scheme, source_parts.netloc, f"/{target_database}", source_parts.query, "")
    )

    # The source and target are disposable CI databases only.
    with psycopg.connect(source_url) as connection:
        with connection.cursor() as cursor:
            cursor.execute("DROP TABLE IF EXISTS public.backup_probe")
            cursor.execute(
                "CREATE TABLE public.backup_probe (id INTEGER PRIMARY KEY, note TEXT NOT NULL)"
            )
            cursor.executemany(
                "INSERT INTO public.backup_probe (id, note) VALUES (%s, %s)",
                [(1, "FolioVault restore fixture A"), (2, "FolioVault restore fixture B")],
            )

    with psycopg.connect(admin_url, autocommit=True) as admin:
        admin.execute(
            sql.SQL("DROP DATABASE IF EXISTS {}").format(sql.Identifier(target_database))
        )
        admin.execute(
            sql.SQL("CREATE DATABASE {}").format(sql.Identifier(target_database))
        )

    passphrase = "FolioVault CI recovery phrase 2026"
    monkeypatch.setenv("DATABASE_URL", source_url)
    monkeypatch.setenv("RESTORE_DATABASE_URL", target_url)
    monkeypatch.setattr(
        backup_database.getpass,
        "getpass",
        lambda _prompt: passphrase,
    )

    backup_directory = tmp_path / "encrypted-backups"
    backup_directory.mkdir(mode=0o700)
    os.chmod(backup_directory, 0o700)

    try:
        encrypted_backup = backup_database.create_backup(backup_directory)
        assert encrypted_backup.is_file()
        assert encrypted_backup.suffix == ".fvdb"
        assert encrypted_backup.stat().st_mode & 0o077 == 0

        expected_confirmation = f"RESTORE {target_database}@{source_parts.hostname}"
        monkeypatch.setattr(
            builtins,
            "input",
            lambda _prompt: expected_confirmation,
        )
        restored_database = backup_database.restore_backup(encrypted_backup)
        assert restored_database == target_database

        with psycopg.connect(target_url) as restored:
            rows = restored.execute(
                "SELECT id, note FROM public.backup_probe ORDER BY id"
            ).fetchall()
        assert rows == [
            (1, "FolioVault restore fixture A"),
            (2, "FolioVault restore fixture B"),
        ]
    finally:
        with psycopg.connect(admin_url, autocommit=True) as admin:
            admin.execute(
                sql.SQL("DROP DATABASE IF EXISTS {}").format(sql.Identifier(target_database))
            )
        with psycopg.connect(source_url) as connection:
            connection.execute("DROP TABLE IF EXISTS public.backup_probe")
