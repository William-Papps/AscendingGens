"""Original sounds for the enchantment animations, synthesised from scratch (no samples).

    py art/vfx/sounds.py

Writes resourcepack/pack/assets/ascending/sounds/vfx_<name>.ogg, adds the events to sounds.json and the subtitles to
lang/en_us.json (other entries are left alone), and registers the IDs in assets.yml (`sounds:`) and
docs/ASSET_SPECIFICATION.md. Every ID keeps a vanilla fallback: blank its `sound:` value in assets.yml to go back to
the vanilla sound.

These were shaped by ear-free rules (pitch contours, formants, envelopes) and checked only by measurement
(length, level, spectrum). They have not been listened to: judge them in game.
"""
import json
import pathlib
import sys

import numpy as np

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1] / "sounds"))
import synth  # noqa: E402  (the shared writer: wav -> ogg through ffmpeg)

ROOT = pathlib.Path(__file__).resolve().parents[2]
PACK = ROOT / "resourcepack" / "pack" / "assets" / "ascending"
SR = synth.SR
RNG = np.random.default_rng(2617)


def t(sec):
    return np.arange(int(SR * sec)) / SR


def keys(x, points):
    """Piecewise value over time: points = [(time, value), ...], smoothed at the joins."""
    ts, vs = zip(*points)
    y = np.interp(x, ts, vs)
    k = int(SR * 0.03)
    return np.convolve(np.pad(y, k, mode="edge"), np.ones(2 * k + 1) / (2 * k + 1), mode="valid")


def noise(n):
    return RNG.normal(0, 1, n)


def band(sig, gain):
    """Filters in the frequency domain: gain(f) is the amplitude response."""
    spec = np.fft.rfft(sig)
    f = np.fft.rfftfreq(len(sig), 1 / SR)
    return np.fft.irfft(spec * gain(f), len(sig))


def bump(f, centre, width):
    return np.exp(-((f - centre) / width) ** 2)


def wander(n, rate, depth):
    """Slow random drift (smoothed noise) for vibrato and roughness that never repeats."""
    return band(noise(n), lambda f: (f < rate).astype(float)) * depth * np.sqrt(SR / (2 * rate))


def voiced(f0, formants, harmonics, jitter=0.0):
    """A harmonic voice: every partial of the gliding fundamental f0 is weighted by moving formants.
    formants = [(centre curve or number, width, level), ...]"""
    n = len(f0)
    phase = 2 * np.pi * np.cumsum(f0) / SR
    out = np.zeros(n)
    for k in range(1, harmonics + 1):
        f = k * f0
        if f.min() > SR * 0.45:
            break
        g = np.zeros(n)
        for centre, width, level in formants:
            g += level * bump(f, centre, width)
        g += 0.25 / k ** 1.5
        drift = wander(n, 30, jitter) if jitter else 0
        out += g * np.sin(k * phase + drift + RNG.uniform(0, 6.28)) * (f < SR * 0.45)
    return out


def echo(sig, delay, gain, repeats=2):
    d = int(SR * delay)
    out = np.concatenate([sig, np.zeros(d * repeats)])
    for r in range(1, repeats + 1):
        out[d * r:d * r + len(sig)] += sig * gain ** r
    return out


# ---------------------------------------------------------------------------------------------- the sounds

def howl():
    """A spirit wolf's howl: the pitch climbs a fifth, holds with a growing waver, and falls away."""
    x = t(2.7)
    f0 = keys(x, [(0, 255), (0.42, 418), (0.9, 436), (1.6, 428), (2.2, 352), (2.7, 290)])
    waver = 1 + keys(x, [(0, 0), (0.6, 0.002), (1.4, 0.011), (2.7, 0.014)]) * np.sin(2 * np.pi * 5.4 * x + wander(len(x), 3, 0.6))
    f0 = f0 * waver * (1 + wander(len(x), 8, 0.002))
    voice = voiced(f0, [(620, 260, 1.0), (1250, 380, 0.5), (2500, 600, 0.12)], 14)
    breath = band(noise(len(x)), lambda f: bump(f, 900, 700)) * 0.05
    shape = keys(x, [(0, 0), (0.22, 0.75), (0.6, 1.0), (1.5, 0.95), (2.2, 0.45), (2.7, 0)])
    return echo((voice + breath) * shape, 0.21, 0.28)


def roar():
    """A dragon's roar: a rough low voice whose mouth opens and closes, a growl beating under it, breath over it."""
    x = t(3.0)
    f0 = keys(x, [(0, 88), (0.25, 74), (1.3, 62), (2.2, 55), (3.0, 46)]) * (1 + wander(len(x), 20, 0.02))
    f1 = keys(x, [(0, 300), (0.35, 640), (1.2, 700), (2.2, 480), (3.0, 280)])
    f2 = keys(x, [(0, 900), (0.35, 1350), (1.2, 1500), (2.2, 1150), (3.0, 800)])
    voice = voiced(f0, [(f1, 210, 1.0), (f2, 330, 0.55), (2700, 600, 0.16)], 60, jitter=0.9)
    growl = 1 + 0.55 * np.sin(2 * np.pi * np.cumsum(keys(x, [(0, 34), (1.2, 27), (3.0, 19)])) / SR)
    breath = band(noise(len(x)), lambda f: bump(f, 1400, 1500) + 0.4 * bump(f, 4200, 2000)) * 0.22
    sub = 0.5 * np.sin(2 * np.pi * np.cumsum(f0 * 0.5) / SR)
    shape = keys(x, [(0, 0), (0.12, 0.8), (0.45, 1.0), (1.5, 0.9), (2.3, 0.4), (3.0, 0)])
    return echo(((voice + breath) * growl + sub) * shape, 0.17, 0.22)


def blade():
    """A blade drawn and ringing: a short rising scrape, then thin metal partials that sing and die."""
    x = t(1.5)
    out = np.zeros(len(x))
    for f, decay, amp in ((2340, 0.50, 1.0), (3170, 0.42, 0.8), (4410, 0.34, 0.7), (5630, 0.26, 0.55),
                          (7240, 0.18, 0.4), (9150, 0.12, 0.3)):
        glide = f * (1 - 0.035 * np.exp(-x / 0.03))                 # the edge leaving the scabbard
        beat = 1 + 0.25 * np.sin(2 * np.pi * RNG.uniform(5, 11) * x)
        out += amp * np.sin(2 * np.pi * np.cumsum(glide) / SR + RNG.uniform(0, 6.28)) * np.exp(-x / decay) * beat
    scrape = noise(len(x)) * np.exp(-((x - 0.05) / 0.045) ** 2)
    scrape = band(scrape, lambda f: bump(f, 6500, 3000))
    attack = np.clip(x / 0.012, 0, 1)
    return out * attack * 0.6 + scrape * 0.9


def impact():
    """Something enormous hitting the ground: a crack, a falling sub tone, the body of the blast, a rolling tail."""
    x = t(2.6)
    f = 34 + 86 * np.exp(-x / 0.11)
    boom = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-x / 0.55)
    body = band(noise(len(x)), lambda fr: (fr < 320) * 1.0) * np.exp(-x / 0.32) * 6
    crack = band(noise(len(x)), lambda fr: bump(fr, 3200, 2600)) * np.exp(-x / 0.022) * 2.2
    tail = band(noise(len(x)), lambda fr: (fr < 130) * 1.0) * 9 * (1 - np.exp(-x / 0.18)) * np.exp(-x / 0.85)
    tail *= 1 + 0.5 * np.sin(2 * np.pi * 3.1 * x + wander(len(x), 2, 1.0))
    debris = band(noise(len(x)), lambda fr: bump(fr, 1800, 1500)) * 0.25 * np.exp(-((x - 0.5) / 0.35) ** 2)
    return np.tanh(1.4 * (boom * 1.3 + body + crack + tail + debris))


# id -> (maker, vanilla fallback, subtitle, purpose)
SOUNDS = {
    "vfx.sound.howl": (howl, "entity.wolf.whine", "A spirit wolf howls", "Spirit Wolves: the howl before the run"),
    "vfx.sound.roar": (roar, "entity.ender_dragon.growl", "A dragon roars", "Dragon's Descent and Call of the River Dragon: the roar"),
    "vfx.sound.blade": (blade, "item.armor.equip_netherite", "Blades ring", "Thousand Sword Formation: the ring locks into formation"),
    "vfx.sound.impact": (impact, "entity.generic.explode", "A great impact", "The ground impact of the ultimates (dragon, great sword, river dragon)"),
}


def measure(sig):
    sig = synth.normalise(sig)
    spec = np.abs(np.fft.rfft(sig))
    f = np.fft.rfftfreq(len(sig), 1 / SR)
    centroid = float((spec * f).sum() / spec.sum())
    rms = float(np.sqrt((sig ** 2).mean()))
    return len(sig) / SR, rms, centroid, float(f[spec.argmax()])


def patch(file, after, lines, present):
    text = file.read_text(encoding="utf-8")
    new = [ln for ln, key in zip(lines, present) if key not in text]
    if not new:
        return
    i = text.index(after)
    i = text.index("\n", i) + 1
    file.write_text(text[:i] + "\n".join(new) + "\n" + text[i:], encoding="utf-8", newline="\n")


if __name__ == "__main__":
    events = json.loads((PACK / "sounds.json").read_text(encoding="utf-8"))
    lang_file = PACK / "lang" / "en_us.json"
    lang = json.loads(lang_file.read_text(encoding="utf-8"))
    for sid, (make, vanilla, subtitle, purpose) in SOUNDS.items():
        sig = make()
        sec, rms, centroid, peak = measure(sig)
        key = synth.write(sid, sig)
        name = sid.replace(".", "_")
        events[name] = {"sounds": [{"name": key, "stream": False}], "subtitle": f"subtitles.ascending.{name}"}
        lang[f"subtitles.ascending.{name}"] = subtitle
        print(f"{sid}: {sec:.2f} s, rms {rms:.3f}, centroid {centroid:.0f} Hz, strongest {peak:.0f} Hz -> {key}")
    (PACK / "sounds.json").write_text(json.dumps(events, indent=1), encoding="utf-8")
    lang_file.write_text(json.dumps(lang, indent=1, ensure_ascii=False), encoding="utf-8")

    ids = list(SOUNDS)
    patch(ROOT / "src" / "main" / "resources" / "assets.yml", "  reward.jackpot: {vanilla:",
          [f"  {i}: {{vanilla: {SOUNDS[i][1]}, sound: \"ascending:{i.replace('.', '_')}\"}}" for i in ids],
          [f"  {i}:" for i in ids])
    patch(ROOT / "docs" / "ASSET_SPECIFICATION.md", "| `reward.jackpot` |",
          [f"| `{i}` | {SOUNDS[i][3]} (synthesised by `art/vfx/sounds.py`; not yet judged by ear) | sound (ogg) | delivered |" for i in ids],
          [f"`{i}`" for i in ids])
