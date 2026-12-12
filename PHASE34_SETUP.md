# Phase 34: ranks come from LuckPerms

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-1.0.0.jar` to `/plugins` and delete the old jar.
3. Start the server. The console should say `config.yml was updated to version 12.`

No yml files are replaced. The new `rank-display:` setting is added to your `config.yml` automatically.

## What changed
**Staff ranks come from LuckPerms groups.**
- A player in the LuckPerms group `helper`, `mod`, `srmod`, `admin`, `manager`, `dev` or `owner` has that staff rank. If they're in more than one, the highest counts. Groups they inherit count too.
- A player's staff rank unlocks their staff tools (set in `config.yml` under `staff-tools:` → `ranks:`). Admin and above also unlock the admin features of the store, crates and cosmetics.
- Staff ranks the plugin saved earlier (from the old `/setrank`) stop counting. A player who isn't in a staff group loses their rank as soon as they join.
- Changes to a player's LuckPerms groups take effect within 2 seconds. No relog is needed.
- If your LuckPerms groups have different names, open `staff.yml` and add a line under the rank:
  ```yaml
  ranks:
    srmod:
      group: srmoderator   # the LuckPerms group name
  ```
- Ops still bypass everything, but being an op doesn't give you a staff rank.

**Chat, tab, the tag above heads and the sidebar Rank line all show the LuckPerms prefix.**
- Set a prefix in LuckPerms with `/lp group mod meta setprefix 100 "&c[Mod] "`.
- `&` colour codes and MiniMessage both work, for example `<gradient:#FF5252:#FFD54F>[Mod]</gradient> `.
- Players with no prefix show the plugin's own tag (their store rank, like Tide, or their staff rank). To show nothing for them instead, set this in `config.yml`:
  ```yaml
  rank-display:
    plugin-tag-fallback: false
  ```
- Name colours, prestige colours and cosmetic set effects work the same as before.

**Store ranks (Tide to Leviathan) haven't changed.** They're still bought in `/store` or won from crates, they still give their multipliers, and `/abyss setrank` still sets them. LuckPerms doesn't manage them.

## Test
- [ ] Add yourself to a staff group with `/lp user <you> parent add mod`. Within 2 seconds `/staff` works with Mod tools.
- [ ] Remove the group with `/lp user <you> parent remove mod`. Staff tools stop working, unless you're an op.
- [ ] Give the group a prefix with `/lp group mod meta setprefix 100 "&c[Mod] "`. It shows in chat, in tab, above your head and on the sidebar.
- [ ] A player with no LuckPerms prefix but a store rank still shows the store rank tag.
- [ ] Turn `plugin-tag-fallback` to false and restart. That player shows no tag.
