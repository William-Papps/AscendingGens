# Abyssal Gens — Phase 3: Islands, Stacking Generators & the Infinite Collector

## What's new

| Feature | Details |
|---|---|
| **Islands** | `/is create <name>` builds a flat **5x5 chunk (80x80)** plot in the new `islands` world: grass on top, a Dark Prismarine rim and Sea Lantern corners. Each plot gets its own **world border**. Only the owner can build on it, and visitors can look but not touch. |
| **Generator shop** | `/gens` sells **15 tiers** of generators for Money, from Sandstone up to Heart of the Sea. Higher tiers unlock with Prestige. |
| **Stacking** | Place a generator on your island. Right-click the stack **holding a matching generator** to add 1, or **sneak** to add your whole hand. A hologram above the stack shows `x12 Kelp Generator`. |
| **Stack menu** | Right-click a stack with anything else in your hand to open its menu. From there you can **upgrade the whole stack** to the next tier (shift = as many tiers as you can afford), **add more** generators straight from your balance, or **pick up** generators. |
| **Gen Slots** | Every generator uses one slot (`0/20` on the scoreboard). The scoreboard updates on its own. |
| **Infinite Collector** | A Conduit at the centre of every island. Generators make 1 drop every 5 seconds while you're online, and all of it goes into the collector, which has no limit. **Auto-sell** (on by default) turns drops into Money as they're made. Turn it off to stockpile and sell later. Open it by right-clicking it, or with `/collector` from anywhere. |
| **Prestige boost** | Collector sales are multiplied by your prestige bonus (+10% per prestige). |

## Install

1. Run **Gradle → build** in IntelliJ, upload `build/libs/AbyssalGens-1.0.0.jar` (replacing the old jar), and restart the server.
2. On the first start the plugin **creates the `islands` world itself**. You don't need to run any Multiverse command. These new files appear in `plugins/AbyssalGens/`:
   - `islands.yml`: plot size, spacing, height, layers, rim and border
   - `generators.yml`: the 15 tiers (block, drop, sell value, price, prestige) and generation settings
   - `islands/`: one save file per island
3. **WorldGuard:** nothing to do. The `islands` world is a separate world, so your spawn `build deny` doesn't apply there, and the plugin protects islands itself.
4. **Multiverse (optional):** if you want `/mv tp islands` to work, run `/mv import islands normal AbyssalGens` once.

## Commands

| Command | Who | Does |
|---|---|---|
| `/is create <name>` | everyone | Make your island (one per player) |
| `/is` or `/is home` | everyone | Teleport to your island |
| `/is sethome` | everyone | Set your island spawn to where you're standing |
| `/is visit <player>` | everyone | Visit someone's island (you can't build there) |
| `/is info [player]` | everyone | Generators, $/min and total sold |
| `/is rename <name>` | everyone | Rename your island |
| `/is delete` then `/is delete confirm` | everyone | Wipe your island (generators and stored drops are lost) |
| `/gens` | everyone | Generator shop |
| `/collector` | everyone | Infinite Collector |
| `/gens give <player> <tier> [amount]` | op | Free generator items |
| `/genslots add <player> <n>` | op | More Gen Slots (already in Phase 1) |

Admins in **Creative** can build on any island, walk outside the plots, and break other players' generators to remove them.

## Testing checklist (in **Survival**)

1. Run `/is create Test`. After about 2 seconds you should be teleported onto an 80x80 grass plot with a prismarine rim and a Conduit in front of you, and see the world border at the plot edges.
2. Try walking off the edge. The border should stop you. Fall into the void (e.g. dig down) and you should be put back on your island.
3. Run `/gens`, buy 4 Sandstone Generators (you start with $1000), and place one. A hologram `x1 Sandstone Generator` should appear, and the scoreboard should show **Gen Slots 1/20**.
4. Right-click the stack holding another Sandstone generator, and it should become `x2`. Sneak + right-click to add the rest. Slots should update every time.
5. Watch your Money: it should go up every 5 seconds, with bubbles on the generator.
6. Right-click the stack (empty hand), then **Add Generators**. Run `/balance give <you> 10k` and try **Upgrade Tier**. The block should change to Clay.
7. Open the Conduit and turn **Auto-Sell off**. Wait about 20 seconds, then **Sell Everything**.
8. **Pick Up → shift-click** should take the whole stack back into your inventory and free its slots.
9. Have a second account `/is visit` you. They shouldn't be able to break, place, open menus or use buttons.
10. Restart the server. Your island, stacks, collector storage and auto-sell setting should all still be there.

## Balancing (`generators.yml`, then `/abyss reload`)

- **Gens too slow or too fast?** Change `value` (Money per drop) or `interval-seconds`.
- **Upgrades too cheap?** By default, upgrading costs (next tier's price − this tier's price) per generator. Add `upgrade: <number>` to a tier to override it.
- **Want slots to count stacks instead of generators?** Set `slots-count: STACKS`. Combine it with `max-stack` to cap stack sizes.
- **Want generators to merge when you place them next to each other?** Set `auto-stack-radius: 3`.
- **Want offline earnings?** Set `offline-generation: true`. Drops pile up in the collector and are sold next time.
- Never reorder or remove tiers once players own them. Add new ones at the end.
