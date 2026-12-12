# Phase 12B - Enchant items + upgrade picker

Drop the new `AbyssalGens.jar` into `plugins/` and restart. No config changes are needed.

## Every enchant has its own item
The enchant books are gone. Each enchant shows an item that fits it, for example:

| Tool | Enchant → item |
|---|---|
| Pickaxe | Explosive → TNT, Jackpot → Gold Block, Token Finder → Raw Gold, Shockwave → Echo Shard, Poseidon's Fortune → Trident, Kraken's Wrath → End Crystal |
| Hoe | Green Thumb → Bone Meal, Shard Sprout → Amethyst Shard, Reaper → Netherite Hoe, Tractor → Minecart, Monsoon → Water Bucket |
| Rod | Pearl Greed → Ender Pearl, Double Hook → Tripwire Hook, Net Cast → Cobweb, Siren Song → Note Block, Kraken's Grasp → Ink Sac |

Momentum and the Key Finders also have their own items.
- Locked enchants show 🔒 in red. Maxed ones glow gold.
- To change an icon, add `icon: MATERIAL` to that enchant in `enchants.yml`; that wins over the built-in choice.

## Click an enchant: pick how much to upgrade
Clicking any unlocked enchant opens the **Upgrade** menu:
- **+1, +5, +10, +25, +50, +100, +250** buttons. Each one shows the levels (before ➜ after) and the Token cost. It's green if you can afford it and red if not. If you can only afford part of it, it buys as many as you can.
- **Max Upgrade** (Nether Star): buys as many levels as your Tokens allow. It shows:
  - how many levels you'll get and the cost;
  - the total cost to fully max the enchant.
- The enchant is shown at the top with its full description. Your Tokens are shown bottom-right, and **Back** returns to the same tier tab.

## Test checklist
- [ ] `/omnitool`: every enchant on all 3 tools has its own item
- [ ] Click an enchant: the picker opens; +1/+10/+250 buy the right amount
- [ ] Max Upgrade buys everything affordable; the "fully max" cost is shown
- [ ] Back returns to the same tier
