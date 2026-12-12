# Phase 7B – Enchant rework + Momentum

## What's new
- **2.5% max proc chance.** Every proc enchant (finders, blasts, layers, jackpots, multi-catch, Overload, Charity) reaches **2.5% at max level**. The chance per level is set so max level hits exactly 2.5%.
  - `max-proc-chance: 2.5` at the top of `enchants.yml` is a hard limit the code enforces.
  - Credit finders keep their lower caps (0.2–1%), because Credits are the store currency.
- **Every enchant pays more than the one before it.** In each tool, every paying enchant gives **1.25x** the one before it, in menu order (Tier 1 → Tier 5):
  - 3x → 3.8x → 4.7x → 5.9x → 7.3x → … → about 300–400x your ore, crop or fish reward per proc.
  - Each enchant's lore shows what it pays **right now** with your selected ore, crop or fish and your multis, e.g. `≈ +2.6K XP per proc right now`.
- **Blasts and layers** (Explosive, Blast, Sweep, Plow, Tremor and the rest) are virtual, as in 7A. They play the effect and pay a fixed `power ×` reward, so they also follow the rising order.
- **Momentum (new enchant, one per tool).** It's the orange button at the **bottom centre** of the Omnitool menu, on every tier page.
  - It builds up while you keep using that tool, up to **x5 after 1 hour** at max level (level 8; +x0.5 per level).
  - Pickaxe boosts **Tokens**, Hoe boosts **XP**, Rod boosts **Pearls**.
  - Each tool has its own momentum. It **pauses** when you stop or use another tool, and **resets** after 5 minutes without using that tool (`momentum-reset-minutes`).
  - The action bar shows `⚡x2.35` while it is active. The enchant lore shows your current multi and minutes.
  - Price: 10K Tokens for level 1, rising to 150K for level 8.

## Setup
1. Upload `build\libs\AbyssalGens-1.0.0.jar` and restart.
2. `enchants.yml` updates itself to version 4, and the old one is kept as `enchants-old.yml`. Players keep every enchant level they bought.
   - If you had changed enchant numbers by hand, copy those changes into the new file.

## Test checklist
- [ ] Enchant lores: proc chances end at 2.5% at max level.
- [ ] Each paying enchant in menu order shows a bigger `x` than the one before, plus the "per proc right now" line.
- [ ] A Blast/Layer proc plays its effect, pays out, and leaves the blocks alone.
- [ ] Buy Momentum on the hoe, farm for a few minutes: `⚡x...` shows on the action bar and slowly rises.
- [ ] Switch to the pickaxe: the hoe's momentum pauses (doesn't climb), and pickaxe momentum starts separately.
- [ ] Stop for over 5 minutes: momentum is back to x1.
