from contextlib import nullcontext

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


def test_chat_route_language_violations_use_chat_policy_scope():
    from fastapi import HTTPException
    from app.chat_models import ChatModerationState
    from app.chat_routes import _enforce_language
    from sqlalchemy.dialects import postgresql

    class FakeDb:
        def __init__(self):
            self.state = None
            self.statement = None
        def scalar(self, statement):
            self.statement = statement
            return self.state
        def add(self, value):
            self.state = value
        def begin_nested(self):
            return nullcontext()
        def flush(self):
            if self.state.violation_count is None:
                self.state.violation_count = 0
            if self.state.permanently_banned is None:
                self.state.permanently_banned = False
        def commit(self):
            pass

    db = FakeDb()
    for expected_count in (1, 2):
        try:
            _enforce_language(db, "grant-test", "recipient", "sh1t", "A1B2C3D4E5F60718293A4B5C6D7E8F90")
        except HTTPException as exc:
            assert exc.status_code == 422
            assert exc.detail["code"] == "CHAT_LANGUAGE_WARNING"
            assert "Warning " in exc.detail["message"]
        else:
            raise AssertionError("A prohibited message should be blocked")
        assert db.state.violation_count == expected_count
        assert db.state.permanently_banned is False

    try:
        _enforce_language(db, "grant-test", "recipient", "sh1t", "A1B2C3D4E5F60718293A4B5C6D7E8F90")
    except HTTPException as exc:
        assert exc.status_code == 403
        assert exc.detail["code"] == "CHAT_POLICY_BANNED"
    else:
        raise AssertionError("The third violation should permanently ban chat")
    assert db.state.violation_count == 3
    assert db.state.permanently_banned is True
    assert db.state.device_key_fingerprint == "A1B2C3D4E5F60718293A4B5C6D7E8F90"
    assert "FOR UPDATE" in str(db.statement.compile(dialect=postgresql.dialect()))



def test_first_moderation_row_insert_race_reloads_and_counts_winning_row():
    from types import SimpleNamespace
    from fastapi import HTTPException
    from sqlalchemy.exc import IntegrityError
    from sqlalchemy.dialects import postgresql
    from app.chat_routes import _enforce_language

    winner = SimpleNamespace(
        grant_id="grant-race",
        sender_role="recipient",
        violation_count=1,
        permanently_banned=False,
        device_key_fingerprint=None,
        updated_at=None,
    )

    class RacingDb:
        def __init__(self):
            self.scalar_calls = 0
            self.statement = None
            self.committed = False

        def scalar(self, statement):
            self.scalar_calls += 1
            self.statement = statement
            # First lookup sees no row; after the competing insert wins, the
            # recovery lookup must see and lock that committed row.
            return None if self.scalar_calls == 1 else winner

        def begin_nested(self):
            return nullcontext()

        def add(self, _candidate):
            pass

        def flush(self):
            raise IntegrityError("INSERT", {}, Exception("uq_chat_moderation_grant_role"))

        def commit(self):
            self.committed = True

    db = RacingDb()
    try:
        _enforce_language(
            db,
            "grant-race",
            "recipient",
            "sh1t",
            "A1B2C3D4E5F60718293A4B5C6D7E8F90",
        )
    except HTTPException as error:
        assert error.status_code == 422
        assert error.detail["code"] == "CHAT_LANGUAGE_WARNING"
        assert "Warning 2 of 3." in error.detail["message"]
    else:
        raise AssertionError("A prohibited message should be blocked")

    assert db.scalar_calls == 2
    assert db.committed is True
    assert winner.violation_count == 2
    assert winner.permanently_banned is False
    assert winner.device_key_fingerprint == "A1B2C3D4E5F60718293A4B5C6D7E8F90"
    assert "FOR UPDATE" in str(db.statement.compile(dialect=postgresql.dialect()))


def test_device_policy_ban_dependency_rejects_banned_fingerprint():
    from fastapi import HTTPException
    from app.security import ensure_device_not_banned

    class FakeDb:
        def scalar(self, _statement):
            return "ban-row"

    try:
        ensure_device_not_banned(FakeDb(), "A1B2C3D4E5F60718293A4B5C6D7E8F90")
    except HTTPException as exc:
        assert exc.status_code == 403
        assert exc.detail["code"] == "DEVICE_POLICY_BANNED"
    else:
        raise AssertionError("A banned device key must be denied")
