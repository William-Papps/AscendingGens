# Phase 21: gens drop real items, /sell, TPS on tab, staff first on tab

## Gens drop real items
- **Every cycle, each gen drops its item on top of itself.** If something is on top, the item pops out of a free side and falls down.
- **One item per gen stack, not one per drop.** It holds a count (e.g. "Sand x1.2K" above it) and keeps growing until someone picks it up. Drops of the same tier merge when they touch. This keeps the number of entities low even with big stacks.
- **Pick up by walking over them.** They go into your inventory as normal stacks, as many as fit; the rest stays on the ground. With a full inventory you get a "/sell" reminder.
- **Island team only.** Only the island owner and team members can pick drops up.
- **They never despawn,** and they can't be placed as blocks.
- **The Collector still works:**
  - drops that fall into the Collector block go into it;
  - while nobody is on your island (its chunks aren't loaded), your gens' drops go straight into the Collector, so you keep earning while you're away;
  - if a gen is boxed in on every side, its drops also go into the Collector.

## /sell
- **`/sell`** (also `/gensell`, `/selldrops`) sells every generator drop in your inventory, plus everything in your Collector. It uses all your Money multis, the same as Collector sales.
- **Sell Wands** used in the air now sell your inventory drops too, as well as your Collector, at the wand's multi. On a chest they still sell the drops inside.
- **If `/sell` opens EssentialsX's sell instead:** use `/gensell`, or add `sell` to `disabled-commands` in the Essentials config.

## TPS on tab
- **The tab footer shows** `TPS: 20.0 • MSPT: 12`, updated every second:
  - **TPS** is green at 19.5+, yellow at 17+, and red below that;
  - **MSPT** is green under 40, yellow under 50, and red at 50+ (above 50 the server can't keep up).
- **Existing servers get it automatically:** your current `store.yml` footer gets the line added once, and your own text is kept. To move it, use `<tps>` and `<mspt>` anywhere in `tab.header` or `tab.footer`.

## Staff first on tab
- **Order:**
  1. Staff, highest first: Owner, Dev, Manager, Admin, SrMod, Mod, Helper.
  2. Store ranks, highest first: Leviathan, Kraken, Tsunami, Riptide, Coral, Tide.
  3. Everyone else.
- **Ties:** inside each group, players are listed by name.

## Settings
- `generators.yml` → `settings.real-drops: true`. Set it to `false` to go back to everything straight into the Collector.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** no change. Keep SHA-1 `67aed671a179475f7a7969dce2d85d215a568c01`.

## Test
1. **Drops:** stand on your island and check items appear on your gens with a count. Walk over them and check they go into your inventory.
2. **Full inventory:** fill your inventory and check the drop stays on the ground with the "/sell" reminder.
3. **/sell:** check you get the Money.
4. **Away from the island:** go to `/mine` for a minute, come back, and check the Collector filled up while you were away.
5. **Visitors:** have a non-member stand on your island (staff bypass), and check they can't pick the drops up.
6. **Tab:** check TPS and MSPT are in the footer, and staff are listed above ranked players.
