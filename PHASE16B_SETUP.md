# Phase 16B: 9x egg hatching, a hatch animation toggle and a 1 second delay

This is part 2 of 3. Next is **16C: the tutorial**.

## Setup
1. Put the new `AbyssalGens.jar` in `plugins/` and restart the server.
2. `store.yml` is **not** replaced, so your store link and prices stay the same.
   - The new `hatch_9x` gamepass is added to it by itself (3,000 Credits). Change its price there if you like.
   - To sell it for real money, make the store run `abyss gamepass {player} hatch_9x`.

## What changed
### Hatch x1 / x3 / x9
- The egg menu's hatch buttons are now **x1, x3 and x9**. The old x10 button is gone.
- **x9** needs one of these:
  - the **9x Egg Hatch** gamepass from `/store` → Gamepasses;
  - the **2nd-best rank or higher** (Kraken or Leviathan with the default ranks). These players see the gamepass as "Owned".
- Without either, the x9 button is locked and points to `/store`.

### Hatch animation on/off
- There's a new button in the egg menu (bottom row, slot 48) to turn the **Hatch Animation** on or off. It's also in `/toggles` as "Egg Hatch Animation".
- **Off:** clicking Hatch opens the eggs instantly and keeps you on the egg page, so you can keep clicking. Results still go to chat.
- **On:** the spinning reveal works like before.

### 1 second between hatches
- You can hatch at most once a second. Clicking faster shows "Slow down!" and charges nothing.

## Test checklist
- [ ] Without a rank or the gamepass: x9 is a barrier that says it needs the gamepass, and clicking it is denied.
- [ ] Buy the 9x Egg Hatch gamepass (or `/setrank <you> kraken`): x9 works and takes 9 hatches' worth of Pearls.
- [ ] Turn the animation off and click Hatch x1 a few times. It's instant, you stay on the page, and it waits 1s between hatches.
- [ ] Turn the animation back on: the reveal plays again.
