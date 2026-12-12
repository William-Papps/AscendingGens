# Phase 15E: the Infinite Collector is now an item in your inventory

## Setup
1. Put the new `AbyssalGens.jar` in `plugins/` and restart the server.
2. No config changes are needed. **Stored drops and auto-sell settings are kept.**

## What changed
### The Collector is in your hotbar
- Every player gets the **Infinite Collector** in hotbar **slot 8**, next to the Menu compass, when they:
  - join;
  - respawn;
  - change worlds.
- **Right-click it anywhere** to open your Collector. You can also click it in your inventory, or type `/collector`.
- It can't be dropped, moved, placed or lost on death, just like the Menu compass.
- If you don't have an island yet, it tells you to make one with `/is create`.

### Drops go straight in
- Generators don't drop items on the ground any more. Every cycle, their drops go **straight into your Collector**.
- You don't need water streams or hoppers. You still see a small particle on generators while you're nearby.
- With auto-sell on, the drops are sold right away, like before.

### The old hopper is removed
- The old Collector hopper on each island is removed the first time that part of the island loads.
- New islands don't get a hopper.

### Sell Wands
- **Right-click the air** with a Sell Wand to sell everything in your Collector.
- Right-clicking a chest or barrel on your island still sells the gen drops inside it.

## Test checklist
- [ ] Join: the Infinite Collector is in hotbar slot 8. Try to drop it, move it, or place it: none of these work.
- [ ] Right-click it, at spawn and on your island: the Collector menu opens.
- [ ] On your island, the old hopper is gone, and no drop items pile up on generators.
- [ ] With auto-sell off, the Collector fills up by itself. With auto-sell on, your Money goes up.
- [ ] Die and respawn: you still have exactly one Collector.
- [ ] A Sell Wand right-clicked in the air sells the Collector and uses one charge.
