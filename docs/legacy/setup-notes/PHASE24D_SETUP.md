# Phase 24D: Generator pick-up, bundles and /genmenu

This jar also has **24C** (enchants sorted left to right by prestige requirement, with no gaps).

## Picking up a whole stack at once
- **Sneak + right-click** a generator with an **empty hand** picks up the whole stack instantly.
- **In the generator menu,** the Pick Up button now works like this:
  - **Left-click:** picks up 1.
  - **Right-click:** picks up the whole stack. Shift-click does the same.

## Generator bundles (for more than 64)
Minecraft can't put more than 99 of an item in one slot, so a real 512 stack isn't possible. Big pick-ups come back as **bundles** instead.

| You pick up | You get |
|---|---|
| 5 generators | A normal stack of 5 |
| 64 or fewer | A normal stack |
| 512 | One **×512 bundle** |
| 700 | A **×512 bundle** + a **×188 bundle** |
| 1,030 | ×512 + ×512 + a normal stack of 6 |

- **Bundles never go over 512.** That's the most one placed stack can hold (`max-stack` in `generators.yml`), so a bundle can always be placed.
- **Placing a bundle** places every generator in it at once. If you're short on Gen Slots, it places what fits and gives the rest back.
- **Right-clicking a matching stack** with a bundle adds the whole bundle. Sneak to add everything in your hand.
- **Normal generator items** (up to 64) work the same as before.
- **Bigger gives** from `/gens give`, crates and the shop now come as bundles too.

## /genmenu
Aliases: `/gensmenu`, `/mygens`, `/genlist`. It shows every generator stack on your island.
- **Summary at the top:** the island's total generators, stacks and Gen Slots, and how many of each tier.
- **The stacks** are listed highest tier first, with pages if there are more than 28.
  - **Click** a stack to open its normal menu.
  - **Right-click** a stack to pick up all of it.
- **Upgrade All:**
  - **Click:** every stack goes up one tier, cheapest first, as far as your money goes.
  - **Shift-click:** keeps going round until your money runs out.
  - It skips stacks that are already the highest tier or locked behind a prestige requirement.
- **Pick Up All** (click twice to confirm): every generator comes back into your inventory, as normal stacks and 512 bundles as above. Their Gen Slots are freed.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** no change.

## Test
1. **Small stack:** make a stack of 5, then sneak + right-click it with an empty hand. You should get one stack of 5.
2. **Bundle:** admins can run `/gens give <you> <tier> 700`. You should get a ×512 bundle and a ×188 bundle. Place the ×512 and check the stack says 512.
3. **Menu pick-up:** right-click Pick Up in a stack's menu. The whole stack should come back.
4. **/genmenu:** check the list and summary. Try Upgrade All (click, then shift-click) and Pick Up All (click twice).
5. **24C:** check `/enchants` is sorted by prestige requirement with no gaps.
