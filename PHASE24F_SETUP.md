# Phase 24F: No more falling to death on join, and you keep your items

## What was happening
Island worlds are unloaded while nobody is on them. If you log out on your island, the island world isn't there when you log back in, so the server drops you in its **default world** (the survival world, `world`) while your island loads. You could fall there and die before AbyssalGens sent you back, and you'd lose your items.

## The fix
- **Straight to spawn on join:** if you join in any world that isn't the spawn world or an island you're allowed on, you're moved to spawn **instantly**, during the join itself. If you logged out on your island, you're still sent back to the exact spot you left a moment later.
- **No damage for 10 seconds after joining:** no fall damage, no void, nothing.
- **The void never kills you:** falling into the void anywhere except an island sends you to spawn. Islands already send you back to your island.
- **Keep your items on death:** you keep your items and levels when you die, and nothing drops.
- **Respawning:** you never respawn in the survival world. You go to spawn instead (or your island bed, if you have one).

## Settings (config.yml)
These are already the defaults, so you don't need to add them unless you want to change something:
```yaml
safety:
  keep-inventory: true          # keep your items and levels when you die
  join-protection-seconds: 10   # no damage at all for this long after joining
  allowed-worlds: []            # extra worlds players may join in, e.g. [survival]
```
If you later want a real survival world that players play in, add its name to `allowed-worlds`.

## Other plugins to check
- **EssentialsX:** if `respawn-at-home` or a `/setspawn` in another world is set, Essentials may also pick where people respawn. AbyssalGens runs last and will move them out of the survival world anyway.
- **Multiverse:** you can set the default world spawn to something safe with `/mvsetspawn` while standing on solid ground in `world`. This isn't needed with this fix, but it's extra safety.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** no change.

## Test
1. **Island logout:** go to your island, log out, wait about 30 seconds, then log back in. You should appear at spawn without falling, then get sent back to your island spot.
2. **Death:** put some items in your inventory and die (e.g. `/kill`). You should keep everything, nothing should drop, and you should respawn at spawn or on your island.
3. **Survival world:** an admin runs `/mv tp <player> world`, then the player logs out and back in. They should come back at spawn.
