import asyncio
import io
import json
import sys
from types import SimpleNamespace

import pytest
from fastapi import HTTPException

from app import pdf_worker
from app.renderer import _run_worker


class FakeResourceLimits:
    RLIMIT_CPU = 1
    RLIMIT_AS = 2

    def __init__(self, fail_on=None):
        self.calls = []
        self.fail_on = fail_on

    def setrlimit(self, resource_id, bounds):
        self.calls.append((resource_id, bounds))
        if resource_id == self.fail_on:
            raise OSError("limit unavailable")


def test_pdf_worker_applies_both_required_process_limits(monkeypatch):
    fake = FakeResourceLimits()
    monkeypatch.setattr(pdf_worker, "resource", fake)

    pdf_worker._apply_rlimits(memory_mb=512, cpu_seconds=15)

    assert fake.calls == [
        (fake.RLIMIT_CPU, (15, 15)),
        (fake.RLIMIT_AS, (512 * 1024 * 1024, 512 * 1024 * 1024)),
    ]


@pytest.mark.parametrize("failed_resource", [1, 2])
def test_pdf_worker_fails_closed_when_a_required_process_limit_cannot_be_applied(
    monkeypatch,
    failed_resource,
):
    fake = FakeResourceLimits(fail_on=failed_resource)
    monkeypatch.setattr(pdf_worker, "resource", fake)

    with pytest.raises(RuntimeError, match="Could not enforce PDF worker"):
        pdf_worker._apply_rlimits(memory_mb=512, cpu_seconds=15)


def test_pdf_worker_fails_closed_when_posix_resource_limits_are_unavailable(monkeypatch):
    monkeypatch.setattr(pdf_worker, "resource", None)
    with pytest.raises(RuntimeError, match="unavailable"):
        pdf_worker._apply_rlimits(memory_mb=512, cpu_seconds=15)


def test_pdf_worker_rejects_input_over_byte_cap_before_pdfium(monkeypatch):
    header = json.dumps({"max_pdf_bytes": 4, "memory_mb": 512, "cpu_seconds": 15}).encode() + b"\\n"
    fake_stdin = SimpleNamespace(buffer=io.BytesIO(header + b"%PDF-"))
    monkeypatch.setattr(pdf_worker.sys, "stdin", fake_stdin)
    monkeypatch.setattr(pdf_worker.sys, "stderr", io.StringIO())
    # _run() supplies memory_mb and cpu_seconds as keyword arguments.
    monkeypatch.setattr(pdf_worker, "_apply_rlimits", lambda **_kwargs: None)

    assert pdf_worker._run() == 8


def test_renderer_rejects_oversized_pdf_before_starting_child_process():
    settings = SimpleNamespace(MAX_PDF_UPLOAD_BYTES=4, RENDER_MAX_CONCURRENCY=1)

    async def scenario():
        with pytest.raises(HTTPException) as caught:
            await _run_worker({"action": "inspect"}, b"%PDF-", settings)
        assert caught.value.status_code == 413
        assert caught.value.detail["code"] == "FILE_TOO_LARGE"

    asyncio.run(scenario())
