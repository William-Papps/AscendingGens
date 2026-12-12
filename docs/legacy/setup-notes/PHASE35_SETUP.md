# Phase 35: cosmetics recolor your LuckPerms rank

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-1.0.0.jar` to `/plugins` and delete the old jar.
3. Start the server. The console should say `config.yml was updated to version 13.`

## What changed
When a player wears a cosmetic set (Rank Style, from `/cosmetics` or the Christmas Case), their LuckPerms prefix is repainted in that set's animated colours and style. This happens in:
- Chat
- Tab
- The tag above their head
- The sidebar Rank line

The text stays exactly what's in LuckPerms. If the prefix is `&c&l[Mod] `, they see **[Mod]**, still bold, but in the set's colours instead of red. In chat the letters keep moving for players who have the resource pack, the same as the old rank tags did.

Players who don't wear a set keep their normal LuckPerms colours.

To turn this off, set this in `config.yml`. The new line is added automatically:
```yaml
rank-display:
  cosmetics-recolor: false   # true = sets recolor the LuckPerms prefix
```

## Test
- [ ] Give your group a prefix: `/lp group mod meta setprefix 100 "&c[Mod] "`.
- [ ] With no set on, chat, tab, the tag above your head and the sidebar show a red `[Mod]`.
- [ ] Wear a set in `/cosmetics`. `[Mod]` now shows in the set's animated colours everywhere.
- [ ] Take the set off. It goes back to red.
- [ ] Set `cosmetics-recolor: false` and restart. Sets no longer change the prefix colour.
