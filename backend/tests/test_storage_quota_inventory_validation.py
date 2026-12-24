"""Fail-closed validation for the managed object-storage quota inventory."""

from datetime import datetime, timezone

import pytest
from sqlalchemy import create_engine
from sqlalchemy.orm import sessionmaker

from app.models import StorageQuotaLock
from app.source_blob_cleanup import (
    StorageQuotaUnavailable,
    lock_storage_capacity,
    process_source_blob_cleanup,
)


class StaticInventoryStore:
    def __init__(self, inventory):
        self.inventory = inventory
        self.calls = 0

    def get_inventory(self, prefixes):
        self.calls += 1
        assert prefixes == ("documents/", "prepared-pages/")
        return self.inventory


def _session_factory():
    engine = create_engine("sqlite://")
    StorageQuotaLock.__table__.create(engine)
    return engine, sessionmaker(bind=engine, expire_on_commit=False)


@pytest.mark.parametrize(
    "inventory",
    [
        {},
        {"documents/": (1, 10)},
        {
            "documents/": (1, 10),
            "prepared-pages/": (0, 0),
            "unexpected/": (1, 1),
        },
        {"documents/": (1, -1), "prepared-pages/": (0, 0)},
        {"documents/": (True, 1), "prepared-pages/": (0, 0)},
        {"documents/": (1, True), "prepared-pages/": (0, 0)},
        {"documents/": (1.5, 1), "prepared-pages/": (0, 0)},
        {"documents/": (1, 1.5), "prepared-pages/": (0, 0)},
        {"documents/": (-1, 0), "prepared-pages/": (0, 0)},
        {"documents/": (1, 1, 1), "prepared-pages/": (0, 0)},
        {"documents/": [1, 1], "prepared-pages/": (0, 0)},
    ],
    ids=[
        "missing-all-prefixes",
        "missing-prepared-prefix",
        "unexpected-prefix",
        "negative-bytes",
        "boolean-object-count",
        "boolean-byte-count",
        "fractional-object-count",
        "fractional-byte-count",
        "negative-object-count",
        "wrong-measurement-arity",
        "non-tuple-measurement",
    ],
)
def test_storage_quota_rejects_incomplete_or_malformed_inventory(inventory):
    engine, factory = _session_factory()
    store = StaticInventoryStore(inventory)
    try:
        with factory() as db:
            with pytest.raises(StorageQuotaUnavailable):
                lock_storage_capacity(
                    db,
                    store,
                    additional_bytes=1,
                    max_managed_bytes=100,
                )
            db.rollback()
            assert db.get(StorageQuotaLock, 1) is None
        assert store.calls == 1
    finally:
        engine.dispose()


def test_storage_quota_uses_exact_validated_inventory_total():
    engine, factory = _session_factory()
    store = StaticInventoryStore(
        {
            "documents/": (2, 17),
            "prepared-pages/": (3, 29),
        }
    )
    try:
        with factory() as db:
            quota = lock_storage_capacity(
                db,
                store,
                additional_bytes=4,
                max_managed_bytes=100,
                now=datetime(2026, 12, 22, tzinfo=timezone.utc),
            )
            assert quota.managed_bytes == 46
            assert store.calls == 1
            db.rollback()
    finally:
        engine.dispose()



@pytest.mark.parametrize(
    "limit",
    [True, 1.0, "1", None, 0, 26],
    ids=["boolean", "float", "string", "null", "zero", "over-batch-cap"],
)
def test_source_cleanup_rejects_invalid_batch_limits_before_database_or_storage_access(limit):
    with pytest.raises(ValueError, match="integer between 1"):
        process_source_blob_cleanup(None, None, limit=limit)
