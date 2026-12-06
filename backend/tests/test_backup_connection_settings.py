from scripts.backup_database import _connection_settings


def test_backup_parser_preserves_postgres_security_and_endpoint_options():
    settings = _connection_settings(
        "postgresql://vault_user:p%40ss%3Aword@ep-example.us-east-2.aws.neon.tech/foliovault"
        "?sslmode=require&channel_binding=require&options=-c%20statement_timeout%3D5000"
        "&application_name=foliovault-maintenance"
    )

    assert settings["user"] == "vault_user"
    assert settings["password"] == "p@ss:word"
    assert settings["sslmode"] == "require"
    assert settings["channel_binding"] == "require"
    assert settings["options"] == "-c statement_timeout=5000"
    assert settings["application_name"] == "foliovault-maintenance"



def test_backup_subprocess_environment_does_not_inherit_application_secrets(monkeypatch):
    from scripts.backup_database import _pg_env

    monkeypatch.setenv("FOLIOVAULT_MASTER_ENCRYPTION_KEY", "must-not-leak")
    monkeypatch.setenv("UNRELATED_API_SECRET", "must-not-leak")
    env = _pg_env({
        "host": "db.example",
        "port": "5432",
        "user": "backup",
        "password": "db-password",
        "dbname": "foliovault",
        "sslmode": "require",
        "channel_binding": "require",
        "options": "-c statement_timeout=5000",
        "application_name": "foliovault-backup",
    })

    assert env["PGHOST"] == "db.example"
    assert env["PGCHANNELBINDING"] == "require"
    assert env["PGOPTIONS"] == "-c statement_timeout=5000"
    assert env["PGPASSWORD"] == "db-password"
    assert "FOLIOVAULT_MASTER_ENCRYPTION_KEY" not in env
    assert "UNRELATED_API_SECRET" not in env
