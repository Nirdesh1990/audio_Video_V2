"""Scene / music-video composition.

MVP approach (instructions.md section 14): rather than promising full generative scene video,
compose reliable per-scene visual variety on top of the already lip-synced character clip using
FFmpeg's drawbox/drawtext filters (color-coded tint bar + scene caption that change at scene
boundaries), then re-mux with the original song audio so duration/sync are guaranteed.
"""
import os
import re
import subprocess

import config

SCENE_COLORS = {
    "INTRO": "0x3B82F6",
    "VERSE": "0x14B8A6",
    "CHORUS": "0xF97316",
    "BRIDGE": "0xA855F7",
}


def _sanitize_text(text: str) -> str:
    text = text or ""
    text = re.sub(r"[:'%\\\[\]]", "", text)
    return text[:60]


def _run_ffmpeg(args: list[str]) -> None:
    cmd = ["ffmpeg", "-y", *args]
    result = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    if result.returncode != 0:
        raise RuntimeError(f"ffmpeg failed: {result.stdout.decode(errors='ignore')[-2000:]}")


def compose(character_video_path: str, audio_path: str, scenes: list[dict], output_path: str,
            resolution: str | None) -> dict:
    target_w, target_h = config.resolve_resolution(resolution)
    os.makedirs(os.path.dirname(output_path), exist_ok=True)

    filters = [f"scale={target_w}:{target_h}"]
    for scene in scenes or []:
        start = scene.get("start", 0)
        end = scene.get("end", 0)
        scene_type = scene.get("type", "SCENE")
        color = SCENE_COLORS.get(scene_type, "0x64748B")
        caption = _sanitize_text(scene.get("visualPrompt", scene_type))

        bar_h = max(10, int(target_h * 0.06))
        filters.append(
            f"drawbox=x=0:y=0:w={target_w}:h={bar_h}:color={color}@0.55:t=fill:"
            f"enable='between(t,{start},{end})'"
        )
        filters.append(
            "drawtext=text='" + caption.replace("'", "") + "':fontcolor=white:fontsize=" +
            str(max(14, int(target_h * 0.03))) +
            f":x=(w-text_w)/2:y=h-{int(target_h * 0.08)}:box=1:boxcolor=black@0.4:boxborderw=6:"
            f"enable='between(t,{start},{end})'"
        )

    filter_complex = ",".join(filters)

    # No "-shortest": the character lip-sync video is generated to cover the full audio duration,
    # so removing "-shortest" guarantees the original song audio is never truncated and the final
    # video duration matches the source audio.
    _run_ffmpeg([
        "-i", character_video_path,
        "-i", audio_path,
        "-filter_complex", f"[0:v]{filter_complex}[vout]",
        "-map", "[vout]",
        "-map", "1:a:0",
        "-c:v", "libx264",
        "-pix_fmt", "yuv420p",
        "-c:a", "aac",
        output_path,
    ])

    return {"finalVideoPath": output_path}
