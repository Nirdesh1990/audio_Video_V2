# Project: Audio-to-Visual Music Video Generator with AI Character + Lip Sync

## 1. Objective

Build a locally runnable application where the user uploads an audio song and the system generates a complete music video.

### Required user experience

Input:
- Audio file: MP3/WAV/M4A/other FFmpeg-supported audio.
- Optional character image.
- Optional character description/prompt.
- Optional visual style.
- Optional video resolution.

Output:
- MP4 music video.
- Generated/selected human-like character.
- Character mouth/lips synchronized to the vocal/audio track.
- Head/facial motion where supported.
- Visual scenes that change according to the song's duration, beat/energy and configurable scene prompts.
- Final video duration synchronized to the source audio.
- Audio must be preserved in the final video.
- The application must expose progress and errors.

### Important feasibility requirement

Do NOT design the project around the assumption that a free model can reliably create a brand-new cinematic, photorealistic, full-body music video directly from an audio song.

The reliable free/open-source architecture is a pipeline:

1. Analyze the song.
2. Generate/select a character image.
3. Generate a talking/singing face video from the character + audio.
4. Generate or assemble visual scenes around that character.
5. Apply beat/scene timing.
6. Compose all scenes with FFmpeg.
7. Preserve the original audio.
8. Validate audio/video duration and lip-sync output.

The first release should prioritize **high-quality facial/lip synchronization and stable end-to-end generation**. Full cinematic body animation is an optional future enhancement.

---

## 2. Critical model/licensing decision

### Do NOT use the original Wav2Lip pretrained model as the default dependency

The original Wav2Lip repository describes its open-source version as for personal/research/non-commercial use. Therefore it must not be described in this project as an unrestricted free commercial component.

Reference:
- https://github.com/Rudrabha/Wav2Lip

### Primary lip-sync engine

Use **SadTalker** as the default open-source engine.

SadTalker supports:

- portrait image + audio -> talking-head video
- facial/head motion
- offline inference
- Apache 2.0 project license in the current project repository

Reference:
- https://github.com/OpenTalker/SadTalker

### Optional Wav2Lip adapter

Implement Wav2Lip as an optional provider only.

The backend must support:

```text
LIPSYNC_PROVIDER=SADTALKER
```

and optionally:

```text
LIPSYNC_PROVIDER=WAV2LIP
```

The Wav2Lip provider must display/record a license warning and must not be enabled by default for a commercial deployment.

---

# 3. Target Architecture

Use:

- Java 17+
- Spring Boot 3.x
- HTML5
- CSS3
- Vanilla JavaScript
- H2 in-memory database
- Python 3.10/3.11 inference service
- FastAPI
- PyTorch
- SadTalker
- FFmpeg
- OpenCV
- Librosa
- NumPy

Spring Boot is the application/orchestration layer.

Python is the AI inference layer.

Do not attempt to run PyTorch/SadTalker directly inside Java.

---

# 4. High-Level Architecture

```text
                         USER
                           |
                           v
              +-------------------------+
              | HTML / CSS / JavaScript |
              +------------+------------+
                           |
                           | POST /api/jobs
                           v
              +-------------------------+
              | Spring Boot 3.x         |
              | Java 17+                |
              |                         |
              | - REST API              |
              | - Job orchestration     |
              | - H2 job state          |
              | - File management       |
              | - Progress tracking     |
              +------------+------------+
                           |
          +----------------+----------------+
          |                                 |
          v                                 v
+-----------------------+       +--------------------------+
| Audio Analysis        |       | Character Generation     |
| Python/FastAPI        |       | Local or optional API    |
|                       |       |                          |
| FFmpeg                |       | Stable Diffusion/SDXL    |
| Librosa               |       | or user image            |
| Beat/energy analysis  |       +--------------------------+
+-----------+-----------+
            |
            v
+-----------------------------------------------------------+
| AI Video Generation / Inference Service                   |
|                                                           |
|  Character Image + Audio                                  |
|             |                                             |
|             v                                             |
|       SadTalker                                            |
|             |                                             |
|             v                                             |
|   Talking/Singing Character Video                          |
+-------------------------+---------------------------------+
                          |
                          v
+-----------------------------------------------------------+
| Scene / Music Video Composer                              |
|                                                           |
| - Beat aligned scene boundaries                           |
| - Background images/video                                 |
| - Character video                                          |
| - Transitions                                               |
| - Optional camera zoom/pan                                  |
| - FFmpeg composition                                        |
+-------------------------+---------------------------------+
                          |
                          v
                 +------------------+
                 | final_video.mp4  |
                 +------------------+
                          |
                          v
                      Browser
```

---

# 5. Repository Structure

```text
audio-to-visual-music-video/
│
├── backend/
│   ├── pom.xml
│   └── src/
│       └── main/
│           ├── java/com/aivideo/app/
│           │   ├── AiVideoApplication.java
│           │   │
│           │   ├── controller/
│           │   │   ├── JobController.java
│           │   │   ├── VideoController.java
│           │   │   └── HealthController.java
│           │   │
│           │   ├── service/
│           │   │   ├── JobService.java
│           │   │   ├── AudioAnalysisClient.java
│           │   │   ├── InferenceClient.java
│           │   │   ├── CharacterGenerationClient.java
│           │   │   ├── VideoCompositionClient.java
│           │   │   └── StorageService.java
│           │   │
│           │   ├── entity/
│           │   │   └── Job.java
│           │   │
│           │   ├── repository/
│           │   │   └── JobRepository.java
│           │   │
│           │   ├── dto/
│           │   │   ├── JobRequest.java
│           │   │   ├── JobResponse.java
│           │   │   ├── ProgressResponse.java
│           │   │   └── SceneResponse.java
│           │   │
│           │   ├── model/
│           │   │   ├── JobStatus.java
│           │   │   └── LipsyncProvider.java
│           │   │
│           │   └── config/
│           │       └── AppConfig.java
│           │
│           └── resources/
│               ├── application.yml
│               └── static/
│                   ├── index.html
│                   ├── style.css
│                   └── app.js
│
├── inference-service/
│   ├── main.py
│   ├── requirements.txt
│   ├── audio_analyzer.py
│   ├── character_generator.py
│   ├── lipsync_runner.py
│   ├── scene_generator.py
│   ├── video_composer.py
│   ├── config.py
│   ├── models/
│   └── generated/
│
├── storage/
│   └── jobs/
│       └── {jobId}/
│           ├── input/
│           │   ├── audio.*
│           │   └── character.png
│           ├── analysis/
│           │   ├── audio.json
│           │   └── scenes.json
│           ├── intermediate/
│           │   ├── character.mp4
│           │   ├── scene-001.mp4
│           │   └── ...
│           └── output/
│               └── final.mp4
│
├── scripts/
│   ├── start-backend.bat
│   ├── start-inference.bat
│   └── check-dependencies.bat
│
├── README.md
├── .gitignore
└── instructions.md
```

---

# 6. Functional Requirements

## FR-01 Audio Upload

The user can upload:

- MP3
- WAV
- M4A
- AAC
- FLAC
- any format supported by FFmpeg

Maximum initial upload size:

```text
100 MB
```

The application must validate the file before processing.

---

## FR-02 Character Selection

Support three modes.

### Mode A - User image

User uploads:

```text
character.png
```

This is the preferred mode for predictable output.

### Mode B - AI-generated character

User provides:

```text
female Indian pop singer, 25 years old, realistic,
studio portrait, front-facing, symmetrical face,
visible mouth, shoulders visible, cinematic lighting
```

The system generates a portrait.

### Mode C - Default character

If neither image nor prompt is supplied, use a predefined locally stored test character.

This allows the application to work even if external image generation is unavailable.

---

# 7. Character Generation Strategy

Character generation must NOT make the entire application dependent on a free third-party API.

Use this priority:

```text
1. User uploaded image
2. Local Stable Diffusion / SDXL-compatible model
3. Optional Hugging Face provider
4. Default local character image
```

The application must continue working if the external provider is unavailable.

Do not hard-code a Hugging Face API key.

Use:

```text
HF_API_KEY=${HF_API_KEY:}
```

as an optional environment variable.

The system must show:

```text
Character generation provider unavailable.
Using default character.
```

rather than failing the entire job.

---

# 8. Character Image Requirements

The generated image should be:

- front-facing
- single person
- clear face
- visible mouth
- shoulders/chest visible
- realistic or chosen artistic style
- no sunglasses
- no hand covering face
- no extreme side profile
- sufficient resolution
- stable facial identity

Example prompt:

```text
photorealistic professional music singer,
front-facing portrait, shoulders visible,
clear human face, natural mouth,
studio lighting, cinematic photography,
neutral background, high facial detail,
single person
```

Negative prompt:

```text
multiple people, side profile, cropped face,
covered mouth, sunglasses, distorted face,
extra eyes, extra mouth, deformed face,
blurry, low quality
```

---

# 9. Audio Analysis

Before lip-sync generation, analyze the audio.

Use:

- FFmpeg
- Librosa
- NumPy

Extract:

```text
duration
sample rate
channels
BPM
beat timestamps
energy curve
silence intervals
estimated vocal/non-vocal regions where feasible
```

Create:

```text
analysis/audio.json
```

Example:

```json
{
  "durationSeconds": 184.23,
  "bpm": 112.4,
  "beats": [
    0.53,
    1.07,
    1.60
  ],
  "energy": [
    {
      "time": 0.0,
      "value": 0.21
    }
  ]
}
```

---

# 10. Scene Planning

The system must convert audio analysis into a scene plan.

Example:

```json
{
  "scenes": [
    {
      "start": 0.0,
      "end": 12.4,
      "type": "INTRO",
      "visualPrompt": "singer in cinematic studio"
    },
    {
      "start": 12.4,
      "end": 28.7,
      "type": "VERSE",
      "visualPrompt": "singer walking through city at night"
    },
    {
      "start": 28.7,
      "end": 45.2,
      "type": "CHORUS",
      "visualPrompt": "dramatic concert stage with lights"
    }
  ]
}
```

The initial implementation may use deterministic rules instead of an LLM.

Do NOT make an LLM mandatory.

---

# 11. Lip-Sync Pipeline

## Primary pipeline

```text
Character Image
       +
Original Audio
       |
       v
    SadTalker
       |
       v
Talking/Singing Character Video
```

The output must use the same original audio track after video generation.

Use FFmpeg for final muxing.

Example:

```bash
ffmpeg \
  -i silent_character_video.mp4 \
  -i original_audio.wav \
  -map 0:v:0 \
  -map 1:a:0 \
  -c:v libx264 \
  -c:a aac \
  -shortest \
  final_character.mp4
```

---

# 12. Important Lip-Sync Requirement

Do not claim:

```text
100% perfect lip sync
```

as a guaranteed AI capability.

Instead implement automated validation.

The system should:

1. Keep original audio unchanged.
2. Use the exact same audio file for inference and final muxing.
3. Avoid changing audio sample rate after inference unless required.
4. Keep a constant FPS.
5. Match generated video duration to audio duration.
6. Detect missing/invalid video frames.
7. Run a lip-sync confidence check where the selected inference engine supports it.
8. Mark the job as WARNING if confidence is below the configured threshold.

Target:

```text
LIPSYNC_CONFIDENCE_THRESHOLD=0.75
```

The threshold must be configurable.

---

# 13. Singing vs Speech

The uploaded file may be a music song rather than normal speech.

This is important.

A speech-trained lip-sync model can produce weaker results for:

- singing
- screaming
- rap with very fast syllables
- heavy vocal effects
- long instrumental sections
- vocals mixed very low against music

Therefore the application must not assume that raw music audio is always ideal for lip-sync.

Implement an optional vocal-isolation stage:

```text
Original Song
     |
     v
Vocal Separation
     |
     +----> Vocal Track -> Lip Sync
     |
     +----> Original Song -> Final Video Audio
```

The final video MUST retain the original song, not the isolated vocal track.

For the first implementation, make vocal separation optional.

Recommended architecture:

```text
VOCAL_SEPARATION_ENABLED=false
```

When enabled, use a locally runnable open-source source-separation model such as Demucs.

Do not make a third-party hosted API mandatory.

---

# 14. Scene Generation

The project should create more than one static talking-head shot.

However, the first version must use reliable compositing rather than promising fully generated cinematic motion.

Possible scene types:

```text
PORTRAIT
ZOOM_IN
ZOOM_OUT
PAN_LEFT
PAN_RIGHT
CONCERT
CITY
NATURE
STUDIO
ABSTRACT
LYRIC_BACKGROUND
```

Each scene may contain:

- character video
- background
- zoom
- pan
- blur
- particles
- lighting overlay
- transition

FFmpeg should perform the final composition.

---

# 15. Scene Continuity

Character identity should remain stable.

Do NOT generate a completely new character for every scene.

Instead:

```text
ONE CHARACTER
     |
     +--> scene 1
     +--> scene 2
     +--> scene 3
     +--> scene 4
```

Use the same source character image and/or reference where the selected model supports it.

---

# 16. Full-Body Character Requirement

Full-body animation is NOT required for MVP.

MVP output:

```text
head + shoulders + facial movement + background scene changes
```

Phase 2 may introduce:

```text
upper-body motion
pose changes
full-body animation
dance movement
```

Do not block the MVP on full-body generation.

---

# 17. Spring Boot Backend

## Dependencies

Use:

```xml
spring-boot-starter-web
spring-boot-starter-data-jpa
spring-boot-starter-validation
spring-boot-starter-webflux
h2
lombok
```

Use Java 17 or newer.

---

# 18. H2 Database

Use H2 in-memory:

```yaml
spring:
  datasource:
    url: jdbc:h2:mem:lipsyncdb;DB_CLOSE_DELAY=-1
    driver-class-name: org.h2.Driver
    username: sa
    password:

  jpa:
    hibernate:
      ddl-auto: update
```

Important:

The database is intentionally in-memory.

If the application restarts, job history is lost.

Files on disk may remain and should be cleaned up by a startup cleanup task.

---

# 19. Job Entity

Create:

```text
Job
```

Fields:

```text
UUID id
String originalFileName
String audioPath
String characterImagePath
String outputVideoPath
String status
Integer progress
String currentStage
String errorMessage
Double durationSeconds
Instant createdAt
Instant completedAt
```

Statuses:

```text
PENDING
VALIDATING_AUDIO
ANALYZING_AUDIO
GENERATING_CHARACTER
GENERATING_LIPSYNC
COMPOSING_VIDEO
VALIDATING_OUTPUT
COMPLETE
FAILED
```

## 19.1 Status-to-Progress Mapping

The backend is the single source of truth for `progress` (0-100). The frontend must never invent
its own percentage — it only renders the value returned by the API. Use this fixed mapping so the
progress bar moves predictably across stages:

| Status | progress (%) | currentStage label |
|---|---|---|
| PENDING | 0 | "Queued" |
| VALIDATING_AUDIO | 5 | "Validating audio file" |
| ANALYZING_AUDIO | 15 | "Analyzing beats and energy" |
| GENERATING_CHARACTER | 30 | "Preparing character" |
| GENERATING_LIPSYNC | 65 | "Generating synchronized character video" |
| COMPOSING_VIDEO | 85 | "Composing final scenes" |
| VALIDATING_OUTPUT | 95 | "Validating output video" |
| COMPLETE | 100 | "Done" |
| FAILED | last known value | "Failed: <errorMessage>" |

Within a long-running stage (e.g. `GENERATING_LIPSYNC`), the Python service may report finer-grained
sub-progress (0-100 for that stage only); Spring Boot must linearly rescale it into the stage's
percentage band above (e.g. sub-progress 50% inside GENERATING_LIPSYNC → overall 30 + 0.5*(65-30) = 47%)
before storing it on the `Job` entity.

---

# 20. REST API

## Create job

```http
POST /api/jobs
Content-Type: multipart/form-data
```

Fields:

```text
audio        required
image        optional
prompt       optional
style        optional
resolution   optional
```

Response:

```json
{
  "jobId": "uuid",
  "status": "PENDING"
}
```

---

## Get status

```http
GET /api/jobs/{jobId}/status
```

Response:

```json
{
  "jobId": "uuid",
  "status": "GENERATING_LIPSYNC",
  "progress": 68,
  "currentStage": "Generating synchronized character video",
  "errorMessage": null
}
```

---

## Get final video

```http
GET /api/jobs/{jobId}/video
```

Return:

```text
video/mp4
```

Only allow access when status is:

```text
COMPLETE
```

---

## Get job history

```http
GET /api/jobs
```

---

## Delete job

```http
DELETE /api/jobs/{jobId}
```

Delete:

- database record
- generated files
- intermediate files

---

## Health

```http
GET /api/health
```

Return:

```json
{
  "status": "UP"
}
```

---

# 21. Asynchronous Processing

Never run AI generation inside the HTTP request thread.

Use:

```java
@Async
CompletableFuture
```

or a configured:

```java
ThreadPoolTaskExecutor
```

Recommended:

```text
corePoolSize = 1
maxPoolSize = 2
queueCapacity = 5
```

AI generation is CPU/GPU intensive.

Do not start unlimited inference jobs.

---

# 22. Python FastAPI Service

Endpoints:

```http
GET /health
```

```http
POST /analyze-audio
```

```http
POST /generate-character
```

```http
POST /generate-lipsync
```

```http
POST /compose-video
```

```http
GET /jobs/{jobId}
```

The Python service should return job IDs for long-running inference.

Do not keep a long HTTP connection open for several minutes.

---

# 23. Python Requirements

Initial requirements:

```text
fastapi
uvicorn
torch
torchvision
opencv-python
numpy
librosa
soundfile
ffmpeg-python
python-multipart
pydantic
```

Add the exact dependencies required by the selected SadTalker release.

Do NOT blindly mix incompatible PyTorch/CUDA versions.

Pin versions after validating the environment.

---

# 24. FFmpeg

FFmpeg is mandatory.

The application must verify FFmpeg at startup.

Run:

```bash
ffmpeg -version
```

If unavailable, show:

```text
FFmpeg is required but was not found in PATH.
```

Do not silently continue.

---

# 25. Frontend

Use plain:

```text
HTML5
CSS3
JavaScript
Fetch API
```

No React/Vue/Angular is required.

UI:

```text
+------------------------------------------------+
|       AI MUSIC VIDEO GENERATOR                 |
+------------------------------------------------+
| Upload Song                                    |
| [ Choose Audio ]                               |
|                                                |
| Character Image                                |
| [ Optional ]                                   |
|                                                |
| Character Prompt                               |
| [___________________________________________]  |
|                                                |
| Visual Style                                   |
| [ Cinematic ▼ ]                                |
|                                                |
| Resolution                                     |
| [ 720p ▼ ]                                     |
|                                                |
| [ GENERATE VIDEO ]                             |
+------------------------------------------------+
| Progress                                       |
| ███████████████████░░░░ 68%                    |
| Generating synchronized character video        |
+------------------------------------------------+
|                                                |
|              VIDEO PLAYER                      |
|                                                |
+------------------------------------------------+
```

---

# 26. Frontend Progress Bar Requirements

The progress bar is a required UI element, not optional polish.

## Markup

```html
<div class="progress-container" role="progressbar"
     aria-valuemin="0" aria-valuemax="100" aria-valuenow="0" id="progressBar">
  <div class="progress-fill" id="progressFill"></div>
  <span class="progress-label" id="progressLabel">0%</span>
</div>
<p id="stageLabel" class="stage-label">Waiting to start...</p>
<p id="errorLabel" class="error-label" hidden></p>
```

## CSS states

```css
.progress-container {
  width: 100%;
  height: 24px;
  background: #e0e0e0;
  border-radius: 12px;
  overflow: hidden;
  position: relative;
}
.progress-fill {
  height: 100%;
  width: 0%;
  background: #3b82f6;
  transition: width 0.4s ease;
}
.progress-fill.complete { background: #22c55e; }
.progress-fill.failed { background: #ef4444; }
.progress-fill.warning { background: #f59e0b; }
.progress-label {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  font-size: 12px;
  font-weight: 600;
}
```

## Polling and rendering logic

```javascript
let pollTimer = null;

function startPolling(jobId) {
  pollTimer = setInterval(() => fetchStatus(jobId), 2000);
}

async function fetchStatus(jobId) {
  const res = await fetch(`/api/jobs/${jobId}/status`);
  if (!res.ok) return;
  const data = await res.json();
  renderProgress(data);

  if (data.status === "COMPLETE" || data.status === "FAILED") {
    clearInterval(pollTimer);
    if (data.status === "COMPLETE") loadVideo(jobId);
  }
}

function renderProgress(data) {
  const fill = document.getElementById("progressFill");
  const label = document.getElementById("progressLabel");
  const stage = document.getElementById("stageLabel");
  const error = document.getElementById("errorLabel");
  const bar = document.getElementById("progressBar");

  const pct = Math.max(0, Math.min(100, data.progress ?? 0));
  fill.style.width = pct + "%";
  label.textContent = pct + "%";
  bar.setAttribute("aria-valuenow", pct);
  stage.textContent = data.currentStage ?? "";

  fill.classList.remove("complete", "failed", "warning");
  if (data.status === "COMPLETE") fill.classList.add("complete");
  else if (data.status === "FAILED") fill.classList.add("failed");
  else if (data.status === "WARNING") fill.classList.add("warning");

  if (data.status === "FAILED" && data.errorMessage) {
    error.hidden = false;
    error.textContent = data.errorMessage;
  } else {
    error.hidden = true;
  }
}
```

## Requirements

1. Progress bar must update every 2 seconds while a job is active.
2. Progress bar must visually distinguish COMPLETE (green), FAILED (red), and normal in-progress (blue).
3. The current stage name must be shown as text beneath the bar (not just the percentage).
4. Polling must stop once the job reaches `COMPLETE` or `FAILED` to avoid unnecessary requests.
5. On `FAILED`, display `errorMessage` to the user instead of a silent stuck bar.
6. The progress bar must use `role="progressbar"` and `aria-valuenow` for accessibility.
7. Uploading a new job must reset the bar to 0% before polling starts.

---

# 27. Frontend Polling

After creating a job:

```javascript
setInterval(() => {
    fetch(`/api/jobs/${jobId}/status`);
}, 2000);
```

When:

```text
status == COMPLETE
```

load:

```text
/api/jobs/{jobId}/video
```

into:

```html
<video controls></video>
```

Stop polling after:

```text
COMPLETE
FAILED
```

---

# 28. Storage

Use:

```text
storage/jobs/{jobId}/
```

Never store large video binaries in H2.

H2 stores metadata only.

Files stay on disk.

---

# 29. Security

For the MVP:

- validate MIME type
- validate file extension
- enforce file size
- generate UUID-based file names
- never use the original file name as a filesystem path
- sanitize prompts
- prevent `../` path traversal
- never expose arbitrary filesystem paths through REST
- keep API keys in environment variables
- never commit secrets to Git

---

# 30. Configuration

Use environment variables.

Example:

```yaml
app:
  storage-path: ./storage/jobs
  inference-service-url: http://localhost:8000

  lipsync:
    provider: SADTALKER

  character:
    provider: LOCAL

  audio:
    vocal-separation-enabled: false

  video:
    default-resolution: 720p
    fps: 25

huggingface:
  api-key: ${HF_API_KEY:}
```

---

# 31. Provider Abstraction

Create interfaces.

Java:

```java
public interface LipsyncProvider {
    LipsyncResult generate(LipsyncRequest request);
}
```

Implement:

```text
SadTalkerProvider
Wav2LipProvider (optional)
```

Similarly:

```java
public interface CharacterProvider {
    CharacterResult generate(CharacterRequest request);
}
```

Implement:

```text
LocalCharacterProvider
HuggingFaceCharacterProvider
DefaultCharacterProvider
```

This makes third-party APIs replaceable.

---

# 32. Error Handling

Every job stage must have structured errors.

Example:

```json
{
  "status": "FAILED",
  "stage": "GENERATING_LIPSYNC",
  "errorCode": "SADTALKER_FAILED",
  "message": "SadTalker inference failed",
  "retryable": true
}
```

Common errors:

```text
INVALID_AUDIO
AUDIO_TOO_LONG
FFMPEG_NOT_FOUND
INFERENCE_SERVICE_UNAVAILABLE
CHARACTER_GENERATION_FAILED
SADTALKER_FAILED
VIDEO_COMPOSITION_FAILED
OUTPUT_VALIDATION_FAILED
INSUFFICIENT_MEMORY
MODEL_NOT_FOUND
```

---

# 33. Output Validation

Before marking COMPLETE:

Check:

```text
file exists
file size > 0
valid MP4 container
video stream exists
audio stream exists
video duration approximately equals audio duration
FPS is valid
no corrupt frames
```

Use FFprobe:

```bash
ffprobe -v error -show_entries format=duration \
-show_entries stream=codec_type,duration,r_frame_rate \
-of json final.mp4
```

Allowed initial duration difference:

```text
<= 0.20 seconds
```

If outside the threshold, run a final FFmpeg correction.

---

# 34. Audio/Video Synchronization Rules

Use one canonical audio file.

Pipeline:

```text
uploaded audio
      |
      +----> audio analysis
      |
      +----> lip-sync model
      |
      +----> final FFmpeg mux
```

Do not independently re-encode audio at different stages unless required.

Final audio source:

```text
original uploaded song
```

Final command should use:

```text
-shortest
```

where appropriate.

---

# 35. Long Song Handling

Do not initially process unlimited 3-5 minute songs.

MVP:

```text
maximum duration = 60 seconds
```

After the pipeline is stable:

```text
maximum duration = 180 seconds
```

Later:

```text
maximum duration = 300 seconds
```

For long songs, process in chunks.

Example:

```text
0-30 sec
30-60 sec
60-90 sec
...
```

Then concatenate with FFmpeg.

This reduces memory pressure and makes recovery easier.

---

# 36. GPU / CPU Strategy

The system should detect:

```text
CUDA available
```

If CUDA is available:

```text
device = cuda
```

Otherwise:

```text
device = cpu
```

CPU mode is supported for development/testing but will be substantially slower.

The application must show a warning when CPU inference is used.

---

# 37. Free/Open-Source Policy

The project must prefer:

1. Local open-source models
2. Free/open-source libraries
3. Optional free API providers
4. No mandatory paid SaaS API

Do not hard-code commercial APIs.

Do not make the application dependent on a provider that can unexpectedly charge the user.

Third-party model licenses must be checked before distribution.

---

# 38. Recommended Free Components

| Requirement | Component | Usage |
|---|---|---|
| Backend | Spring Boot | Application/API |
| Database | H2 | In-memory metadata |
| Lip sync | SadTalker | Primary |
| Optional lip sync | Wav2Lip | Personal/research option only |
| Audio analysis | Librosa | BPM/energy/features |
| Video | FFmpeg | Compose/mux |
| Computer vision | OpenCV | Frames/video |
| AI runtime | PyTorch | Model execution |
| API | FastAPI | Python inference |
| Character image | Local SD/SDXL-compatible pipeline | Preferred |
| Optional character API | Hugging Face | Optional fallback |
| Vocal separation | Demucs | Optional |
| Frontend | HTML/CSS/JS | UI |

---

# 39. No Mandatory Cloud Dependency

The application must be able to run as:

```text
Browser
   |
Spring Boot
   |
FastAPI
   |
SadTalker
   |
FFmpeg
```

without any cloud API.

Character generation should also have a local/default fallback.

This is the preferred architecture.

---

# 40. Development Phases

## Phase 1 - Backend skeleton

Implement:

- Spring Boot
- H2
- Job entity
- POST /api/jobs
- GET /api/jobs/{id}/status
- GET /api/jobs/{id}/video
- file storage
- async processing

Acceptance:

```text
Audio upload creates a job and stores the file.
```

---

## Phase 2 - Frontend

Implement:

- audio upload
- image upload
- prompt
- generate button
- animated progress bar with stage label (see section 26)
- video player

Acceptance:

```text
User can create a job and watch the progress bar advance from 0% to 100% (or show FAILED).
```

---

## Phase 3 - FFmpeg

Implement:

- audio conversion
- video mux
- FFprobe validation

Acceptance:

```text
Uploaded audio + dummy video = valid MP4.
```

---

## Phase 4 - Python service

Implement:

```text
/health
/analyze-audio
```

Acceptance:

```text
Spring Boot can communicate with FastAPI.
```

---

## Phase 5 - SadTalker

First run SadTalker directly from Python CLI.

Test:

```text
character.png + test.wav
```

Expected:

```text
talking_character.mp4
```

Only after this works should the model be wrapped by FastAPI.

---

## Phase 6 - Spring Boot integration

Flow:

```text
POST /api/jobs
     |
     v
save audio
     |
     v
FastAPI /analyze-audio
     |
     v
FastAPI /generate-lipsync
     |
     v
FFmpeg
     |
     v
final.mp4
```

Acceptance:

```text
One uploaded audio file produces one playable lip-synced video.
```

---

## Phase 7 - Character generation

Add:

```text
user image
      OR
local AI image
      OR
optional Hugging Face
      OR
default image
```

Acceptance:

```text
Audio-only input can still produce a character video.
```

---

## Phase 8 - Music-video scenes

Add:

- beat detection
- scene plan
- background changes
- camera effects
- transitions

Acceptance:

```text
Video contains multiple visual segments synchronized with the song timeline.
```

---

## Phase 9 - Vocal separation

Optional:

```text
song -> vocal separation -> lip sync
song -> final audio
```

Acceptance:

```text
Lip sync uses clearer vocal information while final video retains original song.
```

---

## Phase 10 - Quality improvements

Add:

- better character consistency
- scene continuity
- facial enhancement
- configurable FPS
- 720p/1080p output
- chunked long-song processing
- retry mechanism
- job cancellation
- cleanup scheduler

---

# 41. MVP Definition

The MVP is successful when all of these are true:

- [ ] User uploads an MP3/WAV song.
- [ ] User does not have to provide a character image.
- [ ] System can use a default or locally generated character.
- [ ] System analyzes the audio.
- [ ] System generates a talking/singing character video.
- [ ] Lips move according to the audio.
- [ ] Final video contains the original audio.
- [ ] Final video duration matches the song.
- [ ] Browser can play the final MP4.
- [ ] Job progress is visible via an animated, percentage-labeled progress bar on the frontend.
- [ ] Failed jobs show useful errors.
- [ ] No paid API is required.
- [ ] No cloud service is mandatory.
- [ ] Spring Boot is the backend.
- [ ] HTML/CSS/JavaScript is the frontend.
- [ ] H2 is the database.
- [ ] Python is isolated to AI inference.

---

# 42. Quality Target

The system should optimize for:

```text
Priority 1: audio/video synchronization
Priority 2: facial/lip synchronization
Priority 3: stable character identity
Priority 4: visual quality
Priority 5: scene variety
Priority 6: generation speed
```

Do not sacrifice synchronization to add visual effects.

---

# 43. Important Product Limitation

The application should describe its output as:

```text
AI-generated music video with synchronized character performance
```

not:

```text
Guaranteed perfect human performance
```

AI lip-sync can produce artifacts.

Possible artifacts:

- incorrect mouth shape
- teeth artifacts
- face warping
- expression mismatch
- poor synchronization during unusual vocals
- reduced quality during fast singing
- artifacts caused by poor input portraits

The UI should display a short notice:

```text
AI-generated video. Lip-sync quality depends on audio quality,
character image quality and the selected inference model.
```

---

# 44. Future Full Music Video Architecture

After MVP works, a more advanced pipeline can be added:

```text
Song
 |
 +--> vocal separation
 |
 +--> beat/tempo analysis
 |
 +--> lyric/transcript analysis
 |
 +--> scene planner
 |
 +--> character reference
 |
 +--> scene generation
 |
 +--> character motion
 |
 +--> facial lip sync
 |
 +--> camera motion
 |
 +--> effects
 |
 +--> FFmpeg compositor
 |
 v
Final Music Video
```

Potential future modules:

```text
LyricAligner
ScenePlanner
CharacterConsistencyEngine
MotionGenerator
FacialPerformanceEngine
CameraMotionEngine
VideoQualityChecker
```

---

# 45. Do Not Implement These in MVP

Avoid:

- React
- Angular
- Vue
- Kafka
- Redis
- PostgreSQL
- Kubernetes
- paid video-generation APIs
- paid lip-sync APIs
- mandatory cloud storage
- mandatory OpenAI API
- mandatory LLM
- full-body AI dance generation
- automatic celebrity face generation
- unlimited video duration

Keep the first implementation small and testable.

---

# 46. VS Code Development

Note on IDE: this project (Java/Spring Boot + Python/FastAPI) is developed and run using
**Visual Studio Code** with the "Extension Pack for Java" and "Python" extensions, not the
Visual Studio IDE (which targets .NET/C++). This `instructions.md` file is plain Markdown and
can be opened/imported in either editor, but all build/run commands below assume VS Code + a
terminal.

The project must be runnable from VS Code on Windows.

Required local software:

```text
JDK 17+
Maven 3.9+
Python 3.10/3.11
FFmpeg
Git
```

Optional but strongly recommended:

```text
NVIDIA GPU + CUDA-compatible PyTorch
```

Commands:

### Backend

```bash
cd backend
mvn spring-boot:run
```

### Python

Windows:

```bash
cd inference-service
python -m venv venv
venv\Scripts\activate
pip install -r requirements.txt
python -m uvicorn main:app --host 0.0.0.0 --port 8000
```

### Frontend

Serve through Spring Boot:

```text
http://localhost:8080
```

---

# 47. Environment Variables

Windows PowerShell example:

```powershell
$env:HF_API_KEY="your_token_here"
```

Optional:

```powershell
$env:LIPSYNC_PROVIDER="SADTALKER"
$env:CHARACTER_PROVIDER="LOCAL"
$env:VOCAL_SEPARATION_ENABLED="false"
```

Never place secrets inside:

```text
application.yml
source code
Git repository
instructions.md
```

---

# 48. Acceptance Test

Use a 20-30 second test song.

Test:

```text
Input:
sample.wav
```

Expected:

```text
Job created
       |
Audio validated
       |
Audio analyzed
       |
Character selected/generated
       |
SadTalker inference
       |
Video composed
       |
Output validated
       |
COMPLETE
       |
final.mp4
```

Verify:

```text
1. Video opens.
2. Audio is present.
3. Duration matches.
4. Character face is visible.
5. Mouth moves with vocals.
6. No major frame corruption.
7. Job status reaches COMPLETE.
8. Browser can play the result.
```

---

# 49. Implementation Rule for AI Coding Agents

When generating code from this document:

1. Build the project incrementally.
2. Do not generate the entire system in one step.
3. First make Spring Boot compile.
4. Then make the upload API work.
5. Then make FastAPI `/health` work.
6. Then test FFmpeg.
7. Then run SadTalker independently.
8. Then integrate SadTalker.
9. Then add character generation.
10. Then add scene generation.
11. Run tests after every phase.

Never replace working code with a hypothetical implementation of an unavailable model/API.

If a dependency or model checkpoint is unavailable, stop at that integration point and report the exact dependency required.

---

# 50. Final Architecture Decision

The official MVP architecture is:

```text
HTML/CSS/JavaScript
        |
        v
Spring Boot 3.x / Java 17+
        |
        +---- H2 in-memory DB
        |
        +---- Local file storage
        |
        v
FastAPI / Python
        |
        +---- FFmpeg
        +---- Librosa
        +---- PyTorch
        +---- SadTalker
        |
        v
Generated character video
        |
        v
FFmpeg composition
        |
        v
Final MP4
```

The system is designed to work without a paid third-party API.

Optional external services must always have a local/default fallback.

---

# 51. Final Requirement Summary

Build a Windows/VS Code friendly AI music-video generator with:

```text
INPUT
  Song

OPTIONAL
  Character image
  Character prompt
  Visual style

PROCESS
  Audio analysis
  Character generation/selection
  Vocal-aware processing
  AI facial animation
  Lip synchronization
  Beat-based scene planning
  Visual composition
  FFmpeg rendering
  Output validation

OUTPUT
  MP4 music video
  Original song audio
  Synchronized character performance
  Multiple visual scenes
```

The core promise of the MVP is:

> **Upload a song and generate an AI character music video whose facial/lip movement is synchronized to the song, using a free/open-source local-first pipeline.**

Do not promise unrestricted commercial use of Wav2Lip. Use SadTalker as the default lip-sync engine and keep Wav2Lip optional because of its stated licensing restrictions.

