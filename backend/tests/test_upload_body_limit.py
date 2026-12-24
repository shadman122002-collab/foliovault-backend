import asyncio

from app.main import _OwnerUploadBodyLimitMiddleware


def _scope(content_length=None):
    headers = [(b"content-type", b"multipart/form-data; boundary=test")]
    if content_length is not None:
        headers.append((b"content-length", str(content_length).encode("ascii")))
    return {
        "type": "http",
        "method": "POST",
        "path": "/api/v1/owner/documents",
        "headers": headers,
    }


def _response_status(messages):
    return next(
        message["status"]
        for message in messages
        if message["type"] == "http.response.start"
    )


def test_upload_body_limit_rejects_declared_oversize_without_reading_body():
    async def scenario():
        received = 0
        response = []

        async def send(message):
            response.append(message)

        async def receive():
            nonlocal received
            received += 1
            return {"type": "http.request", "body": b"x", "more_body": False}

        async def app(_scope, _receive, _send):
            raise AssertionError("Oversize Content-Length must be rejected before routing")

        middleware = _OwnerUploadBodyLimitMiddleware(app, max_body_bytes=5)
        await middleware(_scope(content_length=6), receive, send)
        assert _response_status(response) == 413
        assert received == 0

    asyncio.run(scenario())


def test_upload_body_limit_rejects_chunked_overflow_before_multipart_parser():
    async def scenario():
        chunks = iter([
            {"type": "http.request", "body": b"abc", "more_body": True},
            {"type": "http.request", "body": b"def", "more_body": False},
        ])
        response = []

        async def send(message):
            response.append(message)
        called = False

        async def receive():
            return next(chunks)

        async def app(_scope, _receive, _send):
            nonlocal called
            called = True

        middleware = _OwnerUploadBodyLimitMiddleware(app, max_body_bytes=5)
        await middleware(_scope(), receive, send)
        assert _response_status(response) == 413
        assert called is False

    asyncio.run(scenario())


def test_upload_body_limit_replays_a_bounded_request_body_once():
    async def scenario():
        chunks = iter([
            {"type": "http.request", "body": b"abc", "more_body": True},
            {"type": "http.request", "body": b"de", "more_body": False},
        ])
        response = []

        async def send(message):
            response.append(message)
        app_body = None

        async def receive():
            return next(chunks)

        async def app(_scope, replay_receive, send):
            nonlocal app_body
            first = await replay_receive()
            app_body = first["body"]
            assert first["more_body"] is False
            await send({"type": "http.response.start", "status": 200, "headers": []})
            await send({"type": "http.response.body", "body": b"ok", "more_body": False})

        middleware = _OwnerUploadBodyLimitMiddleware(app, max_body_bytes=5)
        await middleware(_scope(content_length=5), receive, send)
        assert _response_status(response) == 200
        assert app_body == b"abcde"

    asyncio.run(scenario())


def test_upload_body_limit_releases_slot_after_oversize_rejection():
    async def scenario():
        chunks = iter([
            {"type": "http.request", "body": b"123", "more_body": True},
            {"type": "http.request", "body": b"456", "more_body": False},
        ])
        response = []

        async def send(message):
            response.append(message)

        async def receive():
            return next(chunks)

        async def app(_scope, _receive, _send):
            raise AssertionError("Oversize request must not reach the endpoint")

        middleware = _OwnerUploadBodyLimitMiddleware(app, max_body_bytes=5)
        await middleware(_scope(), receive, send)
        assert _response_status(response) == 413
        assert middleware.upload_slots._value == 1

    asyncio.run(scenario())



def test_upload_body_limit_enforces_total_deadline_against_slow_drip_clients():
    async def scenario():
        response = []

        async def send(message):
            response.append(message)

        async def receive():
            await asyncio.Event().wait()
            return {"type": "http.request", "body": b"x", "more_body": True}

        async def app(_scope, _receive, _send):
            raise AssertionError("Timed-out upload must not reach the multipart parser")

        middleware = _OwnerUploadBodyLimitMiddleware(
            app,
            max_body_bytes=5,
            request_body_timeout_seconds=0.01,
        )
        await middleware(_scope(), receive, send)
        assert _response_status(response) == 408
        assert middleware.upload_slots._value == 1

    asyncio.run(scenario())
