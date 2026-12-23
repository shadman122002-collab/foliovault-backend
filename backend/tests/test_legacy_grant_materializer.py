"""Tests for pure fail-closed legacy grant target row materialization."""
from __future__ import annotations

import base64
from copy import deepcopy
from datetime import datetime, timedelta, timezone

import pytest

from app.legacy_grant_copy import LegacyGrantCopyResult
from app.legacy_grant_mapping import LegacyGrantMappingError, build_legacy_grant_mapping_plan
from app.legacy_grant_materializer import (
    LegacyGrantMaterializationError,
    build_legacy_grant_target_rows,
)


def _snapshot():
    now = datetime(2026, 12, 22, tzinfo=timezone.utc)
    expires = now + timedelta(days=1)
    b64 = lambda value: base64.b64encode(value).decode("ascii")
    documents = [{
        "id": "legacy-doc",
        "title": "Contract.pdf",
        "recipient_label": "Alice",
        "owner_note": "Original",
        "blob_key": "documents/legacy-doc.enc",
        "wrapped_dek_b64": b64(b"s" * 48),
        "dek_nonce_b64": b64(b"s" * 12),
        "pdf_nonce_b64": b64(b"s" * 12),
        "file_size_bytes": 128,
        "page_count": 1,
        "plaintext_sha256": "a" * 64,
        "is_enabled": True,
        "created_at": now,
    }]
    grants = [
        {"id": "grant-alice", "document_id": "legacy-doc", "recipient_label": "Alice", "is_revoked": False, "revoked_at": None, "created_at": now},
        {"id": "grant-bob", "document_id": "legacy-doc", "recipient_label": "Bob", "is_revoked": True, "revoked_at": now, "created_at": now},
    ]
    activations = [
        {"id": "code-alice", "document_id": "legacy-doc", "grant_id": "grant-alice", "code_hash": "a" * 64, "activation_ref": "REF-ALICE", "is_consumed": True, "is_invalidated": False, "consumed_at": now, "expires_at": expires, "created_at": now},
        {"id": "code-bob", "document_id": "legacy-doc", "grant_id": "grant-bob", "code_hash": "b" * 64, "activation_ref": "REF-BOB", "is_consumed": False, "is_invalidated": False, "consumed_at": None, "expires_at": expires, "created_at": now},
    ]
    bindings = [
        {"id": "device-alice", "document_id": "legacy-doc", "grant_id": "grant-alice", "activation_code_id": "code-alice", "activation_ref": "REF-ALICE", "public_key_spki_b64": "alice-spki", "key_fingerprint": "a" * 16, "key_algorithm": "EC_P256_SHA256", "key_security_level": "SOFTWARE", "device_label": "Alice device", "is_revoked": False, "revoked_at": None, "last_seen_at": now, "access_expires_at": expires, "created_at": now},
        {"id": "device-bob", "document_id": "legacy-doc", "grant_id": "grant-bob", "activation_code_id": "code-bob", "activation_ref": "REF-BOB", "public_key_spki_b64": "bob-spki", "key_fingerprint": "b" * 16, "key_algorithm": "EC_P256_SHA256", "key_security_level": "SOFTWARE", "device_label": "Bob device", "is_revoked": False, "revoked_at": None, "last_seen_at": now, "access_expires_at": expires, "created_at": now},
    ]
    challenges = [
        {"id": "challenge-alice", "document_id": "legacy-doc", "grant_id": "grant-alice", "device_id": "device-alice", "nonce_b64": "Y2hhbGxlbmdl", "is_used": True, "expires_at": expires, "created_at": now},
        {"id": "challenge-bob", "document_id": "legacy-doc", "grant_id": "grant-bob", "device_id": "device-bob", "nonce_b64": "Y2hhbGxlbmdl", "is_used": False, "expires_at": expires, "created_at": now},
    ]
    nonces = [
        {"id": "nonce-alice", "device_id": "device-alice", "nonce": "nonce-a", "expires_at": expires, "created_at": now},
        {"id": "nonce-bob", "device_id": "device-bob", "nonce": "nonce-b", "expires_at": expires, "created_at": now},
    ]
    conversations = [
        {"id": "conversation-alice", "grant_id": "grant-alice", "owner_last_active_at": now, "recipient_last_active_at": now, "is_closed": False, "closed_by_role": None, "closed_at": None, "blocked_by_owner": False, "blocked_by_recipient": False, "created_at": now, "updated_at": now},
        {"id": "conversation-bob", "grant_id": "grant-bob", "owner_last_active_at": None, "recipient_last_active_at": None, "is_closed": True, "closed_by_role": "owner", "closed_at": now, "blocked_by_owner": True, "blocked_by_recipient": False, "created_at": now, "updated_at": now},
    ]
    moderation = [
        {"id": "moderation-alice", "grant_id": "grant-alice", "sender_role": "recipient", "violation_count": 2, "permanently_banned": False, "device_key_fingerprint": "a" * 16, "created_at": now, "updated_at": now}
    ]
    requests = [
        {"id": "request-alice", "conversation_id": "conversation-alice", "grant_id": "grant-alice", "sender_role": "recipient", "status": "approved", "reviewed_by_role": "owner", "reviewed_at": now, "created_at": now}
    ]
    messages = [
        {"id": "message-alice", "conversation_id": "conversation-alice", "message_request_id": "request-alice", "sender_role": "recipient", "sender_label": "Alice", "body": "Hello", "moderation_status": "approved", "moderation_reason": None, "read_at": now, "created_at": now}
    ]
    reports = [
        {"id": "report-alice", "conversation_id": "conversation-alice", "message_id": "message-alice", "reporter_role": "owner", "category": "other", "details": "Please review", "status": "open", "review_note": "", "reviewed_by_owner_session_id": None, "reviewed_at": None, "created_at": now}
    ]
    renewals = [
        {"id": "renewal-alice", "document_id": "legacy-doc", "device_id": "device-alice", "status": "pending", "requested_at": now, "decision_deadline": expires, "decided_at": None, "approved_until": None, "decided_by_owner_session_id": None}
    ]
    access_events = [
        {"id": "event-bob", "document_id": "legacy-doc", "document_title": "Contract.pdf", "recipient_label": "Bob", "event_type": "DOCUMENT_OPENED", "device_id": "device-bob", "device_label": "Bob device", "activation_ref": "REF-BOB", "created_at": now},
        {"id": "event-alice", "document_id": "legacy-doc", "document_title": "Contract.pdf", "recipient_label": "Alice", "event_type": "DOCUMENT_OPENED", "device_id": None, "device_label": None, "activation_ref": None, "created_at": now},
    ]
    return {
        "documents": documents,
        "recipient_grants": grants,
        "activation_codes": activations,
        "device_bindings": bindings,
        "auth_challenges": challenges,
        "used_request_nonces": nonces,
        "chat_conversations": conversations,
        "chat_moderation_states": moderation,
        "chat_message_requests": requests,
        "chat_messages": messages,
        "chat_reports": reports,
        "renewal_requests": renewals,
        "access_events": access_events,
    }


def _plan(snapshot):
    planner_tables = {
        "documents", "recipient_grants", "activation_codes", "device_bindings",
        "auth_challenges", "used_request_nonces", "chat_conversations",
        "chat_moderation_states", "chat_message_requests", "chat_messages",
        "chat_reports", "renewal_requests", "access_events",
    }
    return build_legacy_grant_mapping_plan(**{
        key: value for key, value in snapshot.items() if key in planner_tables
    })


def _copy_results(plan):
    results = []
    for allocation in plan.allocations:
        clone = allocation.requires_reencryption
        results.append(LegacyGrantCopyResult(
            legacy_grant_id=allocation.legacy_grant_id,
            target_document_id=allocation.target_document_id,
            target_blob_key=allocation.target_blob_key,
            status="copied_and_verified" if clone else "source_retained_and_verified",
            target_ciphertext_sha256=("d" if clone else "c") * 64,
            target_wrapped_dek_b64=base64.b64encode(b"w" * 48).decode("ascii") if clone else allocation.wrapped_dek_b64,
            target_dek_nonce_b64=base64.b64encode(b"n" * 12).decode("ascii") if clone else allocation.dek_nonce_b64,
            target_pdf_nonce_b64=base64.b64encode(b"p" * 12).decode("ascii") if clone else allocation.pdf_nonce_b64,
        ))
    return tuple(results)


def _build(snapshot, plan=None, results=None):
    plan = plan or _plan(snapshot)
    results = results or _copy_results(plan)
    return build_legacy_grant_target_rows(plan=plan, source_rows=snapshot, copy_results=results)


def test_materializer_preserves_each_grant_and_all_core_security_history():
    snapshot = _snapshot()
    plan = _plan(snapshot)
    target = _build(snapshot, plan)

    docs = {row["recipient_label"]: row for row in target.documents}
    alice_doc, bob_doc = docs["Alice"], docs["Bob"]
    assert alice_doc["id"] == "legacy-doc"
    assert alice_doc["blob_key"] == "documents/legacy-doc.enc"
    assert bob_doc["id"] == plan.allocations[1].target_document_id
    assert bob_doc["blob_key"] != alice_doc["blob_key"]
    assert bob_doc["wrapped_dek_b64"] != alice_doc["wrapped_dek_b64"]

    activations = {row["id"]: row for row in target.activation_codes}
    assert activations["code-alice"]["is_consumed"] is True
    assert activations["code-bob"]["is_invalidated"] is True
    assert activations["code-bob"]["document_id"] == bob_doc["id"]

    bindings = {row["id"]: row for row in target.device_bindings}
    assert bindings["device-alice"]["document_id"] == alice_doc["id"]
    assert bindings["device-bob"]["document_id"] == bob_doc["id"]
    assert bindings["device-bob"]["is_revoked"] is True
    assert bindings["device-bob"]["revoked_at"] == snapshot["recipient_grants"][1]["revoked_at"]

    challenges = {row["id"]: row for row in target.auth_challenges}
    assert challenges["challenge-alice"]["is_used"] is True
    assert challenges["challenge-bob"]["document_id"] == bob_doc["id"]

    assert {row["id"] for row in target.used_request_nonces} == {"nonce-alice", "nonce-bob"}
    conversations = {row["id"]: row for row in target.chat_conversations}
    assert conversations["conversation-alice"]["grant_id"] == "device-alice"
    assert conversations["conversation-bob"]["grant_id"] == "device-bob"
    assert conversations["conversation-bob"]["is_closed"] is True
    assert conversations["conversation-bob"]["blocked_by_owner"] is True
    assert target.chat_moderation_states[0]["grant_id"] == "device-alice"
    assert target.chat_message_requests[0]["id"] == "request-alice"
    assert target.chat_messages[0]["id"] == "message-alice"
    assert target.chat_reports[0]["id"] == "report-alice"
    assert target.renewal_requests[0]["document_id"] == alice_doc["id"]
    assert {row["id"]: row["document_id"] for row in target.access_events} == {
        "event-bob": bob_doc["id"],
        "event-alice": alice_doc["id"],
    }


def test_materializer_replays_explicit_keeper_choice_for_duplicate_recipient_labels():
    snapshot = _snapshot()
    snapshot["recipient_grants"][1]["recipient_label"] = "Alice"
    plan = build_legacy_grant_mapping_plan(
        **snapshot,
        explicit_keeper_grant_by_document={"legacy-doc": "grant-bob"},
        explicit_access_event_grant_by_event={"event-alice": "grant-bob"},
    )
    target = build_legacy_grant_target_rows(
        plan=plan,
        source_rows=snapshot,
        copy_results=_copy_results(plan),
    )

    assert plan.keeper_grant_by_document == (("legacy-doc", "grant-bob"),)
    keeper = next(item for item in plan.allocations if item.legacy_grant_id == "grant-bob")
    clone = next(item for item in plan.allocations if item.legacy_grant_id == "grant-alice")
    assert keeper.requires_reencryption is False
    assert clone.requires_reencryption is True
    assert any(row["id"] == "legacy-doc" for row in target.documents)
    assert any(row["id"] == clone.target_document_id for row in target.documents)


def test_materializer_rejects_partial_or_duplicate_copy_evidence_before_returning_rows():
    snapshot = _snapshot()
    plan = build_legacy_grant_mapping_plan(**snapshot)
    results = _copy_results(plan)

    with pytest.raises(LegacyGrantMaterializationError, match="exactly cover"):
        build_legacy_grant_target_rows(plan=plan, source_rows=snapshot, copy_results=results[:1])
    with pytest.raises(LegacyGrantMaterializationError, match="duplicate"):
        build_legacy_grant_target_rows(plan=plan, source_rows=snapshot, copy_results=results + (results[0],))


def test_materializer_rejects_malformed_target_envelope_metadata():
    snapshot = _snapshot()
    plan = build_legacy_grant_mapping_plan(**snapshot)
    results = list(_copy_results(plan))
    results[1] = LegacyGrantCopyResult(
        **{
            **results[1].__dict__,
            "target_wrapped_dek_b64": "invalid-base64",
        }
    )
    with pytest.raises(LegacyGrantMaterializationError, match="Base64"):
        build_legacy_grant_target_rows(plan=plan, source_rows=snapshot, copy_results=tuple(results))


def test_materializer_rejects_missing_source_rows_and_unknown_unmapped_tables():
    snapshot = _snapshot()
    plan = build_legacy_grant_mapping_plan(**snapshot)
    missing_binding = deepcopy(snapshot)
    missing_binding["device_bindings"] = missing_binding["device_bindings"][:1]
    with pytest.raises(LegacyGrantMaterializationError, match="no longer satisfies"):
        build_legacy_grant_target_rows(plan=plan, source_rows=missing_binding, copy_results=_copy_results(plan))

    with pytest.raises(LegacyGrantMaterializationError, match="explicit mapping/archive policy"):
        build_legacy_grant_target_rows(
            plan=plan,
            source_rows={**snapshot, "unmapped_custom_events": []},
            copy_results=_copy_results(plan),
        )


def test_materializer_does_not_mutate_the_source_snapshot():
    snapshot = _snapshot()
    before = deepcopy(snapshot)
    _build(snapshot)
    assert snapshot == before



def test_materializer_rejects_a_stale_plan_when_source_authorization_state_changes():
    snapshot = _snapshot()
    plan = build_legacy_grant_mapping_plan(**snapshot)
    changed = deepcopy(snapshot)
    changed["recipient_grants"][1]["is_revoked"] = False
    changed["recipient_grants"][1]["revoked_at"] = None

    with pytest.raises(LegacyGrantMaterializationError, match="does not match the exact mapping plan"):
        build_legacy_grant_target_rows(
            plan=plan,
            source_rows=changed,
            copy_results=_copy_results(plan),
        )



def test_materializer_preserves_notifications_and_immutable_security_audit_subjects():
    snapshot = _snapshot()
    plan = _plan(snapshot)
    now = datetime(2026, 12, 22, tzinfo=timezone.utc)
    snapshot["vault_notifications"] = [
        {
            "id": "notification-bob",
            "device_id": "device-bob",
            "audience": "recipient",
            "notification_type": "DOCUMENT_REVOKED",
            "title": "Access updated",
            "body": "The owner changed access.",
            "related_id": "legacy-doc",
            "read_at": None,
            "created_at": now,
        }
    ]
    snapshot["security_audit_events"] = [
        {
            "id": "audit-bob",
            "event_type": "DEVICE_BANNED",
            "subject_type": "recipient_grant",
            "subject_id": "grant-bob",
            "key_fingerprint": "b" * 64,
            "reason": "Legacy device revocation",
            "owner_session_id": None,
            "created_at": now,
        }
    ]

    result = build_legacy_grant_target_rows(
        plan=plan,
        source_rows=snapshot,
        copy_results=_copy_results(plan),
    )
    assert result.vault_notifications[0]["id"] == "notification-bob"
    assert result.vault_notifications[0]["device_id"] == "device-bob"
    assert result.vault_notifications[0]["related_id"] == plan.device_binding_targets["device-bob"]
    assert result.security_audit_events[0]["subject_id"] == "grant-bob"
    assert result.security_audit_events[0]["subject_type"] == "recipient_grant"


def test_notification_grant_reference_must_match_the_exact_device_grant():
    snapshot = _snapshot()
    plan = _plan(snapshot)
    now = datetime(2026, 12, 22, tzinfo=timezone.utc)
    snapshot["vault_notifications"] = [
        {
            "id": "notification-bob",
            "device_id": "device-alice",
            "audience": "owner",
            "notification_type": "RENEWAL",
            "title": "Renewal",
            "body": "A renewal is pending.",
            "related_id": "grant-bob",
            "read_at": None,
            "created_at": now,
        }
    ]
    with pytest.raises(LegacyGrantMaterializationError, match="does not match its exact DeviceBinding"):
        build_legacy_grant_target_rows(
            plan=plan,
            source_rows=snapshot,
            copy_results=_copy_results(plan),
        )


def test_source_snapshot_fingerprint_is_stable_and_covers_optional_history_rows():
    from app.legacy_grant_materializer import fingerprint_legacy_grant_source_snapshot

    snapshot = _snapshot()
    now = datetime(2026, 12, 22, tzinfo=timezone.utc)
    snapshot["vault_notifications"] = [
        {
            "id": "notification-a",
            "device_id": "device-alice",
            "audience": "owner",
            "notification_type": "NEW_CHAT",
            "title": "New chat",
            "body": "A request arrived.",
            "related_id": None,
            "read_at": None,
            "created_at": now,
        }
    ]
    first = fingerprint_legacy_grant_source_snapshot(snapshot)
    reordered = dict(snapshot)
    reordered["documents"] = list(reversed(snapshot["documents"]))
    reordered["recipient_grants"] = list(reversed(snapshot["recipient_grants"]))
    assert fingerprint_legacy_grant_source_snapshot(reordered) == first

    changed = deepcopy(snapshot)
    changed["vault_notifications"][0]["read_at"] = now
    assert fingerprint_legacy_grant_source_snapshot(changed) != first


def test_materialized_result_contains_full_snapshot_fingerprint():
    snapshot = _snapshot()
    result = _build(snapshot)
    from app.legacy_grant_materializer import fingerprint_legacy_grant_source_snapshot
    assert result.source_snapshot_sha256 == fingerprint_legacy_grant_source_snapshot(snapshot)
