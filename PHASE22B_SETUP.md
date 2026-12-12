# Phase 22B: Booster Backpack (/boosterbackpack)

## Opening it
- **`/boosterbackpack`** opens it. The short forms are `/bb`, `/boosters`, `/boosterbag` and `/potionbag`.
- **From `/crates`:** click **Active Potions**.

## What it does
- **Stores your crate potions.** Each kind shows as its own potion with how many you have. A kind is a reward, a multi and a length, for example x3 Shards 20m.
- **Tabs along the top** filter what's shown: Everything, Money, Tokens, Pearls, XP, Shards and All Rewards. For example, the Shards tab shows only your x3, x4 and other Shards potions.
- **Click a potion:**
  - **Left-click** starts one.
  - **Shift-left-click** starts the whole stack; the time adds up.
  - **Right-click** takes one out as an item.
  - **Shift-right-click** takes out the whole stack, as many as fit in your inventory.
- **Putting potions in:**
  - **Put All In** (the chest) moves every crate potion from your inventory into the backpack.
  - **Clicking a potion in your own inventory** while the backpack is open puts that stack in.
- **Running Potions** (top left) shows what's running and the time left, plus anything paused.

## Pause all
- **The clock button pauses every running potion.** Their time stops, and they don't boost while paused. Click again to resume them with the time they had left.
  - This is handy before you log off: potions that aren't paused keep counting down while you're offline.
- **While paused,** you can't start new potions from the backpack. Resume first.

## Merge
- **The anvil button merges potions with the same reward and multi into one,** adding up the time. For example, x3 Shards 20m + x3 Shards 20m becomes one x3 Shards 40m.
  - A stack of 5 × x3 Shards 20m becomes one x3 Shards 1h 40m.
  - Different multis are never mixed: x3 and x4 stay separate.

## Crate potions go into the backpack
- **Potions you win from crates now go straight into the backpack,** so opening lots of keys doesn't fill your inventory.
- **Switch it off** with the bundle button in the backpack, or **Crate Potions to Backpack** in `/toggles`. Then potions go into your inventory as items, like in 22A.
- **Other prizes are unchanged:** Perk Tickets, ranks, abilities and Gen Slots still arrive as vouchers in your inventory.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** no change. Keep SHA-1 `220e2fa0c02834dab13871d5b5faf322f6288c8e`.

## Test
1. **Fill it:** `/keys give <you> legendary 20`, open them, then check `/bb` holds the potions.
2. **Tabs:** click the Shards tab and check only Shards potions show.
3. **Start:** left-click one and check Running Potions. Then shift-left-click a stack and check the time added up.
4. **Take out:** right-click one, then right-click the item in your hand to drink it (22A).
5. **Put in:** click the potion item in your inventory while `/bb` is open, then try Put All In.
6. **Merge:** with two or more of the same kind, click the anvil and check they became one with the total time.
7. **Pause:** click the clock, check `/multi` no longer counts the potions, then resume.
8. **Switch:** turn the bundle button off, open a key, and check the potion comes as an item.
