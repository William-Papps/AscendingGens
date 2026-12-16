"""Painter for pure light: smooth glows, beams, lightning, inscriptions and smoke with real opacity.

The sprites of paint.py are pixel art cut into a few solid colours. The pieces made here are light texels: the pack's
item shader (resourcepack/pack/objcubed_75/.../rendertype_item_entity_translucent_cull.fsh) draws them unshaded, at the
opacity stored in their alpha, coloured and faded by the item's tint. Other client versions show them as plain sprites.

Encoding: opacity k/16 is stored as alpha 16k - 3. Colour: a *neutral* sprite (grey `BODY` where it takes the tint,
white where it stays white-hot) can be shown in any realm's colour; a painted sprite keeps its own colours.

    F = Field(256)                                  # supersampled light field, -1..1
    F.add(line_glow(F, dist, 0.01, 0.06), 1.0)
    img = F.neutral()                               # tintable
    img = F.ramp(GOLD_FIRE)                         # painted
"""
import math

import numpy as np
from PIL import Image

import paint as P

BODY = 0.89           # value of a neutral texel that takes the tint fully (the shader keeps white from 0.90 up)
_B8 = np.array([[0, 32, 8, 40, 2, 34, 10, 42], [48, 16, 56, 24, 50, 18, 58, 26], [12, 44, 4, 36, 14, 46, 6, 38],
                [60, 28, 52, 20, 62, 30, 54, 22], [3, 35, 11, 43, 1, 33, 9, 41], [51, 19, 59, 27, 49, 17, 57, 25],
                [15, 47, 7, 39, 13, 45, 5, 37], [63, 31, 55, 23, 61, 29, 53, 21]]) / 64.0


def encode(rgb, alpha):
    """rgb (h, w, 3) and alpha (h, w), 0..1 -> RGBA image of light texels."""
    h, w = alpha.shape
    dither = np.tile(_B8, (h // 8 + 1, w // 8 + 1))[:h, :w] - 0.5
    k = np.clip(np.floor(alpha * 16 + 0.5 + dither * 0.55), 0, 16).astype(int)
    k[alpha < 0.012] = 0
    out = np.zeros((h, w, 4), dtype=np.uint8)
    out[..., :3] = np.clip(rgb * 255 + 0.5, 0, 255).astype(np.uint8)
    out[..., 3] = np.where(k > 0, 16 * k - 3, 0)
    out[k == 0, :3] = 0
    return Image.fromarray(out, "RGBA")


def relight(img, opacity=1.0):
    """An ordinary painted image as light texels (all of it at `opacity` times its own alpha)."""
    a = np.asarray(img.convert("RGBA")).astype(float) / 255
    return encode(a[..., :3], a[..., 3] * opacity)


def blur(a, px):
    """Gaussian blur of a float array in 0..1."""
    if px <= 0:
        return a
    return _fft_blur(np.asarray(a, dtype=float), px)


def _fft_blur(a, px):
    pad = int(px * 3) + 1
    b = np.pad(a, pad)
    fy, fx = np.fft.fftfreq(b.shape[0])[:, None], np.fft.rfftfreq(b.shape[1])[None, :]
    g = np.exp(-2 * (math.pi * px) ** 2 * (fx ** 2 + fy ** 2))
    r = np.fft.irfft2(np.fft.rfft2(b) * g, b.shape)
    return np.clip(r[pad:-pad, pad:-pad], 0, None)


def hexc(h):
    h = h.lstrip("#")
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)]) / 255.0


class Heat:
    """Light to colour and opacity: stops of (light, colour, opacity)."""

    def __init__(self, *stops):
        self.x = [s[0] for s in stops]
        self.c = np.array([hexc(s[1]) for s in stops])
        self.a = [s[2] for s in stops]

    def __call__(self, f):
        rgb = np.stack([np.interp(f, self.x, self.c[:, i]) for i in range(3)], axis=-1)
        return rgb, np.interp(f, self.x, self.a)


GOLD_FIRE = Heat((0.0, "7A2A06", 0.0), (0.12, "A83C08", 0.22), (0.3, "E8780E", 0.62), (0.5, "FFB02A", 0.9), (0.72, "FFE07A", 1.0), (1.0, "FFFFF2", 1.0))
JADE_LIGHT = Heat((0.0, "06463C", 0.0), (0.12, "0E7A5E", 0.2), (0.3, "1FBF8C", 0.55), (0.52, "6CF0C0", 0.85), (0.75, "C4FFE8", 1.0), (1.0, "FFFFFF", 1.0))
STORM_LIGHT = Heat((0.0, "1C0A44", 0.0), (0.15, "45199A", 0.28), (0.35, "8A4CF4", 0.66), (0.6, "CDA8FF", 0.95), (1.0, "FFFFFF", 1.0))


class Field(P.Canvas):
    """A Canvas (its distance functions all work) whose light is kept smooth instead of cut into bands."""

    def glow(self, dist, core, reach, gain=1.0, power=2.0, mask=None):
        """A line or shape of light: full within `core`, falling off smoothly over `reach` (canvas units)."""
        v = np.clip(1 - (dist - core) / reach, 0, 1) ** power * gain
        v = np.where(dist <= core, gain, v)
        if mask is not None:
            v = v * mask
        self.I = 1 - (1 - np.clip(self.I, 0, 1)) * (1 - np.clip(v, 0, 1))      # screen: crossing lights add up softly
        return self

    def put(self, v, gain=1.0):
        self.I = 1 - (1 - np.clip(self.I, 0, 1)) * (1 - np.clip(v * gain, 0, 1))
        return self

    def bloom(self, reach, gain):
        """Light bleeding out around everything drawn so far; reach in final pixels."""
        self.I = 1 - (1 - np.clip(self.I, 0, 1)) * (1 - np.clip(blur(np.clip(self.I, 0, 1), reach * P.SS) * gain, 0, 1))
        return self

    def light_field(self):
        return np.clip(self.levels(), 0, 1)

    def neutral(self, white=0.72, opacity=1.0, gamma=1.0):
        """Tintable: the light is the opacity; above `white` the colour turns white-hot."""
        f = self.light_field()
        a = np.clip(f / max(white, 1e-6), 0, 1) ** gamma
        v = BODY + (1 - BODY) * np.clip((f - white) / max(1e-6, 1 - white), 0, 1)
        return encode(np.repeat(v[..., None], 3, axis=2), a * opacity)

    def ramp(self, heat, opacity=1.0):
        rgb, a = heat(self.light_field())
        return encode(rgb, a * opacity)


def fall(x, a, b):
    """Smooth step down from 1 at a to 0 at b (or up when b < a)."""
    t = np.clip((x - a) / (b - a), 0, 1)
    return 1 - t * t * (3 - 2 * t)
