from contextlib import nullcontext
from datetime import datetime, timedelta, timezone
from types import SimpleNamespace

import pytest

from sqlalchemy.exc import IntegrityError

from app.preparation_routes import (
    PREPARATION_MAX_ATTEMPTS,
    PREPARATION_STALE_AFTER,
    _recover_cancelled_preparation,
    _get_or_create_preparation,
    _recover_stale_preparation,
)


@pytest.mark.parametrize("state", ["processing", "pending"])
def test_stale_preparation_cannot_bypass_attempt_limit_through_status_polling(state):
    now = datetime.now(timezone.utc)
    item = SimpleNamespace(
        status=state,
        attempt_count=PREPARATION_MAX_ATTEMPTS,
        worker_token="stale-worker-token",
        last_error=None,
        updated_at=now - PREPARATION_STALE_AFTER - timedelta(seconds=1),
    )

    outcome = _recover_stale_preparation(item, now)

    assert outcome == "failed"
    assert item.status == "failed"
    assert item.worker_token is None
    assert "retry limit" in item.last_error.lower()
    assert item.updated_at == now


@pytest.mark.parametrize("state", ["processing", "pending"])
def test_stale_preparation_below_attempt_limit_is_requeued_with_fresh_worker_token(state):
    now = datetime.now(timezone.utc)
    item = SimpleNamespace(
        status=state,
        attempt_count=PREPARATION_MAX_ATTEMPTS - 1,
        worker_token="stale-worker-token",
        last_error="old error",
        updated_at=now - PREPARATION_STALE_AFTER - timedelta(seconds=1),
    )

    outcome = _recover_stale_preparation(item, now)

    assert outcome == "start"
    assert item.status == "pending"
    assert item.worker_token is None
    assert item.updated_at == now


@pytest.mark.parametrize("state", ["processing", "pending"])
def test_recent_preparation_is_not_recovered_or_mutated(state):
    now = datetime.now(timezone.utc)
    updated_at = now - PREPARATION_STALE_AFTER + timedelta(seconds=1)
    item = SimpleNamespace(
        status=state,
        attempt_count=0,
        worker_token="current-worker-token",
        last_error="keep this state",
        updated_at=updated_at,
    )

    outcome = _recover_stale_preparation(item, now)

    assert outcome is None
    assert item.status == state
    assert item.worker_token == "current-worker-token"
    assert item.last_error == "keep this state"
    assert item.updated_at == updated_at


def test_preparation_creation_recovers_concurrent_unique_device_insert():
    now = datetime.now(timezone.utc)
    winner = SimpleNamespace(
        id="winner-job",
        device_id="device-1",
        document_id="document-1",
        status="pending",
        total_pages=3,
        prepared_pages=0,
        attempt_count=0,
        worker_token=None,
        last_error=None,
        created_at=now,
        updated_at=now,
    )

    class RacingSession:
        def __init__(self):
            self.scalar_calls = 0
            self.candidate = None
            self.insert_error = IntegrityError(
                "INSERT",
                {},
                Exception("uq_document_preparations_device_id"),
            )

        def scalar(self, _statement):
            self.scalar_calls += 1
            return None if self.scalar_calls == 1 else winner

        def begin_nested(self):
            return nullcontext()

        def add(self, candidate):
            self.candidate = candidate

        def flush(self):
            raise self.insert_error

    db = RacingSession()
    item, created = _get_or_create_preparation(
        db,
        device_id="device-1",
        document_id="document-1",
        total_pages=3,
        now=now,
    )

    assert item is winner
    assert created is False
    assert db.scalar_calls == 2
    assert db.candidate.device_id == "device-1"


def test_preparation_creation_returns_new_row_when_insert_wins():
    now = datetime.now(timezone.utc)

    class CreatingSession:
        def __init__(self):
            self.candidate = None
            self.flush_count = 0

        def scalar(self, _statement):
            return None

        def begin_nested(self):
            return nullcontext()

        def add(self, candidate):
            self.candidate = candidate

        def flush(self):
            self.flush_count += 1

    db = CreatingSession()
    item, created = _get_or_create_preparation(
        db,
        device_id="device-2",
        document_id="document-2",
        total_pages=7,
        now=now,
    )

    assert item is db.candidate
    assert created is True
    assert db.flush_count == 1
    assert item.status == "pending"
    assert item.attempt_count == 0
    assert item.worker_token is None


def test_preparation_creation_reraises_unrelated_integrity_error():
    now = datetime.now(timezone.utc)

    class FailingSession:
        def __init__(self):
            self.error = IntegrityError("INSERT", {}, Exception("unexpected constraint"))

        def scalar(self, _statement):
            return None

        def begin_nested(self):
            return nullcontext()

        def add(self, _candidate):
            pass

        def flush(self):
            raise self.error

    db = FailingSession()
    with pytest.raises(IntegrityError, match="unexpected constraint"):
        _get_or_create_preparation(
            db,
            device_id="device-3",
            document_id="document-3",
            total_pages=2,
            now=now,
        )


@pytest.mark.parametrize("attempt_count", [0, PREPARATION_MAX_ATTEMPTS - 1])
def test_cancelled_preparation_requeues_only_below_attempt_limit(attempt_count):
    now = datetime.now(timezone.utc)
    item = SimpleNamespace(
        status="cancelled",
        attempt_count=attempt_count,
        worker_token="old-worker-token",
        last_error="The Owner disabled this document.",
        updated_at=now - timedelta(minutes=5),
    )

    should_start = _recover_cancelled_preparation(item, now)

    assert should_start is True
    assert item.status == "pending"
    assert item.worker_token is None
    assert item.last_error is None
    assert item.updated_at == now


def test_cancelled_preparation_cannot_bypass_attempt_limit_after_policy_unblock():
    now = datetime.now(timezone.utc)
    item = SimpleNamespace(
        status="cancelled",
        attempt_count=PREPARATION_MAX_ATTEMPTS,
        worker_token="old-worker-token",
        last_error="The Owner disabled this document.",
        updated_at=now - timedelta(minutes=5),
    )

    should_start = _recover_cancelled_preparation(item, now)

    assert should_start is False
    assert item.status == "failed"
    assert item.worker_token is None
    assert "retry limit" in item.last_error.lower()
    assert item.updated_at == now
