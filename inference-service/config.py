"""Configuration for the inference service. All values are overridable via environment variables."""
import os

HOST = os.environ.get("INFERENCE_HOST", "0.0.0.0")
PORT = int(os.environ.get("INFERENCE_PORT", "8000"))

# Which lip-sync engine to use. SIMPLE is a dependency-light energy-driven mouth animator that
# works out of the box. SADTALKER requires manually installing SadTalker + checkpoints separately
# (see README.md) and is used only if LIPSYNC_PROVIDER=SADTALKER and the checkpoints are present.
LIPSYNC_PROVIDER = os.environ.get("LIPSYNC_PROVIDER", "SIMPLE").upper()

CHARACTER_PROVIDER = os.environ.get("CHARACTER_PROVIDER", "LOCAL").upper()

VOCAL_SEPARATION_ENABLED = os.environ.get("VOCAL_SEPARATION_ENABLED", "false").lower() == "true"

HF_API_KEY = os.environ.get("HF_API_KEY", "")

DEFAULT_FPS = int(os.environ.get("VIDEO_FPS", "25"))

RESOLUTIONS = {
    "480p": (854, 480),
    "720p": (1280, 720),
    "1080p": (1920, 1080),
}


def resolve_resolution(name: str | None) -> tuple[int, int]:
    if not name:
        return RESOLUTIONS["720p"]
    return RESOLUTIONS.get(name.lower(), RESOLUTIONS["720p"])
