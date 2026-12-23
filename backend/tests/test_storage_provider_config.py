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


@pytest.mark.parametrize(
    "provider",
    [NeonObjectBlobStore, CloudflareR2BlobStore],
    ids=["neon", "r2"],
)
@pytest.mark.parametrize("read_fails", [False, True], ids=["read-success", "read-error"])
def test_s3_response_body_is_closed_after_success_or_read_error(
    monkeypatch, provider, read_fails
):
    class FakeBody:
        def __init__(self):
            self.closed = False

        def read(self):
            if read_fails:
                raise OSError("simulated interrupted object download")
            return b"encrypted-payload"

        def close(self):
            self.closed = True

    class FakeClient:
        def __init__(self):
            self.body = FakeBody()

        def get_object(self, **request):
            self.request = request
            return {"Body": self.body}

    client = FakeClient()
    monkeypatch.setattr("app.storage.boto3.client", lambda *args, **kwargs: client)

    store = provider(_settings())

    if read_fails:
        with pytest.raises(OSError, match="interrupted object download"):
            store.get_encrypted_blob("documents/example.enc")
    else:
        assert store.get_encrypted_blob("documents/example.enc") == b"encrypted-payload"

    assert client.request["Key"] == "documents/example.enc"
    assert client.body.closed is True


@pytest.mark.parametrize(
    "provider",
    [NeonObjectBlobStore, CloudflareR2BlobStore],
    ids=["neon", "r2"],
)
def test_s3_write_and_delete_use_the_configured_private_bucket(monkeypatch, provider):
    class FakeClient:
        def __init__(self):
            self.put_requests = []
            self.delete_requests = []

        def put_object(self, **request):
            self.put_requests.append(request)

        def delete_object(self, **request):
            self.delete_requests.append(request)

    client = FakeClient()
    monkeypatch.setattr("app.storage.boto3.client", lambda *args, **kwargs: client)

    settings = _settings()
    store = provider(settings)
    bucket = "uploads" if provider is NeonObjectBlobStore else "private-uploads"
    blob_key = "documents/example.enc"
    payload = b"ciphertext-only"

    store.put_encrypted_blob(blob_key, payload)
    store.delete_encrypted_blob(blob_key)

    assert client.put_requests == [
        {
            "Bucket": bucket,
            "Key": blob_key,
            "Body": payload,
            "ContentType": "application/octet-stream",
        }
    ]
    assert client.delete_requests == [{"Bucket": bucket, "Key": blob_key}]


@pytest.mark.parametrize(
    ("provider", "endpoint_setting", "endpoint"),
    [
        (
            NeonObjectBlobStore,
            "AWS_ENDPOINT_URL_S3",
            "http://object-storage.example",
        ),
        (
            NeonObjectBlobStore,
            "AWS_ENDPOINT_URL_S3",
            "https://access:secret@object-storage.example",
        ),
        (
            CloudflareR2BlobStore,
            "R2_ENDPOINT_URL",
            "http://account.r2.example",
        ),
        (
            CloudflareR2BlobStore,
            "R2_ENDPOINT_URL",
            "https://access:secret@account.r2.example",
        ),
    ],
    ids=["neon-http", "neon-embedded-credentials", "r2-http", "r2-embedded-credentials"],
)
@pytest.mark.parametrize("environment", ["staging", "production"])
def test_hosted_object_storage_requires_https_without_embedded_credentials(
    monkeypatch, provider, endpoint_setting, endpoint, environment
):
    calls = []

    def forbidden_client(*args, **kwargs):
        calls.append((args, kwargs))
        raise AssertionError("The S3 client must not receive an insecure endpoint.")

    monkeypatch.setattr("app.storage.boto3.client", forbidden_client)

    with pytest.raises(ValueError, match="must use HTTPS"):
        provider(_settings(ENV=environment, **{endpoint_setting: endpoint}))

    assert calls == []


@pytest.mark.parametrize(
    "provider",
    [NeonObjectBlobStore, CloudflareR2BlobStore],
    ids=["neon", "r2"],
)
@pytest.mark.parametrize("environment", ["development", "test"])
def test_non_hosted_object_storage_endpoint_validation_remains_developer_friendly(
    monkeypatch, provider, environment
):
    captured = {}

    def fake_client(service_name, **kwargs):
        captured["service_name"] = service_name
        captured.update(kwargs)
        return object()

    monkeypatch.setattr("app.storage.boto3.client", fake_client)
    provider(_settings(ENV=environment))

    assert captured["service_name"] == "s3"
