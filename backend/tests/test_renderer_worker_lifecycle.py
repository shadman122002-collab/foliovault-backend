import asyncio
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
