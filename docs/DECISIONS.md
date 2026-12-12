# Decisions

Status: **Confirmed** (owner agreed), **Provisional** (made during development, reversible, owner may change),
**Open** (needs the owner). Obsolete decisions are deleted, not left here.

## Confirmed
| ID | Decision | Source |
|---|---|---|
| D-001 | New independent private repo `William-Papps/AscendingGens`; history of the original kept for attribution; original repo never modified. | Owner, 2026-12-12 |
| D-006 | Ethical monetisation: cosmetics and optional supporter memberships only. No paid multipliers, paid rune luck, paid random rolls, pay-to-win generators, stamina, or frustration design. | Brief §21, authorisation §11 |
| D-007 | Keep the existing tech stack (Paper plugin, Java 21, Gradle, YAML persistence). | Brief §22 |
| D-008 | Autonomous development through Phases 0-5; interrupt only for missing permissions, hard-to-reverse or infrastructure-affecting choices, or fundamental gameplay changes. | Owner authorisation, 2026-12-12 |

## Provisional
| ID | Decision | Why / how to reverse |
|---|---|---|
| D-002 | Java package stays `com.abyssalgens` for inherited code; new systems go in `com.ascendinggens`. A single mechanical package rename can be done later. | Renaming 250 files now adds churn and merge risk with no player-facing value. |
| D-003 | Player-facing terms: Prestige -> Ascension, Tokens -> Qi, Pearls -> Jade, Shards -> Star Shards, Islands -> Domains. Money, XP, Credits, Level keep their names. Config/data keys unchanged. | Thematic but understandable (brief §4). Reverse by editing strings; no data impact. |
| D-004 | Cultivation realms are a function of the Ascension count (no separate realm XP). 9 realms x 9 layers, thresholds 0 / 10 / 100 / 1K / 5K / 25K / 100K / 400K / 1M, endless layers after Divinity (x1.5 each). | No migration, can't desync, re-tunable in realms.yml. Placed so casual/regular/competitive players reach Core Formation / Immortal / Divinity in the simulated 14-day season. |
| D-005 | Realm reward bonus +10% to +25% per realm (x2.6 at Divinity), one "Realm" multiplier. | Small next to existing x1e5+ multipliers; makes breakthroughs feel rewarding without moving the simulated pacing much. |
| D-009 | Ocean-themed ambience and the Atlantis sidebar texture are disabled; ocean content names (ores, fish, pets, ranks, generators) remain until their cultivation replacements are written. | Avoid mixed theme; replace content in batches. |
| D-010 | Technique animations: server-side display entities + particles + vanilla sounds first; resource-pack models added per technique when a model exists. Every effect respects per-player quality (FULL/REDUCED/MINIMAL/OFF) and server budgets. | No client mods, works for every player. |

## Open (owner input needed)
| ID | Question | Recommendation |
|---|---|---|
| O-1 | **Season model.** The inherited economy is tuned for 14-day seasons with full wipes; the brief asks for "hundreds of hours" and permanent mastery. Keep wipes? Which systems persist across seasons (collections, bloodlines, Dao, cosmetics)? | Seasonal Ascension/economy reset every 4-6 weeks; permanent collection layers (runes codex, bloodlines, companions, Dao titles, cosmetics) that give small capped bonuses or cosmetics. |
| O-2 | **Existing paid products.** Store ranks give x multipliers, gamepasses sell 2x Money/Qi and +Jade, Credits buy boosters, crate keys, perk rolls and AFK upgrades. All conflict with D-006. | Before launch: ranks become cosmetic + convenience (chat, vaults, kits of cosmetics); gameplay items currently bought with Credits move to an earned currency; Credits buy cosmetics only. |
| O-3 | **Minecraft version.** Paper reports 1.21.11 is 6 releases behind (26.3). | Stay on 1.21.11 during development; plan one upgrade before launch. |
| O-4 | **Server address / branding assets.** Sidebar footer shows the tagline instead of an address. | Provide the domain when known. |
| O-5 | **Inherited art licensing** (91 3D pets, tool skins in resourcepack/). | Confirm origin before commercial use; most will be replaced by cultivation art anyway. |
