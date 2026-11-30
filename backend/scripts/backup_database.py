#!/usr/bin/env python3
"""Create and restore passphrase-encrypted PostgreSQL custom-format backups.

The backup file contains only encrypted pg_dump bytes. The restore command
requires RESTORE_DATABASE_URL and refuses to restore into a non-empty database.
It never prints connection strings or passphrases.
"""
from __future__ import annotations

import argparse
import getpass
import os
from pathlib import Path
import shutil
import stat
import subprocess
import tempfile
from datetime import datetime, timezone
from typing import BinaryIO
from urllib.parse import parse_qs, unquote, urlsplit

import psycopg
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes
from cryptography.hazmat.primitives.kdf.scrypt import Scrypt


MAGIC = b"FVDB1"
SALT_BYTES = 16
NONCE_BYTES = 12
TAG_BYTES = 16
CHUNK_BYTES = 1024 * 1024
MIN_PASSPHRASE_LENGTH = 16


def _derive_key(passphrase: str, salt: bytes) -> bytes:
    if len(passphrase) < MIN_PASSPHRASE_LENGTH:
        raise ValueError(f"Backup passphrase must be at least {MIN_PASSPHRASE_LENGTH} characters.")
    return Scrypt(salt=salt, length=32, n=2**15, r=8, p=1).derive(passphrase.encode("utf-8"))


def encrypt_stream(source: BinaryIO, destination: BinaryIO, passphrase: str) -> None:
    """Encrypt a binary stream with AES-256-GCM without loading it all into RAM."""
    import secrets

    salt = secrets.token_bytes(SALT_BYTES)
    nonce = secrets.token_bytes(NONCE_BYTES)
    key = _derive_key(passphrase, salt)
    encryptor = Cipher(algorithms.AES(key), modes.GCM(nonce)).encryptor()

    destination.write(MAGIC)
    destination.write(salt)
    destination.write(nonce)
    while True:
        chunk = source.read(CHUNK_BYTES)
        if not chunk:
            break
        destination.write(encryptor.update(chunk))
    destination.write(encryptor.finalize())
    destination.write(encryptor.tag)
    destination.flush()


def decrypt_stream(source: BinaryIO, destination: BinaryIO, passphrase: str) -> None:
    """Authenticate and decrypt a backup stream; failure is raised before caller uses it."""
    source.seek(0, os.SEEK_END)
    total_size = source.tell()
    header_size = len(MAGIC) + SALT_BYTES + NONCE_BYTES
    minimum_size = header_size + TAG_BYTES
    if total_size < minimum_size:
        raise ValueError("Backup file is truncated or invalid.")

    source.seek(0)
    if source.read(len(MAGIC)) != MAGIC:
        raise ValueError("Unsupported or invalid FolioVault backup file.")
    salt = source.read(SALT_BYTES)
    nonce = source.read(NONCE_BYTES)
    ciphertext_length = total_size - minimum_size
    source.seek(total_size - TAG_BYTES)
    tag = source.read(TAG_BYTES)
    source.seek(header_size)

    key = _derive_key(passphrase, salt)
    decryptor = Cipher(algorithms.AES(key), modes.GCM(nonce, tag)).decryptor()
    remaining = ciphertext_length
    while remaining:
        chunk = source.read(min(CHUNK_BYTES, remaining))
        if not chunk:
            raise ValueError("Backup file ended unexpectedly.")
        remaining -= len(chunk)
        destination.write(decryptor.update(chunk))
    destination.write(decryptor.finalize())
    destination.flush()


def _connection_settings(database_url: str) -> dict[str, str]:
    parsed = urlsplit(database_url)
    if parsed.scheme not in {"postgresql", "postgres", "postgresql+psycopg"}:
        raise ValueError("Only PostgreSQL DATABASE_URL values are supported.")
    if not parsed.hostname or not parsed.path.strip("/"):
        raise ValueError("DATABASE_URL must include a PostgreSQL host and database name.")

    query = parse_qs(parsed.query)
    return {
        "host": parsed.hostname,
        "port": str(parsed.port or 5432),
        "user": unquote(parsed.username or ""),
        "password": unquote(parsed.password or ""),
        "dbname": unquote(parsed.path.lstrip("/")),
        "sslmode": query.get("sslmode", ["require"])[0],
        "channel_binding": query.get("channel_binding", [None])[0],
        "options": query.get("options", [None])[0],
        "application_name": query.get("application_name", ["foliovault-backup"])[0],
    }


def _pg_env(settings: dict[str, str]) -> dict[str, str]:
    """Pass only the minimum process environment required by PostgreSQL client tools."""
    inherited_keys = ("PATH", "HOME", "LANG", "LC_ALL", "TMPDIR", "TEMP", "TMP", "SystemRoot")
    env = {key: os.environ[key] for key in inherited_keys if key in os.environ}
    env.update({
        "PGHOST": settings["host"],
        "PGPORT": settings["port"],
        "PGUSER": settings["user"],
        "PGPASSWORD": settings["password"],
        "PGDATABASE": settings["dbname"],
        "PGSSLMODE": settings["sslmode"],
        "PGAPPNAME": settings["application_name"],
        "PGCONNECT_TIMEOUT": "15",
    })
    if settings["channel_binding"]:
        env["PGCHANNELBINDING"] = settings["channel_binding"]
    if settings["options"]:
        env["PGOPTIONS"] = settings["options"]
    return env


def _prompt_passphrase() -> str:
    passphrase = getpass.getpass("Backup passphrase (minimum 16 characters): ")
    if len(passphrase) < MIN_PASSPHRASE_LENGTH:
        raise ValueError(f"Passphrase must be at least {MIN_PASSPHRASE_LENGTH} characters.")
    return passphrase


def create_backup(output_dir: Path) -> Path:
    database_url = os.environ.get("DATABASE_URL")
    if not database_url:
        raise ValueError("Set DATABASE_URL in the shell before creating a backup.")
    pg_dump = shutil.which("pg_dump")
    if not pg_dump:
        raise RuntimeError("pg_dump is not installed. Install PostgreSQL client tools first.")

    settings = _connection_settings(database_url)
    passphrase = _prompt_passphrase()
    output_dir.mkdir(parents=True, exist_ok=True, mode=0o700)
    if os.name == "posix" and stat.S_IMODE(output_dir.stat().st_mode) & 0o077:
        raise PermissionError(
            "Backup output directory must be private (permissions 0700). "
            "Choose a dedicated directory owned only by your account."
        )
    import secrets
    stamp = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%S%fZ")
    output_path = output_dir / f"foliovault-db-{stamp}-{secrets.token_hex(3)}.fvdb"
    if output_path.exists():
        raise FileExistsError("Refusing to overwrite an existing encrypted backup.")

    command = [
        pg_dump,
        "--format=custom",
        "--no-owner",
        "--no-acl",
        "--host", settings["host"],
        "--port", settings["port"],
        "--username", settings["user"],
        "--dbname", settings["dbname"],
    ]

    fd, temp_name = tempfile.mkstemp(
        prefix=".foliovault-db-",
        suffix=".partial",
        dir=output_dir,
    )
    temp_path = Path(temp_name)
    try:
        os.fchmod(fd, 0o600)
        with os.fdopen(fd, "wb") as encrypted_file:
            with tempfile.TemporaryFile(mode="w+b") as stderr_file:
                process = subprocess.Popen(
                    command,
                    stdout=subprocess.PIPE,
                    stderr=stderr_file,
                    env=_pg_env(settings),
                )
                try:
                    assert process.stdout is not None
                    encrypt_stream(process.stdout, encrypted_file, passphrase)
                    process.stdout.close()
                    return_code = process.wait()
                except BaseException:
                    if process.poll() is None:
                        process.terminate()
                        try:
                            process.wait(timeout=5)
                        except subprocess.TimeoutExpired:
                            process.kill()
                            process.wait()
                    if process.stdout is not None and not process.stdout.closed:
                        process.stdout.close()
                    raise
                if return_code != 0:
                    stderr_file.seek(0)
                    error_text = stderr_file.read(4096).decode("utf-8", errors="replace")
                    raise RuntimeError(f"pg_dump failed with exit code {return_code}: {error_text[:1000]}")
        os.replace(temp_path, output_path)
        os.chmod(output_path, 0o600)
    finally:
        if temp_path.exists():
            temp_path.unlink(missing_ok=True)

    return output_path


def restore_backup(backup_path: Path) -> str:
    database_url = os.environ.get("RESTORE_DATABASE_URL")
    if not database_url:
        raise ValueError(
            "Set RESTORE_DATABASE_URL to a new, empty PostgreSQL database. "
            "The script never falls back to DATABASE_URL."
        )
    pg_restore = shutil.which("pg_restore")
    if not pg_restore:
        raise RuntimeError("pg_restore is not installed. Install PostgreSQL client tools first.")
    if not backup_path.is_file():
        raise FileNotFoundError(f"Backup file not found: {backup_path}")

    settings = _connection_settings(database_url)
    target_confirmation = f"RESTORE {settings['dbname']}@{settings['host']}"
    confirm = input(f"Type {target_confirmation} to confirm the target database: ")
    if confirm != target_confirmation:
        raise RuntimeError("Restore cancelled because the target confirmation did not match.")

    with psycopg.connect(
        host=settings["host"],
        port=int(settings["port"]),
        dbname=settings["dbname"],
        user=settings["user"],
        password=settings["password"],
        sslmode=settings["sslmode"],
        channel_binding=settings["channel_binding"],
        options=settings["options"],
        application_name=settings["application_name"],
        connect_timeout=15,
    ) as connection:
        with connection.cursor() as cursor:
            cursor.execute(
                "SELECT COUNT(*) FROM pg_catalog.pg_class AS c "
                "JOIN pg_catalog.pg_namespace AS n ON n.oid = c.relnamespace "
                "WHERE n.nspname NOT IN ('pg_catalog', 'information_schema', 'pg_toast') "
                "AND c.relkind IN ('r', 'p', 'v', 'm', 'S', 'f')"
            )
            cursor.execute(
                "SELECT COUNT(*) FROM pg_catalog.pg_namespace "
                "WHERE nspname NOT IN ('pg_catalog', 'information_schema', 'pg_toast', 'public')"
            )
            relation_count = int(cursor.fetchone()[0])
            schema_count = int(cursor.fetchone()[0])
    if relation_count or schema_count:
        raise RuntimeError(
            "Restore refused: target database is not empty. Create a fresh empty database and retry."
        )

    passphrase = _prompt_passphrase()
    with tempfile.TemporaryDirectory(prefix="foliovault-restore-") as temp_dir:
        os.chmod(temp_dir, 0o700)
        archive_path = Path(temp_dir) / "restore.dump"
        with backup_path.open("rb") as encrypted_file, archive_path.open("wb") as archive_file:
            os.chmod(archive_path, 0o600)
            decrypt_stream(encrypted_file, archive_file, passphrase)

        command = [
            pg_restore,
            "--exit-on-error",
            "--single-transaction",
            "--no-owner",
            "--no-acl",
            "--host", settings["host"],
            "--port", settings["port"],
            "--username", settings["user"],
            "--dbname", settings["dbname"],
            str(archive_path),
        ]
        result = subprocess.run(
            command,
            env=_pg_env(settings),
            stdout=subprocess.DEVNULL,
            stderr=subprocess.PIPE,
            check=False,
        )
        if result.returncode != 0:
            error_text = result.stderr.decode("utf-8", errors="replace")
            raise RuntimeError(
                "pg_restore failed; its single transaction was rolled back. "
                f"Details: {error_text[:1000]}"
            )

    return settings["dbname"]


def main() -> int:
    parser = argparse.ArgumentParser(description="FolioVault encrypted PostgreSQL backup utility")
    subparsers = parser.add_subparsers(dest="command", required=True)

    backup_parser = subparsers.add_parser("backup", help="Create an encrypted custom-format backup")
    backup_parser.add_argument("--output-dir", type=Path, default=Path("backups"))

    restore_parser = subparsers.add_parser("restore", help="Restore into a new empty PostgreSQL database")
    restore_parser.add_argument("backup_file", type=Path)

    args = parser.parse_args()
    try:
        if args.command == "backup":
            result = create_backup(args.output_dir)
            print(f"Encrypted backup created: {result}")
        else:
            target_db = restore_backup(args.backup_file)
            print(f"Backup restored to the confirmed empty database: {target_db}")
    except Exception as exc:
        print(f"Backup utility error: {exc}", file=__import__("sys").stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
