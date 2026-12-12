# Phase 27A: Private mining, tool buffs ×3, tool Ascend

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`. The resource pack is unchanged.
3. Start the server. tools.yml goes from v4 to v5 by itself, and the old file is backed up next to it.

## What changed
### You no longer see other players mining or farming
- Mine blocks now work like farm crops: the block is broken only for the player who mined it.
- The real block never changes, so everyone else still sees a full mine.
- Explosion and layer particles and sounds play only for the player who triggered them.

### Tool upgrades
- At max level the buff is 3× stronger:
  - Pickaxe: Tokens ×8 → ×24
  - Hoe: Money/XP ×5.3 → ×16
  - Rod: Pearls ×8 → ×24
- The last upgrade (level 140) costs exactly **$999Qi**. Prices grow about ×1.35 per level from $1,000.

### Ascend (Tool Upgrades menu, slot 52, bottom row)
- Unlocks when the pickaxe, hoe **and** rod are all fully upgraded.
- Click it twice to confirm. It resets all three tools to level 0.
- Every Ascend makes the whole tool buff **+25%** stronger (3 Ascends = +75%, so ×1.75). Players never lose this.
- Every Ascend doubles all upgrade prices (999Qi → 2Sx for the last level, and so on).
- The button shows your Ascends, your buff now and after the next Ascend, the cost to max every tool now and after Ascending, and what you still need to finish maxing.
- The multis shown in the menu include the Ascend bonus. /multi includes it in "Tools".
- Ascends are saved (`omnitool.ascends`) and reset by `/wipe`.

## Config (tools.yml)
```yaml
settings:
  max-cost: 9.99E+20      # price of the last upgrade (0 = use cost-growth)
  pickaxe: {tokens: 1.023}
  hoe: {money: 1.02, xp: 1.02}
  rod: {pearls: 1.023}
ascend:
  bonus-per-ascend: 0.25  # +25% tool buff per Ascend
  cost-multiplier: 2      # prices ×2 per Ascend
```

## Test
1. With two players in the mine, have one of them mine. The other player should see no holes and hear no blast or layer sounds.
2. Mined blocks show as bedrock to the miner only, then come back after the regen time. Farming should still work as before.
3. Open the Tool Upgrades menu. Each upgrade's price should climb to $999Qi at the last one. Check the multis.
4. The Ascend button should say "Max every tool to Ascend" and list each tool as ✔ or ✘.
5. Use `/abyss` or `/s` to give money, then max all three tools. Click Ascend twice: the tools reset, prices double, and multis show ×1.25 on top.
6. Re-log and check that the Ascend count is kept.
