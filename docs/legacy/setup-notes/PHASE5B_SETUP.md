# Phase 5B – Tool Upgrades & skins

## Install
Put `build/libs/AbyssalGens-1.0.0.jar` in `plugins/` and restart. A new `tools.yml` is created.

## How it works
- **Opening it:** right-click the Omnitool, then click **Tool Upgrades**. It's in the bottom-left, where Progress used to be.
- **Tabs:** Pickaxe, Hoe and Rod each have their own tab along the top.
- **10 tools per type, 5 tiers each, bought with Money.** After tier 5 you move on to **tier 1 of the next tool**, and your Omnitool takes on that tool's look.

  | Tool | Multi | Max (level 50) |
  |---|---|---|
  | Pickaxe | **Token** multi, x1.1 per tier | x117 |
  | Hoe | **Money** and **XP** multi, x1.08 per tier each | x46.9 each |
  | Rod | **Pearl** multi, x1.1 per tier | x117 |

  These multiply with everything else and show as **"Tools"** in `/multi`.
- **Prices:** from $1,000 for the first tier up to about $45 Septillion for the last. Each tool type is priced separately.
- **The tools:**
  - **Pickaxe:** Driftwood → Pebble → Copper → Iron → Gilded → Diamond → Netherite → Tidebreaker Mace → Leviathan Cleaver → Poseidon's Trident
  - **Hoe:** Driftwood → … → Netherite → Reef Shears → Tide Sickle → Harvest Trident
  - **Rod:** Driftwood → Bone → Bamboo → Carrot → Blaze → Breeze → Warped → End → Lightning → Poseidon's Trident

    Every rod skin is still a real fishing rod, so casting works normally.
- **Wearing an older look:** click any tool you've reached. Click your newest tool to go back to it. This changes the look only; the multi always comes from your level.
- **In the menu:** click buys 1 tier, and shift-click buys as many as you can afford.
- **Fresh start:** everyone starts at level 0 with Driftwood tools. That's why Omnitools look wooden after this update.

## Admin
| Command | What it does |
|---|---|
| `/abyss toollevel <player> <pickaxe\|hoe\|rod> <0-50>` | Sets a player's tool level. |

Prices, multis, names and looks are all in `tools.yml`. The `model:` option can be any vanilla item, so a pickaxe can look like a mace, for example.

## Quick test
1. Run `/money give <you> 1e30`, right-click the Omnitool, then open Tool Upgrades.
2. Shift-click Upgrade. You should reach level 50 and see your pickaxe turn into Poseidon's Trident.
3. Run `/multi`. Tokens should show `Tools x117`.
4. Click the Iron Pickaxe to wear it, then click Poseidon's Trident to switch back.
