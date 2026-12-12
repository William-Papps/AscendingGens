# AbyssalXGens: staff commands, permissions and LuckPerms setup

This covers every staff command (old and new), the `/staff` menu buttons, and the LuckPerms commands to set them up.
The "Rank" column is the group that gets the node in the suggested LuckPerms setup at the bottom. You can give any node to any group.

## How access works

- **Only LuckPerms decides.** Each tool is one node: `abyssalgens.staff.<tool>`.
  - `true` gives the tool. `false` takes it away, from everyone, ops included.
  - A staff group (`helper`, `mod` ... in staff.yml) gives **no tools on its own**. The group only sets the tag, the staff rule below, and who sees vanished staff and staff notices.
  - `config.yml` no longer gives tools. The old `staff-tools.ranks` list is ignored; the console says so if your file still has it.
- **When a node isn't set:** only ops, players with `abyssalgens.admin` and the console can use that tool. Set the node `false` to take it from them too.
- **`abyssalgens.staff.*`** gives every tool. A single node set `false` next to it still takes that one tool away.
- **Admin powers:** `abyssalgens.admin` only (ops have it by default). That's `/abyss`, and the admin parts of `/crate`, `/kit`, `/pv`, `/case`, `/cosmetics`. An Admin staff group no longer counts by itself.
- **Commands and menus check the same things.**
  - The direct commands (`/warn`, `/mute`, `/ban` ...) and the `/staff` menu check the same node.
  - They write to the same punishment history (punishments.yml) and the same staff log.
  - Both apply the same **staff rule:** you can't punish or freeze yourself, or staff in the same or a higher staff group. Unmute, unban, history and reset offenses skip this rule.
- **Bans:**
  - `tempban` allows bans of up to `max-tempban` (7d).
  - `ban` allows permanent bans and longer ones.
  - If `tempban` isn't set, it follows `ban`: `ban` true also allows temp bans, and `ban` false blocks them.
- **`/s`** opens for anyone in a staff group or with any staff node. It lists only the tools you have.
- **Times:** `30m`, `2h`, `1d`, `7d`, `2w`, `1mo`, `perm`.

## New direct commands

| Command | Aliases | Node | Rank | What it does |
|---|---|---|---|---|
| `/punish <player>` | `/pun` | `abyssalgens.staff.punish` | Helper | Lists every punish category with the player's offense count and their next step. Click a line to fill in the command. |
| `/punish <player> <category> [time] [details]` | `/pun` | `punish` + the step's tool (below) | Helper+ | Same as the menu's Punish button. Applies the next step of that category's ladder (punish.yml) and counts the offense. `[time]` replaces the length of a mute or ban step and only goes right after the category. Warn and kick steps have no length, so a time there is refused. |
| `/warn <player> <reason>` | | `abyssalgens.staff.warn` | Helper | Warn (saved in history, works offline). |
| `/kick <player> <reason>` | | `abyssalgens.staff.kick` | Helper | Kick (player must be online). |
| `/mute <player> [time] <reason>` | | `abyssalgens.staff.mute` | Helper | Mute. No time means permanent. The time can be the first or last word after the name. |
| `/tempmute <player> <time> <reason>` | `/tmute` | `abyssalgens.staff.mute` | Helper | Mute for a time (time required). |
| `/unmute <player> [reason]` | | `abyssalgens.staff.mute` | Helper | Reversal of a mute. |
| `/ban <player> [time] <reason>` | | up to 7d: `abyssalgens.staff.tempban`; permanent or longer: `abyssalgens.staff.ban` | Mod (≤7d), Sr. Mod (perm) | Ban. No time means permanent. |
| `/tempban <player> <time> <reason>` | `/tban` | same as `/ban` | Mod (≤7d), Sr. Mod (longer) | Ban for a time (time required; `perm` is refused, use `/ban`). |
| `/unban <player> [reason]` | `/pardon` | `abyssalgens.staff.unban` | Sr. Mod | Reversal of a ban. |
| `/freeze <player>` | | `abyssalgens.staff.freeze` | Mod | Freeze (says so if they're already frozen). |
| `/unfreeze <player>` | | `abyssalgens.staff.freeze` | Mod | Reversal of a freeze. |
| `/resetoffenses <player> <category\|all>` | `/resetoffense`, `/clearoffenses` | `abyssalgens.staff.resetoffenses` | Admin | Reversal of punish offense counts, like shift-right-click in the Punish menu. |

**Which tool each `/punish` step needs:**
- warn step: `warn`
- kick step: `kick`
- mute step: `mute`
- ban of up to 7d: `tempban`
- permanent or longer ban: `ban`

**Category ids for `/punish`:** `chat_abuse`, `staff_disrespect`, `harassment`, `advertising`, `inappropriate`, `scamming`, `bug_abuse`, `cheating`.
- You can type the start of a unique id, for example `/punish Steve cheat`.
- Tab completion shows only the commands, categories and times the sender can use.

Examples:
```
/punish Steve
/punish Steve chat_abuse spamming in chat
/punish Steve cheating 3d fly hacks, first offense
/tempmute Steve 1h spam
/ban Steve 7d xray
/resetoffenses Steve all
```

## Existing commands

### `/s`: staff chat and quick tools

| Command | Aliases | Node | Rank |
|---|---|---|---|
| `/s` or `/s help` | | (a staff group or any staff node) | Helper |
| `/s <message>` or `/s chat <message>` (also who reads staff chat) | | `abyssalgens.staff.chat` | Helper |
| `/s toggle` (all your chat goes to staff chat) | `/s sc` | `abyssalgens.staff.chat` | Helper |
| `/s online` | `/s list`, `/s who` | `abyssalgens.staff.online` | Helper |
| `/s mute <player> <reason> [time]` | | `abyssalgens.staff.mute` | Helper |
| `/s unmute <player> [reason]` | | `abyssalgens.staff.mute` | Helper |
| `/s warn <player> <reason>` | | `abyssalgens.staff.warn` | Helper |
| `/s kick <player> <reason>` | | `abyssalgens.staff.kick` | Helper |
| `/s clearchat` | `/s cc` | `abyssalgens.staff.clearchat` | Helper |
| `/s history <player> [page]` | `/s h` | `abyssalgens.staff.history` | Helper |
| `/s freeze <player>` (toggles) | | `abyssalgens.staff.freeze` | Mod |
| `/s vanish` | `/s v` | `abyssalgens.staff.vanish` | Mod |
| `/s mutechat` | `/s lockchat` | `abyssalgens.staff.mutechat` | Mod |
| `/s slowmode <seconds\|off>` | `/s slow` | `abyssalgens.staff.slowmode` | Mod |
| `/s ban <player> <reason> [time]` | `/s tempban` | `tempban` (≤7d) / `ban` (perm) | Mod / Sr. Mod |
| `/s unban <player> [reason]` | | `abyssalgens.staff.unban` | Sr. Mod |
| `/s clearhistory <player>` | | `abyssalgens.staff.clearhistory` | Admin |

### `/staff`: the Staff Suite (players only)

All `/staff` subcommands except `cosmetics` need `abyssalgens.staff.staffmenu` first.

| Command | Node | Rank |
|---|---|---|
| `/staff`, `/staff menu`, `/staff panel` (control panel) | `abyssalgens.staff.staffmenu` | Helper |
| `/staff <player>` (player profile) | `abyssalgens.staff.staffmenu` | Helper |
| `/staff reports` or `/staff report` (report queue) | `abyssalgens.staff.reports` | Helper |
| `/staff report <id>` | `abyssalgens.staff.reports` | Helper |
| `/staff mode` or `/staff staffmode` | `abyssalgens.staff.staffmode` | Helper |
| `/staff spectate [player]` or `/staff spec [player]` | `abyssalgens.staff.spectate` | Helper |
| `/staff tp <player>` | `abyssalgens.staff.teleport` | Helper |
| `/staff bring <player>` | `abyssalgens.staff.tphere` | Mod |
| `/staff ac` or `/staff anticheat` | `abyssalgens.staff.acview` | Mod |
| `/staff cosmetics` (own and wear every set) | `abyssalgens.staff.cosmetics` | Admin |

### Other staff commands

| Command | Aliases | Who can use it |
|---|---|---|
| `/report <player> <reason>` | | Everyone. Staff with `abyssalgens.staff.reports` (Helper) get the alerts. |
| `/anticheat alerts` / `info <player>` / `reset <player>` / `top` | `/ac`, `/acalerts` | `abyssalgens.anticheat.alerts` (Mod; ops by default). The same node decides who gets the alerts. `reset` clears live violation levels only. Saved flags in `/staff ac` still need `acclear` (Admin). |
| `/omnitool take <player>` / `/omnitool give <player>` | `/tool`, `/ot` | `abyssalgens.staff.tooltake` (Admin) |
| `/wipe <player>` | | `abyssalgens.admin` |
| `/abyss ...` (reload, setrank, givepet ...) | | `abyssalgens.admin` |
| `/kit check <player>` / `/kit reset <player> [kit\|all]` | `/kits`, `/rankkit` | `abyssalgens.admin` (ops have it) |
| — | — | `abyssalgens.anticheat.bypass`: movement checks skip this player. Not for ops; give it to builders or flying staff, never to normal players. |

## `/staff` menu buttons and their nodes

**Control panel (`/staff`)**

| Button | Node | Rank |
|---|---|---|
| Open the panel | `abyssalgens.staff.staffmenu` | Helper |
| Reports | `abyssalgens.staff.reports` | Helper |
| Anti-Cheat | `abyssalgens.staff.acview` | Mod |
| Staff Log | `abyssalgens.staff.stafflog` | Sr. Mod |
| Vanish on/off | `abyssalgens.staff.vanish` | Mod |
| Staff Chat on/off | `abyssalgens.staff.chat` | Helper |
| Staff Mode | `abyssalgens.staff.staffmode` | Helper |
| Teleport menu | `abyssalgens.staff.teleport` | Helper |

**Player profile (`/staff <player>`)**

| Button | Node | Rank |
|---|---|---|
| Staff Notes (read, write, delete your own) | `abyssalgens.staff.notes` | Helper |
| Delete other staff members' notes | `abyssalgens.staff.notesdelete` | Sr. Mod |
| Punishment History | `abyssalgens.staff.history` | Helper |
| Current Inventory | `abyssalgens.staff.invsee` | Helper |
| Inventory Snapshots and Death Logs | `abyssalgens.staff.invhistory` | Helper |
| Restore a snapshot | `abyssalgens.staff.invrestore` | Admin |
| Punish (opens the category menu) | `abyssalgens.staff.punish` | Helper |
| Reports | `abyssalgens.staff.reports` | Helper |
| Anti-Cheat | `abyssalgens.staff.acview` | Mod |
| Clear saved anti-cheat flags | `abyssalgens.staff.acclear` | Admin |
| Teleport To | `abyssalgens.staff.teleport` | Helper |
| Spectate | `abyssalgens.staff.spectate` | Helper |
| Bring Here | `abyssalgens.staff.tphere` | Mod |
| Freeze / Unfreeze | `abyssalgens.staff.freeze` | Mod |

**Punish menu**

| Action | Node | Rank | Direct command |
|---|---|---|---|
| Click a category: warn step | `punish` + `warn` | Helper | `/punish <player> <category>` |
| Click a category: kick step | `punish` + `kick` | Helper | same |
| Click a category: mute step | `punish` + `mute` | Helper | same (`[time]` to change the length) |
| Click a category: ban step of up to 7d | `punish` + `tempban` | Mod | same |
| Click a category: permanent or longer ban step | `punish` + `ban` | Sr. Mod | same |
| Shift-right-click a category: reset offenses | `abyssalgens.staff.resetoffenses` | Admin | `/resetoffenses <player> <category\|all>` |

**Report menu:**
- Claim, notes and resolve: `abyssalgens.staff.reports` (Helper).
- Unclaim someone else's claim: `abyssalgens.staff.resetoffenses` (Admin).

**Staff mode hotbar** (`/staff mode`, needs `staffmode`):
- Freeze, Vanish and Spectator only appear if you have `freeze`, `vanish` or `spectate`.
- Inventory checks `invsee` when used.
- Teleport opens the Teleport menu. Inspect and Staff Panel open the profile and the panel.
- Random Teleport only needs staff mode.

## LuckPerms commands

**Staff have no tools until their groups have the nodes.** The blocks below give each group what it had under the old config defaults. Run them once, then change whatever you like. Use `false` to turn a tool off, or `unset` to remove the line.

The staff groups still set the tag and the staff rule, so keep your staff in them:
```
lp user <name> parent info
lp user <name> parent add mod
```

**Inheritance.** Each block below only adds what's new for that rank.
- If a group inherits the one below it (check with `lp group mod parentinfo`), run only that group's own block.
- If it doesn't inherit, also run the blocks of every rank below it, changing the group name.

**helper**
```
lp group helper permission set abyssalgens.staff.staffmenu true
lp group helper permission set abyssalgens.staff.punish true
lp group helper permission set abyssalgens.staff.warn true
lp group helper permission set abyssalgens.staff.kick true
lp group helper permission set abyssalgens.staff.mute true
lp group helper permission set abyssalgens.staff.chat true
lp group helper permission set abyssalgens.staff.online true
lp group helper permission set abyssalgens.staff.clearchat true
lp group helper permission set abyssalgens.staff.history true
lp group helper permission set abyssalgens.staff.notes true
lp group helper permission set abyssalgens.staff.invsee true
lp group helper permission set abyssalgens.staff.invhistory true
lp group helper permission set abyssalgens.staff.reports true
lp group helper permission set abyssalgens.staff.staffmode true
lp group helper permission set abyssalgens.staff.teleport true
lp group helper permission set abyssalgens.staff.spectate true
```

**mod** (adds to helper)
```
lp group mod permission set abyssalgens.staff.freeze true
lp group mod permission set abyssalgens.staff.vanish true
lp group mod permission set abyssalgens.staff.mutechat true
lp group mod permission set abyssalgens.staff.slowmode true
lp group mod permission set abyssalgens.staff.tempban true
lp group mod permission set abyssalgens.staff.acview true
lp group mod permission set abyssalgens.staff.tphere true
lp group mod permission set abyssalgens.anticheat.alerts true
```

**srmod** (adds to mod)
```
lp group srmod permission set abyssalgens.staff.ban true
lp group srmod permission set abyssalgens.staff.unban true
lp group srmod permission set abyssalgens.staff.notesdelete true
lp group srmod permission set abyssalgens.staff.stafflog true
```

**admin** (adds to srmod)
```
lp group admin permission set abyssalgens.staff.clearhistory true
lp group admin permission set abyssalgens.staff.tooltake true
lp group admin permission set abyssalgens.staff.invrestore true
lp group admin permission set abyssalgens.staff.resetoffenses true
lp group admin permission set abyssalgens.staff.acclear true
lp group admin permission set abyssalgens.staff.cosmetics true
```

**manager, dev, owner** (every staff tool; one line each)
```
lp group manager permission set abyssalgens.staff.* true
lp group dev permission set abyssalgens.staff.* true
lp group owner permission set abyssalgens.staff.* true
```
The `*` lines need LuckPerms' `apply-wildcards: true`, which is the default.

**Admin powers** (`/crate give`, `/kit check|reset`, `/pv <player>`, `/case release`, `/cosmetics clear` ...). Before this update the Admin staff group got these by itself; now only `abyssalgens.admin` does. That node also gives `/abyss` and `/wipe`, and every staff tool whose node isn't set. Give it only to groups you trust with all of that:
```
lp group owner permission set abyssalgens.admin true
```

**Turn a tool off** (for example `/staff` for helpers):
```
lp group helper permission set abyssalgens.staff.staffmenu false
```
`false` wins over everything, inherited `true` nodes and ops included. To check what a player really has:
```
lp user Steve permission check abyssalgens.staff.staffmenu
```

**One tool for one person:**
```
lp user Steve permission set abyssalgens.staff.freeze true
lp user Steve permission unset abyssalgens.staff.freeze
```

## Command conflicts

- `/kick`, `/ban` and `/pardon` replace the vanilla commands. Vanilla is still at `/minecraft:ban`.
- If another plugin (for example EssentialsX) also has `/kit`, `/mute`, `/ban`, `/freeze` ..., the plugin that loads later may win. Either:
  - always reach ours with `/abyssalgens:<command>` (for example `/abyssalgens:kit`), or
  - turn the other plugin's version off (EssentialsX: `disabled-commands` in its config.yml).
