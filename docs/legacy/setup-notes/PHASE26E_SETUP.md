# Phase 26E: Rarer Key Finders

Every Key Finder (pickaxe, hoe and rod) now tops out at **0.5%**. Each better key is **half as likely** as the one before it.

| Key Finder | Max chance before | Max chance now | About 1 key every |
|---|---|---|---|
| Common | 2.5% | **0.5%** | 200 actions |
| Rare | 1.5% | **0.25%** | 400 |
| Epic | 0.8% | **0.125%** | 800 |
| Legendary | 0.4% | **0.0625%** | 1,600 |
| Abyssal | 0.15% | **0.03%** | 3,333 |

- **Levels:** players keep their levels. The chance per level was lowered to match, so max level (500) still reaches the new max chance.
- **Small chances show properly:** the enchant menu now shows them with 3 significant figures (e.g. "0.0625%"), so a low-level finder no longer reads "0%".
- **Automatic file update:** `enchants.yml` goes to **version 18**. It is replaced on startup, and your old file is kept as a backup.

## Install
**Jar only:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart. The pack has not changed.

## Test
1. Open `/enchants` on each tool and go to the Key Finders in each tier.
2. Common should show up to **0.5%**, Rare **0.25%**, Epic **0.125%**, Legendary **0.0625%** and Abyssal **0.03%** at max level.
3. A level-1 finder should show a small number like "0.00025%", not "0%".
