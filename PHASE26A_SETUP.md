# Phase 26A: Staff tools (/s)

Every staff member (Helper and up) gets **/s**:

- **`/s`** lists only the tools *your* rank can use.
- **`/s <message>`** talks in staff chat.

Give someone a staff rank with `/setrank <player> helper` (or `mod`, `srmod`, `admin`, `manager`, `dev`, `owner`). Ops and the console can use everything.

## What each rank can use
| Rank | Tools |
|---|---|
| **Helper** | staff chat, `toggle`, `online`, `mute`/`unmute`, `warn`, `kick`, `clearchat`, `history` |
| **Mod** | everything a Helper has, plus `freeze`, `vanish`, `mutechat`, `slowmode`, and `ban` **up to 7 days** |
| **Sr.Mod** | everything a Mod has, plus **permanent** bans (and bans over 7 days) and `unban` |
| **Admin and up** | everything, plus `clearhistory` |

You can change who gets what in `config.yml` under `staff-tools.ranks`.

## Commands
The **reason comes first, then the time**. With no time, the mute or ban is permanent.

| Command | What it does |
|---|---|
| `/s <message>` or `/s chat <message>` | Staff chat (`STAFF » [MOD] Name: ...`), seen only by staff and the console |
| `/s toggle` | Everything you type in chat goes to staff chat until you toggle it again |
| `/s online` | Staff online right now (shows who is vanished) |
| `/s mute <player> <reason> [time]` | Mute. Also blocks `/msg`, `/r`, `/me` and similar |
| `/s unmute <player> [reason]` | Unmute |
| `/s warn <player> <reason>` | Big warning title on their screen, saved in their history. Staff are told which warning number it is |
| `/s kick <player> <reason>` | Kick with a screen showing the reason |
| `/s clearchat` | Clears chat for players (staff keep theirs) |
| `/s history <player> [page]` | Their warnings, kicks, mutes and bans, newest first, plus whether they're muted or banned now |
| `/s freeze <player>` | They can't move, break, place, hit, be hurt or use commands (except `/msg`, `/r`). Run it again to unfreeze. Staff are told if they log out while frozen |
| `/s vanish` | Players can't see you, your name tag, chat bubbles or pets. Staff still see you. You have no join or leave messages while vanished |
| `/s mutechat` | Locks chat for everyone who isn't staff. Run it again to unlock |
| `/s slowmode <seconds\|off>` | Players can send one message every N seconds |
| `/s ban <player> <reason> [time]` | Ban. They're kicked and see the reason, how long is left and who banned them |
| `/s unban <player> [reason]` | Unban |
| `/s clearhistory <player>` | Wipes their history (active mutes and bans stay) |

**Times:** `30m`, `2h`, `7d`, `2w`, `1mo`, `1y`, or `perm`. You can combine them, e.g. `1d12h`.

**Examples:** `/s mute Steve spamming 1h`, `/s ban Alex xray 7d`, `/s ban Bob hacking` (permanent).

**Shortcuts:** `sc` = toggle, `cc` = clearchat, `h` = history, `v` = vanish, `lockchat` = mutechat, `slow` = slowmode, `tempban` = ban.

## Rules built in
- **No reason, no punishment.** Mute, ban, warn and kick all need a reason.
- **Rank protection:** you can't punish yourself, or staff of your rank or higher. The console can.
- **Ban limit:** a Mod who tries a permanent ban, or one longer than 7 days, is told to add a time.
- **Public messages:** everyone sees when someone is banned, kicked or muted. Change this with `staff-tools.announce-public`.
- **Chat limits:** staff can still talk when chat is locked, and slowmode doesn't apply to them.
- **Saved across restarts:** mutes, bans and history are kept in `plugins/AbyssalGens/punishments.yml`.
- **Freeze and vanish reset:** both end when the server restarts.

## Optional settings (config.yml)
These work without touching your config. To change them, add a `staff-tools:` section:
- `appeal: "Appeal at discord.gg/yourserver"` is shown on the ban screen.
- `max-tempban: 7d` is the longest ban a Mod can give.
- `muted-commands` and `frozen-commands` are the command lists.

## Install
**Jar only:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart. The pack has not changed.

## Test
1. **Staff chat:** `/setrank <alt> helper`. As the alt, `/s` should list only Helper tools. `/s hello` should reach staff only, and `/s toggle` should send normal chat to staff.
2. **Mute:** `/s mute <player> spam 1m`. They can't chat or `/msg`. `/s history <player>` shows it. After 1 minute (or `/s unmute`) they can talk.
3. **Warn and kick:** `/s warn <player> be nice` shows a title. `/s kick <player> test` shows the kick screen.
4. **Ban limit:** as a Mod, `/s ban <player> test` (no time) is refused, and `/s ban <player> test 1d` works. Rejoining shows the ban screen. Then `/s unban <player>` as Sr.Mod or op.
5. **Rank protection:** as a Helper, `/s mute <a Mod> test` is refused.
6. **Chat control:** `/s clearchat`, `/s mutechat`, then `/s slowmode 5`. Check each as a normal player, then `/s mutechat` and `/s slowmode off`.
7. **Freeze:** `/s freeze <player>`. They can't move or use commands, but can look around. Run it again to unfreeze.
8. **Vanish:** `/s vanish`. A normal player can't see you, your tag or your pet, and another staff member can.
