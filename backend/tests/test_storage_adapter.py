from pathlib import Path

import pytest

from app.storage import LocalEncryptedBlobStore, _s3_inventory


class FakeS3Client:
    def __init__(self, pages):
        self.pages = list(pages)
        self.calls = []

    def list_objects_v2(self, **request):
        self.calls.append(request)
        if not self.pages:
            raise AssertionError("Unexpected extra S3 inventory request.")
        return self.pages.pop(0)


def test_s3_inventory_sums_all_pages_for_each_managed_prefix():
    client = FakeS3Client(
        [
            {
                "Contents": [{"Size": 10}, {"Size": 7}],
                "IsTruncated": True,
                "NextContinuationToken": "page-2",
            },
            {
                "Contents": [{"Size": 5}],
                "IsTruncated": False,
            },
            {
                "Contents": [{"Size": 3}],
                "IsTruncated": False,
            },
        ],
    )

    inventory = _s3_inventory(client, "private-bucket", ("documents/", "prepared-pages/"))

    assert inventory == {
        "documents/": (3, 22),
        "prepared-pages/": (1, 3),
    }
    assert client.calls == [
        {"Bucket": "private-bucket", "Prefix": "documents/"},
        {
            "Bucket": "private-bucket",
            "Prefix": "documents/",
            "ContinuationToken": "page-2",
        },
        {"Bucket": "private-bucket", "Prefix": "prepared-pages/"},
    ]


@pytest.mark.parametrize(
    "pages",
    [
        [{"IsTruncated": True}],
        [
            {
                "IsTruncated": True,
                "NextContinuationToken": "page-1",
            },
            {
                "IsTruncated": True,
                "NextContinuationToken": "page-1",
            },
        ],
        [
            {
                "IsTruncated": True,
                "NextContinuationToken": "page-1",
            },
            {
                "IsTruncated": True,
                "NextContinuationToken": "page-2",
            },
            {
                "IsTruncated": True,
                "NextContinuationToken": "page-1",
            },
        ],
    ],
    ids=["missing-token", "repeated-token", "cyclic-token"],
)
def test_s3_inventory_fails_closed_on_invalid_or_cyclic_tokens(pages):
    client = FakeS3Client(pages)

    with pytest.raises(RuntimeError, match="invalid inventory continuation token"):
        _s3_inventory(client, "private-bucket", ("documents/",))


def test_local_encrypted_blob_store_round_trips_and_tracks_managed_prefixes(tmp_path: Path):
    store = LocalEncryptedBlobStore(str(tmp_path))

    store.put_encrypted_blob("documents/doc-1.enc", b"encrypted-source")
    store.put_encrypted_blob("prepared-pages/doc-1/page-1.enc", b"rendered")

    assert store.get_encrypted_blob("documents/doc-1.enc") == b"encrypted-source"
    assert store.get_inventory(("documents/", "prepared-pages/")) == {
        "documents/": (1, len(b"encrypted-source")),
        "prepared-pages/": (1, len(b"rendered")),
    }

    store.delete_encrypted_blob("documents/doc-1.enc")
    with pytest.raises(FileNotFoundError):
        store.get_encrypted_blob("documents/doc-1.enc")


@pytest.mark.parametrize(
    "blob_key",
    [
        "",
        "../outside.enc",
        "documents/../outside.enc",
        "/absolute/outside.enc",
        "documents\\outside.enc",
        "x" * 201,
    ],
)
def test_local_encrypted_blob_store_rejects_unsafe_keys(tmp_path: Path, blob_key: str):
    store = LocalEncryptedBlobStore(str(tmp_path))

    with pytest.raises(ValueError):
        store.put_encrypted_blob(blob_key, b"ciphertext")


def test_local_encrypted_blob_store_rejects_symlink_escape(tmp_path: Path):
    store_root = tmp_path / "store"
    outside = tmp_path / "outside"
    outside.mkdir()
    store = LocalEncryptedBlobStore(str(store_root))
    (store_root / "escape").symlink_to(outside, target_is_directory=True)

    with pytest.raises(ValueError, match="Path traversal blocked"):
        store.put_encrypted_blob("escape/secret.enc", b"ciphertext")

    assert not (outside / "secret.enc").exists()


@pytest.mark.parametrize(
    "page",
    [
        {"Contents": [{"Size": True}]},
        {"Contents": [{"Size": 1.5}]},
        {"Contents": [{"Size": -1}]},
        {"Contents": [{}]},
        {"Contents": ["not-an-object-entry"]},
        {"Contents": {"unexpected": {"Size": 10}}},
        {"Contents": []},
        {"Contents": [], "IsTruncated": "false"},
        {"Contents": [], "IsTruncated": 1},
    ],
    ids=[
        "boolean-size",
        "fractional-size",
        "negative-size",
        "missing-size",
        "invalid-object-entry",
        "invalid-contents-container",
        "missing-pagination-flag",
        "string-pagination-flag",
        "integer-pagination-flag",
    ],
)
def test_s3_inventory_fails_closed_on_malformed_provider_metadata(page):
    client = FakeS3Client([page])

    with pytest.raises(RuntimeError, match="invalid|malformed"):
        _s3_inventory(client, "private-bucket", ("documents/",))


def test_s3_inventory_rejects_non_mapping_provider_page():
    client = FakeS3Client([["not", "an", "inventory", "page"]])

    with pytest.raises(RuntimeError, match="malformed inventory page"):
        _s3_inventory(client, "private-bucket", ("documents/",))

    assert client.calls == [{"Bucket": "private-bucket", "Prefix": "documents/"}]
