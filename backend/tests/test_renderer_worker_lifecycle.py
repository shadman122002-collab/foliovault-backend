import asyncio
import json
from types import SimpleNamespace

import pytest
from fastapi import HTTPException

from app import renderer


class BlockingProcess:
    def __init__(self):
        self.communicate_started = asyncio.Event()
        self.wait_started = asyncio.Event()
        self.allow_wait = asyncio.Event()
        self.returncode = None
        self.killed = False
        self.reaped = False
        self.communicate_payload = None

    async def communicate(self, input=None):
        self.communicate_payload = input
        self.communicate_started.set()
        await asyncio.Event().wait()
        return b"", b""

    def kill(self):
        self.killed = True
        self.returncode = -9

    async def wait(self):
        self.wait_started.set()
        await self.allow_wait.wait()
        self.reaped = True
        return self.returncode


def _renderer_test_settings(timeout_seconds: float):
    return SimpleNamespace(
        RENDER_MAX_CONCURRENCY=1,
        RENDER_TIMEOUT_SECONDS=timeout_seconds,
        MAX_PDF_PAGES=100,
        MAX_PDF_UPLOAD_BYTES=20_971_520,
    )


def test_cancelled_render_keeps_semaphore_until_child_is_reaped(monkeypatch):
    async def scenario():
        semaphore = asyncio.Semaphore(1)
        process = BlockingProcess()

        async def spawn(*args, **kwargs):
            return process

        monkeypatch.setattr(renderer, "_get_semaphore", lambda _limit: semaphore)
        monkeypatch.setattr(renderer.asyncio, "create_subprocess_exec", spawn)
        settings = _renderer_test_settings(timeout_seconds=60)

        task = asyncio.create_task(renderer._run_worker({"action": "inspect"}, b"%PDF-", settings))
        await asyncio.wait_for(process.communicate_started.wait(), timeout=2)
        task.cancel()
        await asyncio.wait_for(process.wait_started.wait(), timeout=2)

        # A second request cannot take the only render slot while the first
        # request's killed child is still awaiting OS process reaping.
        assert process.killed is True
        assert process.reaped is False
        assert semaphore.locked() is True
        payload = process.communicate_payload
        assert isinstance(payload, bytearray)
        assert b"%PDF-" in payload

        process.allow_wait.set()
        with pytest.raises(asyncio.CancelledError):
            await task

        assert process.reaped is True
        assert semaphore.locked() is False
        assert payload == bytearray(len(payload))

    asyncio.run(scenario())


def test_renderer_timeout_kills_and_reaps_child_before_releasing_slot(monkeypatch):
    async def scenario():
        semaphore = asyncio.Semaphore(1)
        process = BlockingProcess()
        process.allow_wait.set()

        async def spawn(*args, **kwargs):
            return process

        monkeypatch.setattr(renderer, "_get_semaphore", lambda _limit: semaphore)
        monkeypatch.setattr(renderer.asyncio, "create_subprocess_exec", spawn)
        settings = _renderer_test_settings(timeout_seconds=0.01)

        with pytest.raises(HTTPException) as caught:
            await renderer._run_worker({"action": "inspect"}, b"%PDF-", settings)

        assert caught.value.status_code == 504
        assert process.killed is True
        assert process.reaped is True
        assert semaphore.locked() is False
        assert process.communicate_payload == bytearray(len(process.communicate_payload))

    asyncio.run(scenario())


def test_successful_render_wipes_parent_plaintext_payload(monkeypatch):
    class CompletingProcess:
        def __init__(self):
            self.returncode = 0
            self.payload = None

        async def communicate(self, input=None):
            self.payload = input
            return b"worker-output", b""

    async def scenario():
        semaphore = asyncio.Semaphore(1)
        process = CompletingProcess()

        async def spawn(*args, **kwargs):
            return process

        monkeypatch.setattr(renderer, "_get_semaphore", lambda _limit: semaphore)
        monkeypatch.setattr(renderer.asyncio, "create_subprocess_exec", spawn)
        result = await renderer._run_worker(
            {"action": "inspect"},
            bytearray(b"%PDF-test"),
            _renderer_test_settings(timeout_seconds=10),
        )

        assert result == bytearray(b"worker-output")
        assert isinstance(process.payload, bytearray)
        assert process.payload == bytearray(len(process.payload))
        assert semaphore.locked() is False

    asyncio.run(scenario())


def test_pdf_render_session_reuses_one_worker_for_multiple_pages(monkeypatch):
    class FakeWriter:
        def __init__(self):
            self.writes = []
            self.closed = False

        def write(self, value):
            self.writes.append(bytes(value))

        async def drain(self):
            return None

        def close(self):
            self.closed = True

    class FakeReader:
        def __init__(self, values):
            self.buffer = bytearray(b"".join(values))

        async def readexactly(self, size):
            if len(self.buffer) < size:
                raise asyncio.IncompleteReadError(bytes(self.buffer), size)
            value = bytes(self.buffer[:size])
            del self.buffer[:size]
            return value

    class StreamingProcess:
        def __init__(self):
            self.stdin = FakeWriter()
            self.stdout = FakeReader([
                bytes([0]) + (3).to_bytes(4, "big") + b"png",
                bytes([0]) + (4).to_bytes(4, "big") + b"page",
            ])
            self.returncode = None
            self.waited = False
            self.killed = False

        async def wait(self):
            self.waited = True
            self.returncode = 0
            return 0

        def kill(self):
            self.killed = True
            self.returncode = -9

    async def scenario():
        semaphore = asyncio.Semaphore(1)
        process = StreamingProcess()
        spawn_count = 0

        async def spawn(*args, **kwargs):
            nonlocal spawn_count
            spawn_count += 1
            return process

        monkeypatch.setattr(renderer, "_get_semaphore", lambda _limit: semaphore)
        monkeypatch.setattr(renderer.asyncio, "create_subprocess_exec", spawn)
        settings = SimpleNamespace(
            RENDER_MAX_CONCURRENCY=1,
            RENDER_TIMEOUT_SECONDS=5,
            MAX_PDF_UPLOAD_BYTES=20_971_520,
            MAX_PDF_PAGES=100,
            RENDER_DPI=150,
            RENDER_MAX_DIMENSION_PX=3508,
            RENDER_WORKER_MEMORY_MB=512,
            RENDER_WORKER_CPU_SECONDS=15,
        )

        session = await renderer.start_pdf_render_session(
            bytearray(b"%PDF-test"),
            recipient_label="Recipient",
            activation_ref="ACT-123",
            settings=settings,
        )
        header = json.loads(process.stdin.writes[0].decode("utf-8"))
        assert header["action"] == "render_batch"
        assert header["pdf_size"] == len(b"%PDF-test")
        assert process.stdin.writes[1] == b"%PDF-test"

        assert await session.render_page(1) == bytearray(b"png")
        assert await session.render_page(2) == bytearray(b"page")
        await session.close()

        commands = [
            json.loads(value.decode("utf-8"))
            for value in process.stdin.writes[2:]
        ]
        assert commands == [
            {"page_number": 1},
            {"page_number": 2},
            {"action": "finish"},
        ]
        assert spawn_count == 1
        assert process.waited is True
        assert process.stdin.closed is True
        assert semaphore.locked() is False

    asyncio.run(scenario())


def test_pdf_render_slot_waits_for_document_queue_window(monkeypatch):
    async def scenario():
        semaphore = asyncio.Semaphore(1)
        await semaphore.acquire()
        captured = {}
        original_wait_for = asyncio.wait_for

        async def recording_wait_for(awaitable, timeout):
            captured["timeout"] = timeout
            return await original_wait_for(awaitable, timeout)

        async def release_current_document_slot():
            await asyncio.sleep(0.01)
            semaphore.release()

        monkeypatch.setattr(renderer, "_get_semaphore", lambda _limit: semaphore)
        monkeypatch.setattr(renderer.asyncio, "wait_for", recording_wait_for)
        settings = SimpleNamespace(
            RENDER_MAX_CONCURRENCY=1,
            RENDER_TIMEOUT_SECONDS=5,
            MAX_PDF_PAGES=100,
        )
        release_task = asyncio.create_task(release_current_document_slot())
        reserved = await renderer.acquire_pdf_render_slot(settings)
        await release_task

        assert reserved is semaphore
        assert captured["timeout"] == 505.0
        assert semaphore.locked() is True
        reserved.release()
        assert semaphore.locked() is False

    asyncio.run(scenario())


def test_pdf_render_slot_heartbeats_while_waiting(monkeypatch):
    async def scenario():
        semaphore = asyncio.Semaphore(1)
        await semaphore.acquire()
        captured_timeouts = []
        heartbeat_count = 0
        original_wait_for = asyncio.wait_for

        async def first_wait_times_out(awaitable, timeout):
            captured_timeouts.append(timeout)
            if len(captured_timeouts) == 1:
                awaitable.close()
                raise asyncio.TimeoutError
            return await original_wait_for(awaitable, timeout)

        async def heartbeat():
            nonlocal heartbeat_count
            heartbeat_count += 1
            semaphore.release()
            return True

        monkeypatch.setattr(renderer, "_get_semaphore", lambda _limit: semaphore)
        monkeypatch.setattr(renderer.asyncio, "wait_for", first_wait_times_out)
        settings = SimpleNamespace(
            RENDER_MAX_CONCURRENCY=1,
            RENDER_TIMEOUT_SECONDS=5,
            MAX_PDF_PAGES=100,
        )

        reserved = await renderer.acquire_pdf_render_slot(settings, heartbeat=heartbeat)
        assert reserved is semaphore
        assert captured_timeouts == [30.0, 30.0]
        assert heartbeat_count == 1
        assert semaphore.locked() is True
        reserved.release()
        assert semaphore.locked() is False

    asyncio.run(scenario())
