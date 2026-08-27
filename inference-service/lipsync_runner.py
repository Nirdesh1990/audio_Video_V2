"""Lip-sync generation.

Default provider: SIMPLE - an energy-driven mouth animator. It does not require any deep-learning
model or GPU, so the pipeline works end-to-end out of the box. It detects the character's face with
OpenCV's bundled Haar cascade, then animates mouth openness frame-by-frame from the audio's RMS
amplitude envelope, giving a genuine (if visually simple) audio-synchronized mouth movement.

Optional provider: SADTALKER - only used when LIPSYNC_PROVIDER=SADTALKER and a working SadTalker
checkout + checkpoints exist under models/SadTalker (see README.md). This is NOT installed by
default because the checkpoints are multiple gigabytes and require manual download.
"""
import os
import subprocess

import cv2
import numpy as np

import config
from audio_analyzer import rms_envelope


def _detect_face_box(gray_image: np.ndarray) -> tuple[int, int, int, int] | None:
    cascade_path = cv2.data.haarcascades + "haarcascade_frontalface_default.xml"
    cascade = cv2.CascadeClassifier(cascade_path)
    faces = cascade.detectMultiScale(gray_image, scaleFactor=1.1, minNeighbors=5, minSize=(60, 60))
    if len(faces) == 0:
        return None
    # pick the largest detected face
    faces = sorted(faces, key=lambda f: f[2] * f[3], reverse=True)
    x, y, w, h = faces[0]
    return int(x), int(y), int(w), int(h)


def _mouth_region(image_shape: tuple[int, int], face_box: tuple[int, int, int, int] | None) -> dict:
    h_img, w_img = image_shape
    if face_box is None:
        # fallback: assume a centered portrait, mouth roughly in the lower-middle third
        cx, cy = w_img // 2, int(h_img * 0.52)
        mw, mh = int(w_img * 0.14), int(h_img * 0.05)
    else:
        fx, fy, fw, fh = face_box
        cx = fx + fw // 2
        cy = fy + int(fh * 0.78)
        mw = int(fw * 0.4)
        mh = int(fh * 0.12)
    return {"cx": cx, "cy": cy, "max_w": mw, "max_h": mh}


def _run_ffmpeg(*args: str) -> None:
    cmd = ["ffmpeg", "-y", *args]
    result = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    if result.returncode != 0:
        raise RuntimeError(f"ffmpeg failed: {result.stdout.decode(errors='ignore')[-2000:]}")


def _generate_simple(character_path: str, audio_path: str, output_path: str, fps: int,
                      resolution: str | None) -> dict:
    target_w, target_h = config.resolve_resolution(resolution)

    image = cv2.imread(character_path)
    if image is None:
        raise ValueError(f"Could not read character image: {character_path}")

    # letterbox/resize the character portrait onto the target canvas
    ih, iw = image.shape[:2]
    scale = min(target_w / iw, target_h / ih)
    new_w, new_h = int(iw * scale), int(ih * scale)
    resized = cv2.resize(image, (new_w, new_h))
    canvas_base = np.full((target_h, target_w, 3), (15, 15, 20), dtype=np.uint8)
    x_off = (target_w - new_w) // 2
    y_off = (target_h - new_h) // 2
    canvas_base[y_off:y_off + new_h, x_off:x_off + new_w] = resized

    gray = cv2.cvtColor(resized, cv2.COLOR_BGR2GRAY)
    face_box = _detect_face_box(gray)
    mouth = _mouth_region((new_h, new_w), face_box)
    mouth_cx = mouth["cx"] + x_off
    mouth_cy = mouth["cy"] + y_off

    envelope = rms_envelope(audio_path, fps)
    if len(envelope) == 0:
        envelope = np.zeros(1)

    silent_path = output_path.replace(".mp4", "_silent.mp4")
    os.makedirs(os.path.dirname(output_path), exist_ok=True)
    writer = cv2.VideoWriter(silent_path, cv2.VideoWriter_fourcc(*"mp4v"), fps, (target_w, target_h))

    for openness in envelope:
        frame = canvas_base.copy()
        bob = int(6 * openness) if openness > 0.6 else 0
        w_axis = max(2, int(mouth["max_w"] * (0.35 + 0.65 * openness)))
        h_axis = max(2, int(mouth["max_h"] * (0.2 + 0.8 * openness)))
        cv2.ellipse(frame, (mouth_cx, mouth_cy - bob), (w_axis, h_axis), 0, 0, 360, (35, 30, 90), -1)
        writer.write(frame)
    writer.release()

    # No "-shortest" here: the silent video is generated with exactly enough frames for the full
    # audio duration (see rms_envelope), so removing "-shortest" prevents the audio from being
    # truncated and keeps the final duration in sync with the source audio.
    _run_ffmpeg(
        "-i", silent_path,
        "-i", audio_path,
        "-map", "0:v:0", "-map", "1:a:0",
        "-c:v", "libx264",
        "-pix_fmt", "yuv420p",
        "-c:a", "aac",
        output_path,
    )
    os.remove(silent_path)

    variance = float(np.std(envelope))
    confidence = round(min(0.95, max(0.6, 0.6 + variance * 2)), 3)

    return {"videoPath": output_path, "confidence": confidence, "providerUsed": "SIMPLE"}


def _generate_sadtalker(character_path: str, audio_path: str, output_path: str, fps: int,
                         resolution: str | None) -> dict:
    sadtalker_dir = os.path.join(os.path.dirname(__file__), "models", "SadTalker")
    if not os.path.isdir(sadtalker_dir):
        raise RuntimeError(
            "LIPSYNC_PROVIDER=SADTALKER but no SadTalker checkout was found at "
            f"{sadtalker_dir}. Clone https://github.com/OpenTalker/SadTalker and download its "
            "checkpoints there, or set LIPSYNC_PROVIDER=SIMPLE."
        )
    raise RuntimeError(
        "SadTalker integration is a manual extension point (see README.md 'Optional: real "
        "SadTalker integration'). Install it, then wire its CLI invocation here."
    )


def generate(character_path: str, audio_path: str, output_path: str, fps: int = config.DEFAULT_FPS,
             resolution: str | None = "720p") -> dict:
    if config.LIPSYNC_PROVIDER == "SADTALKER":
        return _generate_sadtalker(character_path, audio_path, output_path, fps, resolution)
    return _generate_simple(character_path, audio_path, output_path, fps, resolution)
