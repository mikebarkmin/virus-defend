#!/usr/bin/env python3
"""Synthesize the small, original Virus Defend sound set as mono OGG files."""
from __future__ import annotations

import math
import random
import struct
import subprocess
import tempfile
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "assets" / "sfx"
RATE = 22050
TAU = math.tau


def tone(freq: float, t: float, shape: str = "sine") -> float:
    phase = (freq * t) % 1.0
    if shape == "square":
        return 1.0 if phase < 0.5 else -1.0
    if shape == "saw":
        return 2.0 * phase - 1.0
    if shape == "triangle":
        return 4.0 * abs(phase - 0.5) - 1.0
    return math.sin(TAU * phase)


def render(duration: float, sample) -> list[float]:
    return [sample(i / RATE, i / max(1, int(duration * RATE) - 1)) for i in range(int(duration * RATE))]


def sweep(duration: float, low: float, high: float, shape: str = "square", volume: float = 0.22):
    def sample(t: float, frame: float):
        frequency = low + (high - low) * frame
        envelope = min(1.0, t * 90.0) * (1.0 - frame) ** 1.7
        return volume * envelope * tone(frequency, t, shape)
    return render(duration, sample)


def arpeggio(notes: list[float], step: float, volume: float = 0.18):
    duration = step * len(notes) + 0.08
    def sample(t: float, frame: float):
        index = min(len(notes) - 1, int(t / step))
        local = t - index * step
        envelope = min(1.0, local * 100.0) * max(0.0, 1.0 - local / (step + 0.08))
        return volume * envelope * (tone(notes[index], t, "square") * 0.55 + tone(notes[index] / 2, t) * 0.45)
    return render(duration, sample)


def noise_hit(duration: float, volume: float = 0.20, low_freq: float = 90.0):
    rng = random.Random(7319)
    filtered = 0.0
    def sample(t: float, frame: float):
        nonlocal filtered
        filtered = filtered * 0.82 + rng.uniform(-1.0, 1.0) * 0.18
        envelope = (1.0 - frame) ** 2
        return volume * envelope * (filtered + 0.55 * tone(low_freq * (1.0 - frame * 0.55), t, "saw"))
    return render(duration, sample)


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    sounds = {
        "click": sweep(0.055, 950, 720, "square", 0.10),
        "error": sweep(0.14, 170, 115, "square", 0.13),
        "build": arpeggio([330, 495, 660], 0.055, 0.13),
        "upgrade": arpeggio([440, 660, 880], 0.06, 0.14),
        "repair": sweep(0.24, 420, 940, "sine", 0.16),
        "shot": sweep(0.075, 1050, 520, "square", 0.075),
        "emp": noise_hit(0.34, 0.20, 75),
        "kill": sweep(0.11, 520, 190, "square", 0.10),
        "leak": noise_hit(0.30, 0.22, 130),
        "wave": arpeggio([440, 554, 659], 0.10, 0.14),
        "win": arpeggio([262, 330, 392, 524, 659], 0.13, 0.17),
        "lose": arpeggio([330, 277, 220, 165], 0.17, 0.16),
    }
    with tempfile.TemporaryDirectory(prefix="virus-defend-sfx-") as temporary:
        for name, samples in sounds.items():
            wav_path = Path(temporary) / f"{name}.wav"
            with wave.open(str(wav_path), "wb") as wav:
                wav.setnchannels(1)
                wav.setsampwidth(2)
                wav.setframerate(RATE)
                pcm = bytearray()
                for value in samples:
                    value = max(-0.95, min(0.95, value))
                    pcm.extend(struct.pack("<h", int(value * 32767)))
                wav.writeframes(pcm)
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", str(wav_path),
                            "-c:a", "libvorbis", "-q:a", "4", str(OUT / f"{name}.ogg")], check=True)
            print(f"{name}.ogg: {len(samples) / RATE:.2f}s")


if __name__ == "__main__":
    main()
