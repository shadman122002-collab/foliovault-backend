import pytest

from app.pdf_worker import _bounded_render_scale


def test_letter_page_uses_requested_dpi():
    scale = _bounded_render_scale(612.0, 792.0, 150, 3508)
    assert scale == pytest.approx(150.0 / 72.0)
    assert max(612.0 * scale, 792.0 * scale) <= 3508


def test_oversized_page_scales_below_old_quarter_scale_floor():
    width = 30_000.0
    height = 25_000.0
    scale = _bounded_render_scale(width, height, 150, 3508)

    assert scale < 0.25
    assert max(width * scale, height * scale) <= 3508


@pytest.mark.parametrize(
    ("width", "height", "dpi", "max_dimension"),
    [
        (0.0, 792.0, 150, 3508),
        (612.0, float("nan"), 150, 3508),
        (612.0, 792.0, 0, 3508),
        (612.0, 792.0, 150, 0),
    ],
)
def test_invalid_page_render_bounds_are_rejected(width, height, dpi, max_dimension):
    with pytest.raises(ValueError):
        _bounded_render_scale(width, height, dpi, max_dimension)
