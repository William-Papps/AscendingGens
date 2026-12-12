# Phase 7C – Fishing: auto catch, events, hotspot

## What's new
- **Cast once, it fishes by itself.**
  - Right-click at the pond with the Omnitool (Rod) to cast into the water. It then catches a fish every **~4 seconds** without you reeling in.
  - Every catch rolls all your rod enchants (Pearl Finder, Multi-Catch, Jackpots, Overload …) and builds your rod's **Momentum**.
  - **Lure** enchants make catches come faster.
  - It stops when you reel in (right-click again), switch tools, or walk far away.
  - No chat spam: catches show on the action bar only.
- **Fishing Frenzy events.** Every **20–40 minutes** a server-wide event starts for **5 minutes**.
  - It gives **x2 / x4 / x6 / x10** on all fishing rewards. x2 is the most common, then x4 and x6, and x10 is the rarest (weights 50/30/15/5).
  - It's announced in chat with a horn sound, and a boss bar with a countdown is shown while it runs.
  - Catches show `🎣x4` on the action bar.
- **Hotspot.** A glowing ring with bubbles and flames floats on the pond and **moves every 2 minutes**.
  - If your bobber is inside the ring, catches give **x3 Pearls** (`🔥Hotspot x3 Pearls` on the action bar).
  - Hotspot and event multipliers stack.

## Settings (`gameplay.yml` → `fishing:`)
Your existing file needs no changes. Missing keys use the defaults below; copy them in to change them.
```yaml
fishing:
  auto-interval-ticks: 80        # 20 = 1 second between catches (lure makes it shorter)
  max-lure-percent: 85
  events:
    enabled: true
    every-minutes-min: 20
    every-minutes-max: 40
    duration-minutes: 5
    chances: {x2: 50, x4: 30, x6: 15, x10: 5}
  hotspot:
    enabled: true
    radius: 3
    move-seconds: 120
    pearl-multiplier: 3
```
`min-wait-ticks` / `max-wait-ticks` are no longer used.

## Admin commands
- `/abyss fishevent` shows the current or next event.
- `/abyss fishevent <x2|x4|x6|x10|random> [minutes]` starts one now.
- `/abyss fishevent stop` ends it.
- `/abyss hotspot` moves the hotspot now.

## Setup
Upload `build\libs\AbyssalGens-1.0.0.jar` and restart.

## Test checklist
- [ ] Cast into the pond once: catches keep coming (action bar plus splash) without reeling.
- [ ] Reel in, switch to the pickaxe, or walk away: auto fishing stops.
- [ ] `/abyss fishevent x4 1`: chat announcement, boss bar countdown, and rewards x4 (`🎣x4`). It ends after 1 minute.
- [ ] Find the glowing ring on the pond and cast into it: `🔥Hotspot x3 Pearls` with 3x Pearls. `/abyss hotspot` moves it.
