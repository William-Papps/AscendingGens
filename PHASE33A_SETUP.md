# Phase 33A: Staff Suite, part 1 (control panel, profiles, inventory history)

The Staff Suite is split into four parts:

| Part | What it covers |
|---|---|
| **33A (this one)** | The control panel, player profiles, staff notes, inventory snapshots, death logs, safe restore, LuckPerms nodes and the staff log |
| 33B | The punishment menu: categories, offense counts and escalation |
| 33C | `/report` with a claim, note and resolve queue, plus anti-cheat alerts on the player profile |
| 33D | Staff mode (saves and restores your inventory, location and game mode), plus teleport and spectator tools |

> The spec mentions an attached recording, but nothing new came through. The only video I can find is the /store one from 30C. Send the recording again if you want the menus to follow it more closely.

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`. Delete the old jar.
3. Start the server.

No yml files are replaced. New settings have defaults in the code. To change them, copy these into your `config.yml`:

```yaml
staff-tools:
  ranks:
    staffmenu: helper     # /staff control panel and player profiles
    notes: helper         # read and write staff notes
    notesdelete: srmod    # delete other staff members' notes
    invsee: helper        # see a player's current inventory
    invhistory: helper    # inventory snapshots and death logs
    invrestore: admin     # restore a snapshot
    stafflog: srmod       # the Staff Log menu

staff-suite:
  snapshots:
    every-minutes: 10
    max-per-player: 54
    max-deaths: 20
```

New files are created in `plugins/AbyssalGens/`:
- `inventories/<uuid>.yml`: inventory snapshots, one file per player;
- `staff-notes.yml`: staff notes;
- `staff-log.txt`: the staff action log.

## Permissions (LuckPerms)
Every staff tool now also has a permission node: **`abyssalgens.staff.<tool>`**. For example:
- `abyssalgens.staff.invrestore`
- `abyssalgens.staff.staffmenu`
- `abyssalgens.staff.ban`
- `abyssalgens.staff.mute`

Give a node in LuckPerms and that player can use the tool. A player without the node falls back to their staff rank (`staff-tools.ranks`), the same as before, so your current staff keep working.

Example: `/lp group mod permission set abyssalgens.staff.invrestore true`

## Commands
| Command | What it does |
|---|---|
| `/staff` or `/staff menu` | Opens the control panel |
| `/staff <player>` | Opens that player's profile directly (works for offline players) |
| `/staff cosmetics` | Unchanged |
| `/s` | Unchanged (staff chat and staff tools) |

## Control panel
- **Online Players:** player heads showing prestige, world, ping and whether they're staff, muted or frozen. Click a head to open that player's profile.
- **Find a Player:** type any name, online or offline.
- **Staff Log:** every punishment, note and restore, newest first.
- **Vanish** and **Staff Chat** toggles.

## Player profile
- **Head:** online or offline (with world and coordinates), prestige, first joined, last seen, mute and ban status, and warnings.
- **Staff Notes:**
  - Add a note by typing it in chat.
  - Shift-right-click deletes a note. Anyone can delete their own; Sr.Mod and up can delete anyone's.
- **Punishment History:** every warn, kick, mute, ban, unmute and unban, with who did it, when, how long and why.
- **Current Inventory:** a live, read-only view of their inventory, armor and offhand, with a Refresh button.
- **Inventory Snapshots:** every saved snapshot.
- **Death Logs:** deaths only.

Every screen has a Back button to the profile, so you never have to pick the player again.

## Inventory history and death logs
Snapshots are saved:
- every 10 minutes, but only if the inventory changed;
- on logout;
- on death;
- right before every restore;
- when staff click **Save a Snapshot Now**.

Each snapshot shows when it was saved and why. A death snapshot also shows the world, coordinates, cause (with the killer or mob) and whether the items were kept or dropped.

Click a snapshot to preview the inventory, armor and offhand. Nothing can be taken out of the preview.

## Restoring an inventory
- The **Restore** button needs `invrestore` (Admin by default, or the LuckPerms node).
- It opens a confirmation screen. The player must be online.
- **Restore replaces their whole inventory.** What they carry first is saved as a "Before restore" snapshot, so a restore can be undone by restoring that snapshot.
- **No duplicates:**
  - Each snapshot can only be restored once; it then shows "Restored by X".
  - The confirm screen only works once, however fast you click.
  - Items dropped on death are tagged with that death. Restoring the death snapshot removes those items wherever they are on the ground or carried by online players, including ender chests.
  - Items someone put in a chest aren't found.
  - On your server deaths keep items (`safety.keep-inventory`), so nothing drops anyway.
- Each restore is logged and staff are told.

## Staff log
Every warn, kick, mute, ban, unmute, unban, note and restore is written to `staff-log.txt` with:
- the time;
- the action;
- the staff member;
- the target;
- the reason or details.

The newest 500 are shown in the Staff Log menu. Report resolutions will be added in 33C.

## Test
- [ ] `/staff` opens the control panel. `/staff cosmetics` and `/s` still work.
- [ ] Online Players, then click a head: the profile opens. Find a Player works for an offline name.
- [ ] Add a note and delete it.
- [ ] Punishment History lists past `/s` punishments.
- [ ] Current Inventory shows your items, armor and offhand. You can't take anything out.
- [ ] Die once: Death Logs shows the world, coordinates and cause.
- [ ] Save a Snapshot Now, change your inventory, then restore the snapshot. Your inventory comes back, a "Before restore" snapshot appears, and the snapshot now says "Restored by".
- [ ] Try restoring the same snapshot again: it's refused.
- [ ] A Helper can't restore. Give them `abyssalgens.staff.invrestore` in LuckPerms and they can.
- [ ] Staff Log shows the restore and the note.
