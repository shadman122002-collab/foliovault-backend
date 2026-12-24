from datetime import datetime, timezone
from types import SimpleNamespace

import pytest
from fastapi import HTTPException

from app.chat_routes import _create_request, _decide, router


def test_owner_cannot_create_a_chat_request():
    with pytest.raises(HTTPException) as error:
        _create_request(
            db=None,
            conversation=SimpleNamespace(),
            role="owner",
            label="Owner",
            body="Hello",
            fingerprint=None,
        )

    assert error.value.status_code == 403
    assert error.value.detail["code"] == "CHAT_REQUEST_RECIPIENT_ONLY"


def test_recipient_cannot_accept_or_reject_a_chat_request():
    class NeverReadDatabase:
        def scalar(self, _statement):
            raise AssertionError("A Recipient decision must be rejected before database lookup.")

    with pytest.raises(HTTPException) as error:
        _decide(
            db=NeverReadDatabase(),
            conversation=SimpleNamespace(id="conversation-1"),
            request_id="request-1",
            reviewer="recipient",
            accept=True,
        )

    assert error.value.status_code == 403
    assert error.value.detail["code"] == "CHAT_REQUEST_OWNER_DECISION_ONLY"


def test_owner_can_accept_a_recipient_originated_request():
    now = datetime.now(timezone.utc)
    request_item = SimpleNamespace(
        id="request-1",
        conversation_id="conversation-1",
        sender_role="recipient",
        status="pending",
        reviewed_by_role=None,
        reviewed_at=None,
        created_at=now,
    )
    opening_message = SimpleNamespace(
        id="message-1",
        sender_role="recipient",
        sender_label="Recipient",
        body="Hello, I need help with this document.",
        moderation_status="pending_review",
        moderation_reason=None,
        created_at=now,
        read_at=None,
    )

    class FakeDatabase:
        def __init__(self):
            self.scalar_calls = 0
            self.committed = False

        def scalar(self, _statement):
            self.scalar_calls += 1
            return request_item if self.scalar_calls == 1 else opening_message

        def commit(self):
            self.committed = True

        def refresh(self, _item):
            return None

    db = FakeDatabase()
    conversation = SimpleNamespace(id="conversation-1", updated_at=now)

    result = _decide(db, conversation, "request-1", "owner", True)

    assert db.committed is True
    assert request_item.status == "accepted"
    assert request_item.reviewed_by_role == "owner"
    assert opening_message.moderation_status == "approved"
    assert result.sender_role == "recipient"
    assert result.status == "accepted"


def test_chat_routes_expose_only_recipient_initiation_and_owner_decision():
    paths = {route.path for route in router.routes}

    assert "/api/v1/documents/{document_id}/chat/requests" in paths
    assert "/api/v1/owner/chat/conversations/{conversation_id}/requests/{request_id}/accept" in paths
    assert "/api/v1/owner/chat/conversations/{conversation_id}/requests/{request_id}/reject" in paths

    assert "/api/v1/owner/chat/grants/{grant_id}/requests" not in paths
    assert "/api/v1/documents/{document_id}/chat/requests/{request_id}/accept" not in paths
    assert "/api/v1/documents/{document_id}/chat/requests/{request_id}/reject" not in paths
