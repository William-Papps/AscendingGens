# Phase 4B – Hopper Collector, real drops, 75 generators

## Install
1. Put `build/libs/AbyssalGens-1.0.0.jar` in `plugins/` and restart.
2. On first start:
   - `generators.yml` is replaced (old one saved as `generators-old.yml`).
   - `islands.yml` gets `collector.block: HOPPER`.
   - Every island's Collector turns into a hopper the next time someone is near it.

## How it works now
- **Drops are real items.** Every 5 seconds each generator drops its item:
  - on top of itself, or
  - if something is on top, out of a free side, then it falls straight down.
- **One item per generator stack.** It shows `Sand x1.2K` above it. Same-tier drops on the ground merge together.
- **Drops only count once they fall into the Collector hopper.**
  - Players can't pick them up.
  - Other hoppers ignore them.
  - Use water streams, slopes or pistons to carry them there.
- **Generators far away from players** (unloaded chunks) put their drops straight into the Collector, so you still earn while at spawn.
- **Auto-sell (toggle in the menu):** drops are sold the moment they reach the hopper. When it's off, they're stored with no limit.
- **Moving the Collector:** open it, click **Move Collector**, then place the hopper item anywhere on your island. If you lose the item, `/collector` gives it back.
- **Collector menu:**
  - 28 drop types per page, with Previous/Next.
  - Sell one type or everything.
  - Auto-sell toggle and stats.

## Generator shop (/gens)
- 75 generators on 5 pages of 15:
  1. Shoreline
  2. Coral Reef
  3. Sunken Ship
  4. Deep Trench
  5. The Abyss
- Prices go from **$250 to $1 Octillion (1Oc)**. Unlocks go from **P0 to P100,000**.
- Coloured page tabs are on the bottom row. The shop opens on the page with your best unlocked generator.
- Number formatting now goes past Decillion (Ud, Dd, Td, Qad ...).

## Notes
- Existing generator stacks keep their tier number. Their block updates to the new tier list's block automatically.
- Drops on the ground despawn after 5 minutes like normal items, so make sure they reach the hopper.
