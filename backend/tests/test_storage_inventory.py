from datetime import datetime, timezone

from app.storage import LocalEncryptedBlobStore, StoredObject, _list_s3_objects


def test_local_blob_store_lists_objects_and_filters_by_prefix(tmp_path):
    store = LocalEncryptedBlobStore(str(tmp_path))
    store.put_encrypted_blob("documents/a.enc", b"abc")
    store.put_encrypted_blob("healthchecks/check.bin", b"12345")

    all_objects = store.list_objects()
    assert {item.key for item in all_objects} == {
        "documents/a.enc",
        "healthchecks/check.bin",
    }
    assert {item.size_bytes for item in all_objects} == {3, 5}
    assert all(item.last_modified is not None for item in all_objects)

    document_objects = store.list_objects(prefix="documents/")
    assert document_objects == [
        StoredObject(
            key="documents/a.enc",
            size_bytes=3,
            last_modified=document_objects[0].last_modified,
        )
    ]


def test_s3_storage_listing_uses_all_paginator_pages_and_prefix():
    modified = datetime(2026, 11, 29, tzinfo=timezone.utc)

    class FakePaginator:
        def paginate(self, **kwargs):
            assert kwargs == {"Bucket": "uploads", "Prefix": "documents/"}
            return [
                {"Contents": [{"Key": "documents/a.enc", "Size": 100, "LastModified": modified}]},
                {"Contents": [{"Key": "documents/b.enc", "Size": 200, "LastModified": modified}]},
            ]

    class FakeClient:
        def get_paginator(self, name):
            assert name == "list_objects_v2"
            return FakePaginator()

    objects = _list_s3_objects(FakeClient(), "uploads", "documents/")
    assert [(item.key, item.size_bytes) for item in objects] == [
        ("documents/a.enc", 100),
        ("documents/b.enc", 200),
    ]
