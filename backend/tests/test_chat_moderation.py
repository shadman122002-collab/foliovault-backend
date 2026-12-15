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
