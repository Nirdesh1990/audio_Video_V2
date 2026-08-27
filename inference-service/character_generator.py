"""Character selection/generation.

Priority (instructions.md section 7):
1. User uploaded image
2. Local generative pipeline (not bundled by default - see README for optional SDXL setup)
3. Optional Hugging Face provider (only if HF_API_KEY is set)
4. Default local placeholder character
"""
import os
import shutil

from PIL import Image, ImageDraw

import config


def _draw_default_character(output_path: str, size: tuple[int, int] = (512, 512)) -> None:
    """Draws a simple, stable, front-facing placeholder portrait with a clearly visible mouth."""
    w, h = size
    img = Image.new("RGB", (w, h), (30, 41, 59))
    draw = ImageDraw.Draw(img)

    # shoulders
    draw.ellipse([w * 0.15, h * 0.62, w * 0.85, h * 1.15], fill=(51, 65, 85))
    # neck
    draw.rectangle([w * 0.42, h * 0.5, w * 0.58, h * 0.68], fill=(214, 176, 150))
    # head
    draw.ellipse([w * 0.28, h * 0.15, w * 0.72, h * 0.62], fill=(224, 187, 160))
    # eyes
    eye_y = h * 0.34
    draw.ellipse([w * 0.38, eye_y, w * 0.44, eye_y + h * 0.04], fill=(30, 30, 30))
    draw.ellipse([w * 0.56, eye_y, w * 0.62, eye_y + h * 0.04], fill=(30, 30, 30))
    # nose
    draw.line([(w * 0.5, h * 0.38), (w * 0.5, h * 0.46)], fill=(180, 140, 120), width=3)
    # mouth (neutral, closed) - lip-sync stage will redraw this region per frame
    draw.ellipse([w * 0.43, h * 0.5, w * 0.57, h * 0.55], fill=(150, 60, 60))

    img.save(output_path)


def generate(image_path: str | None, prompt: str | None, style: str | None, output_path: str) -> dict:
    os.makedirs(os.path.dirname(output_path), exist_ok=True)

    if image_path and os.path.exists(image_path):
        try:
            with Image.open(image_path) as im:
                im.convert("RGB").save(output_path)
            return {"characterPath": output_path, "providerUsed": "USER_IMAGE"}
        except Exception:
            # Fall through to default rather than failing the whole job.
            pass

    if config.CHARACTER_PROVIDER == "HUGGINGFACE" and config.HF_API_KEY:
        # Optional provider left as an extension point; not implemented by default so the
        # application never depends on a hosted API being reachable.
        pass

    _draw_default_character(output_path)
    return {"characterPath": output_path, "providerUsed": "DEFAULT"}
