# FolioVault Database Backup and Recovery

## What the repository now provides

`backend/scripts/backup_database.py` creates a PostgreSQL custom-format dump with `pg_dump`, then encrypts it as a streaming AES-256-GCM file using a passphrase-derived Scrypt key. The script does not write a plaintext dump to disk. Files use the `.fvdb` extension and are ignored by Git.

The restore command decrypts to a private temporary directory, authenticates the complete file before invoking `pg_restore`, requires an explicitly supplied `RESTORE_DATABASE_URL`, refuses a target database containing user tables, and asks for a typed confirmation of the target database name. The actual restore uses `--single-transaction`, `--no-owner`, and `--no-acl`.

## Create a manual encrypted backup

Requirements: PostgreSQL client tools compatible with the database server (the current Neon project runs PostgreSQL 18), Python dependencies from `backend/requirements.txt`, access to the source connection string, and a strong unique passphrase of at least 16 characters.

From the repository root:

```bash
cd backend
source .venv/bin/activate
read -rsp "PostgreSQL DATABASE_URL: " DATABASE_URL; echo
export DATABASE_URL
install -d -m 700 /secure/path/foliovault-backups
umask 077
python scripts/backup_database.py backup --output-dir /secure/path/foliovault-backups
unset DATABASE_URL
```

The passphrase is requested interactively and is not saved in the file or printed. The output directory must be private (POSIX permissions 0700); the tool refuses a group/world-accessible directory rather than silently changing an existing directory's permissions. Do not put the connection string or passphrase in shell history, source control, screenshots, or chat. Store the encrypted result separately from the database and repository. Keep the passphrase in a password manager that is not stored beside the backup.

## Restore to a new empty database

Create a new empty PostgreSQL database first. Do not point the restore command at the live production database. Then:

```bash
cd backend
source .venv/bin/activate
read -rsp "New empty target RESTORE_DATABASE_URL: " RESTORE_DATABASE_URL; echo
export RESTORE_DATABASE_URL
python scripts/backup_database.py restore /secure/path/foliovault-backups/foliovault-db-YYYYMMDDTHHMMSSZ-<random>.fvdb
unset RESTORE_DATABASE_URL
```

The tool asks you to type the exact database name and host (RESTORE name@host), verifies the archive's authentication tag before starting the restore, and refuses targets containing user relations or non-default schemas. Inspect the restored database and run application-level checks before considering any cutover.

## Important limitations

- This is a manual backup utility. It does not run on a schedule, upload a backup to another provider, or verify that a human has stored the file off-site.
- The encrypted file is not useful without its passphrase. Losing the passphrase means losing the backup.
- A failed restore is run in one PostgreSQL transaction, but always restore into a disposable new database. Delete and recreate that empty database if a client/server issue prevents a transaction from completing.
- A local backup does not replace independent off-site retention. The current Neon Free project has a six-hour history/Instant Restore window; no scheduled manual snapshots or independent encrypted off-site backup destination were configured during this work.
- Render Free's local filesystem is ephemeral and must never be treated as a backup destination.
- This tool was added and unit-tested; no production database was dumped or restored as part of this change.

## Before a production migration

1. Obtain approval for the hosting/backup destination and retention policy.
2. Create and independently store an encrypted backup.
3. Restore that backup into a fresh database and confirm that it opens.
4. Apply the migration chain to a staging branch/database first.
5. Deploy only after staging CI, service health, secrets, and storage access are verified.
