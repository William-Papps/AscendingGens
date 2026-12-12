# Phase 15D: Tool Upgrades nerfed 85% with 5 pages, and generator upgrades cost 2.5× more

## Setup
1. Put the new `AbyssalGens.jar` in `plugins/` and restart the server.
2. `tools.yml` is replaced by version 3 automatically. Your old file is kept as `tools-old.yml`.
3. `generators.yml` is **not** replaced. The 2.5× applies by itself, and you can change it with `settings.upgrade-cost-multiplier` (1 = old price).
4. Players keep the upgrades they bought. They just give the new, lower multis.

## Tool Upgrades
### 85% weaker per upgrade
| Tool | Before (per upgrade) | Now (per upgrade) |
|---|---|---|
| Pickaxe (Tokens) | ×1.1 | ×1.015 |
| Hoe (Money and XP) | ×1.08 | ×1.012 |
| Rod (Pearls) | ×1.1 | ×1.015 |

- Old max (50 upgrades): ×117 before, now about ×2.1 at the same 50 upgrades.
- New max (140 upgrades): about **×8.0** Tokens/Pearls, or ×5.3 Money/XP.

### 5 pages, going much higher
- Each mode now has **28 tools** instead of 10. With 5 tiers each, that's **140 upgrades** over **5 pages**.
- The 18 new tools come after the Leviathan tools:
  - Sunken Bronze, Barnacle, Seafoam, Riptide, Moonlit Tide, Abyssal Iron;
  - Sapphire Current, Obsidian Deep, Kraken Bone, Siren, Stormcaller, Frostbite Trench;
  - Hydrothermal, Bioluminescent, Atlantean, Tidelord, Void Current, Eternal Abyss.
- Prices keep growing ×2.9 per upgrade, from $1K up to about **$16 Uvg (1.6e67) Money** for the last one.
  - New number names past Vg: Uvg, Dvg, Tvg, Qavg, Qivg, Sxvg, Spvg, Ocvg, Novg, Tg.
- The new tools use the normal Minecraft look: iron, then gold, then diamond, then netherite. The resource pack doesn't have custom models for them.

## Generators
- **Upgrading** a generator to the next tier costs **2.5× more** than before.
- Buying generators in `/gens` costs the same as before.

## Test checklist
- [ ] Omnitool → Tool Upgrades shows **5 pages**. The last tool is Eternal Abyss V.
- [ ] Buy an upgrade: the buff shows ×1.015 per level, and `/multi` → Tools is much lower.
- [ ] Late prices show as Vg / Uvg instead of a long number.
- [ ] Upgrading a generator costs 2.5× what it did. The upgrade lore shows the new cost.
