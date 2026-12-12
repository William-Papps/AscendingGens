# Phase 7E – Crates & Key Finders

## What's new
- **Key Finder enchants.** The Omnitool menu has a new **Keys** tab (the tripwire hook next to Tier 5). Each tool has 5 finders:

  | Finder | Max chance | Needs |
  |---|---|---|
  | Common Key Finder | 2.5% | — |
  | Rare Key Finder | 1.5% | Prestige 50 |
  | Epic Key Finder | 0.8% | Prestige 1,000 |
  | Legendary Key Finder | 0.4% | Prestige 10,000 |
  | Abyssal Key Finder | 0.15% | Prestige 40,000 |

  A proc gives the key straight to your key balance and shows a chat line. `enchants.yml` updates itself to version 5, and enchant levels are kept.
- **`/crates`** (also `/keys`). Left-click opens 1, right-click 10, shift-click all (up to 1,000 per click). Each crate's lore lists every reward with its % chance.
- **Rewards:**
  - **Potions:** timed boosters (x1.5 → x10) for Money, Tokens, Pearls, XP or **All**. They start right away. The same potion adds time; for each reward, only the strongest active potion counts. They show as **"Potions"** in `/multi`, and the active ones are listed in `/crates`.
  - **Generators:** the best generator you can afford with your Money, plus 0–5 bonus tiers depending on the key, given as items (4 to 64).
  - **Seasonal ranks** (this season: Winter 2026): Frostbite, Snowdrift, Blizzard and Glacier Lord.
    - Your best one shows in chat before your rank and gives +5% to +40% to all rewards (**"Seasonal Rank"** in `/multi`).
    - Winning a new one is announced to everyone. A duplicate gives 3 Perk Tickets instead.
  - **Perk Tickets** from **Rare keys and up** (1 / 3 / 8 / 20).
  - **The next key tier:** every crate has a small chance to give a higher key.

## Settings: `crates.yml` (new)
- Change `season:` and the `seasonal-ranks:` list for each new season. Players keep ranks they already won.
- Each key has its name, colour and a weighted `rewards:` list. The reward types are explained at the top of the file.

## Commands
- `/crates` opens the crate menu.
- `/crates give <player> <key> [amount]` (admin or console) gives keys. This also works for store packages.

## Setup
Upload `build\libs\AbyssalGens-1.0.0.jar` and restart.

## Test checklist
- [ ] The Omnitool menu shows a **Keys** tab with 5 Key Finders. Buying Common Key Finder makes keys drop while you mine, farm or fish.
- [ ] `/crates give <you> common 20`, then open them in `/crates`: you get potions, generators and so on, and multi-opens are grouped in chat.
- [ ] Potions show in `/crates` (Active Potions) and under "Potions" in `/multi`.
- [ ] `/crates give <you> abyssal 50` and open them: seasonal ranks appear (chat tag plus server announcement), and Perk Tickets are added.
- [ ] Your chat line shows the seasonal rank in front of your rank.
