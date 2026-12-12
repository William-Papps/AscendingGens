# Phase 26D: The Ring Forge takes 2 rings

The Ring Forge now fuses **exactly 2 rings** of the same type. It no longer takes 3 or 4.

- **Layout:** the forge row is ring, **+**, ring, **→**, anvil, result.
- **How fusing works (unchanged from 26C):**
  - The two boosts are added together.
  - The new ring gets one more star than the higher-starred ring put in, up to 5★.
  - Example: two 400% Money rings make a ★ 800% ring.
- **Text:** /rings, the compass menu and `/forge` help now say "2 rings".

## Install
**Jar only:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart. The pack and rings.yml have not changed.

## Test
1. Open `/forge`. There should be 2 ring slots.
2. Put 2 same-type rings in. The anvil should show the added boost and +1 star.
3. Try to put in a third ring. It should say the forge is full.
4. Fuse the rings and check the new ring in `/rings`.
