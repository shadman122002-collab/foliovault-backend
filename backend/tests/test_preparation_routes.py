from datetime import datetime, timedelta, timezone
from types import SimpleNamespace

import pytest

from app.preparation_routes import (
    PREPARATION_MAX_ATTEMPTS,
    PREPARATION_STALE_AFTER,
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
