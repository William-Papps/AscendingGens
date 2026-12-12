# Phase 18D: Christmas Case room and custom 3D chest

## The room
The case spot at (0, 100, 600) in the spawn world is now a **closed winter cabin** (21 × 21, 9 blocks tall) instead of the open snow island.

**Outside**
- Snowy roof with snow piles and a lantern on each corner pillar.
- Icicles hanging under the floor.
- Snow on the window sills.

**Walls**
- Spruce walls with stripped-log pillars and dark oak trim.
- Frosty light-blue windows.
- A garland of spruce leaves with coloured light bulbs all the way round the top.

**Ceiling**
- Dark oak beams.
- Hanging lanterns on chains, with a big one right above the case.

**The back wall**
- A brick fireplace with a fire.
- A mantel with candles.
- Two stockings.
- A wreath with a red bow and berries.

**The room**
- Two decorated Christmas trees with lights and gold stars, with presents under them.
- Two snowmen with red hats.
- Red sofas with lamps on both sides.
- Candy-cane posts with candles around the case.
- A gold-edged candy-cane floor.
- A red carpet from the warp spot to the case.
- White "snow" carpet along the walls.

**Getting there:** the `/case` warp still puts you on the red carpet, facing the case.

**Rebuild:** it **rebuilds by itself once** on the first restart with this jar. `/abyss buildcase` builds it again at any time.

## The custom chest
The case is now a **3D Christmas present-chest** from the resource pack:
- a red body and lid with gold trim and white snowflakes;
- a green ribbon both ways;
- a bow on top;
- gold corners.

**How it moves**
- **Idle:** it bobs gently.
- **While someone opens a case:** it lifts up, grows a little and spins until the spin ends.

**How it works**
- **The model:** an ItemDisplay showing the model `abyssal:christmas_case`.
- **Clicking it:** an invisible barrier sits in the chest's spot, so right or left clicking still opens the Case menu.
- **Older clients:** players on 1.20.6–1.21.3 see it through the pack's legacy overlay, on paper.
- **Pack switched off:** if `resource-pack.enabled` is false, it goes back to a normal chest by itself.

## Pack update needed
The pack was rebuilt with the new chest, so its SHA-1 changed:
- **File:** `resourcepack/AbyssalGens-Pack.zip`
- **New SHA-1:** `6086f98a8fd5746cdeef146651bd91cbdf84cb49`

1. Upload the new zip to mc-packs.net (or wherever the pack is hosted).
2. In `config.yml` → `resource-pack`, put the new `url` (if it changed) and the new `sha1`.

## Test
1. Upload the new pack and set the url/sha1, then upload the jar and restart. The log should say "Built the Christmas Case room".
2. `/case`: you're inside a closed, lit-up room facing the chest.
3. The chest should be the red/gold/green present-chest, bobbing slightly.
4. Right-click it to open the Case menu. Open a case: the chest lifts and spins during the spin.
5. Look round the room: fireplace, trees, presents, snowmen, sofas, lanterns, windows.
