# Phase 29A: Global perks, easier leveling, stronger XP enchants

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`.
3. Start the server. These configs update on their own:
   - `perks.yml` goes from v9 to v10. It is replaced, and the old one is backed up.
   - `enchants.yml` goes from v18 to v19. It is replaced, and the old one is backed up.
   - `gameplay.yml` gets patch 6. It is changed in place, so your other settings stay.

The resource pack is unchanged.

## Perks: one perk for every tool
- Each player now has **one** perk, and it works on the pickaxe, hoe and rod. Its Enchant Multi counts for every tool's enchants.
- A roll from any tool's perk menu replaces that one perk.
- Clicking the tool in the perk menu only changes which tool's perk list you roll from. Every perk of the same rarity gives the same stats.
- If a player had perks on more than one tool, their best one is kept until their next roll replaces it.
- Every perk now gives all four currencies plus Enchant Multi.

| Tier 5 (★★★★★) | Money | Tokens | Shards | Pearls | Enchant Multi |
|---|---|---|---|---|---|
| Universal | +375% | +375% | +300% | +250% | +150% |
| Legendary | +312.5% | +312.5% | +250% | +208% | +125% |
| Epic | +250% | +250% | +200% | +167% | +100% |
| Rare | +187.5% | +187.5% | +150% | +125% | +75% |
| Uncommon | +125% | +125% | +100% | +83% | +50% |
| Common | +62.5% | +62.5% | +50% | +42% | +25% |

Lower tiers scale down from this table:

| Tier | Share of the Tier 5 value |
|---|---|
| ★4 | 79% |
| ★3 | 57% |
| ★2 | 43% |
| ★1 | 29% |

- Perks no longer give **XP**. To add it back, put `XP: <number>` in a rarity's `effects:` in `perks.yml`. The number is the Tier 1 value.
- The stats are set per rarity in `perks.yml` (`rarities: → effects:`). A single perk can still have its own `effects:`, which adds to or replaces its rarity's values.

## Leveling: much easier at high prestiges
XP per prestige now climbs **half as steeply**. Money and Token prestige costs are **unchanged**.

| Prestige | XP needed compared to before |
|---|---|
| P10 | ~3× less |
| P100 | ~110× less |
| P1,000 | ~40,000× less |
| P10,000 | ~30 million× less |

The new settings in `gameplay.yml` → `prestige`:
- `xp-curve: 0.5`: 1 is the old curve, and lower is easier.
- `xp-hardness-power` changed from 0.6 to 0.3. This is only changed if you had left it at 0.6.

## XP enchants: 30% stronger
- Every hoe XP proc enchant pays 1.3× more. For example, Green Thumb goes from 7.5 to 9.75, and Demeter's Gift from 2,437.5 to 3,168.75.
- Hoe Momentum (XP) gives +0.65 per level instead of +0.5. At max level that's ×6.2 instead of ×5.

## Test
- [ ] Roll a perk on the pickaxe. Its lore shows Money, Tokens, Shards, Pearls and Enchant Multi.
- [ ] Switch to the hoe and the rod: the same perk shows as Current.
- [ ] `/multi` shows the "Perks" source once, with the right %.
- [ ] Enchants proc more on the hoe and rod with a pickaxe-rolled perk.
- [ ] Rolling on another tool replaces the perk, and the confirm prompt still asks for Legendary and Universal.
- [ ] At a high prestige, the XP per level is much lower, but the Money and Token prestige costs are the same as before.
- [ ] Hoe XP procs give more XP.
