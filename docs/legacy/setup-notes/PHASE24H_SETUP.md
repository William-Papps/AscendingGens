# Phase 24H: /genmenu "Catch Up Lowest"

The **Upgrade All** button in `/genmenu` (bottom row, left of Close) is now **Catch Up Lowest**.

## How it works
- **Lowest first:** it upgrades your **lowest-tier** generators one tier at a time. If two stacks are the same tier, the smaller (cheaper) one goes first.
- **Stops at your best tier:** it keeps going until every generator has caught up to your **best tier** (the highest tier you already have placed).
- **Your best generators are never upgraded.** Upgrade those yourself from their own stack menu.
- **When the money runs out,** it stops at the lowest stack it can't afford. It never skips ahead to upgrade higher stacks.
- **Prestige locks:** a stack whose next tier is locked behind prestige is skipped.

**Example:** you have Tier 3 ×10, Tier 5 ×20 and Tier 8 ×50. The Tier 3s go up to 4, then to 5. Then both the Tier 5 stacks go up together, until everything is Tier 8. The Tier 8s stay as they are.

## The button's lore
- How many generators are behind.
- What it would cost to catch them all up.
- Your money.

Shift-click no longer does anything different: one click goes as far as your money allows.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** no change.

## Test
1. **Catch up:** place generators of a few different tiers, open `/genmenu` and click **Catch Up Lowest**. The lowest ones should climb to your best tier, and the best stack should stay the same.
2. **Low money:** try with little money. It should upgrade only the lowest stack(s) it can afford, and say so if it can't afford any.
