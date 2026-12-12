# Phase 30B: Balance pass and /is go fix

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`.
3. Start the server. These files are replaced, and each old one is backed up:

| File | Version |
|---|---|
| `tools.yml` | v5 → v6 |
| `enchants.yml` | v19 → v20 |
| `armor.yml` | v2 → v3 |
| `selectors.yml` | v6 → v7 |

Players keep everything they own. Only prices, requirements and bonuses change.

## Tool Ascends: 5× per Ascend
Upgrade prices are ×5 after one Ascend, ×25 after two and ×125 after three. Before, it was ×2 each time.

The setting is `tools.yml → ascend.cost-multiplier`.

## Enchant prices
- The cheapest enchants cost **15×** as much. Level 1 of Token Greed goes from 30 to 450 Tokens.
- The increase tapers off as enchants get pricier, and the most expensive enchant of each tool keeps its price.

| Enchant | Before | Now |
|---|---|---|
| Token Greed | 30 | 450 |
| Jackpot | 150 | 2,000 |
| Lucky Strike | 90M | 380M |
| Gem Sense | 18B | 48B |
| Riptide Overload (most expensive pickaxe enchant) | 2.1Qa | unchanged |

The per-level price growth (`inc`) is unchanged, so every level costs more by the same proportion.

## Enchant unlocks
- The last enchant of each tool now unlocks at **Prestige 10,000**: Kraken's Wrath, Monsoon and Heart of the Sea.
- Every other requirement is 1/25 of what it was, so the unlock order and curve are the same.

| Enchant | Before | Now |
|---|---|---|
| Token Wisdom | P260 | P10 |
| Blast | P6,500 | P260 |
| Lucky Strike | P21,000 | P840 |
| Gem Sense | P75,000 | P3,000 |

## Armor: a third of the bonus
- Every armor bonus is a third of what it was, at every level. +90% becomes +30%.
- At max, Money goes from ×409 to ×137 and XP from ×754 to ×252.
- The armor lore shows the new numbers.
- The setting is `armor.yml → bonus-scale`.

## Selectors: last tier at Prestige 10,000
- Leviathan Core, Firefly Bush and Leviathan Egg now unlock at **P10,000**.
- Every earlier tier is 1/25 of what it was, so the same steady curve leads up to 10K.
- For example: Copper/Carrots P180 → P7, Diamond P8,900 → P356, Salmon P130 → P5.

Prestige and level costs scale with your best unlocked ore and crop, so they rise sooner now. The better tiers pay more by the same amount, so the balance between earning and cost stays the same.

## /is go fix
**The bug:** the first `/is go` after joining could fail with "Couldn't teleport you", and the second try worked.

**The cause:**
1. When your island's world wasn't loaded yet, the teleport had to wait for the island to load.
2. While it waited, the rank tag above your head was put back on you.
3. The game refuses to teleport a player to another world while something is riding them, so the teleport failed.
4. The second try worked because the island was already loaded by then.

**Now:**
- The island is loaded first, and the tag is taken off right before the teleport.
- The tag and chat bubbles stay off until the teleport is done.
- If something still rides the player, the teleport is tried up to 2 more times.
- An island someone is on the way to is no longer unloaded.

This applies to every plugin teleport (`/is go`, warps, rejoining onto your island, void rescue).

## Test
- [ ] Ascend: the next upgrade prices are 5× higher.
- [ ] The enchant menu shows the cheap enchants at higher prices, and the most expensive one at the same price. The last enchant of each tool needs P10,000.
- [ ] /armor shows a third of the old bonus, and `/multi` Armor is lower.
- [ ] The selectors show Leviathan Core, Firefly Bush and Leviathan Egg at P10,000.
- [ ] **/is go first try:** wait a few minutes after a restart (so your island unloads), rejoin, then `/is go` straight away. It should work on the first try. Do it again after joining at spawn, and again after a fresh join with your island already loaded.
