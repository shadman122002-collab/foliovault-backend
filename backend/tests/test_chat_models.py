from app.database import Base
from app import chat_models  # noqa: F401


def test_chat_tables_are_registered_with_shared_metadata():
    assert "chat_conversations" in Base.metadata.tables
    assert "chat_message_requests" in Base.metadata.tables
    assert "chat_messages" in Base.metadata.tables
    assert "device_policy_states" in Base.metadata.tables
    assert "capture_policy_states" in Base.metadata.tables


def test_chat_conversation_is_unique_per_recipient_grant():
    table = Base.metadata.tables["chat_conversations"]
    constraints = {
        constraint.name
        for constraint in table.constraints
        if constraint.__class__.__name__ == "UniqueConstraint"
    }
    assert "uq_chat_conversations_grant" in constraints


def test_chat_message_has_owner_identity_and_moderation_fields():
    table = Base.metadata.tables["chat_messages"]
    assert {"sender_role", "sender_label", "moderation_status", "moderation_reason"} <= set(table.columns.keys())
    assert "body" in table.columns
    assert "audio_object_key" not in table.columns
    assert "audio_duration_seconds" not in table.columns
    assert "read_at" in table.columns
    assert table.c.sender_label.type.length == 120
    assert table.c.message_request_id.nullable is True
    assert "chat_message_requests.id" in {
        foreign_key.target_fullname for foreign_key in table.c.message_request_id.foreign_keys
    }


def test_chat_request_response_includes_initial_message_preview():
    from app.schemas import ChatRequestItem

    assert "initial_message" in ChatRequestItem.model_fields


def test_chat_conversation_tracks_owner_and_recipient_presence():
    table = Base.metadata.tables["chat_conversations"]
    assert "owner_last_active_at" in table.columns
    assert "recipient_last_active_at" in table.columns


def test_chat_presence_response_exposes_online_and_last_active_fields():
    from app.schemas import ChatPresenceResponse

    assert {"owner_online", "recipient_online", "owner_last_active_at", "recipient_last_active_at"} <= set(
        ChatPresenceResponse.model_fields
    )


def test_chat_presence_uses_a_120_second_online_window():
    from datetime import datetime, timedelta, timezone
    from types import SimpleNamespace
    from app.main import _chat_presence_response

    now = datetime.now(timezone.utc)
    conversation = SimpleNamespace(
        owner_last_active_at=now - timedelta(seconds=30),
        recipient_last_active_at=now - timedelta(seconds=180),
    )

    result = _chat_presence_response(conversation, now)

    assert result.owner_online is True
    assert result.recipient_online is False
    assert result.online_window_seconds == 120
    assert result.owner_last_active_at == conversation.owner_last_active_at
    assert result.recipient_last_active_at == conversation.recipient_last_active_at


def test_chat_presence_without_activity_is_offline():
    from datetime import datetime, timezone
    from types import SimpleNamespace
    from app.main import _chat_presence_response

    result = _chat_presence_response(
        SimpleNamespace(owner_last_active_at=None, recipient_last_active_at=None),
        datetime.now(timezone.utc),
    )

    assert result.owner_online is False
    assert result.recipient_online is False


def test_pending_message_is_hidden_from_other_participants_timeline():
    from types import SimpleNamespace
    from app.main import _chat_message_visible_in_timeline

    owner_pending = SimpleNamespace(sender_role="owner", moderation_status="pending_review")
    recipient_pending = SimpleNamespace(sender_role="recipient", moderation_status="pending_review")
    approved = SimpleNamespace(sender_role="owner", moderation_status="approved")
    rejected = SimpleNamespace(sender_role="owner", moderation_status="rejected")

    assert _chat_message_visible_in_timeline(owner_pending, "owner") is True
    assert _chat_message_visible_in_timeline(owner_pending, "recipient") is False
    assert _chat_message_visible_in_timeline(recipient_pending, "recipient") is True
    assert _chat_message_visible_in_timeline(recipient_pending, "owner") is False
    assert _chat_message_visible_in_timeline(approved, "owner") is True
    assert _chat_message_visible_in_timeline(approved, "recipient") is True
    assert _chat_message_visible_in_timeline(rejected, "owner") is True
    assert _chat_message_visible_in_timeline(rejected, "recipient") is False



def test_rejected_chat_request_marks_its_opening_message_rejected():
    from datetime import datetime, timezone
    from types import SimpleNamespace
    from app.main import _reject_chat_request_opening_message

    opening_message = SimpleNamespace(
        read_at=None,
        moderation_status="pending_review",
        moderation_reason=None,
    )

    class FakeDb:
        def scalar(self, _statement):
            return opening_message

    now = datetime.now(timezone.utc)
    _reject_chat_request_opening_message(FakeDb(), SimpleNamespace(id="request-1"), now)

    assert opening_message.read_at == now
    assert opening_message.moderation_status == "rejected"
    assert opening_message.moderation_reason == "request_declined"


def test_chat_moderation_state_is_scoped_to_grant_and_role():
    table = Base.metadata.tables["chat_moderation_states"]
    assert {"grant_id", "sender_role", "violation_count", "permanently_banned"} <= set(table.columns.keys())
    constraints = {c.name for c in table.constraints if c.__class__.__name__ == "UniqueConstraint"}
    assert "uq_chat_moderation_grant_role" in constraints


def test_chat_moderation_state_has_device_key_fingerprint_for_global_ban():
    table = Base.metadata.tables["chat_moderation_states"]
    assert "device_key_fingerprint" in table.columns
    assert table.c.device_key_fingerprint.type.length == 64
    assert table.c.device_key_fingerprint.nullable is True



def test_device_policy_state_is_global_per_key_fingerprint():
    table = Base.metadata.tables["device_policy_states"]
    assert {"key_fingerprint", "violation_count", "permanently_banned"} <= set(table.columns.keys())
    constraints = {c.name for c in table.constraints if c.__class__.__name__ == "UniqueConstraint"}
    assert "uq_device_policy_key_fingerprint" in constraints
    assert table.c.key_fingerprint.type.length == 64


def test_owner_message_history_uses_canonical_owner_display_name():
    from datetime import datetime, timezone
    from types import SimpleNamespace
    from app.main import _chat_message_item

    created = datetime.now(timezone.utc)
    owner_row = SimpleNamespace(
        id="message-owner",
        sender_role="owner",
        sender_label="Vault Guardian",
        body="Hello",
        is_deleted=False,
        moderation_status="approved",
        created_at=created,
        edited_at=None,
        read_at=None,
    )
    recipient_row = SimpleNamespace(
        id="message-recipient",
        sender_role="recipient",
        sender_label="Recipient",
        body="Hi",
        is_deleted=False,
        moderation_status="approved",
        created_at=created,
        edited_at=None,
        read_at=None,
    )

    assert _chat_message_item(owner_row).sender_label == "FolioVault Owner"
    assert _chat_message_item(recipient_row).sender_label == "Recipient"


def test_chat_request_flow_is_recipient_initiated_and_owner_decided():
    from app.main import app

    routes = {(route.path, tuple(sorted(route.methods or []))) for route in app.routes}
    assert ("/api/v1/chat/requests", ("POST",)) in routes
    assert ("/api/v1/owner/chat/requests/{request_id}/decision", ("POST",)) in routes

def test_renewal_and_in_app_notification_tables_are_registered():
    assert "renewal_requests" in Base.metadata.tables
    assert "app_notifications" in Base.metadata.tables
    notification = Base.metadata.tables["app_notifications"]
    assert {"recipient_role", "recipient_id", "notification_type", "is_read"} <= set(notification.columns.keys())


def test_chat_report_block_and_reopen_routes_are_registered():
    from app.main import app

    routes = {(route.path, tuple(sorted(route.methods or []))) for route in app.routes}
    assert ("/api/v1/chat/conversations/{conversation_id}/report", ("POST",)) in routes
    assert ("/api/v1/chat/conversations/{conversation_id}/block", ("POST",)) in routes
    assert ("/api/v1/owner/chat/conversations/{conversation_id}/block", ("POST",)) in routes
    assert ("/api/v1/owner/chat/conversations/{conversation_id}/unblock", ("POST",)) in routes
    assert ("/api/v1/owner/renewal-requests", ("GET",)) in routes
    assert ("/api/v1/owner/renewal-requests/{request_id}/decision", ("POST",)) in routes



def test_capture_policy_state_is_unique_per_registered_key_and_persisted():
    table = Base.metadata.tables["capture_policy_states"]
    assert {
        "key_fingerprint",
        "capture_count",
        "temporary_banned_until",
        "permanently_banned",
        "last_capture_at",
    } <= set(table.columns.keys())
    constraints = {c.name for c in table.constraints if c.__class__.__name__ == "UniqueConstraint"}
    assert "uq_capture_policy_key_fingerprint" in constraints
    assert table.c.key_fingerprint.type.length == 64
