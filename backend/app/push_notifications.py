"""Firebase Cloud Messaging HTTP v1 sender.

Service-account JSON is read from the secret environment variable at runtime.
No FCM registration token or service-account material is logged.
"""
from __future__ import annotations

import json
import threading
import time
from typing import Any

import httpx
import jwt

from app.config import Settings


_TOKEN_LOCK = threading.Lock()
_CACHED_ACCESS_TOKEN: str | None = None
_CACHED_ACCESS_TOKEN_EXPIRY = 0.0
_OAUTH_SCOPE = "https://www.googleapis.com/auth/firebase.messaging"


def _service_account(settings: Settings) -> dict[str, Any]:
    raw = settings.FCM_SERVICE_ACCOUNT_JSON
    if not raw or not settings.FCM_PROJECT_ID:
        raise RuntimeError("FCM project and service-account credentials are not configured.")
    try:
        account = json.loads(raw)
    except (TypeError, json.JSONDecodeError) as exc:
        raise RuntimeError("FCM service-account configuration is invalid JSON.") from exc
    if account.get("type") != "service_account":
        raise RuntimeError("FCM credentials must be a service-account JSON object.")
    required = ("client_email", "private_key", "token_uri")
    if any(not account.get(key) for key in required):
        raise RuntimeError("FCM service-account configuration is missing required fields.")
    return account


def _oauth_access_token(settings: Settings) -> str:
    global _CACHED_ACCESS_TOKEN, _CACHED_ACCESS_TOKEN_EXPIRY
    now = time.time()
    with _TOKEN_LOCK:
        if _CACHED_ACCESS_TOKEN and now < _CACHED_ACCESS_TOKEN_EXPIRY - 60:
            return _CACHED_ACCESS_TOKEN
        account = _service_account(settings)
        issued = int(now)
        assertion = jwt.encode(
            {
                "iss": account["client_email"],
                "scope": _OAUTH_SCOPE,
                "aud": account["token_uri"],
                "iat": issued,
                "exp": issued + 3600,
            },
            account["private_key"],
            algorithm="RS256",
        )
        response = httpx.post(
            account["token_uri"],
            data={
                "grant_type": "urn:ietf:params:oauth:grant-type:jwt-bearer",
                "assertion": assertion,
            },
            timeout=15.0,
        )
        response.raise_for_status()
        payload = response.json()
        access_token = payload.get("access_token")
        expires_in = int(payload.get("expires_in", 3600))
        if not isinstance(access_token, str) or not access_token:
            raise RuntimeError("FCM OAuth exchange did not return an access token.")
        _CACHED_ACCESS_TOKEN = access_token
        _CACHED_ACCESS_TOKEN_EXPIRY = now + max(60, expires_in)
        return access_token


def send_fcm_message(
    settings: Settings,
    registration_token: str,
    *,
    title: str,
    body: str,
    data: dict[str, str] | None = None,
) -> bool:
    """Send one FCM notification. Raises on provider/configuration errors; never logs tokens."""
    access_token = _oauth_access_token(settings)
    project_id = settings.FCM_PROJECT_ID
    if not project_id:
        raise RuntimeError("FCM project ID is not configured.")
    message: dict[str, Any] = {
        "token": registration_token,
        "notification": {"title": title[:180], "body": body[:500]},
        "android": {
            "priority": "HIGH",
            "notification": {
                "channel_id": "foliovault_access_updates",
                "visibility": "PRIVATE",
            },
        },
    }
    if data:
        message["data"] = {str(key): str(value) for key, value in data.items() if value is not None}
    response = httpx.post(
        f"https://fcm.googleapis.com/v1/projects/{project_id}/messages:send",
        headers={"Authorization": f"Bearer {access_token}"},
        json={"message": message},
        timeout=15.0,
    )
    response.raise_for_status()
    return True
