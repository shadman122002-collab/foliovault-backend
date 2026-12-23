import httpx
import pytest

from app.config import Settings
from app.turnstile import (
    MAX_SITEVERIFY_RESPONSE_BYTES,
    SITEVERIFY_URL,
    TurnstileVerificationUnavailable,
    validate_turnstile_configuration,
    verify_turnstile_token,
)


def _settings(**overrides):
    values = {
        "_env_file": None,
        "ENV": "test",
        "TURNSTILE_ENABLED": True,
        "TURNSTILE_SECRET_KEY": "test-turnstile-secret-not-for-production",
        "TURNSTILE_EXPECTED_HOSTNAME": "api.example.com",
    }
    values.update(overrides)
    return Settings(**values)


def _success_response(*, hostname="api.example.com", action="owner_login", success=True):
    return httpx.Response(
        200,
        json={"success": success, "hostname": hostname, "action": action},
    )


def test_valid_token_requires_server_verified_success_hostname_and_action():
    requests = []

    def handler(request):
        requests.append(request)
        return _success_response()

    accepted = verify_turnstile_token(
        "fresh-single-use-token",
        "owner_login",
        _settings(),
        transport=httpx.MockTransport(handler),
    )

    assert accepted is True
    assert len(requests) == 1
    assert str(requests[0].url) == SITEVERIFY_URL
    assert requests[0].method == "POST"
    assert b"secret=test-turnstile-secret-not-for-production" in requests[0].content
    assert b"response=fresh-single-use-token" in requests[0].content
    assert b"remoteip=" not in requests[0].content


@pytest.mark.parametrize(
    "response",
    [
        {"success": False, "hostname": "api.example.com", "action": "owner_login"},
        {"success": True, "hostname": "evil.example", "action": "owner_login"},
        {"success": True, "hostname": "api.example.com", "action": "activation_challenge"},
        {"success": True, "hostname": "api.example.com"},
    ],
    ids=["provider-rejected", "hostname-mismatch", "action-mismatch", "missing-action"],
)
def test_invalid_token_or_context_is_rejected(response):
    def handler(_request):
        return httpx.Response(200, json=response)

    assert verify_turnstile_token(
        "token",
        "owner_login",
        _settings(),
        transport=httpx.MockTransport(handler),
    ) is False


@pytest.mark.parametrize("token", [None, "", "x" * 2049, "é" * 1025])
def test_missing_or_oversized_token_is_rejected_without_network(token):
    calls = []

    def handler(_request):
        calls.append(True)
        return _success_response()

    assert verify_turnstile_token(
        token,
        "owner_login",
        _settings(),
        transport=httpx.MockTransport(handler),
    ) is False
    assert calls == []


@pytest.mark.parametrize(
    "response",
    [
        httpx.Response(301, headers={"Location": "https://attacker.example/"}),
        httpx.Response(503, text="temporarily unavailable"),
        httpx.Response(200, content=b"not-json"),
        httpx.Response(200, content=b"{}" * (MAX_SITEVERIFY_RESPONSE_BYTES // 2 + 1)),
    ],
    ids=["redirect", "non-2xx", "malformed-json", "oversized-response"],
)
def test_untrusted_siteverify_responses_fail_closed(response):
    def handler(_request):
        return response

    with pytest.raises(TurnstileVerificationUnavailable):
        verify_turnstile_token(
            "token",
            "owner_login",
            _settings(),
            transport=httpx.MockTransport(handler),
        )


def test_siteverify_timeout_fails_closed_without_retry():
    calls = []

    def handler(_request):
        calls.append(True)
        raise httpx.ReadTimeout("simulated timeout")

    with pytest.raises(TurnstileVerificationUnavailable):
        verify_turnstile_token(
            "token",
            "owner_login",
            _settings(),
            transport=httpx.MockTransport(handler),
        )
    assert len(calls) == 1


def test_turnstile_disabled_by_default_does_not_call_provider():
    settings = Settings(
        _env_file=None,
        ENV="test",
        TURNSTILE_ENABLED=False,
        TURNSTILE_SECRET_KEY=None,
        TURNSTILE_EXPECTED_HOSTNAME=None,
    )
    assert settings.turnstile_enabled is False
    assert verify_turnstile_token(None, "owner_login", settings) is True


def test_required_turnstile_configuration_fails_startup_when_missing():
    settings = Settings(
        _env_file=None,
        ENV="test",
        TURNSTILE_ENABLED=True,
        TURNSTILE_SECRET_KEY=None,
        TURNSTILE_EXPECTED_HOSTNAME=None,
    )
    with pytest.raises(RuntimeError, match="TURNSTILE_SECRET_KEY and TURNSTILE_EXPECTED_HOSTNAME"):
        validate_turnstile_configuration(settings)


@pytest.mark.parametrize(
    "hostname",
    ["", "localhost", "https://api.example.com", "api.example.com/path", ".example.com", "api..example.com", "api.example.com."],
)
def test_turnstile_configuration_rejects_invalid_hostnames(hostname):
    settings = _settings(TURNSTILE_EXPECTED_HOSTNAME=hostname)
    with pytest.raises(RuntimeError, match="TURNSTILE_SECRET_KEY and TURNSTILE_EXPECTED_HOSTNAME"):
        validate_turnstile_configuration(settings)


def test_unsupported_action_is_rejected_as_programming_error():
    with pytest.raises(ValueError, match="Unsupported Turnstile action"):
        verify_turnstile_token("token", "untrusted_action", _settings())
