# Phase 36: animated LuckPerms ranks

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-1.0.0.jar` to `/plugins` and delete the old jar.
3. Start the server. The console should say `config.yml was updated to version 14.`

## What changed
The LuckPerms prefix is animated again, the same way the old rank tags were. Every letter keeps its own LuckPerms colour and bold, and a white shine sweeps through it. This works in:
- Tab
- The tag above heads
- The sidebar Rank line
- Chat, for players who have the resource pack. Chat lines can't change once they're sent, so the pack's shader animates them, as it did before.

Players wearing a cosmetic set still get the set's own animated colours instead (Phase 35).

To turn the animation off, set this in `config.yml`. The new line is added automatically:
```yaml
rank-display:
  animate: false   # true = the prefix shines
```

## Test
- [ ] With a prefix such as `&7[&c&lMod&7] ` and no set on, a white shine runs through `[Mod]` in tab, above your head and on the sidebar. The colours and the bold stay the same.
- [ ] In chat (with the pack), the rank shines too.
- [ ] Wear a set: it shows in the set's colours. Take it off: the shine comes back.
- [ ] Set `animate: false` and restart. The prefix stays still.
