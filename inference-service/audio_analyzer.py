"""Audio analysis: duration, BPM, beat timestamps and a coarse energy curve.

Uses librosa only (no torch dependency) so this stage always works even without a GPU.
"""
import math

import numpy as np
import librosa


def analyze(audio_path: str) -> dict:
    y, sr = librosa.load(audio_path, sr=None, mono=True)
    duration = float(librosa.get_duration(y=y, sr=sr))

    tempo, beat_frames = librosa.beat.beat_track(y=y, sr=sr)
    beat_times = librosa.frames_to_time(beat_frames, sr=sr)

    # RMS energy downsampled to ~2 points/sec to keep the JSON payload small.
    hop_length = 512
    rms = librosa.feature.rms(y=y, hop_length=hop_length)[0]
    rms_times = librosa.frames_to_time(np.arange(len(rms)), sr=sr, hop_length=hop_length)

    target_points_per_sec = 2
    step = max(1, int(sr / hop_length / target_points_per_sec))
    energy = [
        {"time": round(float(rms_times[i]), 3), "value": round(float(rms[i]), 4)}
        for i in range(0, len(rms), step)
    ]

    return {
        "durationSeconds": round(duration, 3),
        "bpm": round(float(tempo if np.isscalar(tempo) else tempo[0]), 2),
        "beats": [round(float(t), 3) for t in beat_times.tolist()],
        "energy": energy,
        "sampleRate": sr,
    }


def rms_envelope(audio_path: str, fps: int) -> np.ndarray:
    """RMS amplitude resampled to one value per output video frame, normalized to 0..1.

    The returned envelope is padded/truncated to exactly ``ceil(duration * fps)`` values so a
    video generated from it covers the full audio duration without trimming.
    """
    y, sr = librosa.load(audio_path, sr=None, mono=True)
    duration = float(librosa.get_duration(y=y, sr=sr))
    total_frames = max(1, int(math.ceil(duration * fps)))
    hop_length = max(1, int(sr / fps))
    rms = librosa.feature.rms(y=y, hop_length=hop_length)[0]
    if len(rms) < total_frames:
        rms = np.pad(rms, (0, total_frames - len(rms)))
    else:
        rms = rms[:total_frames]
    if rms.max() > 0:
        rms = rms / rms.max()
    return rms
