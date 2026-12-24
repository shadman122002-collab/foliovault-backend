from copy import deepcopy
from uuid import NAMESPACE_URL, uuid4, uuid5

import pytest

from app.crypto import decrypt_pdf_envelope, encrypt_pdf_envelope
from app.legacy_grant_mapping import (
    LegacyGrantMappingError,
    build_legacy_grant_mapping_plan,
    build_legacy_grant_storage_preflight,
    reencrypt_legacy_document_envelope,
)


def _fixture():
    return {
        "documents": [
            {"id": "doc-1", "title": "Contract.pdf", "recipient_label": "Alice", "owner_note": "For review", "blob_key": "documents/doc-1.enc", "wrapped_dek_b64": "d3JhcHBlZC1kZWstZml4dHVyZQ==", "dek_nonce_b64": "ZGVrLW5vbmNl", "pdf_nonce_b64": "cGRmLW5vbmNl", "file_size_bytes": 2048, "page_count": 3, "plaintext_sha256": "a" * 64, "is_enabled": True, "created_at": "2026-01-01T00:00:00Z"}
        ],
        "recipient_grants": [
            {"id": "grant-bob", "document_id": "doc-1", "recipient_label": "Bob", "is_revoked": False, "revoked_at": None, "created_at": "2026-01-01T00:00:00Z"},
            {"id": "grant-alice", "document_id": "doc-1", "recipient_label": "Alice", "is_revoked": False, "revoked_at": None, "created_at": "2026-02-01T00:00:00Z"},
        ],
        "activation_codes": [
            {"id": "code-alice", "document_id": "doc-1", "grant_id": "grant-alice", "is_consumed": True, "is_invalidated": False},
            {"id": "code-bob", "document_id": "doc-1", "grant_id": "grant-bob", "is_consumed": False, "is_invalidated": False},
        ],
        "device_bindings": [
            {"id": "device-alice", "document_id": "doc-1", "grant_id": "grant-alice", "activation_code_id": "code-alice", "is_revoked": False, "revoked_at": None},
            {"id": "device-bob", "document_id": "doc-1", "grant_id": "grant-bob", "activation_code_id": "code-bob", "is_revoked": False, "revoked_at": None},
        ],
        "auth_challenges": [
            {"id": "challenge-alice", "document_id": "doc-1", "grant_id": "grant-alice", "device_id": "device-alice"},
            {"id": "challenge-bob", "document_id": "doc-1", "grant_id": "grant-bob", "device_id": "device-bob"},
        ],
        "used_request_nonces": [
            {"id": "nonce-alice", "device_id": "device-alice"},
            {"id": "nonce-bob", "device_id": "device-bob"},
        ],
        "chat_conversations": [
            {"id": "conversation-alice", "grant_id": "grant-alice"},
            {"id": "conversation-bob", "grant_id": "grant-bob"},
        ],
        "chat_moderation_states": [
            {"id": "moderation-alice", "grant_id": "grant-alice", "sender_role": "recipient"},
        ],
        "chat_message_requests": [
            {"id": "request-alice", "conversation_id": "conversation-alice", "grant_id": "grant-alice", "sender_role": "recipient", "status": "pending"},
        ],
        "chat_messages": [
            {"id": "opening-alice", "conversation_id": "conversation-alice", "message_request_id": "request-alice", "sender_role": "recipient", "sender_label": "Alice", "body": "Hello", "moderation_status": "pending_review"},
            {"id": "owner-message-alice", "conversation_id": "conversation-alice", "message_request_id": None, "sender_role": "owner", "sender_label": "Owner", "body": "Welcome", "moderation_status": "approved"},
        ],
        "chat_reports": [
            {"id": "report-alice", "conversation_id": "conversation-alice", "message_id": "opening-alice", "reporter_role": "owner", "category": "other"},
        ],
        "renewal_requests": [
            {"id": "renewal-alice", "document_id": "doc-1", "device_id": "device-alice", "status": "pending"},
        ],
        "access_events": [
            {"id": "event-device-bob", "document_id": "doc-1", "device_id": "device-bob", "recipient_label": "Bob"},
            {"id": "event-label-alice", "document_id": "doc-1", "device_id": None, "recipient_label": "Alice"},
        ],
    }


def _plan(data, **extra):
    return build_legacy_grant_mapping_plan(**data, **extra)


def test_mapping_splits_multi_recipient_document_without_sharing_object_key():
    data = _fixture()
    plan = _plan(data)
    allocations = {item.legacy_grant_id: item for item in plan.allocations}

    alice = allocations["grant-alice"]
    bob = allocations["grant-bob"]
    assert alice.target_document_id == "doc-1"
    assert alice.target_blob_key == "documents/doc-1.enc"
    assert alice.requires_reencryption is False
    assert bob.target_document_id == str(uuid5(NAMESPACE_URL, "foliovault:legacy-grant:doc-1:grant-bob"))
    assert bob.target_blob_key == f"documents/{bob.target_document_id}.enc"
    assert bob.target_blob_key != alice.target_blob_key
    assert bob.requires_reencryption is True
    assert bob.grant_is_revoked is False
    assert bob.grant_revoked_at is None
    assert bob.grant_created_at == "2026-01-01T00:00:00Z"
    assert bob.document_title == "Contract.pdf"
    assert bob.owner_note == "For review"
    assert bob.file_size_bytes == 2048
    assert bob.page_count == 3
    assert bob.plaintext_sha256 == "a" * 64
    assert bob.document_is_enabled is True
    assert bob.document_created_at == "2026-01-01T00:00:00Z"

    assert plan.activation_code_targets == {
        "code-alice": "doc-1",
        "code-bob": bob.target_document_id,
    }
    assert plan.activation_code_consumed_targets == {
        "code-alice": True,
        "code-bob": False,
    }
    assert plan.activation_code_invalidated_targets == {
        "code-alice": False,
        "code-bob": False,
    }
    assert plan.device_binding_targets == {
        "device-alice": "doc-1",
        "device-bob": bob.target_document_id,
    }
    assert plan.device_binding_revoked_targets == {
        "device-alice": False,
        "device-bob": False,
    }
    assert plan.device_binding_revoked_at_targets == {
        "device-alice": None,
        "device-bob": None,
    }
    assert plan.challenge_targets == {
        "challenge-alice": "doc-1",
        "challenge-bob": bob.target_document_id,
    }
    assert plan.preserved_nonce_device_ids == ("device-alice", "device-bob")
    assert plan.conversation_device_targets == {
        "conversation-alice": "device-alice",
        "conversation-bob": "device-bob",
    }
    assert plan.moderation_device_targets == {"moderation-alice": "device-alice"}
    assert plan.message_request_device_targets == {"request-alice": "device-alice"}
    assert plan.message_request_conversation_targets == {"request-alice": "conversation-alice"}
    assert plan.chat_message_conversation_targets == {
        "opening-alice": "conversation-alice",
        "owner-message-alice": "conversation-alice",
    }
    assert plan.chat_report_conversation_targets == {"report-alice": "conversation-alice"}
    assert plan.renewal_document_targets == {"renewal-alice": "doc-1"}
    assert plan.access_event_targets == {
        "event-device-bob": bob.target_document_id,
        "event-label-alice": "doc-1",
    }


def test_mapping_is_deterministic_when_input_row_order_changes():
    data = _fixture()
    first = _plan(data)
    reversed_data = {key: list(reversed(value)) for key, value in data.items()}
    second = _plan(reversed_data)
    assert first.allocations == second.allocations
    assert dict(first.activation_code_targets) == dict(second.activation_code_targets)
    assert dict(first.device_binding_targets) == dict(second.device_binding_targets)


def test_target_object_key_collision_aborts_before_any_write():
    data = _fixture()
    generated_id = str(uuid5(NAMESPACE_URL, "foliovault:legacy-grant:doc-1:grant-bob"))
    with pytest.raises(LegacyGrantMappingError, match="collides with existing storage"):
        _plan(data, existing_blob_keys=[f"documents/{generated_id}.enc"])


def test_document_without_recipient_grant_requires_explicit_archive_policy():
    data = _fixture()
    data["documents"].append(
        {"id": "doc-orphan", "title": "Orphan.pdf", "recipient_label": "Nobody", "owner_note": "", "blob_key": "documents/orphan.enc", "wrapped_dek_b64": "d3JhcHBlZC1kZWstZml4dHVyZQ==", "dek_nonce_b64": "ZGVrLW5vbmNl", "pdf_nonce_b64": "cGRmLW5vbmNl", "file_size_bytes": 2048, "page_count": 1, "plaintext_sha256": "b" * 64, "is_enabled": True, "created_at": "2026-01-01T00:00:00Z"}
    )
    with pytest.raises(LegacyGrantMappingError, match="no recipient grant"):
        _plan(data)


def test_activation_code_must_match_its_source_grant_and_document():
    data = _fixture()
    data["activation_codes"][0]["document_id"] = "another-document"
    with pytest.raises(LegacyGrantMappingError, match="activation_codes document/grant relationship"):
        _plan(data)


def test_challenge_must_match_the_same_device_and_grant():
    data = _fixture()
    data["auth_challenges"][0]["grant_id"] = "grant-bob"
    with pytest.raises(LegacyGrantMappingError, match="auth_challenges device/grant relationship"):
        _plan(data)


def test_more_than_one_active_binding_per_grant_aborts():
    data = _fixture()
    data["activation_codes"].append(
        {"id": "code-alice-2", "document_id": "doc-1", "grant_id": "grant-alice", "is_consumed": False, "is_invalidated": False}
    )
    data["device_bindings"].append(
        {"id": "device-alice-2", "document_id": "doc-1", "grant_id": "grant-alice", "activation_code_id": "code-alice-2", "is_revoked": False, "revoked_at": None}
    )
    with pytest.raises(LegacyGrantMappingError, match="more than one active device binding"):
        _plan(data)


def test_chat_history_aborts_when_legacy_grant_has_multiple_historical_bindings():
    data = _fixture()
    data["activation_codes"].append(
        {"id": "code-alice-old", "document_id": "doc-1", "grant_id": "grant-alice", "is_consumed": False, "is_invalidated": False}
    )
    data["device_bindings"].append(
        {"id": "device-alice-old", "document_id": "doc-1", "grant_id": "grant-alice", "activation_code_id": "code-alice-old", "is_revoked": True, "revoked_at": "2026-02-10T12:00:00Z"}
    )
    with pytest.raises(LegacyGrantMappingError, match="multiple historical device bindings"):
        _plan(data)


def test_chat_message_request_grant_must_match_its_conversation():
    data = _fixture()
    data["chat_message_requests"][0]["grant_id"] = "grant-bob"
    with pytest.raises(LegacyGrantMappingError, match="grant does not match its conversation"):
        _plan(data)


def test_chat_conversation_without_any_binding_aborts():
    data = _fixture()
    data["device_bindings"] = [row for row in data["device_bindings"] if row["grant_id"] != "grant-bob"]
    data["activation_codes"] = [row for row in data["activation_codes"] if row["grant_id"] != "grant-bob"]
    data["auth_challenges"] = [row for row in data["auth_challenges"] if row["grant_id"] != "grant-bob"]
    data["used_request_nonces"] = [row for row in data["used_request_nonces"] if row["device_id"] != "device-bob"]
    with pytest.raises(LegacyGrantMappingError, match="chat_conversations legacy grant has no device binding"):
        _plan(data)


def test_message_request_must_reference_existing_conversation():
    data = _fixture()
    data["chat_message_requests"][0]["conversation_id"] = "missing-conversation"
    with pytest.raises(LegacyGrantMappingError, match="chat_message_requests references a missing conversation"):
        _plan(data)


def test_initial_chat_message_must_remain_attached_to_its_opening_request():
    data = _fixture()
    data["chat_messages"][0]["message_request_id"] = "missing-request"
    with pytest.raises(LegacyGrantMappingError, match="chat_messages references a missing message request"):
        _plan(data)


def test_chat_report_must_target_message_in_same_conversation():
    data = _fixture()
    data["chat_reports"].append(
        {"id": "report-bob", "conversation_id": "conversation-bob", "message_id": "opening-alice", "reporter_role": "recipient", "category": "other"}
    )
    with pytest.raises(LegacyGrantMappingError, match="chat report and message belong to different conversations"):
        _plan(data)


def test_access_event_without_unique_recipient_attribution_aborts():
    data = _fixture()
    data["access_events"].append(
        {"id": "event-ambiguous", "document_id": "doc-1", "device_id": None, "recipient_label": "Unknown"}
    )
    with pytest.raises(LegacyGrantMappingError, match="cannot be attributed to exactly one"):
        _plan(data)


def test_document_scope_access_events_are_preserved_without_recipient_attribution():
    data = _fixture()
    data["access_events"].extend([
        {
            "id": "event-document-disabled",
            "document_id": "doc-1",
            "event_type": "document_disabled",
            "device_id": None,
            "recipient_label": "Alice",
        },
        {
            "id": "event-document-deleted",
            "document_id": "doc-1",
            "event_type": "document_deleted",
            "device_id": None,
            "recipient_label": "Alice",
        },
    ])

    plan = _plan(data)
    assert plan.access_event_targets["event-document-disabled"] is None
    assert plan.access_event_targets["event-document-deleted"] is None

    with pytest.raises(LegacyGrantMappingError, match="document-scope access event"):
        _plan(
            data,
            explicit_access_event_grant_by_event={"event-document-disabled": "grant-alice"},
        )


def test_access_event_for_deleted_document_is_preserved_even_with_stale_device_snapshot():
    data = _fixture()
    data["access_events"].append(
        {
            "id": "event-deleted-document",
            "document_id": "deleted-document",
            "device_id": "deleted-device",
            "recipient_label": "Former recipient",
        }
    )

    plan = _plan(data)
    assert plan.access_event_targets["event-deleted-document"] is None


def test_access_event_with_unknown_device_does_not_fall_back_to_recipient_label():
    data = _fixture()
    data["access_events"].append(
        {"id": "event-missing-device", "document_id": "doc-1", "device_id": "deleted-device", "recipient_label": "Alice"}
    )
    with pytest.raises(LegacyGrantMappingError, match="references a missing device binding"):
        _plan(data)


def test_nonce_must_reference_a_preserved_device_binding():
    data = _fixture()
    data["used_request_nonces"].append({"id": "nonce-orphan", "device_id": "missing-device"})
    with pytest.raises(LegacyGrantMappingError, match="missing device binding"):
        _plan(data)


def test_duplicate_source_object_reference_aborts():
    data = _fixture()
    data["documents"].append(
        {"id": "doc-2", "title": "Other.pdf", "recipient_label": "Other", "owner_note": "", "blob_key": "documents/doc-1.enc", "wrapped_dek_b64": "d3JhcHBlZC1kZWstZml4dHVyZQ==", "dek_nonce_b64": "ZGVrLW5vbmNl", "pdf_nonce_b64": "cGRmLW5vbmNl", "file_size_bytes": 1024, "page_count": 1, "plaintext_sha256": "c" * 64, "is_enabled": True, "created_at": "2026-01-01T00:00:00Z"}
    )
    with pytest.raises(LegacyGrantMappingError, match="same encrypted object key"):
        _plan(data)



def test_document_label_must_match_one_grant_without_guessing():
    data = _fixture()
    data["documents"][0]["recipient_label"] = "Unknown"
    with pytest.raises(LegacyGrantMappingError, match="must match exactly one"):
        _plan(data)


def test_duplicate_matching_recipient_labels_are_ambiguous_and_abort():
    data = _fixture()
    data["recipient_grants"].append(
        {"id": "grant-alice-duplicate", "document_id": "doc-1", "recipient_label": " alice ", "is_revoked": True, "revoked_at": "2026-03-01T00:00:00Z", "created_at": "2026-03-01T00:00:00Z"}
    )
    with pytest.raises(LegacyGrantMappingError, match="must match exactly one"):
        _plan(data)


def test_duplicate_recipient_labels_require_explicit_keeper_selection():
    data = _fixture()
    data["recipient_grants"][0]["recipient_label"] = "Alice"
    data["recipient_grants"][1]["recipient_label"] = " alice "

    with pytest.raises(LegacyGrantMappingError, match="explicit_keeper_grant_by_document"):
        _plan(data)

    with pytest.raises(LegacyGrantMappingError, match="explicit_access_event_grant_by_event"):
        _plan(data, explicit_keeper_grant_by_document={"doc-1": "grant-alice"})

    alice_keeps_source = _plan(
        data,
        explicit_keeper_grant_by_document={"doc-1": "grant-alice"},
        explicit_access_event_grant_by_event={"event-label-alice": "grant-alice"},
    )
    bob_keeps_source = _plan(
        data,
        explicit_keeper_grant_by_document={"doc-1": "grant-bob"},
        explicit_access_event_grant_by_event={"event-label-alice": "grant-bob"},
    )
    assert alice_keeps_source.keeper_grant_by_document == (("doc-1", "grant-alice"),)
    assert bob_keeps_source.keeper_grant_by_document == (("doc-1", "grant-bob"),)
    assert next(item for item in alice_keeps_source.allocations if item.legacy_grant_id == "grant-alice").requires_reencryption is False
    assert next(item for item in bob_keeps_source.allocations if item.legacy_grant_id == "grant-bob").requires_reencryption is False

    with pytest.raises(LegacyGrantMappingError, match="belonging to its source document"):
        _plan(data, explicit_keeper_grant_by_document={"doc-1": "grant-not-in-this-document"})

    with pytest.raises(LegacyGrantMappingError, match="belonging to its source document"):
        _plan(
            data,
            explicit_keeper_grant_by_document={"doc-1": "grant-alice"},
            explicit_access_event_grant_by_event={"event-label-alice": "grant-not-in-this-document"},
        )

    with pytest.raises(LegacyGrantMappingError, match="conflicts with its device binding"):
        _plan(
            data,
            explicit_keeper_grant_by_document={"doc-1": "grant-alice"},
            explicit_access_event_grant_by_event={"event-device-bob": "grant-alice"},
        )


def test_explicit_keeper_selection_cannot_override_a_unique_label_match():
    data = _fixture()
    with pytest.raises(LegacyGrantMappingError, match="conflicts with the unique recipient-label match"):
        _plan(data, explicit_keeper_grant_by_document={"doc-1": "grant-bob"})


def test_production_shaped_multi_document_grant_profile_requires_every_ambiguous_keeper():
    documents = []
    recipient_grants = []
    explicit_keepers = {}

    for document_index in range(8):
        document_id = f"legacy-doc-{document_index}"
        recipient_label = f"Recipient {document_index}"
        documents.append({
            "id": document_id,
            "title": f"Document {document_index}.pdf",
            "recipient_label": recipient_label,
            "owner_note": "",
            "blob_key": f"documents/{document_id}.enc",
            "wrapped_dek_b64": "wrapped-dek-fixture",
            "dek_nonce_b64": "dek-nonce-fixture",
            "pdf_nonce_b64": "pdf-nonce-fixture",
            "file_size_bytes": 128,
            "page_count": 1,
            "plaintext_sha256": "a" * 64,
            "is_enabled": True,
            "created_at": "2026-01-01T00:00:00Z",
        })
        grants_for_document = 1 if document_index < 5 else 2
        for grant_index in range(grants_for_document):
            grant_id = f"legacy-grant-{document_index}-{grant_index}"
            recipient_grants.append({
                "id": grant_id,
                "document_id": document_id,
                "recipient_label": recipient_label,
                "is_revoked": False,
                "revoked_at": None,
                "created_at": f"2026-01-{grant_index + 1:02d}T00:00:00Z",
            })
        if grants_for_document == 2:
            explicit_keepers[document_id] = f"legacy-grant-{document_index}-0"

    snapshot = {
        "documents": documents,
        "recipient_grants": recipient_grants,
        "activation_codes": [],
        "device_bindings": [],
        "auth_challenges": [],
        "used_request_nonces": [],
    }

    with pytest.raises(LegacyGrantMappingError, match="explicit_keeper_grant_by_document"):
        _plan(snapshot)

    plan = _plan(snapshot, explicit_keeper_grant_by_document=explicit_keepers)
    assert len(plan.allocations) == 11
    assert len(plan.keeper_grant_by_document) == 8
    assert plan.keeper_grant_by_document[-3:] == tuple(sorted(explicit_keepers.items()))
    assert sum(item.requires_reencryption for item in plan.allocations) == 3
    assert {
        item.legacy_document_id
        for item in plan.allocations
        if item.requires_reencryption
    } == {"legacy-doc-5", "legacy-doc-6", "legacy-doc-7"}


@pytest.mark.parametrize(
    ("field", "value"),
    [
        ("file_size_bytes", -1),
        ("file_size_bytes", True),
        ("page_count", 0),
        ("plaintext_sha256", "short"),
        ("is_enabled", "yes"),
        ("owner_note", None),
    ],
)
def test_invalid_document_metadata_aborts_planning(field, value):
    data = _fixture()
    data["documents"][0][field] = value
    with pytest.raises(LegacyGrantMappingError):
        _plan(data)


def test_renewal_request_must_match_its_device_binding_document():
    data = _fixture()
    data["renewal_requests"][0]["document_id"] = "another-document"
    with pytest.raises(LegacyGrantMappingError, match="renewal_requests device/document relationship"):
        _plan(data)


def test_reencrypt_clone_binds_new_envelope_to_target_document_id():
    plaintext = b"%PDF-1.7\nFolioVault migration fixture\n"
    master_key = b"\x19" * 32
    source = encrypt_pdf_envelope(plaintext, master_key, "legacy-document")
    target = reencrypt_legacy_document_envelope(
        ciphertext=source.ciphertext,
        wrapped_dek_b64=source.wrapped_dek_b64,
        dek_nonce_b64=source.dek_nonce_b64,
        pdf_nonce_b64=source.pdf_nonce_b64,
        master_key=master_key,
        source_document_id="legacy-document",
        target_document_id="cloned-document",
        expected_plaintext_sha256=source.plaintext_sha256,
    )

    assert target.ciphertext != source.ciphertext
    assert target.wrapped_dek_b64 != source.wrapped_dek_b64
    assert target.plaintext_sha256 == source.plaintext_sha256
    assert decrypt_pdf_envelope(
        target.ciphertext,
        target.wrapped_dek_b64,
        target.dek_nonce_b64,
        target.pdf_nonce_b64,
        master_key,
        "cloned-document",
    ) == plaintext
    with pytest.raises(ValueError, match="integrity check failed"):
        decrypt_pdf_envelope(
            target.ciphertext,
            target.wrapped_dek_b64,
            target.dek_nonce_b64,
            target.pdf_nonce_b64,
            master_key,
            "legacy-document",
        )


def test_reencrypt_clone_rejects_source_hash_mismatch():
    plaintext = b"%PDF-1.7\nFolioVault hash fixture\n"
    master_key = b"\x27" * 32
    source = encrypt_pdf_envelope(plaintext, master_key, "legacy-document")
    with pytest.raises(LegacyGrantMappingError, match="hash does not match"):
        reencrypt_legacy_document_envelope(
            ciphertext=source.ciphertext,
            wrapped_dek_b64=source.wrapped_dek_b64,
            dek_nonce_b64=source.dek_nonce_b64,
            pdf_nonce_b64=source.pdf_nonce_b64,
            master_key=master_key,
            source_document_id="legacy-document",
            target_document_id="cloned-document",
            expected_plaintext_sha256="0" * 64,
        )


def test_reencrypt_clone_rejects_unauthenticated_source_ciphertext():
    plaintext = b"%PDF-1.7\nFolioVault tamper fixture\n"
    master_key = b"\x35" * 32
    source = encrypt_pdf_envelope(plaintext, master_key, "legacy-document")
    damaged = source.ciphertext[:-1] + bytes([source.ciphertext[-1] ^ 1])
    with pytest.raises(LegacyGrantMappingError, match="authenticated decryption"):
        reencrypt_legacy_document_envelope(
            ciphertext=damaged,
            wrapped_dek_b64=source.wrapped_dek_b64,
            dek_nonce_b64=source.dek_nonce_b64,
            pdf_nonce_b64=source.pdf_nonce_b64,
            master_key=master_key,
            source_document_id="legacy-document",
            target_document_id="cloned-document",
            expected_plaintext_sha256=source.plaintext_sha256,
        )


def test_deterministic_target_document_id_collision_aborts():
    data = _fixture()
    generated_id = str(uuid5(NAMESPACE_URL, "foliovault:legacy-grant:doc-1:grant-bob"))
    with pytest.raises(LegacyGrantMappingError, match="target document ID collides"):
        _plan(data, existing_document_ids=[generated_id])



def test_revoked_grant_forces_activation_invalidation_and_binding_revocation():
    data = _fixture()
    revoked_at = "2026-03-20T12:30:00+00:00"
    next(row for row in data["recipient_grants"] if row["id"] == "grant-bob").update(
        is_revoked=True, revoked_at=revoked_at
    )
    next(row for row in data["recipient_grants"] if row["id"] == "grant-alice").update(
        is_revoked=True, revoked_at=revoked_at
    )
    # Source activation/binding rows still look active. The plan must not
    # silently restore access after the legacy RecipientGrant is removed.
    next(row for row in data["activation_codes"] if row["id"] == "code-bob").update(
        is_consumed=False, is_invalidated=False
    )
    next(row for row in data["device_bindings"] if row["id"] == "device-bob").update(
        is_revoked=False, revoked_at=None
    )

    plan = _plan(data)

    assert plan.activation_code_consumed_targets["code-bob"] is False
    assert plan.activation_code_invalidated_targets["code-bob"] is True
    # The previously consumed code remains consumed, not additionally invalidated.
    assert plan.activation_code_consumed_targets["code-alice"] is True
    assert plan.activation_code_invalidated_targets["code-alice"] is False
    assert plan.device_binding_revoked_targets["device-bob"] is True
    assert plan.device_binding_revoked_at_targets["device-bob"] == revoked_at
    assert plan.activation_code_invalidated_targets["code-alice"] is False
    assert plan.device_binding_revoked_targets["device-alice"] is True
    assert plan.device_binding_revoked_at_targets["device-alice"] == revoked_at


@pytest.mark.parametrize(
    ("table", "field", "value"),
    [
        ("activation_codes", "is_consumed", "false"),
        ("activation_codes", "is_invalidated", None),
        ("device_bindings", "is_revoked", "no"),
        ("recipient_grants", "is_revoked", None),
    ],
)
def test_non_boolean_authorization_state_aborts_mapping(table, field, value):
    data = _fixture()
    row_id = {
        "activation_codes": "code-bob",
        "device_bindings": "device-bob",
        "recipient_grants": "grant-bob",
    }[table]
    row = next(item for item in data[table] if item["id"] == row_id)
    row[field] = value
    with pytest.raises(LegacyGrantMappingError, match="must be a boolean"):
        _plan(data)

def test_storage_preflight_accounts_for_each_clone_and_reserved_headroom():
    plan = _plan(_fixture())
    result = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={"documents/doc-1.enc": 2048 + 16},
        current_managed_bytes=10_000,
        reserved_headroom_bytes=1_000,
        max_managed_bytes=20_000,
    )
    assert result.source_object_count == 1
    assert result.source_object_bytes == 2_064
    assert result.clone_object_count == 1
    assert result.additional_object_bytes == 2_064
    assert result.current_managed_bytes == 10_000
    assert result.reserved_headroom_bytes == 1_000
    assert result.projected_managed_bytes == 12_064
    assert result.remaining_bytes_after_headroom == 6_936
    assert result.max_managed_bytes == 20_000


def test_storage_preflight_rejects_missing_source_object():
    with pytest.raises(LegacyGrantMappingError, match="missing planned source blob keys"):
        build_legacy_grant_storage_preflight(
            plan=_plan(_fixture()),
            source_object_sizes={},
            current_managed_bytes=10_000,
        )


def test_storage_preflight_rejects_ciphertext_size_mismatch():
    with pytest.raises(LegacyGrantMappingError, match="plaintext size plus the AES-GCM tag"):
        build_legacy_grant_storage_preflight(
            plan=_plan(_fixture()),
            source_object_sizes={"documents/doc-1.enc": 2048},
            current_managed_bytes=10_000,
        )


def test_storage_preflight_rejects_inventory_larger_than_managed_usage():
    with pytest.raises(LegacyGrantMappingError, match="smaller than the supplied"):
        build_legacy_grant_storage_preflight(
            plan=_plan(_fixture()),
            source_object_sizes={"documents/doc-1.enc": 2064, "documents/orphan.enc": 500},
            current_managed_bytes=2_500,
        )


def test_storage_preflight_rejects_clone_and_headroom_over_capacity():
    with pytest.raises(LegacyGrantMappingError, match="would exceed the managed-storage limit"):
        build_legacy_grant_storage_preflight(
            plan=_plan(_fixture()),
            source_object_sizes={"documents/doc-1.enc": 2064},
            current_managed_bytes=19_000,
            reserved_headroom_bytes=1_000,
            max_managed_bytes=20_000,
        )


def test_storage_preflight_rejects_existing_clone_target_key():
    plan = _plan(_fixture())
    clone = next(item for item in plan.allocations if item.requires_reencryption)
    with pytest.raises(LegacyGrantMappingError, match="clone object key already exists"):
        build_legacy_grant_storage_preflight(
            plan=plan,
            source_object_sizes={
                "documents/doc-1.enc": 2064,
                clone.target_blob_key: 2064,
            },
            current_managed_bytes=5_000,
        )


@pytest.mark.parametrize(
    ("field", "value"),
    [
        ("current_managed_bytes", True),
        ("reserved_headroom_bytes", False),
        ("max_managed_bytes", True),
    ],
)
def test_storage_preflight_rejects_boolean_capacity_values(field, value):
    kwargs = {
        "plan": _plan(_fixture()),
        "source_object_sizes": {"documents/doc-1.enc": 2064},
        "current_managed_bytes": 10_000,
    }
    kwargs[field] = value
    with pytest.raises(LegacyGrantMappingError):
        build_legacy_grant_storage_preflight(**kwargs)


def test_storage_preflight_rejects_non_boolean_clone_flag():
    from dataclasses import replace

    plan = _plan(_fixture())
    allocation = plan.allocations[0]
    malformed = replace(plan, allocations=(replace(allocation, requires_reencryption=1),) + plan.allocations[1:])
    with pytest.raises(LegacyGrantMappingError, match="invalid re-encryption flag"):
        build_legacy_grant_storage_preflight(
            plan=malformed,
            source_object_sizes={"documents/doc-1.enc": 2064},
            current_managed_bytes=10_000,
        )




# The copy executor is intentionally tested against in-memory adapters only.
# No staging or production database/object store is touched by these tests.
def _copy_executor_fixture():
    from dataclasses import replace

    from app.crypto import encrypt_pdf_envelope
    from app.legacy_grant_copy import copy_legacy_grant_object

    plan = _plan(_fixture())
    allocation = next(item for item in plan.allocations if item.requires_reencryption)
    master_key = b"\x42" * 32
    plaintext = b"P" * allocation.file_size_bytes
    source = encrypt_pdf_envelope(plaintext, master_key, allocation.legacy_document_id)
    plan = replace(
        plan,
        allocations=tuple(
            replace(
                item,
                plaintext_sha256=source.plaintext_sha256,
                wrapped_dek_b64=source.wrapped_dek_b64,
                dek_nonce_b64=source.dek_nonce_b64,
                pdf_nonce_b64=source.pdf_nonce_b64,
            )
            for item in plan.allocations
        ),
    )
    allocation = next(item for item in plan.allocations if item.requires_reencryption)
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={allocation.source_blob_key: allocation.file_size_bytes + 16},
        current_managed_bytes=10_000,
        reserved_headroom_bytes=1_000,
        max_managed_bytes=20_000,
    )

    class FakeBlobStore:
        def __init__(self):
            self.objects = {allocation.source_blob_key: source.ciphertext}
            self.put_calls = 0
            self.raise_after_put_once = False

        def get_encrypted_blob(self, key):
            if key not in self.objects:
                raise FileNotFoundError(key)
            return self.objects[key]

        def get_inventory(self, prefixes):
            return {
                prefix: (
                    sum(1 for key in self.objects if key.startswith(prefix)),
                    sum(len(value) for key, value in self.objects.items() if key.startswith(prefix)),
                )
                for prefix in prefixes
            }

        def put_encrypted_blob(self, key, ciphertext):
            self.put_calls += 1
            self.objects[key] = ciphertext
            if self.raise_after_put_once:
                self.raise_after_put_once = False
                raise RuntimeError("simulated lost PUT response")

    class MemoryCheckpoints:
        def __init__(self):
            self.states = {}
            self.leases = {}
            self.fail_complete_once = False

        def acquire(self, key, initial_state):
            if key in self.leases:
                return None
            token = str(uuid4())
            self.leases[key] = token
            if key not in self.states:
                self.states[key] = dict(initial_state)
            return token

        def load(self, key, token):
            if self.leases.get(key) != token:
                raise RuntimeError("lease lost")
            state = self.states.get(key)
            return dict(state) if state is not None else None

        def save(self, key, state, token):
            if self.leases.get(key) != token:
                raise RuntimeError("lease lost")
            if state.get("status") == "complete" and self.fail_complete_once:
                self.fail_complete_once = False
                raise RuntimeError("simulated checkpoint commit interruption")
            self.states[key] = dict(state)

        def renew(self, key, token):
            return self.leases.get(key) == token

        def release(self, key, token):
            if self.leases.get(key) == token:
                self.leases.pop(key, None)

    store = FakeBlobStore()
    checkpoints = MemoryCheckpoints()
    run = lambda: copy_legacy_grant_object(
        allocation=allocation,
        preflight=preflight,
        source_store=store,
        target_store=store,
        checkpoints=checkpoints,
        master_key=master_key,
        page_count_verifier=lambda _pdf: allocation.page_count,
    )
    return allocation, source, store, checkpoints, run


def test_legacy_grant_copy_reencrypts_and_verifies_target_and_is_idempotent():
    allocation, source, store, checkpoints, run = _copy_executor_fixture()

    first = run()
    assert first.status == "copied_and_verified"
    assert store.objects[allocation.source_blob_key] == source.ciphertext
    assert allocation.target_blob_key in store.objects
    assert store.objects[allocation.target_blob_key] != source.ciphertext
    assert store.put_calls == 1
    assert next(iter(checkpoints.states.values()))["status"] == "complete"

    second = run()
    assert second.status == "already_verified"
    assert store.put_calls == 1


def test_legacy_grant_copy_recovers_when_put_succeeds_but_response_is_lost():
    allocation, source, store, checkpoints, run = _copy_executor_fixture()
    store.raise_after_put_once = True

    with pytest.raises(RuntimeError, match="lost PUT response"):
        run()

    state = next(iter(checkpoints.states.values()))
    assert state["status"] == "pending_upload"
    assert allocation.target_blob_key in store.objects
    assert store.objects[allocation.source_blob_key] == source.ciphertext

    resumed = run()
    assert resumed.status == "resumed_and_verified"
    assert next(iter(checkpoints.states.values()))["status"] == "complete"
    assert store.put_calls == 1


def test_legacy_grant_copy_recovers_if_complete_checkpoint_commit_is_interrupted():
    allocation, _source, store, checkpoints, run = _copy_executor_fixture()
    checkpoints.fail_complete_once = True

    with pytest.raises(RuntimeError, match="checkpoint commit interruption"):
        run()

    assert next(iter(checkpoints.states.values()))["status"] == "pending_upload"
    assert allocation.target_blob_key in store.objects

    resumed = run()
    assert resumed.status == "resumed_and_verified"
    assert next(iter(checkpoints.states.values()))["status"] == "complete"
    assert store.put_calls == 1


def test_legacy_grant_copy_refuses_preexisting_target_without_checkpoint():
    allocation, _source, store, _checkpoints, run = _copy_executor_fixture()
    store.objects[allocation.target_blob_key] = b"unrelated-object"

    with pytest.raises(RuntimeError, match="without a matching pending checkpoint"):
        run()

    assert store.objects[allocation.target_blob_key] == b"unrelated-object"
    assert store.put_calls == 0


def test_legacy_grant_copy_fails_before_put_when_source_page_count_is_wrong():
    allocation, _source, store, checkpoints, _run = _copy_executor_fixture()
    from app.legacy_grant_copy import copy_legacy_grant_object

    # Rebuild the call with a verifier that refuses the source PDF's manifest.
    plan = _plan(_fixture())
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={allocation.source_blob_key: allocation.file_size_bytes + 16},
        current_managed_bytes=10_000,
    )
    with pytest.raises(RuntimeError, match="Source PDF page count"):
        copy_legacy_grant_object(
            allocation=allocation,
            preflight=preflight,
            source_store=store,
            target_store=store,
            checkpoints=checkpoints,
            master_key=b"\x42" * 32,
            page_count_verifier=lambda _pdf: allocation.page_count + 1,
        )
    assert store.put_calls == 0
    assert allocation.source_blob_key in store.objects


def test_legacy_grant_copy_rejects_a_different_plan_checkpoint():
    allocation, _source, store, checkpoints, run = _copy_executor_fixture()
    from app.legacy_grant_copy import _checkpoint_key, _plan_fingerprint

    key = _checkpoint_key(allocation)
    checkpoints.states[key] = {
        "version": 1,
        "status": "planned",
        "plan_fingerprint": "f" * 64,
    }
    with pytest.raises(RuntimeError, match="different legacy mapping plan"):
        run()
    assert store.put_calls == 0
    assert allocation.target_blob_key not in store.objects


def test_legacy_grant_copy_requires_exclusive_checkpoint_lease():
    allocation, _source, store, checkpoints, run = _copy_executor_fixture()
    from app.legacy_grant_copy import LegacyGrantCopyBusy, _checkpoint_key

    checkpoints.leases[_checkpoint_key(allocation)] = "another-worker-token"
    with pytest.raises(LegacyGrantCopyBusy, match="holds the legacy grant object-copy lease"):
        run()
    assert store.put_calls == 0



def test_legacy_mapping_requires_source_envelope_metadata_for_every_document():
    data = _fixture()
    for field in ("wrapped_dek_b64", "dek_nonce_b64", "pdf_nonce_b64"):
        broken = deepcopy(data)
        broken["documents"][0].pop(field)
        with pytest.raises(LegacyGrantMappingError, match=f"documents.{field}"):
            _plan(broken)


def test_storage_preflight_records_exact_clone_source_and_target_pair():
    plan = _plan(_fixture())
    result = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={"documents/doc-1.enc": 2064},
        current_managed_bytes=10_000,
    )
    clone = next(item for item in plan.allocations if item.requires_reencryption)
    assert result.clone_source_target_pairs == ((clone.source_blob_key, clone.target_blob_key),)


def test_legacy_grant_copy_refuses_preflight_for_a_different_object_pair():
    from dataclasses import replace

    allocation, _source, store, checkpoints, run = _copy_executor_fixture()
    plan = _plan(_fixture())
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={allocation.source_blob_key: allocation.file_size_bytes + 16},
        current_managed_bytes=10_000,
    )
    wrong = replace(preflight, clone_source_target_pairs=())
    from app.legacy_grant_copy import copy_legacy_grant_object

    with pytest.raises(RuntimeError, match="exact source/target object pair"):
        copy_legacy_grant_object(
            allocation=allocation,
            preflight=wrong,
            source_store=store,
            target_store=store,
            checkpoints=checkpoints,
            master_key=b"\x42" * 32,
            page_count_verifier=lambda _pdf: allocation.page_count,
        )
    assert store.put_calls == 0


def test_legacy_grant_copy_many_processes_allocations_sequentially():
    from app.legacy_grant_copy import copy_legacy_grant_objects

    allocation, source, store, checkpoints, _run = _copy_executor_fixture()
    plan = _plan(_fixture())
    # Use the same verified envelope metadata for the deterministic Bob clone.
    from dataclasses import replace
    from app.crypto import encrypt_pdf_envelope

    plaintext = b"P" * allocation.file_size_bytes
    env = encrypt_pdf_envelope(plaintext, b"\x42" * 32, allocation.legacy_document_id)
    plan = replace(
        plan,
        allocations=tuple(
            replace(
                item,
                file_size_bytes=allocation.file_size_bytes,
                plaintext_sha256=env.plaintext_sha256,
                wrapped_dek_b64=env.wrapped_dek_b64,
                dek_nonce_b64=env.dek_nonce_b64,
                pdf_nonce_b64=env.pdf_nonce_b64,
            ) if item.source_blob_key == allocation.source_blob_key else item
            for item in plan.allocations
        ),
    )
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={allocation.source_blob_key: allocation.file_size_bytes + 16},
        current_managed_bytes=10_000,
    )
    store.objects[allocation.source_blob_key] = env.ciphertext
    results = copy_legacy_grant_objects(
        plan=plan,
        preflight=preflight,
        source_store=store,
        target_store=store,
        checkpoints=checkpoints,
        master_key=b"\x42" * 32,
        page_count_verifier=lambda _pdf: allocation.page_count,
    )
    assert [item.status for item in results] == ["source_retained_and_verified", "copied_and_verified"]
    assert store.objects[allocation.source_blob_key] == env.ciphertext
    assert allocation.target_blob_key in store.objects
    assert store.put_calls == 1





def test_legacy_grant_copy_verifies_the_retained_source_object_before_skipping_copy():
    from dataclasses import replace
    from app.legacy_grant_copy import copy_legacy_grant_object

    allocation, source, store, checkpoints, _run = _copy_executor_fixture()
    plan = _plan(_fixture())
    keeper = next(item for item in plan.allocations if not item.requires_reencryption)
    keeper = replace(
        keeper,
        plaintext_sha256=allocation.plaintext_sha256,
        wrapped_dek_b64=allocation.wrapped_dek_b64,
        dek_nonce_b64=allocation.dek_nonce_b64,
        pdf_nonce_b64=allocation.pdf_nonce_b64,
    )
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={keeper.source_blob_key: keeper.file_size_bytes + 16},
        current_managed_bytes=10_000,
    )

    result = copy_legacy_grant_object(
        allocation=keeper,
        preflight=preflight,
        source_store=store,
        target_store=store,
        checkpoints=checkpoints,
        master_key=b"\x42" * 32,
        page_count_verifier=lambda _pdf: keeper.page_count,
    )
    assert result.status == "source_retained_and_verified"
    assert result.target_blob_key == keeper.source_blob_key
    assert store.objects[keeper.source_blob_key] == source.ciphertext
    assert store.put_calls == 0


def test_legacy_grant_copy_rejects_corrupt_retained_source_plaintext_hash():
    from dataclasses import replace
    from app.legacy_grant_copy import copy_legacy_grant_object, LegacyGrantCopyError

    allocation, _source, store, checkpoints, _run = _copy_executor_fixture()
    plan = _plan(_fixture())
    keeper = next(item for item in plan.allocations if not item.requires_reencryption)
    keeper = replace(
        keeper,
        plaintext_sha256="f" * 64,
        wrapped_dek_b64=allocation.wrapped_dek_b64,
        dek_nonce_b64=allocation.dek_nonce_b64,
        pdf_nonce_b64=allocation.pdf_nonce_b64,
    )
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={keeper.source_blob_key: keeper.file_size_bytes + 16},
        current_managed_bytes=10_000,
    )
    with pytest.raises(LegacyGrantCopyError, match="Source PDF plaintext hash"):
        copy_legacy_grant_object(
            allocation=keeper,
            preflight=preflight,
            source_store=store,
            target_store=store,
            checkpoints=checkpoints,
            master_key=b"\x42" * 32,
            page_count_verifier=lambda _pdf: keeper.page_count,
        )
    assert store.put_calls == 0




def _plan_with_copy_fixture_metadata(allocation):
    from dataclasses import replace
    plan = _plan(_fixture())
    return replace(
        plan,
        allocations=tuple(
            replace(
                item,
                plaintext_sha256=allocation.plaintext_sha256,
                wrapped_dek_b64=allocation.wrapped_dek_b64,
                dek_nonce_b64=allocation.dek_nonce_b64,
                pdf_nonce_b64=allocation.pdf_nonce_b64,
            )
            for item in plan.allocations
        ),
    )

def test_legacy_grant_copy_uses_durable_sqlalchemy_checkpoint_store(tmp_path):
    from sqlalchemy import create_engine
    from sqlalchemy.orm import sessionmaker

    from app.legacy_grant_copy import SqlAlchemyLegacyGrantCopyCheckpointStore, copy_legacy_grant_object
    from app.models import LegacyGrantCopyCheckpoint

    allocation, source, store, _memory_checkpoints, _run = _copy_executor_fixture()
    engine = create_engine(f"sqlite:///{tmp_path / 'copy-object-integration.db'}")
    LegacyGrantCopyCheckpoint.__table__.create(engine)
    factory = sessionmaker(bind=engine, expire_on_commit=False)
    checkpoints = SqlAlchemyLegacyGrantCopyCheckpointStore(factory)

    def run():
        return copy_legacy_grant_object(
            allocation=allocation,
            preflight=build_legacy_grant_storage_preflight(
                plan=_plan_with_copy_fixture_metadata(allocation),
                source_object_sizes={allocation.source_blob_key: allocation.file_size_bytes + 16},
                current_managed_bytes=10_000,
                reserved_headroom_bytes=1_000,
                max_managed_bytes=20_000,
            ),
            source_store=store,
            target_store=store,
            checkpoints=checkpoints,
            master_key=b"\x42" * 32,
            page_count_verifier=lambda _pdf: allocation.page_count,
        )

    try:
        first = run()
        assert first.status == "copied_and_verified"
        assert store.objects[allocation.source_blob_key] == source.ciphertext
        assert allocation.target_blob_key in store.objects
        second = run()
        assert second.status == "already_verified"
        assert store.put_calls == 1
    finally:
        with factory.begin() as session:
            from sqlalchemy import delete
            session.execute(delete(LegacyGrantCopyCheckpoint))
        engine.dispose()


def test_legacy_copy_page_count_verifier_uses_the_isolated_renderer(monkeypatch):
    import asyncio
    from types import SimpleNamespace

    from app import renderer
    from app.legacy_grant_copy import build_resource_limited_page_count_verifier

    calls = []
    async def fake_inspect(pdf_bytes, settings):
        calls.append((pdf_bytes, settings))
        return 3

    monkeypatch.setattr(renderer, "inspect_pdf_page_count", fake_inspect)
    settings = SimpleNamespace(MAX_PDF_UPLOAD_BYTES=20_971_520, MAX_PDF_PAGES=100)
    verifier = build_resource_limited_page_count_verifier(settings)
    assert verifier(b"%PDF-test") == 3
    assert calls == [(b"%PDF-test", settings)]

    async def check_running_loop_rejected():
        with pytest.raises(RuntimeError, match="outside an active event loop"):
            verifier(b"%PDF-test")

    asyncio.run(check_running_loop_rejected())


def test_legacy_copy_page_count_verifier_rejects_limits_above_migration_bounds():
    from types import SimpleNamespace

    from app.legacy_grant_copy import LegacyGrantCopyError, build_resource_limited_page_count_verifier

    too_large = SimpleNamespace(MAX_PDF_UPLOAD_BYTES=20_971_521, MAX_PDF_PAGES=100)
    with pytest.raises(LegacyGrantCopyError, match="20 MiB"):
        build_resource_limited_page_count_verifier(too_large)

    too_many_pages = SimpleNamespace(MAX_PDF_UPLOAD_BYTES=20_971_520, MAX_PDF_PAGES=101)
    with pytest.raises(LegacyGrantCopyError, match="100-page"):
        build_resource_limited_page_count_verifier(too_many_pages)


@pytest.mark.parametrize("field", ["wrapped_dek_b64", "dek_nonce_b64", "pdf_nonce_b64"])
def test_legacy_copy_checkpoint_fingerprint_binds_source_envelope_metadata(field):
    from dataclasses import replace
    from app.legacy_grant_copy import _plan_fingerprint

    allocation, _source, _store, _checkpoints, _run = _copy_executor_fixture()
    original = _plan_fingerprint(allocation)
    changed_value = getattr(allocation, field) + "changed"
    changed = replace(allocation, **{field: changed_value})
    assert _plan_fingerprint(changed) != original


@pytest.mark.parametrize(
    ("target_document_id", "target_blob_key", "message"),
    [
        ("some-other-document", "documents/legacy.enc", "keeper allocation must preserve its original document identity"),
        (None, "documents/other.enc", "keeper allocation must preserve its original encrypted object key"),
    ],
)
def test_legacy_copy_rejects_keeper_identity_drift_before_object_write(
    target_document_id, target_blob_key, message
):
    from dataclasses import replace
    from app.legacy_grant_copy import LegacyGrantCopyError, copy_legacy_grant_object

    allocation, _source, store, checkpoints, _run = _copy_executor_fixture()
    plan = _plan_with_copy_fixture_metadata(allocation)
    keeper = next(item for item in plan.allocations if not item.requires_reencryption)
    malformed = replace(
        keeper,
        target_document_id=target_document_id or keeper.legacy_document_id,
        target_blob_key=target_blob_key,
    )
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={keeper.source_blob_key: keeper.file_size_bytes + 16},
        current_managed_bytes=10_000,
        reserved_headroom_bytes=1_000,
        max_managed_bytes=20_000,
    )
    with pytest.raises(LegacyGrantCopyError, match=message):
        copy_legacy_grant_object(
            allocation=malformed,
            preflight=preflight,
            source_store=store,
            target_store=store,
            checkpoints=checkpoints,
            master_key=b"\x42" * 32,
            page_count_verifier=lambda _pdf: keeper.page_count,
        )
    assert store.put_calls == 0


@pytest.mark.parametrize(
    ("field", "replacement"),
    [
        ("projected_managed_bytes", 0),
        ("remaining_bytes_after_headroom", -1),
        ("clone_object_count", 99),
        ("additional_object_bytes", -1),
    ],
)
def test_copy_rejects_inconsistent_storage_preflight_before_object_write(field, replacement):
    from dataclasses import replace
    from app.legacy_grant_copy import LegacyGrantCopyError, copy_legacy_grant_object

    allocation, _source, store, checkpoints, _run = _copy_executor_fixture()
    plan = _plan_with_copy_fixture_metadata(allocation)
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={allocation.source_blob_key: allocation.file_size_bytes + 16},
        current_managed_bytes=10_000,
        reserved_headroom_bytes=1_000,
        max_managed_bytes=20_000,
    )
    malformed = replace(preflight, **{field: replacement})
    with pytest.raises(LegacyGrantCopyError, match="preflight"):
        copy_legacy_grant_object(
            allocation=allocation,
            preflight=malformed,
            source_store=store,
            target_store=store,
            checkpoints=checkpoints,
            master_key=b"\x42" * 32,
            page_count_verifier=lambda _pdf: allocation.page_count,
        )
    assert store.put_calls == 0


def test_copy_preflight_rejects_overlong_source_inventory_key():
    from dataclasses import replace
    from app.legacy_grant_copy import LegacyGrantCopyError, _validate_storage_preflight

    allocation, _source, _store, _checkpoints, _run = _copy_executor_fixture()
    preflight = build_legacy_grant_storage_preflight(
        plan=_plan(_fixture()),
        source_object_sizes={allocation.source_blob_key: allocation.file_size_bytes + 16},
        current_managed_bytes=10_000,
    )
    malformed = replace(preflight, source_blob_keys=("x" * 256,))
    with pytest.raises(LegacyGrantCopyError, match="preflight"):
        _validate_storage_preflight(malformed)



def _legacy_copy_quota_database(tmp_path):
    from sqlalchemy import create_engine
    from sqlalchemy.orm import sessionmaker
    from app.models import StorageQuotaLock

    engine = create_engine(f"sqlite:///{tmp_path / 'legacy-copy-quota.db'}")
    StorageQuotaLock.__table__.create(engine)
    return engine, sessionmaker(bind=engine, expire_on_commit=False)


def test_legacy_copy_quota_wrapper_accounts_new_objects_once_across_retry(tmp_path):
    from app.legacy_grant_copy import copy_legacy_grant_objects_with_quota
    from app.models import StorageQuotaLock

    allocation, _source, store, checkpoints, _run = _copy_executor_fixture()
    plan = _plan_with_copy_fixture_metadata(allocation)
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={allocation.source_blob_key: allocation.file_size_bytes + 16},
        current_managed_bytes=10_000,
        reserved_headroom_bytes=1_000,
        max_managed_bytes=20_000,
    )
    engine, factory = _legacy_copy_quota_database(tmp_path)
    try:
        with factory() as db:
            first = copy_legacy_grant_objects_with_quota(
                db=db, plan=plan, preflight=preflight,
                source_store=store, target_store=store, checkpoints=checkpoints,
                master_key=b"B" * 32,
                page_count_verifier=lambda _pdf: allocation.page_count,
                max_managed_bytes=20_000,
            )
            assert any(item.status == "copied_and_verified" for item in first)
            expected_bytes = sum(len(value) for value in store.objects.values())
            quota = db.get(StorageQuotaLock, 1)
            assert quota is not None and quota.managed_bytes == expected_bytes

        with factory() as db:
            second = copy_legacy_grant_objects_with_quota(
                db=db, plan=plan, preflight=preflight,
                source_store=store, target_store=store, checkpoints=checkpoints,
                master_key=b"B" * 32,
                page_count_verifier=lambda _pdf: allocation.page_count,
                max_managed_bytes=20_000,
            )
            assert any(item.status == "already_verified" for item in second)
            quota = db.get(StorageQuotaLock, 1)
            assert quota is not None and quota.managed_bytes == expected_bytes
    finally:
        engine.dispose()


def test_legacy_copy_quota_wrapper_rejects_over_limit_before_any_put(tmp_path):
    from app.legacy_grant_copy import copy_legacy_grant_objects_with_quota
    from app.models import StorageQuotaLock
    from app.source_blob_cleanup import StorageQuotaExceeded

    allocation, _source, store, checkpoints, _run = _copy_executor_fixture()
    plan = _plan_with_copy_fixture_metadata(allocation)
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={allocation.source_blob_key: allocation.file_size_bytes + 16},
        current_managed_bytes=10_000,
        max_managed_bytes=20_000,
    )
    source_bytes = len(store.objects[allocation.source_blob_key])
    max_bytes = source_bytes + allocation.file_size_bytes + 16 - 1
    engine, factory = _legacy_copy_quota_database(tmp_path)
    try:
        with factory() as db:
            with pytest.raises(StorageQuotaExceeded):
                copy_legacy_grant_objects_with_quota(
                    db=db, plan=plan, preflight=preflight,
                    source_store=store, target_store=store, checkpoints=checkpoints,
                    master_key=b"B" * 32,
                    page_count_verifier=lambda _pdf: allocation.page_count,
                    max_managed_bytes=max_bytes,
                )
        assert store.put_calls == 0
        assert allocation.target_blob_key not in store.objects
        with factory() as db:
            quota = db.get(StorageQuotaLock, 1)
            assert quota is not None
            assert quota.managed_bytes == source_bytes
            assert quota.last_reconciled_at is not None
    finally:
        engine.dispose()


def test_legacy_copy_quota_wrapper_reconciles_after_put_response_loss(tmp_path):
    from app.legacy_grant_copy import copy_legacy_grant_objects_with_quota
    from app.models import StorageQuotaLock

    allocation, _source, store, checkpoints, _run = _copy_executor_fixture()
    plan = _plan_with_copy_fixture_metadata(allocation)
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={allocation.source_blob_key: allocation.file_size_bytes + 16},
        current_managed_bytes=10_000,
        max_managed_bytes=20_000,
    )
    store.raise_after_put_once = True
    engine, factory = _legacy_copy_quota_database(tmp_path)
    try:
        with factory() as db:
            with pytest.raises(RuntimeError, match="simulated lost PUT response"):
                copy_legacy_grant_objects_with_quota(
                    db=db, plan=plan, preflight=preflight,
                    source_store=store, target_store=store, checkpoints=checkpoints,
                    master_key=b"B" * 32,
                    page_count_verifier=lambda _pdf: allocation.page_count,
                    max_managed_bytes=20_000,
                )
        with factory() as db:
            quota = db.get(StorageQuotaLock, 1)
            assert quota is not None and quota.last_reconciled_at is None
        with factory() as db:
            resumed = copy_legacy_grant_objects_with_quota(
                db=db, plan=plan, preflight=preflight,
                source_store=store, target_store=store, checkpoints=checkpoints,
                master_key=b"B" * 32,
                page_count_verifier=lambda _pdf: allocation.page_count,
                max_managed_bytes=20_000,
            )
            assert any(item.status == "resumed_and_verified" for item in resumed)
            quota = db.get(StorageQuotaLock, 1)
            assert quota is not None
            assert quota.managed_bytes == sum(len(value) for value in store.objects.values())
            assert quota.last_reconciled_at is not None
        assert store.put_calls == 1
    finally:
        engine.dispose()


def test_legacy_copy_quota_wrapper_rejects_runtime_cap_above_preflight_before_any_io(tmp_path):
    from app.legacy_grant_copy import (
        LegacyGrantCopyError,
        copy_legacy_grant_objects_with_quota,
    )
    from app.models import StorageQuotaLock

    allocation, _source, store, checkpoints, _run = _copy_executor_fixture()
    plan = _plan_with_copy_fixture_metadata(allocation)
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={allocation.source_blob_key: allocation.file_size_bytes + 16},
        current_managed_bytes=10_000,
        max_managed_bytes=20_000,
    )
    engine, factory = _legacy_copy_quota_database(tmp_path)
    try:
        with factory() as db:
            with pytest.raises(LegacyGrantCopyError, match="no greater than the validated preflight cap"):
                copy_legacy_grant_objects_with_quota(
                    db=db, plan=plan, preflight=preflight,
                    source_store=store, target_store=store, checkpoints=checkpoints,
                    master_key=b"B" * 32,
                    page_count_verifier=lambda _pdf: allocation.page_count,
                    max_managed_bytes=20_001,
                )
        assert store.put_calls == 0
        assert allocation.target_blob_key not in store.objects
        with factory() as db:
            assert db.get(StorageQuotaLock, 1) is None
    finally:
        engine.dispose()


def test_legacy_copy_quota_wrapper_refuses_caller_owned_transaction(tmp_path):
    from datetime import datetime, timezone

    from app.legacy_grant_copy import LegacyGrantCopyError, copy_legacy_grant_objects_with_quota
    from app.models import StorageQuotaLock

    allocation, _source, store, checkpoints, _run = _copy_executor_fixture()
    plan = _plan_with_copy_fixture_metadata(allocation)
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={allocation.source_blob_key: allocation.file_size_bytes + 16},
        current_managed_bytes=10_000,
        max_managed_bytes=20_000,
    )
    engine, factory = _legacy_copy_quota_database(tmp_path)
    try:
        with factory() as db:
            caller_row = StorageQuotaLock(
                id=1,
                managed_bytes=123,
                last_reconciled_at=None,
                updated_at=datetime.now(timezone.utc),
            )
            db.add(caller_row)
            with pytest.raises(LegacyGrantCopyError, match="clean SQLAlchemy Session"):
                copy_legacy_grant_objects_with_quota(
                    db=db, plan=plan, preflight=preflight,
                    source_store=store, target_store=store, checkpoints=checkpoints,
                    master_key=b"B" * 32,
                    page_count_verifier=lambda _pdf: allocation.page_count,
                    max_managed_bytes=20_000,
                )
            assert db.in_transaction()
            assert caller_row in db.new
            db.rollback()

        assert store.put_calls == 0
        assert allocation.target_blob_key not in store.objects
        with factory() as db:
            assert db.get(StorageQuotaLock, 1) is None
    finally:
        engine.dispose()

def test_quota_batch_retry_resumes_after_later_clone_failure_with_durable_checkpoints(tmp_path):
    from dataclasses import replace

    from sqlalchemy import create_engine
    from sqlalchemy.orm import sessionmaker

    from app.legacy_grant_copy import (
        LegacyGrantCopyError,
        SqlAlchemyLegacyGrantCopyCheckpointStore,
        copy_legacy_grant_objects_with_quota,
        _checkpoint_key,
    )
    from app.models import LegacyGrantCopyCheckpoint, StorageQuotaLock

    allocation, source, store, _memory_checkpoints, _run = _copy_executor_fixture()
    data = _fixture()
    data["recipient_grants"].append({
        "id": "grant-charlie",
        "document_id": "doc-1",
        "recipient_label": "Charlie",
        "is_revoked": False,
        "revoked_at": None,
        "created_at": "2026-03-01T00:00:00Z",
    })
    raw_plan = _plan(data)
    plan = replace(
        raw_plan,
        allocations=tuple(
            replace(
                item,
                plaintext_sha256=allocation.plaintext_sha256,
                wrapped_dek_b64=allocation.wrapped_dek_b64,
                dek_nonce_b64=allocation.dek_nonce_b64,
                pdf_nonce_b64=allocation.pdf_nonce_b64,
            )
            for item in raw_plan.allocations
        ),
    )
    assert [item.legacy_grant_id for item in plan.allocations] == [
        "grant-alice", "grant-bob", "grant-charlie"
    ]
    bob = next(item for item in plan.allocations if item.legacy_grant_id == "grant-bob")
    charlie = next(item for item in plan.allocations if item.legacy_grant_id == "grant-charlie")
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={allocation.source_blob_key: allocation.file_size_bytes + 16},
        current_managed_bytes=10_000,
        reserved_headroom_bytes=1_000,
        max_managed_bytes=20_000,
    )
    engine, factory = _legacy_copy_quota_database(tmp_path)
    # SQLite allows only one writer per database file. The quota wrapper keeps
    # its quota-row write transaction open while the independently durable
    # checkpoint adapter commits lease/state transitions, so isolate those two
    # SQLite test stores. The checkpoint adapter's configured database path
    # is exercised separately by test_checkpoint_store_runs_against_the_configured_ci_database.
    checkpoint_engine = create_engine(
        f"sqlite:///{tmp_path / 'legacy-copy-durable-checkpoints.db'}"
    )
    LegacyGrantCopyCheckpoint.__table__.create(checkpoint_engine)
    checkpoint_factory = sessionmaker(bind=checkpoint_engine, expire_on_commit=False)

    def new_checkpoint_store():
        # Reconstruct the adapter before retry to model a worker/process restart.
        return SqlAlchemyLegacyGrantCopyCheckpointStore(checkpoint_factory)

    checkpoints = new_checkpoint_store()
    verifier_calls = 0

    def fail_once_on_second_clone_source(_pdf):
        nonlocal verifier_calls
        verifier_calls += 1
        # Keeper source (1), Bob source (2), Bob target read-back (3),
        # then fail Charlie's source verification after Bob is fully checkpointed.
        if verifier_calls == 4:
            raise RuntimeError("simulated later-clone verification failure")
        return allocation.page_count

    try:
        with factory() as db:
            with pytest.raises(
                LegacyGrantCopyError,
                match="Source PDF page-count verification failed",
            ) as failure:
                copy_legacy_grant_objects_with_quota(
                    db=db, plan=plan, preflight=preflight,
                    source_store=store, target_store=store, checkpoints=checkpoints,
                    master_key=b"B" * 32,
                    page_count_verifier=fail_once_on_second_clone_source,
                    max_managed_bytes=20_000,
                )
            assert isinstance(failure.value.__cause__, RuntimeError)
            assert "simulated later-clone verification failure" in str(failure.value.__cause__)

        with checkpoint_factory() as db:
            bob_state = db.get(LegacyGrantCopyCheckpoint, _checkpoint_key(bob))
            charlie_state = db.get(LegacyGrantCopyCheckpoint, _checkpoint_key(charlie))
            assert bob_state is not None and bob_state.status == "complete"
            assert charlie_state is not None and charlie_state.status == "planned"
            assert bob_state.lease_token is None and charlie_state.lease_token is None
        assert bob.target_blob_key in store.objects
        assert charlie.target_blob_key not in store.objects
        assert store.objects[allocation.source_blob_key] == source.ciphertext
        assert store.put_calls == 1

        with factory() as db:
            quota = db.get(StorageQuotaLock, 1)
            assert quota is not None and quota.last_reconciled_at is None

        checkpoints = new_checkpoint_store()
        with factory() as db:
            resumed = copy_legacy_grant_objects_with_quota(
                db=db, plan=plan, preflight=preflight,
                source_store=store, target_store=store, checkpoints=checkpoints,
                master_key=b"B" * 32,
                page_count_verifier=lambda _pdf: allocation.page_count,
                max_managed_bytes=20_000,
            )
            assert [item.status for item in resumed] == [
                "source_retained_and_verified",
                "already_verified",
                "copied_and_verified",
            ]
            quota = db.get(StorageQuotaLock, 1)
            assert quota is not None
            assert quota.last_reconciled_at is not None
            assert quota.managed_bytes == sum(len(value) for value in store.objects.values())

        assert store.objects[allocation.source_blob_key] == source.ciphertext
        assert bob.target_blob_key in store.objects
        assert charlie.target_blob_key in store.objects
        with checkpoint_factory() as db:
            bob_state = db.get(LegacyGrantCopyCheckpoint, _checkpoint_key(bob))
            charlie_state = db.get(LegacyGrantCopyCheckpoint, _checkpoint_key(charlie))
            assert bob_state is not None and bob_state.status == "complete"
            assert charlie_state is not None and charlie_state.status == "complete"
            assert bob_state.lease_token is None and charlie_state.lease_token is None
            assert bob_state.attempt_count == 2
            assert charlie_state.attempt_count == 2
        assert store.put_calls == 2
    finally:
        checkpoint_engine.dispose()
        engine.dispose()


def _run_compensation_fixture(tmp_path):
    from datetime import datetime, timezone

    from sqlalchemy import create_engine
    from sqlalchemy.orm import sessionmaker

    from app.database import Base
    from app.legacy_grant_copy import (
        SqlAlchemyLegacyGrantCopyCheckpointStore,
        copy_legacy_grant_objects,
    )
    from app.models import LegacyGrantCopyCheckpoint, StorageQuotaLock

    allocation, source, store, _memory_checkpoints, _run = _copy_executor_fixture()
    plan = _plan_with_copy_fixture_metadata(allocation)
    preflight = build_legacy_grant_storage_preflight(
        plan=plan,
        source_object_sizes={allocation.source_blob_key: len(source.ciphertext)},
        current_managed_bytes=10_000,
        reserved_headroom_bytes=1_000,
        max_managed_bytes=20_000,
    )
    store.delete_encrypted_blob = lambda key: store.objects.pop(key, None)

    engine = create_engine(f"sqlite:///{tmp_path / 'legacy-compensation-db.sqlite'}")
    Base.metadata.create_all(engine)
    factory = sessionmaker(bind=engine, expire_on_commit=False)
    with factory() as db:
        db.add(StorageQuotaLock(
            id=1,
            managed_bytes=sum(len(value) for value in store.objects.values()),
            last_reconciled_at=datetime.now(timezone.utc),
            updated_at=datetime.now(timezone.utc),
        ))
        db.commit()

    checkpoint_engine = create_engine(f"sqlite:///{tmp_path / 'legacy-compensation-checkpoints.sqlite'}")
    LegacyGrantCopyCheckpoint.__table__.create(checkpoint_engine)
    checkpoint_factory = sessionmaker(bind=checkpoint_engine, expire_on_commit=False)
    checkpoints = SqlAlchemyLegacyGrantCopyCheckpointStore(checkpoint_factory)
    copy_results = copy_legacy_grant_objects(
        plan=plan,
        preflight=preflight,
        source_store=store,
        target_store=store,
        checkpoints=checkpoints,
        master_key=b"B" * 32,
        page_count_verifier=lambda _pdf: allocation.page_count,
    )
    return allocation, source, store, plan, preflight, copy_results, checkpoints, engine, factory, checkpoint_engine, checkpoint_factory


def test_checkpoint_store_detects_the_database_of_the_caller_session(tmp_path):
    import sqlalchemy as sa
    from sqlalchemy.orm import sessionmaker

    from app.legacy_grant_copy import SqlAlchemyLegacyGrantCopyCheckpointStore

    shared_path = tmp_path / "shared-checkpoints.sqlite"
    other_path = tmp_path / "other-database.sqlite"
    store_engine = sa.create_engine(f"sqlite:///{shared_path}")
    same_database_engine = sa.create_engine(f"sqlite:///{shared_path}")
    other_database_engine = sa.create_engine(f"sqlite:///{other_path}")
    checkpoints = SqlAlchemyLegacyGrantCopyCheckpointStore(
        sessionmaker(bind=store_engine, expire_on_commit=False)
    )
    try:
        with sessionmaker(bind=store_engine)() as same_engine_session:
            assert checkpoints.shares_database(same_engine_session) is True
        with sessionmaker(bind=same_database_engine)() as same_file_session:
            assert checkpoints.shares_database(same_file_session) is True
        with sessionmaker(bind=other_database_engine)() as separate_session:
            assert checkpoints.shares_database(separate_session) is False
    finally:
        other_database_engine.dispose()
        same_database_engine.dispose()
        store_engine.dispose()


def test_compensation_deletes_only_new_verified_clone_and_keeps_source_and_audit(tmp_path):
    from sqlalchemy import select

    from app.legacy_grant_copy import (
        LegacyGrantCopyError,
        compensate_uncommitted_legacy_grant_objects,
    )
    from app.models import LegacyGrantCopyCheckpoint, StorageQuotaLock

    (
        allocation, source, store, plan, preflight, copy_results, checkpoints,
        engine, factory, checkpoint_engine, checkpoint_factory,
    ) = _run_compensation_fixture(tmp_path)
    try:
        assert allocation.target_blob_key in store.objects
        assert store.objects[allocation.source_blob_key] == source.ciphertext

        with factory() as db:
            result = compensate_uncommitted_legacy_grant_objects(
                db=db,
                plan=plan,
                preflight=preflight,
                copy_results=copy_results,
                source_store=store,
                target_store=store,
                checkpoints=checkpoints,
                master_key=b"B" * 32,
                page_count_verifier=lambda _pdf: allocation.page_count,
            )
            assert result.deleted_object_keys == (allocation.target_blob_key,)
            assert result.already_absent_object_keys == ()
            assert len(result.skipped_preexisting_object_keys) == 1

        assert allocation.target_blob_key not in store.objects
        assert store.objects[allocation.source_blob_key] == source.ciphertext
        with checkpoint_factory() as db:
            checkpoint = db.scalar(select(LegacyGrantCopyCheckpoint))
            assert checkpoint.status == "compensated"
            assert checkpoint.target_ciphertext_sha256 == next(
                value.target_ciphertext_sha256 for value in copy_results
                if value.legacy_grant_id == allocation.legacy_grant_id
            )
            assert checkpoint.target_wrapped_dek_b64 is not None
        with factory() as db:
            quota = db.get(StorageQuotaLock, 1)
            assert quota is not None and quota.last_reconciled_at is None

        # A retry after compensation is idempotent; the durable state prevents
        # the same mapping identity from re-uploading the deleted clone.
        with factory() as db:
            retry = compensate_uncommitted_legacy_grant_objects(
                db=db,
                plan=plan,
                preflight=preflight,
                copy_results=copy_results,
                source_store=store,
                target_store=store,
                checkpoints=checkpoints,
                master_key=b"B" * 32,
                page_count_verifier=lambda _pdf: allocation.page_count,
            )
            assert retry.deleted_object_keys == ()
            assert retry.already_absent_object_keys == (allocation.target_blob_key,)
        from app.legacy_grant_copy import copy_legacy_grant_object
        clone = next(item for item in plan.allocations if item.requires_reencryption)
        with pytest.raises(LegacyGrantCopyError, match="already compensated"):
            copy_legacy_grant_object(
                allocation=clone,
                preflight=preflight,
                source_store=store,
                target_store=store,
                checkpoints=checkpoints,
                master_key=b"B" * 32,
                page_count_verifier=lambda _pdf: allocation.page_count,
            )
    finally:
        engine.dispose()
        checkpoint_engine.dispose()


def test_compensation_refuses_target_referenced_by_a_document(tmp_path):
    from datetime import datetime, timezone

    import sqlalchemy as sa

    from app.models import LegacyGrantCopyCheckpoint
    from app.legacy_grant_copy import (
        LegacyGrantCopyError,
        compensate_uncommitted_legacy_grant_objects,
    )
    from app.models import Document

    (
        allocation, source, store, plan, preflight, copy_results, checkpoints,
        engine, factory, checkpoint_engine, checkpoint_factory,
    ) = _run_compensation_fixture(tmp_path)
    try:
        clone = next(item for item in plan.allocations if item.requires_reencryption)
        with factory() as db:
            db.add(Document(
                id=clone.target_document_id,
                folder_id=None,
                title="Target",
                recipient_label="Recipient",
                owner_note="",
                blob_key=clone.target_blob_key,
                wrapped_dek_b64=next(
                    item.target_wrapped_dek_b64 for item in copy_results
                    if item.legacy_grant_id == clone.legacy_grant_id
                ),
                dek_nonce_b64=next(
                    item.target_dek_nonce_b64 for item in copy_results
                    if item.legacy_grant_id == clone.legacy_grant_id
                ),
                pdf_nonce_b64=next(
                    item.target_pdf_nonce_b64 for item in copy_results
                    if item.legacy_grant_id == clone.legacy_grant_id
                ),
                file_size_bytes=clone.file_size_bytes,
                page_count=clone.page_count,
                plaintext_sha256=clone.plaintext_sha256,
                is_enabled=True,
                is_recipient_banned=False,
                created_at=datetime.now(timezone.utc),
            ))
            db.commit()

        with factory() as db:
            with pytest.raises(LegacyGrantCopyError, match="Document or provenance row"):
                compensate_uncommitted_legacy_grant_objects(
                    db=db,
                    plan=plan,
                    preflight=preflight,
                    copy_results=copy_results,
                    source_store=store,
                    target_store=store,
                    checkpoints=checkpoints,
                    master_key=b"B" * 32,
                    page_count_verifier=lambda _pdf: allocation.page_count,
                )
        assert clone.target_blob_key in store.objects
        assert store.objects[allocation.source_blob_key] == source.ciphertext
        with checkpoint_factory() as db:
            row = db.scalar(sa.select(LegacyGrantCopyCheckpoint))
            assert row.status == "complete"
    finally:
        engine.dispose()
        checkpoint_engine.dispose()


def test_compensation_recovers_when_delete_succeeds_but_response_is_lost(tmp_path):
    import sqlalchemy as sa

    from app.legacy_grant_copy import compensate_uncommitted_legacy_grant_objects
    from app.models import LegacyGrantCopyCheckpoint

    (
        allocation, source, store, plan, preflight, copy_results, checkpoints,
        engine, factory, checkpoint_engine, checkpoint_factory,
    ) = _run_compensation_fixture(tmp_path)
    try:
        original_delete = store.delete_encrypted_blob
        delete_state = {"fail_once": True}

        def delete_then_lose_response(key):
            original_delete(key)
            if delete_state["fail_once"]:
                delete_state["fail_once"] = False
                raise RuntimeError("simulated lost delete response")

        store.delete_encrypted_blob = delete_then_lose_response
        with factory() as db:
            with pytest.raises(RuntimeError, match="lost delete response"):
                compensate_uncommitted_legacy_grant_objects(
                    db=db,
                    plan=plan,
                    preflight=preflight,
                    copy_results=copy_results,
                    source_store=store,
                    target_store=store,
                    checkpoints=checkpoints,
                    master_key=b"B" * 32,
                    page_count_verifier=lambda _pdf: allocation.page_count,
                )
        assert allocation.target_blob_key not in store.objects
        assert store.objects[allocation.source_blob_key] == source.ciphertext
        with checkpoint_factory() as db:
            row = db.scalar(sa.select(LegacyGrantCopyCheckpoint))
            assert row.status == "complete"

        with factory() as db:
            retry = compensate_uncommitted_legacy_grant_objects(
                db=db,
                plan=plan,
                preflight=preflight,
                copy_results=copy_results,
                source_store=store,
                target_store=store,
                checkpoints=checkpoints,
                master_key=b"B" * 32,
                page_count_verifier=lambda _pdf: allocation.page_count,
            )
            assert retry.deleted_object_keys == ()
            assert retry.already_absent_object_keys == (allocation.target_blob_key,)
        with checkpoint_factory() as db:
            row = db.scalar(sa.select(LegacyGrantCopyCheckpoint))
            assert row.status == "compensated"
    finally:
        engine.dispose()
        checkpoint_engine.dispose()
