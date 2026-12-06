import asyncio
from types import SimpleNamespace

import pytest

from app import renderer


class FakeWorkerProcess:
    def __init__(self):
        self.returncode = None
        self.killed = False
        self.waited = False
        self.communicate_started = asyncio.Event()

    async def communicate(self, input: bytes):
        self.communicate_started.set()
        await asyncio.Event().wait()

    def kill(self):
        self.killed = True
        self.returncode = -9

    async def wait(self):
        self.waited = True
        return self.returncode


def test_pdf_worker_is_killed_when_render_request_is_cancelled(monkeypatch):
    async def exercise():
        process = FakeWorkerProcess()

        async def fake_create_subprocess_exec(*args, **kwargs):
            return process

        monkeypatch.setattr(
            renderer.asyncio,
            "create_subprocess_exec",
            fake_create_subprocess_exec,
        )
        settings = SimpleNamespace(
            RENDER_MAX_CONCURRENCY=1,
            RENDER_TIMEOUT_SECONDS=60,
        )
        task = asyncio.create_task(
            renderer._run_worker({"action": "render"}, b"%PDF-fake", settings)
        )
        await asyncio.wait_for(process.communicate_started.wait(), timeout=1)
        task.cancel()

        with pytest.raises(asyncio.CancelledError):
            await task

        assert process.killed is True
        assert process.waited is True

    asyncio.run(exercise())
