# Phase 9B – Shard Armor

## What it is
- `/armor` (also `/armour`) opens the **Shard Armor** menu. `/armor sets` opens the set list.
- There are **100 armor sets**, each with 4 pieces: helmet, chestplate, leggings and boots.
- Pieces are levelled with **Shards**. Getting **all 4 pieces of a set to level 10** unlocks the next set automatically, with a chat message and a sound.
- Every level you buy raises your armor's **Money, XP, Token and Shard multis**. They show as the **Armor** line in `/multi`.
  With every piece of the last set maxed, you get:

  | Reward | Max multi |
  |---|---|
  | Money | x150 |
  | XP | x250 |
  | Tokens | x100 |
  | Shards | x25 |

  The multi grows by the same factor with every level, from x1 up to these. For Money, that's about x1.65 after set 10, x12 after set 50 and x150 after set 100.
- You **wear your current set** as real armor, so everyone sees it. It's locked: it can't be taken off, dropped, moved or lost on death, and right-clicking other armor won't swap it. If someone was wearing real armor, that armor goes into their inventory (or drops if the inventory is full).
- Looks:
  - Sets 1–20 are dyed leather, 21–40 chainmail, 41–60 iron, 61–75 gold, 76–90 diamond and 91–100 netherite.
  - Most sets also have armor trims.
  - There are 25 ocean themes with 4 grades each: Driftwood I–IV, Seashell, Kelp, Coral, Pearl, Riptide, Abyssal, Kraken, Leviathan, Poseidon, and finally Eternal Tide IV.

## The menu (`/armor`)
- **4 pieces:** left click buys +1 level. Right click or shift click maxes that piece as far as your Shards go. The lore shows a level bar and the cost of the next level.
- **Buy Max (all armor):** spends your Shards on the lowest piece first, over and over, and keeps going into the next sets. It also shows the Shards needed to finish your current set.
- **Armor Multis:** your multis now, what you'll have with this set maxed, and the multis with the best set maxed.
- **View All Sets:** all 100 sets over 4 pages. Each shows whether it's completed, current or locked, what it looks like, the multis you'd have after maxing it, and what the whole set costs. It opens on the page with your current set.
- **Next set preview:** shows the chestplate of the set you unlock next.

## Costs (`armor.yml`)
- The next level costs `base-cost x cost-growth ^ (levels bought so far)` Shards.
  The default is 25 x 1.0038^n.
- That makes set 1 about 1.1K Shards and the very last level about 97M. Everything adds up to about 25B Shards.
- You can change the sets (name, material, colour, trim), `max-multi`, the costs, `levels-per-piece`, and `wear: false` to turn off the visible armor.

## Test checklist
1. Run `/shards give <you> 5000`, then `/armor`. You should be wearing **Driftwood I** (brown leather).
2. Left-click the helmet. It should go to level 1, take 25 Shards, and the multis should go up a little. Check `/multi money` for the **Armor** line.
3. Click **Buy Max**. Set 1 should complete, you should unlock **Driftwood II** (with a trim), and the worn armor should change.
4. Try to take the armor off, shift-click it, drop it with Q, or right-click a real helmet. All of these should be blocked.
5. Die (or run `/kill`). The armor shouldn't drop, and you should wear it again after respawning.
6. Open **View All Sets**. Check that the pages work and that the completed, current and locked states and the costs look right.
7. Run `/shards give <you> 1e12` and **Buy Max** to reach the end. You should be wearing Eternal Tide IV (netherite), and `/multi` should show x150 Money, x250 XP, x100 Tokens and x25 Shards from Armor.
