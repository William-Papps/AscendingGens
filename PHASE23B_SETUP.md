# Phase 23B: Fishing luck, fish rarities, 3D fish

This is part 2 of 3. **23C (next)** adds fishing minigames.

## Every catch is a fish of a rarity
Rarer fish pay more Pearls. Money and Tokens from fishing don't change.

| Rarity | Fish | Base chance | Pearls |
|---|---|---|---|
| Common | Driftfin Cod | 70% | x1 |
| Uncommon | Reedback Perch | 18% | x1.25 |
| Rare | Azure Tang | 8% | x1.75 |
| Epic | Orchid Betta | 2.8% | x3 |
| Legendary | Golden Koi | 0.9% | x5 |
| Mythic | Ember Dragonfish | 0.25% | x10 |
| Divine | Seraph Angelfish | 0.04% | x25 |
| Secret | Voidscale Leviathan | 0.01% (1 in 10,000) | x100 |

The rarity multiplies on top of everything else: your Pearl multi, the hotspot and fishing events.

## Luck
Luck makes Rare and better fish more likely. With +50% luck, every Rare-and-up chance is 1.5x, Uncommon gets half the boost, and Common shrinks to make room.

| Luck source | Bonus |
|---|---|
| Fishing in the hotspot | +50% |
| Fishing event | +10% per x (a 3x event is +30%) |
| Luck of the Sea ability active | +100% |
| Rank | +5% per rank step: Tide +5%, Coral +10%, Riptide +15%, Tsunami +20%, Kraken +25%, Leviathan +30% |

Your luck shows as **🍀+X%** in the catch message on your action bar. Rarer catches also show their rarity and Pearl multi there.

## The fish jumps out of the water
- **Every catch** sends a small **3D block fish** in that rarity's colors out of the water toward you. It flips over the top and dives back in.
- **Above it** you see the rarity, the fish's name, and **+X ◉ Pearls**.
- **Epic and up** glow in their rarity's color. Legendary and up are bigger.
- **Legendary and up** also show you a title, play a sound and burst into particles.
- **Secret** is announced to the whole server, with a sound for everyone.
- **Only you** see your fish. Auto-fishing and normal rod fishing both use it.
- **Without the pack**, a vanilla fish is shown in its place.
- **To turn the pop-up off,** use the same catch pop-up setting as before.

## Settings (optional)
Everything has defaults in the code. To change them, add this to `config.yml`:
```yaml
fishing-luck:
  hotspot: 50            # % luck in the hotspot
  event-per-x: 10        # % luck per x of a fishing event
  luck-of-the-sea: 100   # % luck while Luck of the Sea is active
  per-rank: 5            # % luck per rank step
  announce-secret: true
  rarities:
    secret:
      chance: 0.01       # %
      pearls: 100        # Pearl multi
    # common, uncommon, rare, epic, legendary, mythic, divine work the same way
```

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** upload `resourcepack/AbyssalGens-Pack.zip`, and set the new SHA-1 in `config.yml`:
   `b79fb568e44186aff8c07633791ebd1898750192`

## Test
1. **Pop-up:** fish a few times. A colored 3D block fish should jump out toward you with its rarity, name and Pearls above it.
2. **Luck:** fish in the hotspot and check the action bar shows 🍀+50% (plus your rank bonus).
3. **Big catches:** to see the rare ones quickly, temporarily set `fishing-luck.rarities.secret.chance: 50` and restart. A Secret catch should show a title and a server-wide announcement. Set it back afterwards.
4. **Pearls:** check a Rare or better catch pays more Pearls than a Common one.
