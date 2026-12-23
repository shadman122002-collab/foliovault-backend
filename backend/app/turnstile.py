from __future__ import annotations

import json
import re
from typing import Any

import httpx

from app.config import Settings


SITEVERIFY_URL = "https://challenges.cloudflare.com/turnstile/v0/siteverify"
MAX_TURNSTILE_TOKEN_BYTES = 2048
MAX_SITEVERIFY_RESPONSE_BYTES = 8192
EXPECTED_ACTIONS = frozenset({"owner_login", "activation_challenge", "recipient_activation"})
_HOST_LABEL_RE = re.compile(r"^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$", re.IGNORECASE)


class TurnstileVerificationUnavailable(RuntimeError):
    """The verifier could not obtain a trustworthy response from Siteverify."""


def validate_turnstile_configuration(settings: Settings) -> None:
    """Fail startup when required managed challenge settings are incomplete."""
    if not settings.turnstile_enabled:
        return
    if not settings.turnstile_secret_key or not settings.turnstile_expected_hostname:
        raise RuntimeError(
            "TURNSTILE_SECRET_KEY and TURNSTILE_EXPECTED_HOSTNAME must be configured when TURNSTILE_ENABLED is true."
        )


def verify_turnstile_token(
    token: str | None,
    action: str,
    settings: Settings,
    *,
    transport: httpx.BaseTransport | None = None,
) -> bool:
    """Verify one fresh Turnstile token server-side; never trust a client pass flag.

    Returns False for a provider-declared invalid token or mismatched hostname/action.
    Raises TurnstileVerificationUnavailable for configuration, network, HTTP, or
    malformed-response failures so callers can fail closed with a 503.
    """
    if not settings.turnstile_enabled:
        return True

    validate_turnstile_configuration(settings)
    if action not in EXPECTED_ACTIONS:
        raise ValueError("Unsupported Turnstile action.")
    if not isinstance(token, str) or not token or len(token.encode("utf-8")) > MAX_TURNSTILE_TOKEN_BYTES:
        return False

    timeout = httpx.Timeout(5.0, connect=2.0, read=3.0, write=2.0, pool=1.0)
    form_data = {"secret": settings.turnstile_secret_key, "response": token}
    try:
        with httpx.Client(
            timeout=timeout,
            follow_redirects=False,
            trust_env=False,
            transport=transport,
        ) as client:
            with client.stream(
                "POST",
                SITEVERIFY_URL,
                data=form_data,
                headers={"Accept": "application/json"},
            ) as response:
                if response.status_code != 200:
                    raise TurnstileVerificationUnavailable("Turnstile Siteverify returned a non-success status.")
                response_body = bytearray()
                for chunk in response.iter_bytes():
                    response_body.extend(chunk)
                    if len(response_body) > MAX_SITEVERIFY_RESPONSE_BYTES:
                        raise TurnstileVerificationUnavailable("Turnstile Siteverify response exceeded the allowed size.")
    except TurnstileVerificationUnavailable:
        raise
    except (httpx.HTTPError, UnicodeError, ValueError) as exc:
        raise TurnstileVerificationUnavailable("Turnstile Siteverify could not be verified.") from exc

    try:
        result: Any = json.loads(response_body)
    except (json.JSONDecodeError, UnicodeError, TypeError) as exc:
        raise TurnstileVerificationUnavailable("Turnstile Siteverify returned malformed JSON.") from exc
    if not isinstance(result, dict):
        raise TurnstileVerificationUnavailable("Turnstile Siteverify returned an unexpected response.")

    if result.get("success") is not True:
        return False
    response_hostname = result.get("hostname")
    response_action = result.get("action")
    if not isinstance(response_hostname, str) or response_hostname.casefold() != settings.turnstile_expected_hostname.casefold():
        return False
    if not isinstance(response_action, str) or response_action != action:
        return False
    return True


def is_valid_turnstile_hostname(value: str | None) -> bool:
    if not isinstance(value, str) or not value or len(value) > 253 or value != value.strip():
        return False
    parts = value.split(".")
    return len(parts) >= 2 and all(_HOST_LABEL_RE.fullmatch(part) for part in parts)
