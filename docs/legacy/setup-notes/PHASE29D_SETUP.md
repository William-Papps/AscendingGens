# Phase 29D: Staff can take and give back Omnitools

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`.

No configs need changing.

## Commands (Admin staff rank and up, ops, console)
| Command | What it does |
|---|---|
| `/omnitool take <player>` | Removes the player's Omnitool from their inventory and from their cursor. It stays gone: rejoining, respawning and `/omnitool` don't give it back. The player sees "Your Omnitool was taken by staff". |
| `/omnitool give <player>` | Puts the Omnitool back in their inventory. |

Aliases: `/tool` and `/ot` work too, for example `/tool take Steve`.

- Both commands work on offline players. The change is applied when they join.
- The taken state is saved with the player's data. `/wipe` does not clear it.
- The player's tool levels, enchants and perk are kept, because the tool is rebuilt from their data when it's given back.

## Who can use it
`config.yml → staff-tools.ranks.tooltake` sets the lowest staff rank that can use it. The default is `admin`. Ops, `abyssalgens.admin` and the console can always use it. Existing configs don't need the line.

## Test
- [ ] `/omnitool take <player>`: their tool disappears. They can't get it back with `/omnitool`, by rejoining or by dying.
- [ ] `/omnitool give <player>`: the tool is back with the same enchants and levels.
- [ ] A non-staff player can't use take or give. For them, `/omnitool take x` just opens their own menu.
