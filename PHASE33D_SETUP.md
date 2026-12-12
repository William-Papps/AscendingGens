# Phase 33D: Staff Suite, part 4 (staff mode, teleport and spectate)

This is the last part of the Staff Suite.

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`. Delete the old jar.
3. Start the server.

No yml files are replaced. Staff mode saves each staff member's things in `plugins/AbyssalGens/staffmode/<uuid>.yml` while they're in it.

## Staff mode
Turn it on with `/staff mode`, or with the **Staff Mode** helmet in the `/staff` panel.

**Turning it on:**
- Your **inventory, location, game mode and flight** are saved to disk first, before anything changes, so a crash can't lose them.
- Your inventory is cleared and you get the staff hotbar.
- You switch to adventure mode with flight, you can't be hurt, and you're vanished. Vanish only turns on if your rank can vanish; you can switch this off in the config.
- You can't break, place, drop, pick up or move items, and you can't hit anyone.

**Turning it off** (`/staff mode` again) puts your inventory back, teleports you to where you were, and restores your game mode, flight and vanish state.

**Disconnect or crash:** the save file stays on disk. When you join again, everything is put back automatically. When the server stops, everyone in staff mode gets their things back first.

### The staff hotbar
| Slot | Tool | Use |
|---|---|---|
| 1 | Compass | Right-click: pick a player to teleport to |
| 2 | Ender eye | Right-click: teleport to a random non-staff player |
| 3 | Book | Right-click a player: open their staff profile |
| 4 | Chest | Right-click a player: see their inventory |
| 5 | Packed ice | Right-click a player: freeze or unfreeze them (Mod+) |
| 6 | Nether star | Right-click: open the `/staff` panel |
| 7 | Ender pearl | Right-click: vanish on or off (Mod+) |
| 8 | Phantom membrane | Right-click: spectator mode |
| 9 | (empty) | Your menu compass stays here |

Tools don't work in spectator mode. Use `/staff spectate` to go back.

If a staff tool somehow ends up outside staff mode (for example from an old inventory snapshot), it disappears when it's used or when the player joins.

## Teleport and spectate
In the panel, click **Teleport & Spectate** to see every online player with their world and coordinates:

| Click | What it does |
|---|---|
| Left-click | Teleport to them |
| Right-click | Spectate them. This turns staff mode on, switches you to spectator and moves you to them |
| Shift-left-click | Bring them to you (Mod+). Bringing is logged |

The player profile also has a new bottom row while the player is online:
- **Teleport To**
- **Spectate**
- **Bring Here**
- **Freeze / Unfreeze** (you can't freeze yourself or staff of the same or a higher rank)

## Commands
| Command | What it does |
|---|---|
| `/staff mode` | Staff mode on or off |
| `/staff spectate` | Spectator on or off (turns staff mode on if needed) |
| `/staff spectate <player>` | Spectate that player |
| `/staff tp <player>` | Teleport to a player |
| `/staff bring <player>` | Bring a player to you |

## Permissions
| Tool | Default rank | LuckPerms node |
|---|---|---|
| Staff mode | Helper | `abyssalgens.staff.staffmode` |
| Teleport | Helper | `abyssalgens.staff.teleport` |
| Spectate | Helper | `abyssalgens.staff.spectate` |
| Bring a player | Mod | `abyssalgens.staff.tphere` |
| Freeze (existing) | Mod | `abyssalgens.staff.freeze` |

To change the vanish setting, add this to `config.yml`:

```yaml
staff-suite:
  staff-mode:
    vanish: true   # vanish when entering staff mode
```

## The whole Staff Suite (33A–33D)
| Feature | Part |
|---|---|
| Control panel and player picker | 33A |
| Player profiles with notes, punishment history, live inventory, snapshots and death logs | 33A |
| Safe inventory restore | 33A |
| Punishment categories with escalation | 33B |
| `/report` queue | 33C |
| Anti-cheat flags on profiles | 33C |
| Staff mode, teleport and spectate | 33D |
| LuckPerms nodes for every tool, and the staff log | 33A–33D |

## Test
- [ ] Fill your inventory, stand somewhere and switch to survival, then run `/staff mode`. You get the staff hotbar, adventure mode with flight, and vanish.
- [ ] Try each hotbar tool on a player: compass, random teleport, book (profile), chest (inventory), ice (freeze) and pearl (vanish).
- [ ] Phantom membrane switches you to spectator. `/staff spectate` brings you back.
- [ ] `/staff mode` again: your inventory, location, survival mode and flight are back.
- [ ] Turn staff mode on and disconnect, then join again. Everything is back and you get a message.
- [ ] Panel, then Teleport & Spectate: left-click, right-click and shift-left-click all work.
- [ ] A Helper can't bring players (Mod+).
- [ ] The profile's bottom row shows Teleport To, Spectate, Bring Here and Freeze for an online player.
