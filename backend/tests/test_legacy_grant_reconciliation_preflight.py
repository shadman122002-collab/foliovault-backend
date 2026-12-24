"""Tests for the pure read-only legacy reconciliation preflight manifest."""
from __future__ import annotations

from copy import deepcopy

import pytest

from app.legacy_grant_reconciliation import (
    LegacyGrantReconciliationPreflightError,
    build_legacy_grant_reconciliation_preflight,
)


def _snapshot():
    return {
        "documents": [{
            "id": "doc-1",
            "title": "Contract.pdf",
            "recipient_label": "Alice",
            "owner_note": "For review",
            "blob_key": "documents/doc-1.enc",
            "wrapped_dek_b64": "d3JhcHBlZC1kZWstZml4dHVyZQ==",
            "dek_nonce_b64": "ZGVrLW5vbmNl",
            "pdf_nonce_b64": "cGRmLW5vbmNl",
            "file_size_bytes": 2048,
            "page_count": 3,
            "plaintext_sha256": "a" * 64,
            "is_enabled": True,
            "created_at": "2026-01-01T00:00:00Z",
        }],
        "recipient_grants": [
            {
                "id": "grant-bob",
                "document_id": "doc-1",
                "recipient_label": "Bob",
                "is_revoked": False,
                "revoked_at": None,
                "created_at": "2026-01-01T00:00:00Z",
            },
            {
                "id": "grant-alice",
                "document_id": "doc-1",
                "recipient_label": "Alice",
                "is_revoked": False,
                "revoked_at": None,
                "created_at": "2026-02-01T00:00:00Z",
            },
        ],
        "activation_codes": [],
        "device_bindings": [],
        "auth_challenges": [],
        "used_request_nonces": [],
        "chat_conversations": [],
        "chat_moderation_states": [],
        "chat_message_requests": [],
        "chat_messages": [],
        "chat_reports": [],
        "renewal_requests": [],
        "access_events": [],
        "vault_notifications": [],
        "security_audit_events": [],
        # Preserved-only rows are hashed for exact pre/post comparison, never
        # added to the grant mapping plan or emitted in the report.
        "owner_credentials": [{
            "id": "owner-1",
            "version": 1,
            "password_hash": "$argon2id$redacted-fixture-hash",
            "mfa_secret_encrypted": "encrypted-fixture-secret",
            "mfa_enabled": True,
        }],
        "owner_sessions": [{
            "id": "owner-session-1",
            "credential_id": "owner-1",
            "token_hash": "e" * 64,
            "is_revoked": False,
            "expires_at": "2026-01-02T00:00:00Z",
        }],
        "owner_mfa_recovery_codes": [{
            "id": "owner-recovery-1",
            "owner_credential_id": "owner-1",
            "code_hash": "f" * 64,
            "used_at": None,
        }],
        "device_attestation_challenges": [{
            "id": "attestation-challenge-1",
            "activation_code_id": "activation-1",
            "challenge_hash": "7" * 64,
            "is_consumed": False,
            "expires_at": "2026-01-02T00:00:00Z",
        }],
        "global_device_bans": [{
            "id": "global-ban-1",
            "key_fingerprint": "9" * 64,
            "reason": "fixture",
            "banned_at": "2026-01-01T00:00:00Z",
            "unbanned_at": None,
        }],
    }


def _build(rows, **overrides):
    values = {
        "source_revision": "0005_device_access_expiry",
        "source_schema_sha256": "c" * 64,
        "source_rows": rows,
        "source_object_sizes": {"documents/doc-1.enc": 2064},
        "current_managed_bytes": 3064,
        "reserved_headroom_bytes": 1000,
        "max_managed_bytes": 10_000,
    }
    values.update(overrides)
    return build_legacy_grant_reconciliation_preflight(**values)


def test_manifest_is_deterministic_and_reports_exact_storage_and_row_counts():
    rows = _snapshot()
    original = deepcopy(rows)
    first = _build(rows)
    reversed_rows = {
        table: tuple(reversed(table_rows))
        for table, table_rows in rows.items()
    }
    second = _build(reversed_rows)

    assert first.manifest_sha256 == second.manifest_sha256
    assert first.source_snapshot_sha256 == second.source_snapshot_sha256
    assert first.mapping_plan_sha256 == second.mapping_plan_sha256
    assert first.object_inventory_sha256 == second.object_inventory_sha256
    assert first.allocation_count == 2
    assert first.keeper_count == 1
    assert first.clone_count == 1
    assert first.access_event_count == 0
    assert first.attributed_access_event_count == 0
    assert first.historical_unassigned_access_event_count == 0
    assert dict(first.table_row_counts)["documents"] == 1
    assert dict(first.table_row_counts)["recipient_grants"] == 2
    assert first.storage.source_object_count == 1
    assert first.storage.source_object_bytes == 2064
    assert first.storage.clone_object_count == 1
    assert first.storage.additional_object_bytes == 2064
    assert first.storage.current_managed_bytes == 3064
    assert first.storage.projected_managed_bytes == 5128
    assert first.storage.remaining_bytes_after_headroom == 3872
    redacted_repr = repr(first)
    assert "Contract.pdf" not in redacted_repr
    assert "For review" not in redacted_repr
    assert "documents/doc-1.enc" not in redacted_repr
    assert "$argon2id$redacted-fixture-hash" not in redacted_repr
    assert rows == original  # no input collection or row is mutated


def test_manifest_requires_explicit_keeper_when_document_label_is_ambiguous():
    rows = _snapshot()
    rows["recipient_grants"][0]["recipient_label"] = "Alice"
    with pytest.raises(
        LegacyGrantReconciliationPreflightError,
        match="explicit_keeper_grant_by_document",
    ):
        _build(rows)

    result = _build(
        rows,
        explicit_keeper_grant_by_document={"doc-1": "grant-bob"},
    )
    assert result.plan.keeper_grant_by_document == (("doc-1", "grant-bob"),)
    assert result.keeper_count == 1
    assert result.clone_count == 1


def test_manifest_requires_explicit_access_event_attribution_when_device_is_missing():
    rows = _snapshot()
    rows["recipient_grants"][0]["recipient_label"] = "Alice"
    rows["access_events"] = [{
        "id": "event-ambiguous",
        "document_id": "doc-1",
        "device_id": None,
        "recipient_label": "Alice",
    }]
    with pytest.raises(
        LegacyGrantReconciliationPreflightError,
        match="explicit_access_event_grant_by_event",
    ):
        _build(
            rows,
            explicit_keeper_grant_by_document={"doc-1": "grant-bob"},
        )

    result = _build(
        rows,
        explicit_keeper_grant_by_document={"doc-1": "grant-bob"},
        explicit_access_event_grant_by_event={"event-ambiguous": "grant-alice"},
    )
    assert result.access_event_count == 1
    assert result.attributed_access_event_count == 1
    assert result.historical_unassigned_access_event_count == 0
    assert result.plan.access_event_targets["event-ambiguous"] == next(
        item.target_document_id for item in result.plan.allocations
        if item.legacy_grant_id == "grant-alice"
    )


def test_manifest_preserves_document_scope_events_as_historical_unassigned():
    rows = _snapshot()
    rows["access_events"] = [{
        "id": "event-disabled",
        "document_id": "doc-1",
        "event_type": "document_disabled",
        "device_id": None,
        "recipient_label": "Alice",
    }]

    result = _build(rows)
    assert result.access_event_count == 1
    assert result.attributed_access_event_count == 0
    assert result.historical_unassigned_access_event_count == 1
    assert result.plan.access_event_targets["event-disabled"] is None


def test_manifest_refuses_missing_source_object_or_wrong_ciphertext_size():
    with pytest.raises(LegacyGrantReconciliationPreflightError, match="missing planned source"):
        _build(_snapshot(), source_object_sizes={"documents/doc-orphan.enc": 2064})

    with pytest.raises(LegacyGrantReconciliationPreflightError, match="plaintext size plus the AES-GCM tag"):
        _build(_snapshot(), source_object_sizes={"documents/doc-1.enc": 2048})


def test_manifest_refuses_storage_cap_or_headroom_overflow():
    with pytest.raises(LegacyGrantReconciliationPreflightError, match="managed-storage limit"):
        _build(
            _snapshot(),
            current_managed_bytes=9_000,
            reserved_headroom_bytes=1_000,
            max_managed_bytes=10_000,
        )


def test_manifest_refuses_unknown_tables_and_invalid_schema_hash():
    rows = _snapshot()
    rows["unreviewed_legacy_table"] = []
    with pytest.raises(LegacyGrantReconciliationPreflightError, match="Unrecognized source tables"):
        _build(rows)

    with pytest.raises(LegacyGrantReconciliationPreflightError, match="source_schema_sha256"):
        _build(_snapshot(), source_schema_sha256="not-a-sha256")


def test_manifest_object_inventory_hash_changes_when_an_unreferenced_object_is_present():
    rows = _snapshot()
    base = _build(rows)
    extended = _build(
        rows,
        source_object_sizes={
            "documents/doc-1.enc": 2064,
            "documents/retained-legacy-object.enc": 512,
        },
        current_managed_bytes=3576,
    )
    assert extended.object_inventory_sha256 != base.object_inventory_sha256
    assert extended.manifest_sha256 != base.manifest_sha256
    assert extended.storage.source_object_count == 1
    assert extended.storage.current_managed_bytes == 3576


def test_preserved_owner_and_device_security_rows_are_hashed_but_never_returned_raw():
    rows = _snapshot()
    base = _build(rows)
    changed = deepcopy(rows)
    changed["owner_credentials"][0]["password_hash"] = "$argon2id$changed-fixture-hash"
    changed["owner_sessions"][0]["token_hash"] = "9" * 64
    changed["owner_mfa_recovery_codes"][0]["code_hash"] = "8" * 64
    changed["device_attestation_challenges"][0]["challenge_hash"] = "7" * 64
    changed["global_device_bans"][0]["reason"] = "changed fixture reason"

    after = _build(changed)
    assert base.source_snapshot_sha256 != after.source_snapshot_sha256
    assert base.mapping_plan_sha256 == after.mapping_plan_sha256
    assert base.object_inventory_sha256 == after.object_inventory_sha256
    assert dict(base.preserved_table_row_counts) == {
        "owner_credentials": 1,
        "owner_sessions": 1,
        "owner_mfa_recovery_codes": 1,
        "device_attestation_challenges": 1,
        "global_device_bans": 1,
    }
    report = repr(base)
    for secretish_fixture in (
        "$argon2id$redacted-fixture-hash",
        "encrypted-fixture-secret",
        "e" * 64,
        "f" * 64,
        "7" * 64,
        "9" * 64,
    ):
        assert secretish_fixture not in report


def _schema_metadata():
    return {
        "documents": {
            "columns": [
                {"name": "id", "type": "VARCHAR(36)", "nullable": False},
                {"name": "blob_key", "type": "VARCHAR(255)", "nullable": False},
                {"name": "folder_id", "type": "VARCHAR(36)", "nullable": True, "default": None},
            ],
            "primary_key": ["id"],
            "unique_constraints": [],
            "foreign_keys": [{
                "name": "fk_documents_folder_id_folders",
                "columns": ["folder_id"],
                "referred_table": "folders",
                "referred_columns": ["id"],
                "ondelete": "SET NULL",
            }],
            "indexes": [{
                "name": "ix_documents_blob_key",
                "columns": ["blob_key"],
                "expressions": [],
                "unique": True,
                "where": None,
            }],
            "check_constraints": [{
                "name": "ck_documents_page_count",
                "sqltext": "page_count >= 1",
            }],
        },
        "folders": {
            "columns": [
                {"name": "id", "type": "VARCHAR(36)", "nullable": False},
                {"name": "name", "type": "VARCHAR(80)", "nullable": False},
            ],
            "primary_key": ["id"],
            "unique_constraints": [],
            "foreign_keys": [],
            "indexes": [{
                "name": "uq_folders_name_lower",
                "columns": [],
                "expressions": ["lower(name)"],
                "unique": True,
                "where": None,
            }],
            "check_constraints": [],
        },
        "owner_credentials": {
            "columns": [
                {"name": "id", "type": "VARCHAR(36)", "nullable": False},
                {"name": "password_hash", "type": "TEXT", "nullable": False},
            ],
            "primary_key": ["id"],
            "unique_constraints": [{"name": "uq_owner_credentials_version", "columns": ["id"]}],
            "foreign_keys": [],
            "indexes": [],
            "check_constraints": [],
        },
    }


def test_schema_metadata_fingerprint_is_deterministic_across_catalog_order():
    from app.legacy_grant_reconciliation import fingerprint_legacy_schema_metadata

    schema = _schema_metadata()
    first = fingerprint_legacy_schema_metadata(schema)
    reversed_schema = {
        table: {
            **metadata,
            "columns": list(reversed(metadata["columns"])),
            "unique_constraints": list(reversed(metadata["unique_constraints"])),
            "foreign_keys": list(reversed(metadata["foreign_keys"])),
            "indexes": list(reversed(metadata["indexes"])),
            "check_constraints": list(reversed(metadata["check_constraints"])),
        }
        for table, metadata in reversed(tuple(schema.items()))
    }
    assert fingerprint_legacy_schema_metadata(reversed_schema) == first


def test_schema_metadata_fingerprint_changes_for_nullable_fk_or_index_predicate():
    from copy import deepcopy

    from app.legacy_grant_reconciliation import fingerprint_legacy_schema_metadata

    schema = _schema_metadata()
    baseline = fingerprint_legacy_schema_metadata(schema)

    nullable_change = deepcopy(schema)
    nullable_change["documents"]["columns"][2]["nullable"] = False
    assert fingerprint_legacy_schema_metadata(nullable_change) != baseline

    foreign_key_change = deepcopy(schema)
    foreign_key_change["documents"]["foreign_keys"][0]["ondelete"] = "CASCADE"
    assert fingerprint_legacy_schema_metadata(foreign_key_change) != baseline

    index_change = deepcopy(schema)
    index_change["documents"]["indexes"][0]["where"] = "folder_id IS NOT NULL"
    assert fingerprint_legacy_schema_metadata(index_change) != baseline


def test_schema_metadata_fingerprint_rejects_incomplete_or_malformed_catalog_shapes():
    from copy import deepcopy

    from app.legacy_grant_reconciliation import (
        LegacyGrantReconciliationPreflightError,
        fingerprint_legacy_schema_metadata,
    )

    with pytest.raises(LegacyGrantReconciliationPreflightError, match="non-empty table-name"):
        fingerprint_legacy_schema_metadata({})

    incomplete = _schema_metadata()
    del incomplete["documents"]["foreign_keys"]
    with pytest.raises(LegacyGrantReconciliationPreflightError, match="incomplete shape"):
        fingerprint_legacy_schema_metadata(incomplete)

    malformed = deepcopy(_schema_metadata())
    malformed["documents"]["columns"][0]["nullable"] = "NO"
    with pytest.raises(LegacyGrantReconciliationPreflightError, match="nullable must be boolean"):
        fingerprint_legacy_schema_metadata(malformed)


def test_manifest_can_derive_schema_digest_and_refuses_a_mismatched_supplied_digest():
    from app.legacy_grant_reconciliation import (
        LegacyGrantReconciliationPreflightError,
        fingerprint_legacy_schema_metadata,
    )

    schema = _schema_metadata()
    expected = fingerprint_legacy_schema_metadata(schema)
    result = _build(
        _snapshot(),
        source_schema_sha256=None,
        source_schema_metadata=schema,
    )
    assert result.source_schema_sha256 == expected

    with pytest.raises(
        LegacyGrantReconciliationPreflightError,
        match="does not match the supplied canonical schema metadata",
    ):
        _build(
            _snapshot(),
            source_schema_sha256="c" * 64,
            source_schema_metadata=schema,
        )
