# Audio-to-Visual Music Video Generator

Upload a song and get back an AI-assisted music video: a character whose mouth movement is
synchronized to the song's audio energy, composited over scene backgrounds that change with the
song's timeline. Architecture and requirements are fully specified in [instructions.md](instructions.md).

## Stack

- **Backend**: Java 17, Spring Boot 3, H2 in-memory DB, REST API, async job orchestration.
- **Inference service**: Python 3.10/3.11, FastAPI, librosa, OpenCV, Pillow, FFmpeg.
- **Frontend**: plain HTML/CSS/JavaScript, served as static files by Spring Boot, with a live
  animated progress bar.

## Important: default lip-sync provider

This project ships with `LIPSYNC_PROVIDER=SIMPLE` by default: a dependency-light, energy-driven
mouth animator (OpenCV face detection + RMS-audio-driven mouth ellipse). It requires **no GPU, no
multi-gigabyte model download, and no PyTorch**, so the full pipeline runs end-to-end immediately
after `pip install -r requirements.txt`.

`instructions.md` specifies **SadTalker** as the target high-quality lip-sync engine. SadTalker
requires manually cloning its repository and downloading several GB of checkpoints, which this
environment cannot do for you automatically. To upgrade to SadTalker:

1. `git clone https://github.com/OpenTalker/SadTalker inference-service/models/SadTalker`
2. Follow SadTalker's README to download its checkpoints into that folder.
3. Install SadTalker's own `requirements.txt` (PyTorch + CUDA versions must match your GPU/driver).
4. Implement the CLI invocation in `_generate_sadtalker()` in
   [inference-service/lipsync_runner.py](inference-service/lipsync_runner.py) (currently a clearly
   marked extension point that raises an explicit error instead of silently pretending to work).
5. Set the environment variable `LIPSYNC_PROVIDER=SADTALKER` before starting the inference service.

Never use the original Wav2Lip pretrained weights as the default engine — see instructions.md
section 2 for the licensing rationale.

## Prerequisites

- JDK 17+
- Maven 3.9+
- **Python 3.10 or 3.11 specifically.** Newer versions (e.g. 3.13/3.14) do not yet have prebuilt
  wheels for `numpy`/`librosa` on Windows and will fail to install unless you have a C/C++ build
  toolchain configured. If `py -0p` shows only a newer Python, install 3.11 from
  https://www.python.org/downloads/release/python-3119/ side-by-side (it does not need to replace
  your default Python) and point `scripts\start-inference.bat` / your venv creation at it, e.g.
  `C:\Users\<you>\AppData\Local\Programs\Python\Python311\python.exe -m venv venv`.
- FFmpeg (must be on PATH — verify with `ffmpeg -version`). If you don't have it, download a
  Windows build from https://www.gyan.dev/ffmpeg/builds/ (the "essentials" zip), extract it
  anywhere, and add its `bin` folder to your PATH environment variable.

Run `scripts\check-dependencies.bat` to verify all of the above.

> **Verified**: this exact project was built and run end-to-end in a clean Windows environment
> that initially had only Python 3.14 and no FFmpeg. After installing Python 3.11 and FFmpeg as
> described above, a full job (upload → analyze → character → lip-sync → compose → validate →
> `COMPLETE`/`WARNING`) produced a playable MP4 with correct H.264/AAC streams and duration exactly
> matching the source audio, through the real REST API — not a mocked test.

## Running

Open two terminals (or use VS Code's integrated terminal):

**Terminal 1 — inference service**

```bat
scripts\start-inference.bat
```

This creates a virtualenv, installs `inference-service/requirements.txt`, and starts FastAPI on
`http://localhost:8000`.

**Terminal 2 — backend + frontend**

```bat
scripts\start-backend.bat
```

This starts Spring Boot on `http://localhost:8080`, which also serves the frontend.

Open `http://localhost:8080` in a browser, upload a short audio file (≤ 60 seconds by default —
configurable via `app.max-audio-duration-seconds` in
[backend/src/main/resources/application.yml](backend/src/main/resources/application.yml)), and
click **GENERATE VIDEO**. Progress updates every 2 seconds via polling; the final video plays
in-browser once the job reaches `COMPLETE`/`WARNING`.

## Project layout

```text
backend/               Spring Boot application (Java)
inference-service/      FastAPI application (Python)
storage/jobs/{jobId}/   Per-job input/analysis/intermediate/output files (created at runtime)
scripts/                Windows batch helpers to run each service
instructions.md         Full architecture/requirements specification
```

## Configuration

Environment variables (PowerShell examples):

```powershell
$env:LIPSYNC_PROVIDER="SIMPLE"          # or SADTALKER once installed
$env:CHARACTER_PROVIDER="LOCAL"
$env:VOCAL_SEPARATION_ENABLED="false"
$env:HF_API_KEY=""                       # optional, never commit real keys
```

Backend settings live in `backend/src/main/resources/application.yml` under the `app.*` prefix.

## Known MVP limitations

- Lip-sync is energy-driven, not phoneme/viseme-accurate (see "Default lip-sync provider" above).
- Scenes are composed as color-coded tint bars + captions over the character clip, not fully
  generated cinematic backgrounds (see instructions.md section 14).
- Vocal separation (Demucs) is not implemented; `VOCAL_SEPARATION_ENABLED` is a documented
  extension point.
- Character generation falls back to a deterministic placeholder portrait unless the user uploads
  their own image; no local Stable Diffusion pipeline is bundled by default.
