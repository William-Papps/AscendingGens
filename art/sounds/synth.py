"""Original AscendingGens sounds, synthesised from scratch (no samples): zither plucks, temple bells, gongs, thunder,
qi swells and wooden-block taps on a pentatonic scale.

    py art/sounds/synth.py

Writes resourcepack/pack/assets/ascending/sounds/<name>.ogg (mono, 44.1 kHz, Vorbis via ffmpeg) and sounds.json
(events ascending:<name>). The asset registry maps sound IDs to these events (assets.yml `sounds:`), with a vanilla
fallback when the pack is off.
"""
import json
import math
import os
import pathlib
import subprocess
import tempfile
import wave

import numpy as np

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "resourcepack" / "pack" / "assets" / "ascending" / "sounds"
SR = 44100
RNG = np.random.default_rng(1913)
# A minor pentatonic (gong scale feel): A C D E G
PENTA = [220.0, 261.63, 293.66, 329.63, 392.0, 440.0, 523.25, 587.33, 659.25, 783.99, 880.0, 1046.5]


def t(sec):
    return np.arange(int(SR * sec)) / SR


def env(n, attack=0.005, decay=1.0):
    x = np.arange(n) / SR
    a = np.clip(x / max(attack, 1e-4), 0, 1)
    return a * np.exp(-x / decay)


def pluck(freq, sec=1.6, bright=0.6, decay=0.996):
    """Karplus-Strong string (a zither / guzheng pluck)."""
    n = int(SR * sec)
    period = int(SR / freq)
    buf = RNG.uniform(-1, 1, period) * bright + RNG.uniform(-1, 1, period) * (1 - bright) * 0.3
    out = np.zeros(n)
    for i in range(n):
        out[i] = buf[i % period]
        nxt = buf[(i + 1) % period]
        buf[i % period] = decay * 0.5 * (buf[i % period] + nxt)
    return out * env(n, 0.002, sec * 0.55)


def bell(freq, sec=4.0, partials=((1, 1), (2.0, 0.6), (2.76, 0.45), (5.4, 0.25), (8.93, 0.12)), decay=1.6):
    """A struck bell: inharmonic partials, each fading at its own rate, with a slow beat."""
    x = t(sec)
    out = np.zeros_like(x)
    for k, (ratio, amp) in enumerate(partials):
        f = freq * ratio
        beat = 1 + 0.003 * math.sin(k)
        out += amp * np.sin(2 * np.pi * f * x) * np.sin(2 * np.pi * f * beat * x * 0 + np.pi / 2) * np.exp(
            -x / (decay / (1 + 0.6 * k)))
    out += 0.15 * np.sin(2 * np.pi * freq * 0.5 * x) * np.exp(-x / (decay * 1.4))     # hum
    return out * env(len(x), 0.003, 99)


def gong(freq=110, sec=5.0):
    x = t(sec)
    out = np.zeros_like(x)
    for ratio, amp in ((1, 1), (1.52, 0.7), (2.13, 0.5), (2.95, 0.4), (3.9, 0.3), (5.1, 0.2)):
        sweep = 1 + 0.02 * np.exp(-x / 0.4)            # the gong's pitch blooms upward after the strike
        out += amp * np.sin(2 * np.pi * freq * ratio * sweep * x + RNG.uniform(0, 6))
    swell = (1 - np.exp(-x / 0.25)) * np.exp(-x / 2.2)
    noise = lowpass(RNG.normal(0, 1, len(x)), 0.05) * np.exp(-x / 0.08)
    return out * swell + 0.4 * noise


def lowpass(sig, a):
    out = np.zeros_like(sig)
    acc = 0.0
    for i, v in enumerate(sig):
        acc += a * (v - acc)
        out[i] = acc
    return out


def swell(f0, f1, sec=1.6):
    """A rising qi swell: a glide between two pitches with airy noise and shimmer."""
    x = t(sec)
    f = f0 * (f1 / f0) ** (x / sec)
    phase = 2 * np.pi * np.cumsum(f) / SR
    tone_ = np.sin(phase) + 0.4 * np.sin(2 * phase) + 0.2 * np.sin(3.01 * phase)
    air = lowpass(RNG.normal(0, 1, len(x)), 0.08)
    shape = np.sin(np.pi * np.clip(x / sec, 0, 1)) ** 1.5
    return (0.6 * tone_ + 0.5 * air) * shape


def thunder(sec=3.2):
    x = t(sec)
    crack = RNG.normal(0, 1, len(x)) * np.exp(-x / 0.06)
    rumble = lowpass(RNG.normal(0, 1, len(x)), 0.01) * 6 * (1 - np.exp(-x / 0.1)) * np.exp(-x / 1.2)
    rolls = lowpass(RNG.normal(0, 1, len(x)), 0.03) * 3 * np.exp(-((x - 0.9) ** 2) / 0.08)
    return crack * 0.8 + rumble + rolls


def block_tap(freq=900, sec=0.18):
    """A wooden fish (muyu) tap: a short resonant knock."""
    x = t(sec)
    return (np.sin(2 * np.pi * freq * x) + 0.5 * np.sin(2 * np.pi * freq * 2.3 * x)) * np.exp(-x / 0.025) + \
        0.3 * RNG.normal(0, 1, len(x)) * np.exp(-x / 0.004)


def chime_run(notes, gap=0.08, sec=1.6, fn=None):
    fn = fn or (lambda f: pluck(f, sec))
    total = int(SR * (gap * len(notes) + sec))
    out = np.zeros(total)
    for k, f in enumerate(notes):
        s = fn(f)
        i = int(SR * gap * k)
        out[i:i + len(s)] += s[:total - i]
    return out


def mix(*parts):
    n = max(len(p) for p in parts)
    out = np.zeros(n)
    for p in parts:
        out[:len(p)] += p
    return out


def normalise(sig, peak=0.85):
    m = np.max(np.abs(sig)) or 1
    fade = np.ones_like(sig)
    k = min(len(sig), int(SR * 0.02))
    fade[-k:] = np.linspace(1, 0, k)
    return sig / m * peak * fade


SOUNDS = {
    "fx.breakthrough.rise": lambda: swell(110, 440, 1.6),
    "fx.breakthrough.bell": lambda: mix(bell(130.81, 4.5), 0.5 * chime_run([523.25, 659.25, 783.99, 1046.5], 0.06, 2.0)),
    "fx.tribulation.thunder": lambda: thunder(3.4),
    "fx.gong": lambda: gong(98, 5.0),
    "technique.proc.small": lambda: pluck(PENTA[RNG.integers(5, 9)], 1.2),
    "technique.proc.medium": lambda: chime_run([PENTA[4], PENTA[6], PENTA[8]], 0.07, 1.4),
    "technique.proc.large": lambda: mix(chime_run([PENTA[k] for k in (2, 4, 6, 8, 10)], 0.06, 1.8),
                                        0.6 * bell(261.63, 3.0, decay=1.2)),
    "mutation.spark": lambda: chime_run([1046.5, 1318.5, 1568.0, 2093.0], 0.045, 1.0,
                                        lambda f: bell(f, 1.0, ((1, 1), (2.76, 0.3)), decay=0.35)),
    "pet.hatch": lambda: mix(block_tap(620, 0.2), 0.8 * np.concatenate([np.zeros(int(SR * 0.18)),
                                                                        chime_run([PENTA[5], PENTA[7], PENTA[9]],
                                                                                  0.08, 1.4)])),
    "companion.evolve": lambda: mix(swell(392, 784, 2.0), 0.6 * chime_run([PENTA[k] for k in (6, 8, 9, 11)], 0.12, 1.6)),
    "realm.stage": lambda: chime_run([PENTA[k] for k in (0, 2, 4, 5)], 0.09, 1.6),
    "ui.click": lambda: block_tap(980, 0.16),
    "ui.open": lambda: chime_run([PENTA[k] for k in (3, 5, 7)], 0.035, 1.0),
    "reward.jackpot": lambda: mix(chime_run([PENTA[k] for k in range(4, 12)], 0.05, 1.4),
                                  0.5 * bell(523.25, 2.4, ((1, 1), (2.76, 0.5), (5.4, 0.3)), decay=0.8)),
}


def write(name, sig):
    OUT.mkdir(parents=True, exist_ok=True)
    data = (normalise(sig) * 32767).astype(np.int16)
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, "s.wav")
        with wave.open(wav, "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(SR)
            w.writeframes(data.tobytes())
        ogg = OUT / (name.replace(".", "_") + ".ogg")
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "4", str(ogg)],
                       check=True)
    return f"ascending:{name.replace('.', '_')}"


if __name__ == "__main__":
    events = {}
    for name, fn in SOUNDS.items():
        key = write(name, fn())
        events[name.replace(".", "_")] = {"sounds": [{"name": key, "stream": False}],
                                          "subtitle": f"subtitles.ascending.{name.replace('.', '_')}"}
        print(name, "->", key)
    (OUT.parent / "sounds.json").write_text(json.dumps(events, indent=1), encoding="utf-8")
