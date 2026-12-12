# Phase 33B: Staff Suite, part 2 (punishment menu)

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`. Delete the old jar.
3. Start the server.

| File | What happens |
|---|---|
| `punish.yml` | **New.** Created on start, with the punishment categories and their ladders |
| `punishments.yml` | Gets a new `offenses:` section (per player, per category). Nothing to do |
| `config.yml` | Not replaced. The two new ranks have defaults in the code (below) |

## Using it
In `/staff`, pick a player, then click **Punish** (anvil). Eight categories are shown:

| Category | Ladder (offense 1, 2, 3 …; the last one repeats) |
|---|---|
| Chat Abuse | Warn → Mute 30m → Mute 2h → Mute 1d → Mute 7d |
| Staff Disrespect | Warn → Mute 1h → Mute 1d → Ban 1d → Ban 7d |
| Harassment | Mute 2h → Mute 1d → Ban 3d → Ban 14d |
| Advertising | Mute 1h → Mute 1d → Ban 7d → Ban permanent |
| Inappropriate Content | Warn → Kick → Ban 1d → Ban 7d |
| Scamming | Ban 3d → Ban 14d → Ban permanent |
| Bug Abuse | Warn → Ban 3d → Ban 14d → Ban permanent |
| Cheating | Ban 7d → Ban 30d → Ban permanent |

Every category shows:
- the player's **previous offenses** in that category;
- the **next action**, its length and its reason;
- the whole ladder, with an arrow at the step that comes next.

Clicking a category opens the **confirm screen**, which shows:
- the player;
- the category;
- which offense number this is;
- the action, its length and the reason.

You can click **Add Details** to put your own words after the reason, for example "Chat abuse: spammed caps in chat". **CONFIRM** works only once, however fast you click.

The punishment goes through the existing system, so everything stays the same as `/s`:
- it's saved in Punishment History;
- muted players can't talk and banned players get the ban screen;
- staff are told and public announcements still follow `announce-public`;
- it's written to `staff-log.txt`.

Other rules:
- **Rank checks:** you need the rank or LuckPerms node for the action itself (warn, kick, mute, tempban or ban), the same as `/s`. For example, a Helper can't hand out a ban step. You can't punish yourself or staff of the same or a higher rank.
- **Kick on an offline player:** it's saved as a kick so the ladder still moves on, but nobody gets kicked.
- **Old offenses expire:** offenses older than 90 days stop counting (`forget-after-days` in `punish.yml`; set it to 0 to keep them forever).
- **Reset a count:** Admins can shift-right-click a category twice to reset that player's count. The reset is logged.

## Changing the categories (admins)
Edit `plugins/AbyssalGens/punish.yml`, then run `/abyss reload`. Each category has:

```yaml
  chat_abuse:
    name: "Chat Abuse"
    icon: WRITABLE_BOOK
    color: "#FFB74D"
    description: "Spam, caps, flooding or offensive language."
    reason: "Chat abuse"
    steps:
      - {action: WARN}
      - {action: MUTE, duration: 30m}
      - {action: BAN, duration: 7d}     # 30m, 2h, 1d, 7d, 2w, 1mo or perm
```

Add or remove categories and steps freely. The menu shows up to 21 categories.

## Permissions
| Tool | Default rank | LuckPerms node |
|---|---|---|
| Open the Punish menu | Helper | `abyssalgens.staff.punish` |
| Reset an offense count | Admin | `abyssalgens.staff.resetoffenses` |

The actions themselves use the existing tools: `warn`, `kick`, `mute`, `tempban` and `ban`.

## Test
- [ ] `/staff`, then a player, then Punish: 8 categories, each showing previous offenses and the next action.
- [ ] Punish someone for Chat Abuse: they get a warning. Do it again: a 30-minute mute. The count goes up and the arrow moves along the ladder.
- [ ] Add Details: the reason becomes "Chat abuse: your text".
- [ ] Punishment History and Staff Log both show it.
- [ ] As a Helper, a ban step is refused. Trying to punish a higher staff member is refused.
- [ ] As Admin, shift-right-click a category twice: its count resets to 0.
- [ ] Edit a ladder in `punish.yml`, run `/abyss reload`, and the menu shows the change.
