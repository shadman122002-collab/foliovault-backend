"""Isolated subprocess worker for bounded PDF inspection, rasterization, and watermarking.

Communicates strictly over stdin/stdout with no environment secrets, temp files, or network calls.
"""

from __future__ import annotations

from io import BytesIO
import json
import math
import sys
import struct

try:
    import resource
except ImportError:  # pragma: no cover - non-POSIX fallback
    resource = None

def _apply_rlimits(memory_mb: int, cpu_seconds: int) -> None:
    if memory_mb <= 0 or cpu_seconds <= 0:
        raise ValueError("PDF worker resource limits must be positive.")
    if resource is None:
        raise RuntimeError("Required POSIX PDF worker resource limits are unavailable.")

    limits = (
        (resource.RLIMIT_CPU, (cpu_seconds, cpu_seconds), "CPU"),
        (resource.RLIMIT_AS, (memory_mb * 1024 * 1024, memory_mb * 1024 * 1024), "address-space memory"),
    )
    for resource_id, bounds, label in limits:
        try:
            resource.setrlimit(resource_id, bounds)
        except (ValueError, OSError) as error:
            raise RuntimeError(f"Could not enforce PDF worker {label} limit.") from error


def _paint_diagonal_watermark(
    page_image: Image.Image,
    recipient_label: str,
    activation_ref: str,
    page_number: int,
    page_count: int,
) -> Image.Image:
    from PIL import Image, ImageDraw, ImageFont

    base = page_image.convert("RGBA")
    width, height = base.size

    watermark_text = f"{recipient_label}  •  {activation_ref}  •  Page {page_number}/{page_count}"
    font_size = max(16, min(28, int(min(width, height) * 0.022)))
    try:
        font = ImageFont.load_default(size=font_size)
    except TypeError:  # pragma: no cover - older Pillow fallback
        font = ImageFont.load_default()

    # Render watermark pattern onto an oversized transparent layer, rotate, and crop-composite
    diag = int(math.hypot(width, height)) + 160
    overlay = Image.new("RGBA", (diag, diag), (0, 0, 0, 0))
    draw = ImageDraw.Draw(overlay)

    bbox = draw.textbbox((0, 0), watermark_text, font=font)
    text_w = max(80, bbox[2] - bbox[0])
    text_h = max(18, bbox[3] - bbox[1])

    step_x = int(text_w + max(90, width * 0.14))
    step_y = int(text_h + max(120, height * 0.13))

    # Moderate visibility: cobalt-slate ink at ~22% opacity so text stays legible yet leaks trace clearly
    fill_rgba = (29, 78, 216, 56)

    row_index = 0
    y = -diag // 4
    while y < diag:
        offset_x = (step_x // 2) if (row_index % 2 == 1) else 0
        x = -diag // 4 + offset_x
        while x < diag:
            draw.text((x, y), watermark_text, font=font, fill=fill_rgba)
            x += step_x
        y += step_y
        row_index += 1

    rotated = overlay.rotate(32, resample=Image.Resampling.BICUBIC, expand=False)
    crop_x = (rotated.width - width) // 2
    crop_y = (rotated.height - height) // 2
    cropped = rotated.crop((crop_x, crop_y, crop_x + width, crop_y + height))

    combined = Image.alpha_composite(base, cropped)
    white_bg = Image.new("RGB", (width, height), (255, 255, 255))
    white_bg.paste(combined, mask=combined.split()[3])
    return white_bg


def _bounded_render_scale(
    points_width: float,
    points_height: float,
    dpi: int,
    max_dimension: int,
) -> float:
    """Choose a render scale that never exceeds the configured pixel bound."""
    dimensions = (points_width, points_height)
    if any(not math.isfinite(value) or value <= 0 for value in dimensions):
        raise ValueError("PDF page dimensions must be finite and positive.")
    if dpi <= 0 or max_dimension <= 0:
        raise ValueError("PDF render DPI and maximum dimension must be positive.")

    requested_scale = min(dpi / 72.0, 3.0)
    maximum_safe_scale = max_dimension / max(points_width, points_height)
    # Do not impose a minimum scale: extremely large pages must be reduced
    # below 0.25 when required to keep raster dimensions within max_dimension.
    return min(requested_scale, maximum_safe_scale)



def _read_exactly(stream, size: int) -> bytes:
    if size < 0:
        raise ValueError("PDF worker input length must not be negative.")
    chunks = bytearray()
    while len(chunks) < size:
        chunk = stream.read(size - len(chunks))
        if not chunk:
            raise EOFError("PDF worker input ended before the declared length.")
        chunks.extend(chunk)
    return bytes(chunks)


def _render_page_png(pdf, page_number: int, header: dict, page_count: int) -> bytes:
    from PIL import Image
    dpi = min(int(header.get("dpi", 150)), 200)
    max_dim = int(header.get("max_dim", 3508))
    page = pdf[page_number - 1]
    pil_img = None
    watermarked = None
    try:
        pts_w, pts_h = page.get_size()
        scale = _bounded_render_scale(pts_w, pts_h, dpi, max_dim)
        bitmap = page.render(scale=scale)
        try:
            pil_img = bitmap.to_pil()
        finally:
            bitmap.close()
    finally:
        page.close()

    try:
        watermarked = _paint_diagonal_watermark(
            page_image=pil_img,
            recipient_label=str(header["recipient_label"]),
            activation_ref=str(header["activation_ref"]),
            page_number=page_number,
            page_count=page_count,
        )
        out_buf = BytesIO()
        watermarked.save(out_buf, format="PNG", optimize=True)
        return out_buf.getvalue()
    finally:
        if watermarked is not None:
            watermarked.close()
        if pil_img is not None:
            pil_img.close()


def _run_batch(header: dict, pdf_bytes: bytes) -> int:
    import pypdfium2 as pdfium

    if not pdf_bytes or not pdf_bytes.startswith(b"%PDF-"):
        sys.stderr.write("Invalid PDF payload.\\n")
        return 3

    max_pages = int(header.get("max_pages", 100))
    pdf = pdfium.PdfDocument(pdf_bytes)
    try:
        page_count = len(pdf)
        if page_count < 1:
            sys.stderr.write("PDF contains zero pages.\\n")
            return 4
        if page_count > max_pages:
            sys.stderr.write(f"PDF exceeds maximum page limit ({max_pages}).\\n")
            return 5

        while True:
            command_line = sys.stdin.buffer.readline()
            if not command_line:
                sys.stderr.write("PDF render session ended without a finish command.\\n")
                return 2
            command = json.loads(command_line.decode("utf-8"))
            if command.get("action") == "finish":
                return 0
            page_number = int(command.get("page_number", 0))
            if page_number < 1 or page_number > page_count:
                sys.stderr.write("Page number out of range.\\n")
                return 6

            png_bytes = _render_page_png(pdf, page_number, header, page_count)
            sys.stdout.buffer.write(struct.pack(">BI", 0, len(png_bytes)))
            sys.stdout.buffer.write(png_bytes)
            sys.stdout.buffer.flush()
    finally:
        pdf.close()


def _run() -> int:
    header_line = sys.stdin.buffer.readline()
    if not header_line:
        sys.stderr.write("Missing worker header.\n")
        return 2

    header = json.loads(header_line.decode("utf-8"))
    _apply_rlimits(
        memory_mb=int(header.get("memory_mb", 256)),
        cpu_seconds=int(header.get("cpu_seconds", 8)),
    )

    max_pdf_bytes = int(header.get("max_pdf_bytes", 20_971_520))
    if max_pdf_bytes <= 0:
        sys.stderr.write("Invalid PDF byte limit.\\n")
        return 2
    if header.get("action") == "render_batch":
        pdf_size = int(header.get("pdf_size", 0))
        if pdf_size <= 0 or pdf_size > max_pdf_bytes:
            sys.stderr.write("Invalid PDF batch payload length.\\n")
            return 8
        pdf_bytes = _read_exactly(sys.stdin.buffer, pdf_size)
        return _run_batch(header, pdf_bytes)

    pdf_bytes = sys.stdin.buffer.read(max_pdf_bytes + 1)
    if len(pdf_bytes) > max_pdf_bytes:
        sys.stderr.write("PDF exceeds maximum upload size.\\n")
        return 8
    if not pdf_bytes or not pdf_bytes.startswith(b"%PDF-"):
        sys.stderr.write("Invalid PDF payload.\n")
        return 3

    # Load native PDF/rasterization libraries only after process limits are active.
    from PIL import Image
    import pypdfium2 as pdfium

    max_pages = int(header.get("max_pages", 100))
    action = header.get("action")

    pdf = pdfium.PdfDocument(pdf_bytes)
    try:
        page_count = len(pdf)
        if page_count < 1:
            sys.stderr.write("PDF contains zero pages.\n")
            return 4
        if page_count > max_pages:
            sys.stderr.write(f"PDF exceeds maximum page limit ({max_pages}).\n")
            return 5

        if action == "inspect":
            sys.stdout.buffer.write(json.dumps({"page_count": page_count}).encode("utf-8"))
            sys.stdout.buffer.flush()
            return 0

        if action != "render":
            sys.stderr.write("Unknown worker action.\n")
            return 2

        page_number = int(header["page_number"])
        if page_number < 1 or page_number > page_count:
            sys.stderr.write("Page number out of range.\n")
            return 6

        dpi = min(int(header.get("dpi", 150)), 200)
        max_dim = int(header.get("max_dim", 3508))
        page = pdf[page_number - 1]
        try:
            pts_w, pts_h = page.get_size()
            scale = _bounded_render_scale(pts_w, pts_h, dpi, max_dim)

            bitmap = page.render(scale=scale)
            try:
                pil_img = bitmap.to_pil()
            finally:
                bitmap.close()
        finally:
            page.close()

        watermarked = _paint_diagonal_watermark(
            page_image=pil_img,
            recipient_label=str(header["recipient_label"]),
            activation_ref=str(header["activation_ref"]),
            page_number=page_number,
            page_count=page_count,
        )
        out_buf = BytesIO()
        watermarked.save(out_buf, format="PNG", optimize=True)
        sys.stdout.buffer.write(out_buf.getvalue())
        sys.stdout.buffer.flush()
        return 0
    finally:
        pdf.close()


if __name__ == "__main__":
    try:
        raise SystemExit(_run())
    except SystemExit:
        raise
    except Exception:
        sys.stderr.write("PDF worker execution failed.\n")
        raise SystemExit(7)
