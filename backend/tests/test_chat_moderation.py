from app.chat_moderation import has_prohibited_language, normalize_chat_text


def test_filter_blocks_explicit_and_vulgar_language():
    assert has_prohibited_language("This contains f.u.c.k language") is True
    assert has_prohibited_language("Please send nudes") is True
    assert has_prohibited_language("Banglish vulgar term: bokachoda") is True


def test_filter_normalizes_common_obfuscation():
    assert has_prohibited_language("sh1t") is True
    assert has_prohibited_language("f.u.c.k") is True
    assert has_prohibited_language("f u c k") is True
    assert has_prohibited_language("চোদা") is True


def test_filter_does_not_match_substrings_in_normal_words():
    assert has_prohibited_language("class assistant assessment") is False
    assert normalize_chat_text("Hello, FolioVault!") == "hello foliovault"


def test_filter_is_case_insensitive_and_unicode_normalized():
    assert has_prohibited_language("PORN") is True


def test_recipient_second_strike_bans_across_grants_and_owner_reset_clears_global_ban():
    from datetime import datetime, timezone
    from fastapi import HTTPException
    from sqlalchemy import create_engine, select
    from sqlalchemy.orm import Session

    from app.chat_models import CapturePolicyState, ChatModerationState, DevicePolicyState
    from app.main import _enforce_chat_language, _reset_device_policy_states
    from app.security import ensure_device_not_banned

    fingerprint = "A1B2C3D4E5F60718293A4B5C6D7E8F90123456789ABCDEF0123456789ABCDEF0"
    engine = create_engine("sqlite+pysqlite:///:memory:")
    ChatModerationState.__table__.create(engine)
    DevicePolicyState.__table__.create(engine)
    CapturePolicyState.__table__.create(engine)

    with Session(engine) as db:
        for grant_number in range(1, 3):
            try:
                _enforce_chat_language(
                    db,
                    f"grant-{grant_number}",
                    "recipient",
                    "sh1t",
                    fingerprint,
                )
            except HTTPException as exc:
                if grant_number == 1:
                    assert exc.status_code == 422
                    assert exc.detail["code"] == "CHAT_LANGUAGE_WARNING"
                    assert "CHAT_LANGUAGE_WARNING:1:" in exc.detail["message"]
                else:
                    assert exc.status_code == 403
                    assert exc.detail["code"] == "DEVICE_POLICY_BANNED"
            else:
                raise AssertionError("Each prohibited message must be blocked")

        policy = db.scalar(
            select(DevicePolicyState).where(DevicePolicyState.key_fingerprint == fingerprint)
        )
        assert policy is not None
        assert policy.violation_count == 2
        assert policy.permanently_banned is True
        assert len(db.scalars(select(ChatModerationState)).all()) == 2

        try:
            ensure_device_not_banned(db, fingerprint)
        except HTTPException as exc:
            assert exc.status_code == 403
            assert exc.detail["code"] == "DEVICE_POLICY_BANNED"
        else:
            raise AssertionError("A second strike on a separate grant must ban the key globally")

        _reset_device_policy_states(db, {fingerprint}, datetime.now(timezone.utc))
        db.commit()

        reset_policy = db.scalar(
            select(DevicePolicyState).where(DevicePolicyState.key_fingerprint == fingerprint)
        )
        assert reset_policy.violation_count == 0
        assert reset_policy.permanently_banned is False
        assert all(
            row.device_key_fingerprint is None and row.violation_count == 0
            for row in db.scalars(select(ChatModerationState)).all()
        )
        ensure_device_not_banned(db, fingerprint)


def test_device_policy_ban_dependency_rejects_banned_fingerprint():
    from fastapi import HTTPException
    from app.security import ensure_device_not_banned

    class FakeDb:
        def scalar(self, _statement):
            return "ban-row"

    try:
        ensure_device_not_banned(FakeDb(), "A1B2C3D4E5F60718293A4B5C6D7E8F90123456789ABCDEF0123456789ABCDEF0")
    except HTTPException as exc:
        assert exc.status_code == 403
        assert exc.detail["code"] == "DEVICE_POLICY_BANNED"
    else:
        raise AssertionError("A banned device key must be denied")
