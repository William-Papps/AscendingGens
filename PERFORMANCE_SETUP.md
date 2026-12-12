# Performance pass, Gen Slot message toggle, no Credits from prestige

## Setup
Put the new `AbyssalGens.jar` in `plugins/` and restart the server. You don't need to change any config.

## Performance (all features stay the same)
| What | Before | Now |
|---|---|---|
| **Multipliers** (every mined block, crop, fish and AFK payout, plus the sidebar) | ~11 sources × 6 currencies worked out again on every action | Worked out at most every 0.5 s per player and reused. Buying something in a menu applies at once. |
| **Farm crop re-sync** | Up to ~6,500 block updates per player every 2 s while they stood in the Farm | Only while that player has crops regrowing, plus a safety re-sync every 30 s |
| **Tab list** | Your tab name re-sent every 0.3 s even if nothing changed | Sent only when it changes |
| **Nametags and tab** | The animated rank colours built twice per player per update | Built once |
| **Action bar** | Sent on every single payout (AFK pads: up to 6/s) | At most one every 3 ticks. Bars with procs always show. |
| **Anticheat** | Several config reads on every movement packet | Settings read once a second |
| **Spawn pads and the island portal** | Config read on every block step | Read once and kept |
| **Soulbound armor check** (every second) | Copied the data of every item in every inventory | Skips anything that isn't armor, without copying |
| **Text** | Fixed text (menu items, holograms) parsed every time | Parsed once and reused |

## Gen Slot messages
- The chat line "Prestige reward: +1 Generator Slot" is now **off by default**.
- Players who want it can turn it on with **`/toggles` → Gen Slot Messages**.
- The slots are still given as before.
- The `/toggles` button **Turn everything on** is now **Reset to defaults**: everything on except Gen Slot Messages.

## Credits
- **Prestiges no longer give Credits.**
- Free Credits now come only from **`/milestones`**.
- The Credit enchants (Credit Finder, Credit Seed, Credit Pearl and so on) still drop small amounts. Tell me if you want those removed too.
- The `credit-reward` setting in `gameplay.yml` is no longer used.

## Test checklist
- [ ] Mining, farming, fishing and the AFK pads still pay the same as before. `/multi` shows the same values.
- [ ] Buy a booster or a pet slot, then check `/multi`: the new multi shows at once.
- [ ] Farm: harvest a crop. It turns into an empty spot and grows back for you, as before.
- [ ] The tab list and nametags still animate.
- [ ] Spawn pads and the island portal still work.
- [ ] Prestige: no Credits, and no Gen Slot line in chat. Turn on Gen Slot Messages in `/toggles` and the line comes back.
