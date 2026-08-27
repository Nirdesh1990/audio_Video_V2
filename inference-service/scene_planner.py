"""Deterministic beat-based scene planning (instructions.md section 10). No LLM required."""

SCENE_TYPES = ["INTRO", "VERSE", "CHORUS", "BRIDGE"]
SCENE_PROMPTS = {
    "INTRO": "singer in cinematic studio, soft lighting",
    "VERSE": "singer on stage, moody blue lighting",
    "CHORUS": "dramatic concert stage with bright lights",
    "BRIDGE": "singer in abstract glowing background",
}

SEGMENT_SECONDS = 15.0


def plan_scenes(duration_seconds: float) -> list[dict]:
    scenes = []
    start = 0.0
    i = 0
    while start < duration_seconds:
        end = min(start + SEGMENT_SECONDS, duration_seconds)
        scene_type = SCENE_TYPES[i % len(SCENE_TYPES)]
        scenes.append({
            "start": round(start, 3),
            "end": round(end, 3),
            "type": scene_type,
            "visualPrompt": SCENE_PROMPTS[scene_type],
        })
        start = end
        i += 1
    return scenes
