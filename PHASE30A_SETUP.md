# Phase 30A: Roll Max in Tool Perks

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`.

No configs change, and the resource pack is unchanged.

## How it works
Open Omnitool → Tool Perks. The new **ROLL MAX** button (a target block) is below **Roll a Perk**. Roll a Perk, its "are you sure?" Confirmations and the animation work exactly as before.

**1. Pick targets**
- The screen shows every perk of that tool, best first. Click a perk to turn its tiers I–V on or off. "All tiers" and "No tiers" do the same for every tier of that perk.
- You can pick as many targets as you like. Perks with a target glow and list their tiers.
- Defaults are **Heart of the Ocean IV and V**. **Reset to default** brings those back, and **Clear all** removes every target.
- Picks are kept per player and per tool while the server is running. They go back to the defaults after a restart.

**2. Review**
- **Your targets**: the full list, the chance per roll and about how many rolls it takes on average.
- **Your perk**: your current perk. If it already matches a target, it says so.
- **Your tickets**: your ticket balance and your Pity count.
- **◀ Change picks** goes back with your picks kept. **Cancel** spends nothing.
- **Confirm & Roll** starts rolling.

**3. Rolling**
- Each roll uses one Perk Ticket, with the normal odds and Pity Luck (pity counts and resets as usual).
- It stops right away when a target is rolled. That perk stays equipped, and unused tickets stay in the balance. The player gets a chat message and a "TARGET HIT!" title. A Universal hit is announced to the server, like a normal roll.
- If the tickets run out first, the player is told, and their last roll stays equipped, the same as normal rolling.
- If their equipped perk already matches a target, they are told and **0 tickets** are used.
- Perks with the same name count as the same target on every tool. Perks are global, so a Heart of the Ocean V rolled from the hoe list counts for a pickaxe Heart of the Ocean V target.

## Test
- [ ] Tool Perks has ROLL MAX, and it shows 2 targets by default (Heart of the Ocean IV and V).
- [ ] Toggle a few tiers on different perks; Clear all and Reset to default work.
- [ ] The review shows the targets, the tickets and your perk. Change picks keeps the picks, and Cancel spends nothing.
- [ ] With a common target (for example every Common tier), Confirm & Roll stops quickly, and the remaining tickets are still there.
- [ ] With no tickets, Confirm is greyed out and nothing happens.
- [ ] With a matching perk already equipped: the "already have" message appears and no tickets are used.
- [ ] Roll a Perk and Confirmations still work as before.
