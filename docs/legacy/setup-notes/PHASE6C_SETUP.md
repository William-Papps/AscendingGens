# Phase 6C – Tool Perks (like the video)

## Install
1. Upload `build\libs\AbyssalGens-1.0.0.jar` and restart.
2. `perks.yml` updates to version 4 by itself. The old file is kept as `perks-old.yml`. The new parts are `pity:` and `confirm-default:`.
3. Players keep their perks and their rolls, which are now called **Perk Tickets**.
   - A perk that was still "waiting" from 5C (rolled but not yet equipped or thrown away) is dropped. The player keeps the perk they had equipped.

## The Tool Perks menu
Right-click the Omnitool → **◆ Tool Perks** (emerald).

| Spot | What it does |
|---|---|
| **Pity Luck** (top) | After **50 rolls** in a row without an **Epic or better** perk, the next roll is guaranteed Epic+. Shows Total Rolls and `Pity 13 / 50`. |
| **Reel** (row 2) | Spins when you roll and stops in the middle on your perk. Afterwards your last roll stays shown there. |
| **Perk Index** (book) | Every perk for that tool as a rarity-coloured dye. Shows what tier **I, II, III, IV and V** give, its rarity and its exact chance (for example `Chance: 3.99%`), plus a Tier Chances star. |
| **Your tool** (middle) | Your tool with its current perk. **Click it to switch** Pickaxe → Hoe → Rod. |
| **Roll a Perk** (name tag) | *"Uses 1 Perk Ticket. Your current perk is replaced at once!"* Shows Current and Tickets. |
| **Confirmations** (compass) | One toggle per rarity: *"Ask before a roll replaces a legendary perk – Status ON/OFF"*. By default Legendary and Universal are ON. |
| **Ticket Shop** (bottom paper) | 1x / 10x / 25x Perk Tickets for 5 / 45 / 100 Credits (shows how much the bulk packs save). |
| **Clock** (bottom right) | Roll animation ON/OFF. |

- If a roll would replace a perk whose rarity has confirmation ON, a **"Replace your perk?"** screen appears with **ROLL ANYWAY** and **CANCEL**.
- Legendary and Universal rolls are announced to the server.

## Settings (`perks.yml`)
```yaml
pity:
  rolls: 50       # 0 turns pity off
  rarity: epic    # guaranteed rarity (or better)
confirm-default: [legendary, universal]
```

## Admin
`/abyss perkrolls <player> <amount>` gives Perk Tickets.

## Test checklist
- [ ] Buy tickets; Roll a Perk replaces the perk at once (the reel spins, or not if the animation is off).
- [ ] The pity counter goes up and resets after an Epic+. To test pity quickly, set `pity.rolls: 3`.
- [ ] Perk Index shows I–V and the chance for each perk.
- [ ] Turn Confirmations on for your current perk's rarity, roll, and check that the "Replace your perk?" screen appears.
- [ ] Clicking the tool in the middle switches between Pickaxe, Hoe and Rod.

## Next
**6D:** a resource pack with custom textures for every pickaxe, hoe and rod skin. The pack has to be hosted at a direct download link.
