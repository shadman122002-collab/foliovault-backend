from types import SimpleNamespace

import pytest

from app.storage import CloudflareR2BlobStore, NeonObjectBlobStore


def _settings(**overrides):
    values = {
        "R2_ENDPOINT_URL": "https://account.r2.example",
        "R2_BUCKET_NAME": "private-uploads",
        "R2_ACCESS_KEY_ID": "test-access",
        "R2_SECRET_ACCESS_KEY": "test-secret",
        "R2_REGION": "auto",
        "AWS_ENDPOINT_URL_S3": "https://object-storage.example",
        "NEON_STORAGE_BUCKET": "uploads",
        "AWS_ACCESS_KEY_ID": "test-access",
        "AWS_SECRET_ACCESS_KEY": "test-secret",
        "AWS_REGION": "us-east-2",
    }
    values.update(overrides)
    return SimpleNamespace(**values)


def test_neon_object_storage_uses_path_style_sigv4_and_bounded_network_config(monkeypatch):
    captured = {}

    def fake_client(service_name, **kwargs):
        captured["service_name"] = service_name
        captured.update(kwargs)
        return object()

    monkeypatch.setattr("app.storage.boto3.client", fake_client)

    store = NeonObjectBlobStore(_settings())

    assert store.bucket == "uploads"
    assert captured["service_name"] == "s3"
    assert captured["endpoint_url"] == "https://object-storage.example"
    assert captured["region_name"] == "us-east-2"
    assert captured["config"].signature_version == "s3v4"
    assert captured["config"].s3 == {"addressing_style": "path"}
    assert captured["config"].connect_timeout == 5
    assert captured["config"].read_timeout == 25
    assert captured["config"].retries["mode"] == "standard"
    assert captured["config"].retries["max_attempts"] == 3
    assert captured["config"].max_pool_connections == 4


def test_r2_object_storage_uses_sigv4_and_bounded_network_config(monkeypatch):
    captured = {}

    def fake_client(service_name, **kwargs):
        captured["service_name"] = service_name
        captured.update(kwargs)
        return object()

    monkeypatch.setattr("app.storage.boto3.client", fake_client)

    store = CloudflareR2BlobStore(_settings())

    assert store.bucket == "private-uploads"
    assert captured["service_name"] == "s3"
    assert captured["endpoint_url"] == "https://account.r2.example"
    assert captured["region_name"] == "auto"
    assert captured["config"].signature_version == "s3v4"
    assert captured["config"].connect_timeout == 5
    assert captured["config"].read_timeout == 25
    assert captured["config"].retries["mode"] == "standard"
    assert captured["config"].retries["max_attempts"] == 3
    assert captured["config"].max_pool_connections == 4


@pytest.mark.parametrize(
    ("provider", "overrides"),
    [
        (
            NeonObjectBlobStore,
            {
                "AWS_ENDPOINT_URL_S3": None,
                "NEON_STORAGE_BUCKET": "uploads",
                "AWS_ACCESS_KEY_ID": "test-access",
                "AWS_SECRET_ACCESS_KEY": "test-secret",
            },
        ),
        (
            NeonObjectBlobStore,
            {
                "AWS_ENDPOINT_URL_S3": "https://object-storage.example",
                "NEON_STORAGE_BUCKET": "uploads",
                "AWS_ACCESS_KEY_ID": "test-access",
                "AWS_SECRET_ACCESS_KEY": None,
            },
        ),
        (
            CloudflareR2BlobStore,
            {
                "R2_ENDPOINT_URL": None,
                "R2_BUCKET_NAME": "private-uploads",
                "R2_ACCESS_KEY_ID": "test-access",
                "R2_SECRET_ACCESS_KEY": "test-secret",
            },
        ),
    ],
)
def test_object_storage_rejects_incomplete_credentials_before_client_creation(
    monkeypatch, provider, overrides
):
    calls = []

    def forbidden_client(*args, **kwargs):
        calls.append((args, kwargs))
        raise AssertionError("An S3 client must not be created with incomplete settings.")

    monkeypatch.setattr("app.storage.boto3.client", forbidden_client)

    with pytest.raises(ValueError, match="credentials are incomplete"):
        provider(_settings(**overrides))

    assert calls == []
