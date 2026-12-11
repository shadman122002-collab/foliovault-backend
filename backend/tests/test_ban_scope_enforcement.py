from types import SimpleNamespace

import pytest
from fastapi import HTTPException

from app.security import ensure_device_not_banned


def test_conversation_moderation_ban_is_not_a_global_device_ban():
    class ModerationAwareDatabase:
        calls = 0

        def scalar(self, statement):
            self.calls += 1
            # The first query represents GlobalDeviceBan and finds no active ban.
            # A legacy second query would represent ChatModerationState and must
            # never be consulted by the global device authorization helper.
            return None if self.calls == 1 else SimpleNamespace(id="chat-policy-ban")

    db = ModerationAwareDatabase()
    ensure_device_not_banned(db, "AB" * 32)
    assert db.calls == 1


def test_missing_device_fingerprint_fails_closed():
    class NeverQueryDatabase:
        def scalar(self, statement):
            raise AssertionError("A missing fingerprint must be rejected before database lookup.")

    with pytest.raises(HTTPException) as error:
        ensure_device_not_banned(NeverQueryDatabase(), " ")

    assert error.value.status_code == 403
    assert error.value.detail["code"] == "DEVICE_KEY_UNAVAILABLE"
