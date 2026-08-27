"""FastAPI inference service.

Endpoints operate on file paths under the shared `storage/jobs/{jobId}/...` tree (both the Spring
Boot process and this process run on the same machine), so large media is never re-uploaded over
HTTP - only small JSON payloads are exchanged.
"""
import logging
import os

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel

import audio_analyzer
import character_generator
import config
import lipsync_runner
import scene_planner
import video_composer

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("inference-service")

app = FastAPI(title="Audio-to-Visual Inference Service")


@app.get("/health")
def health():
    return {"status": "UP", "lipsyncProvider": config.LIPSYNC_PROVIDER}


class AnalyzeAudioRequest(BaseModel):
    audioPath: str


@app.post("/analyze-audio")
def analyze_audio(req: AnalyzeAudioRequest):
    if not os.path.exists(req.audioPath):
        raise HTTPException(status_code=400, detail=f"Audio file not found: {req.audioPath}")
    try:
        result = audio_analyzer.analyze(req.audioPath)
        result["scenes"] = scene_planner.plan_scenes(result["durationSeconds"])
        return result
    except Exception as e:
        logger.exception("Audio analysis failed")
        raise HTTPException(status_code=422, detail=f"Audio analysis failed: {e}")


class GenerateCharacterRequest(BaseModel):
    imagePath: str | None = None
    prompt: str | None = None
    style: str | None = None
    outputPath: str


@app.post("/generate-character")
def generate_character(req: GenerateCharacterRequest):
    try:
        return character_generator.generate(req.imagePath, req.prompt, req.style, req.outputPath)
    except Exception as e:
        logger.exception("Character generation failed")
        raise HTTPException(status_code=422, detail=f"Character generation failed: {e}")


class GenerateLipsyncRequest(BaseModel):
    characterPath: str
    audioPath: str
    outputPath: str
    fps: int = config.DEFAULT_FPS
    resolution: str | None = "720p"


@app.post("/generate-lipsync")
def generate_lipsync(req: GenerateLipsyncRequest):
    if not os.path.exists(req.characterPath):
        raise HTTPException(status_code=400, detail=f"Character image not found: {req.characterPath}")
    if not os.path.exists(req.audioPath):
        raise HTTPException(status_code=400, detail=f"Audio file not found: {req.audioPath}")
    try:
        return lipsync_runner.generate(req.characterPath, req.audioPath, req.outputPath, req.fps, req.resolution)
    except Exception as e:
        logger.exception("Lip-sync generation failed")
        raise HTTPException(status_code=422, detail=f"Lip-sync generation failed: {e}")


class ComposeVideoRequest(BaseModel):
    characterVideoPath: str
    audioPath: str
    scenes: list[dict] = []
    outputPath: str
    resolution: str | None = "720p"


@app.post("/compose-video")
def compose_video(req: ComposeVideoRequest):
    if not os.path.exists(req.characterVideoPath):
        raise HTTPException(status_code=400, detail=f"Character video not found: {req.characterVideoPath}")
    try:
        return video_composer.compose(req.characterVideoPath, req.audioPath, req.scenes, req.outputPath, req.resolution)
    except Exception as e:
        logger.exception("Video composition failed")
        raise HTTPException(status_code=422, detail=f"Video composition failed: {e}")


if __name__ == "__main__":
    import uvicorn
    uvicorn.run("main:app", host=config.HOST, port=config.PORT, reload=False)
