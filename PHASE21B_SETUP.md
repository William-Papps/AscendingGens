# Phase 21B: only the Dragon Egg on the podium

## What changed
- **Leftovers are cleared off the podium.** When the server starts (and on `/eggs move` or reset), anything above the podium that isn't the Dragon Egg is removed:
  - floating item and block displays,
  - armor stands,
  - dropped items.

  This is meant to remove the red and green egg left over from older versions.
- **Checked again later:** a second sweep runs 3 seconds after startup, because the chunk's entities load a little after the chunk. It also runs whenever the podium's chunk loads again.
- **Kept:** the Dragon Egg, its click box, its hologram, players, and pets following players.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** no change. Keep SHA-1 `67aed671a179475f7a7969dce2d85d215a568c01`.

## Test
1. **Podium:** go to the podium at the lake and check only the Dragon Egg floats there, with its purple glow and hologram.
2. **Egg look:** the egg should have **gold claws and a gold ring**.
   - **Teal claws and no ring** means your game is still using an older pack.
   - **To fix it:** check `config.yml` has the SHA-1 above, then rejoin and accept the pack. If the old look stays, delete the cached pack: `.minecraft/downloads`, or `server-resource-packs` on older versions.
3. **Your pet:** stand next to the podium and check your pet still follows you.
   - **If its outline joins the egg's purple glow,** that is just the two glows touching, not a second egg.
