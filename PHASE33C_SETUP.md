# Phase 33C: Staff Suite, part 3 (reports and anti-cheat review)

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`. Delete the old jar.
3. Start the server.

No yml files are replaced. New files are created in `plugins/AbyssalGens/`:
- `reports.yml`: every report and its notes;
- `anticheat-flags.yml`: anti-cheat flags saved for staff review.

## /report
`/report <player> <reason>`, for example `/report Steve spamming in chat`.

Rules:
- Players can't report themselves.
- One report per 60 seconds.
- Only one open report per player on the same target.

What happens after a report:
- The reporter gets a confirmation with the report number.
- Staff with the `reports` tool get a chat alert with a bell sound. Clicking the alert opens that report.
- Staff who join see how many reports are open.

## Report queue
Open it with `/staff`, then **Reports** (or `/staff reports`). It has three tabs:
- **Open:** unclaimed reports first, oldest first, so nothing waits forever.
- **Claimed by Me**
- **Resolved**

Click a report (or run `/staff report <number>`) to see the reported player, the reporter, when it was made, the reason and the status. The buttons are:

| Button | What it does |
|---|---|
| **Claim** | Marks it as yours. If two staff click at once, only one gets it |
| **Unclaim** | Puts it back in the queue. Only the staff member who claimed it, or an Admin, can do this |
| **Staff Notes** | Add a note by typing it in chat. Every note shows who wrote it and when |
| **Resolve** | Type the result (for example "muted 1h" or "no proof"). The report closes, the reporter is told it was handled, and it's written to `staff-log.txt` |
| **Reported player's head** | Opens their profile, so you can punish them, check their history, flags and so on |
| **Reporter's head** | Opens the reporter's profile |

## Anti-cheat review
- Every time a player goes over an anti-cheat alert level, the flag is saved. It records the check, VL, detail, time, world and coordinates.
  - The flag is saved even when the chat alert was held back by the alert limits.
  - Repeats of the same check within 10 seconds are merged into one entry.
- The chat alert is unchanged, except that clicking it now opens the player's staff profile instead of teleporting. Teleport tools come in 33D.
- **Profile, then Anti-Cheat:**
  - the player's last 50 flags;
  - their live violation levels, if they're online;
  - **Clear Flags** (Admin, two clicks) for false positives. Clearing is logged.
- **Panel, then Anti-Cheat:** every player's flags from the last 24 hours. Click one to open that player's profile.
- **X-ray:** there is no X-ray check, and adding one wouldn't help. Your mine shows each player only their own ore, so X-ray reveals nothing. The existing checks (fly, speed, timer, nuker, reach and autoclicker) are what's routed to the profile.

## Profile layout now
| Row | Buttons |
|---|---|
| Row 2 | Notes · Punishment History · Current Inventory · Snapshots |
| Row 3 | Punish · Death Logs · **Reports** · **Anti-Cheat** |

## Permissions
| Tool | Default rank | LuckPerms node |
|---|---|---|
| Reports (alerts, queue, claim, notes, resolve) | Helper | `abyssalgens.staff.reports` |
| View anti-cheat flags | Mod | `abyssalgens.staff.acview` |
| Clear anti-cheat flags | Admin | `abyssalgens.staff.acclear` |

To change the settings, copy these into your `config.yml`:

```yaml
reports:
  cooldown-seconds: 60
  keep-resolved: 500
```

## Test
- [ ] With an alt (or a friend), run `/report <you> testing`. Staff get the alert, and clicking it opens the report.
- [ ] Reporting the same player again says a report is already open. Reporting someone else within 60 seconds is refused.
- [ ] Claim the report, add a note, then resolve it with a result. The reporter is told it was handled, and the report moves to Resolved and the Staff Log.
- [ ] In a player's profile, Reports shows reports about them.
- [ ] Trigger an anti-cheat flag (for example fly in survival with a hacked client, or ask a tester). The player's profile, then Anti-Cheat, lists it with the check, VL and coordinates. The panel's Anti-Cheat list shows it too.
- [ ] Clicking an anti-cheat chat alert opens the profile.
- [ ] As Admin, Clear Flags (two clicks) empties the list.
