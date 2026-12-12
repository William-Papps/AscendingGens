# AFK Zone

## Setup
1. Drop the new `AbyssalGens.jar` into `plugins/` and restart.
2. Run **`/abyss buildafk`** once, as an op, in-game or from the console. It:
   - builds the square in the spawn world, centred on **x 0, z 600**. That spot is empty, away from spawn, the Mine and the Farm;
   - sets the **`/afk`** warp;
   - adds **AFK Zone** to `/warps`.
3. To move the arrival spot, stand where you want it and run `/abyss setwarp afk`.

## What's there
- **A 61x61 square** with an invisible wall around the edge, so you can't walk or fall off.
  - A big hologram floats above the middle: "✦ AFK ZONE ✦".
- **⛏ AFK Mining pad** (left) and **🌾 AFK Farming pad** (right). Each is a 13x13 pad with its own hologram.
  - The mining pad is an ore floor; the farming pad is fully grown crops, which can't be trampled.
- **⚒ AFK Upgrade Bench**: a smithing table with a hologram, on the path in front of the pads. Right-click it to open the upgrades.

## How it earns
Stand anywhere on a pad. You don't need to hold anything.

| | Mining pad | Farming pad |
|---|---|---|
| Base | **1 block / second** | **1 crop / second** |
| Counts as | mining your selected ore | farming your selected crop |
| Enchants | your **Pickaxe** enchants proc | your **Hoe** enchants proc |

- Every block or crop is paid exactly like the real thing: your selected ore or crop, every multiplier, Momentum and enchant procs.
- Blocks mined and crops harvested count for `/blocktop`, `/croptop` and milestones.
- A boss bar shows your speed, proc bonus and level while you're on a pad.

## Upgrade Bench
Mining and Farming are **upgraded separately**.

| | Per upgrade | At max (10) |
|---|---|---|
| Speed | +0.5 / second | **6 / second** |
| Enchant proc chance (AFK zone only) | +10% | **+100% (double)** |
| Cost | **50 Credits** | 500 Credits per pad |

- Upgrades are bought with Credits, so they're **kept on `/wipe`**, like Credits themselves.
- All the numbers can be changed in `config.yml` (these are the defaults):
```yaml
afk:
  max-level: 10
  cost-credits: 50
  base-per-second: 1
  per-second-per-level: 0.5
  proc-percent-per-level: 10
```

## Test checklist
- [ ] `/abyss buildafk`, then `/afk`: the square, the 3 holograms and the bench are there
- [ ] Stand on the mining pad: blocks, Tokens and procs come in about once a second, and the boss bar shows 1 blocks/s
- [ ] The farming pad gives XP once a second, and your crops don't get trampled
- [ ] The bench: buy a Mining upgrade (-50 Credits); Mining shows 1.5/s and +10%, while Farming is still 1/s
- [ ] Max one pad: 6/s, +100% procs, and the button shows fully upgraded
