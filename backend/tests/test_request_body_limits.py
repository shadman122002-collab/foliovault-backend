"""ASGI request-body bounds for unauthenticated activation endpoints."""
from __future__ import annotations

import asyncio

from app.main import _OwnerUploadBodyLimitMiddleware


def run_middleware(path: str, messages: list[dict], headers: list[tuple[bytes, bytes]] | None = None):
    delivered: list[dict] = []
    downstream_called = {"value": False}
    iterator = iter(messages)

    async def receive():
        try:
            return next(iterator)
        except StopIteration:
            return {"type": "http.disconnect"}

    async def send(message):
        delivered.append(message)

    async def downstream(scope, replay_receive, replay_send):
        downstream_called["value"] = True
        message = await replay_receive()
        delivered.append({"type": "test.downstream_body", "body": message.get("body", b"")})

    middleware = _OwnerUploadBodyLimitMiddleware(
        downstream,
        max_body_bytes=20 * 1024 * 1024,
    )
    scope = {
        "type": "http",
        "method": "POST",
        "path": path,
        "headers": headers or [],
    }
    asyncio.run(middleware(scope, receive, send))
    return delivered, downstream_called["value"]


def test_activation_body_stream_limit_rejects_chunked_payload_before_downstream():
    first = b"a" * (200 * 1024)
    second = b"b" * (60 * 1024)
    sent, downstream_called = run_middleware(
        "/api/v1/activate",
        [
            {"type": "http.request", "body": first, "more_body": True},
            {"type": "http.request", "body": second, "more_body": False},
        ],
    )
    start = next(x for x in sent if x["type"] == "http.response.start")
    assert start["status"] == 413
    response_headers = dict(start["headers"])
    assert response_headers[b"cache-control"].startswith(b"no-store")
    assert response_headers[b"x-content-type-options"] == b"nosniff"
    assert downstream_called is False


def test_challenge_content_length_limit_rejects_before_reading_body():
    sent, downstream_called = run_middleware(
        "/api/v1/activate/challenge",
        [],
        headers=[(b"content-length", str(8 * 1024 + 1).encode("ascii"))],
    )
    start = next(x for x in sent if x["type"] == "http.response.start")
    assert start["status"] == 413
    response_headers = dict(start["headers"])
    assert response_headers[b"cache-control"].startswith(b"no-store")
    assert response_headers[b"x-content-type-options"] == b"nosniff"
    assert downstream_called is False


def test_activation_body_within_limit_is_replayed_to_fastapi():
    payload = b'{"activation_code":"12345678"}'
    sent, downstream_called = run_middleware(
        "/api/v1/activate",
        [{"type": "http.request", "body": payload, "more_body": False}],
    )
    assert downstream_called is True
    body = next(x["body"] for x in sent if x["type"] == "test.downstream_body")
    assert body == payload


def test_owner_auth_body_limit_rejects_content_length_before_downstream():
    sent, downstream_called = run_middleware(
        "/api/v1/owner/auth/login",
        [],
        headers=[(b"content-length", str(8 * 1024 + 1).encode("ascii"))],
    )
    start = next(x for x in sent if x["type"] == "http.response.start")
    headers = dict(start["headers"])
    assert start["status"] == 413
    assert b"OWNER_AUTH_REQUEST_TOO_LARGE" in next(
        x["body"] for x in sent if x["type"] == "http.response.body"
    )
    assert headers[b"cache-control"].startswith(b"no-store")
    assert headers[b"x-content-type-options"] == b"nosniff"
    assert downstream_called is False


def test_owner_auth_body_limit_rejects_chunked_overflow_before_downstream():
    sent, downstream_called = run_middleware(
        "/api/v1/owner/auth/mfa/enroll",
        [
            {"type": "http.request", "body": b"a" * 4096, "more_body": True},
            {"type": "http.request", "body": b"b" * 4097, "more_body": False},
        ],
    )
    start = next(x for x in sent if x["type"] == "http.response.start")
    assert start["status"] == 413
    assert downstream_called is False


def test_owner_auth_slot_saturation_returns_owner_auth_busy():
    import asyncio

    sent = []

    async def receive():
        return {"type": "http.request", "body": b"{}", "more_body": False}

    async def send(message):
        sent.append(message)

    async def downstream(_scope, _receive, _send):
        raise AssertionError("A saturated Owner-auth request must not reach FastAPI.")

    class SaturatedSemaphore:
        async def acquire(self):
            raise asyncio.TimeoutError

        def release(self):
            return None

    middleware = _OwnerUploadBodyLimitMiddleware(
        downstream,
        max_body_bytes=20 * 1024 * 1024,
    )
    middleware.owner_auth_slots = SaturatedSemaphore()
    scope = {
        "type": "http",
        "method": "POST",
        "path": "/api/v1/owner/auth/login",
        "headers": [],
    }
    asyncio.run(middleware(scope, receive, send))
    start = next(x for x in sent if x["type"] == "http.response.start")
    body = next(x["body"] for x in sent if x["type"] == "http.response.body")
    assert start["status"] == 503
    assert b"OWNER_AUTH_BUSY" in body


def test_duplicate_content_length_headers_are_rejected_before_body_read():
    for values in ((b"16", b"16"), (b"16", b"32")):
        received = {"count": 0}
        sent = []
        async def receive():
            received["count"] += 1
            return {"type": "http.request", "body": b"{}", "more_body": False}
        async def send(message):
            sent.append(message)
        async def downstream(_scope, _receive, _send):
            raise AssertionError("Ambiguous Content-Length must never reach FastAPI.")
        middleware = _OwnerUploadBodyLimitMiddleware(
            downstream,
            max_body_bytes=20 * 1024 * 1024,
        )
        scope = {
            "type": "http",
            "method": "POST",
            "path": "/api/v1/owner/auth/login",
            "headers": [
                (b"content-length", values[0]),
                (b"content-length", values[1]),
            ],
        }
        asyncio.run(middleware(scope, receive, send))
        start = next(item for item in sent if item["type"] == "http.response.start")
        body = next(item["body"] for item in sent if item["type"] == "http.response.body")
        response_headers = dict(start["headers"])
        assert start["status"] == 400
        assert b"INVALID_CONTENT_LENGTH" in body
        assert response_headers[b"cache-control"].startswith(b"no-store")
        assert response_headers[b"x-content-type-options"] == b"nosniff"
        assert received["count"] == 0


