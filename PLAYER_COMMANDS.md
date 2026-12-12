# AbyssalXGens: player commands, rank perks and LuckPerms nodes

## The short version

- **Players still need no nodes.** Every player command has its own node now, but each node is on for everyone by default (`default: true`), including your LuckPerms `default` group. Set a node to `false` only to take a command away.
- **Store ranks are LuckPerms groups:** `tide`, `coral`, `riptide`, `tsunami`, `kraken` and `leviathan`.
  - Being in one of these groups gives that rank's perks (tables below). The plugin reads the groups itself, so the rank groups need no nodes.
  - If a player is in several store groups, the highest one counts.
- **Every rank perk also has a node.** Use these to give a perk to someone without the rank (a media or YouTuber group, say), to give more than the rank does, or to take a perk away.

**Giving a player a rank:**
```
lp user Steve parent add kraken
lp user Steve parent addtemp kraken 7d
```
Use `parent add`, not `parent set`: `set` also removes their other groups, including a staff group.

## Rank perks

### Multipliers and older perks

| Rank group | Money | Tokens | Pearls | XP | Fishing luck | 9x egg hatch |
|---|---|---|---|---|---|---|
| (no rank) | x1 | x1 | x1 | x1 | +0% | gamepass |
| `tide` | x1.25 | x1.25 | x1.1 | x1.0 | +5% | gamepass |
| `coral` | x1.5 | x1.5 | x1.2 | x1.2 | +10% | gamepass |
| `riptide` | x1.75 | x1.75 | x1.35 | x1.4 | +15% | gamepass |
| `tsunami` | x2.0 | x2.0 | x1.5 | x1.6 | +20% | gamepass |
| `kraken` | x2.5 | x2.5 | x1.75 | x1.8 | +25% | free |
| `leviathan` | x3.0 | x3.0 | x2.0 | x2.0 | +30% | free |

### Storage, slots and warps

| Rank group | Vaults (`/pv`) | Player warps | Extra pet slots | Pet storage | Ring storage | Extra gen slots |
|---|---|---|---|---|---|---|
| (no rank) | 1 | 0 | +0 | 50 | 15 | +0 |
| `tide` | 2 | 2 | +2 | 75 | 25 | +15 |
| `coral` | 3 | 3 | +2 | 100 | 50 | +25 |
| `riptide` | 4 | 4 | +3 | 150 | 75 | +30 |
| `tsunami` | 5 | 5 | +4 | 200 | 100 | +35 |
| `kraken` | 7 | 7 | +5 | 250 | 150 | +40 |
| `leviathan` | 10 | 10 | +6 | 300 | 200 | +50 |

**How each one works:**
- **Extra pet slots** go on top of the free and bought slots. Bought slots still stop at 8, and a Leviathan with every slot bought has 14. In `/pets`, click the Pet Slots name tag to see slots 9-14.
- **Pet storage** is how many pets a player can keep. When it's full, hatching stops until they forge or delete pets. It replaces `pets.yml` `max-pets`.
- **Ring storage** is how many rings a player can keep. When it's full, mining finds no new rings and the player gets a message at most once a minute. Fusing at `/forge` makes room. Ring Boxes from crates and milestones still open.
- **Players already over a limit** keep everything they have. They just can't hatch or find more until they're under it.
- **Extra gen slots** are added to the slots the player bought. They come and go with the rank and are saved separately, so a rank running out never takes away bought slots.

### Rank commands

| Command | Tide | Coral | Riptide and up |
|---|---|---|---|
| `/fly` | yes | yes | yes |
| `/feed` | yes | yes | yes |
| `/nick` | yes | yes | yes |
| `/sell hand` | yes | yes | yes |
| `/fix hand` | yes | yes | yes |
| `/fix all` | | yes | yes |
| `/enderchest` | | yes | yes |
| `/craft` | | yes | yes |
| `/sell all` | | | yes |

Each rank keeps the commands of the ranks below it, so Coral also has `/sell hand`.

### Kits (`/kit`, every 30 days)

| Rank | Kit |
|---|---|
| Tide | 2 Common, 2 Rare, 1 Perk Ticket |
| Coral | 5 Common, 5 Rare, 5 Epic, 2 Perk Tickets |
| Riptide | 15 Common, 10 Rare, 10 Epic, 5 Legendary, 3 Perk Tickets |
| Tsunami | 25 Common, 15 Rare, 15 Epic, 10 Legendary, 5 Perk Tickets |
| Kraken | 40 Common, 30 Rare, 25 Epic, 20 Legendary, 1 Monthly Crate, 10 Perk Tickets |
| Leviathan | 50 Common, 40 Rare, 35 Epic, 30 Legendary, 2 Monthly Crates, 15 Perk Tickets, 250 Credits |

Every rank also gets its animated chat and name tag (or the player's LuckPerms prefix, if you set one). `/store` → Ranks shows all of the above on each rank.

### Where to change the numbers

| What | File |
|---|---|
| Multipliers | `store.yml` → `ranks.<rank>` |
| Warps, pet slots, pet and ring storage, gen slots, rank commands | `store.yml` → `ranks.<rank>.perks` |
| The same for players with no rank | `store.yml` → `default-perks` |
| Vaults | `config.yml` → `vaults.ranks` |
| Fishing luck | `config.yml` → `fishing-luck.per-rank` |
| Kits | `kits.yml` |

Run `/abyss reload` after editing.

## Every player command

### Menus and help
| Command | Aliases | What it does |
|---|---|---|
| `/menu` | `/compass`, `/features` | The server menu: a button for every feature (same as the compass item). |
| `/tutorial [start\|next\|skip]` | `/tut`, `/guide` | The new-player tutorial. |
| `/toggles` | `/toggle`, `/settings` | Turn messages, sounds, pets, the summary, the sidebar and more on or off. |
| `/kit [claim\|list\|<rank>]` | `/kits`, `/rankkit` | Your rank's kit: rewards and cooldown. |

### Rank commands
| Command | Aliases | What it does |
|---|---|---|
| `/fly` | | Turn flight on or off. It stays on after relogging, and goes off by itself if the rank runs out. |
| `/feed` | `/eat` | Fill your hunger. |
| `/nick <name>`, `/nick off` | `/nickname` | Your name in chat, tab and above your head. Hovering it in chat shows the real name. 3-16 letters, numbers or `_`, no colours, and never another player's name. |
| `/fix hand`, `/fix all` | `/repair` | Repair the item in your hand, or everything in your inventory. |
| `/enderchest` | `/ec`, `/echest` | Your ender chest, anywhere. |
| `/craft` | `/workbench`, `/wb`, `/crafting` | A crafting table, anywhere. |

### Player warps
| Command | Aliases | What it does |
|---|---|---|
| `/pwarps` | `/playerwarps` | Browse every player warp, most visited first. Click one to go. Shift + right-click one of yours to delete it. |
| `/pwarp <name>` | `/playerwarp` | Visit a warp. |
| `/pwarp set <name>` | | Set a warp where you stand. It only works on your own island, never in spawn, the Mine, the Farm or the Lake. |
| `/pwarp delete <name>` | `del`, `remove` | Delete one of your warps. The island owner and admins can delete any warp on that island. |
| `/pwarp list` | | Your warps and their visits. |

**How player warps work:**
- **Who can visit:** warps are public. Visitors can look around another player's island, but they can't break or place blocks, open chests, use gens or the Collector, or pick up gen drops.
- **Names:** 3-16 letters, numbers, `_` or `-`. Each name is used once on the whole server.
- **When a rank runs out:** the player keeps their warps, but only as many as the new limit work (the oldest ones). The rest come back when they rank up again.
- **When a warp is removed:** a warp disappears if its island is deleted, or if the player who set it leaves that island's team.
- **Unsafe warps:** a warp that is blocked or unsafe (lava, a block built over it) refuses visitors until the owner fixes it.

### Money and currencies
| Command | Aliases | What it does |
|---|---|---|
| `/balance [player]` | `/bal`, `/money` | Your Money (or someone else's). |
| `/tokens [player]` | `/token` | Tokens. |
| `/pearls [player]` | `/pearl`, `/rubies`, `/ruby` | Pearls. |
| `/shards [player]` | `/shard` | Shards. |
| `/credits [player]` | `/credit` | Credits. |
| `/pay <player> <amount> [money\|tokens\|pearls\|shards\|credits]` | `/send`, `/transfer` | Send a currency to an online player. |
| `/<currency> pay <player> <amount>` | | Same thing, for example `/tokens pay Steve 1m`. |
| `/<currency> top` | | That currency's leaderboard. |
| `/multi [money\|tokens\|pearls\|xp\|shards] [player]` | `/multis`, `/multiplier`, `/boosts` | All your multipliers, per currency. |

### Omnitool, enchants, perks, abilities
| Command | Aliases | What it does |
|---|---|---|
| `/omnitool` | `/tool`, `/ot` | Get your Omnitool back and open its menu. |
| `/enchants` | `/enchant`, `/ench` | The enchant shop for your tool's current mode. |
| **Perks** | | There's no `/perks` command. Open `/enchants` (or right-click the Omnitool) and click the Perks button. Perk Tickets come from crates, kits and `/store`. |
| `/selector <ore\|crop\|fish>` | | Pick which ore, crop or fish you get. |
| `/abilities [use]` | `/ability`, `/abil` | Your tool abilities; `use` fires the equipped one. |
| `/armor [sets]` | `/armour`, `/armorsets` | Level up your Shard armor. |

### Prestige and levels
| Command | Aliases | What it does |
|---|---|---|
| `/prestige [max\|auto\|costs\|shop\|<amount>]` | `/rebirth` | Prestige. `auto` turns auto-prestige on or off. `costs` lists the next costs. |
| `/level` | `/lvl`, `/xp` | Your XP and prestige progress. |
| `/prestigeshop` | `/pshop`, `/pstore`, `/prestigestore` | Spend Prestige Points on permanent multis. |
| `/milestones` | `/milestone`, `/ms`, `/achievements` | Mining, Farming, Fishing and Prestige milestones (Credits rewards). |

### Island and generators
| Command | Aliases | What it does |
|---|---|---|
| `/island` | `/is`, `/islands` | Your island menu. |
| `/is create <name>` | | Make an island. |
| `/is home` | `/is go`, `/is tp` | Go to your island. |
| `/is sethome` | | Set your island's home spot. |
| `/is team` | `/is members`, `/is coop` | Your team (max 3). |
| `/is invite <player>` | `/is add` | Invite someone. |
| `/is accept` | `/is join` | Accept an invite. |
| `/is deny` | `/is decline` | Turn down an invite. |
| `/is kick <player>` | `/is remove` | Remove a team member. |
| `/is leave` | | Leave a team. |
| `/is upgrades` | `/is upgrade`, `/is skills`, `/is tree` | The island upgrade tree. |
| `/is top` | `/is leaderboard`, `/is lb` | The Island Top trophy board. |
| `/is rename <name>` | `/is name` | Rename your island. |
| `/is delete confirm` | | Delete your island. |
| `/istop` | `/islandtop`, `/topislands`, `/istopvalue` | The Island Top trophy board. |
| `/gens` | `/generators`, `/genshop` | The generator shop. |
| `/genmenu` | `/gensmenu`, `/mygens`, `/genlist` | Every generator on your island: upgrade all or pick them all up. |
| `/genslots [player]` | `/slots` | How many generator slots you have (bought + rank). |
| `/collector` | `/collect` | Your Infinite Collector. |
| `/sell` | `/gensell`, `/selldrops` | Sell your Collector. Free for everyone. |
| `/sell hand` | | Sell the gen drops in your hand (rank perk, Tide and up). |
| `/sell all` | | Sell every gen drop in your inventory, plus your Collector (rank perk, Riptide and up). |

**`/sell` changed:** plain `/sell` now sells only the Collector. Selling drops from the inventory is `/sell hand` or `/sell all`, or a Sell Wand, which still sells inventory and Collector for everyone.

### Warps
| Command | Aliases | What it does |
|---|---|---|
| `/warps` (or `/warp`) | `/warpmenu` | The warp menu. |
| `/warp <spawn\|mine\|farm\|lake\|afkmine\|afkfarm\|case>` | | Warp somewhere. |
| `/mine` | `/mines` | Warp to the Mine. |
| `/farm` | `/farms` | Warp to the Farm. |
| `/lake` | `/pond`, `/fishing` | Warp to the Lake. |
| `/afk [mine\|farm]` | `/afkzone` | The AFK Mining or AFK Farming zone. |
| `/case` | `/christmascase`, `/cosmeticcase` | Go to the Christmas Case. |

### Crates, store and shops
| Command | Aliases | What it does |
|---|---|---|
| `/crates` | `/crate`, `/keys`, `/key` | Open crates with your keys. Right-click a crate to preview its prizes. |
| `/store [credits\|ranks\|gamepasses\|boosters\|keys]` | `/buy`, `/donate` | Credit packs, ranks, gamepasses, global boosters and keys. |
| `/ranks` | `/rankup` | The ranks tab of the store. |
| `/gamepasses` | `/gamepass`, `/passes` | The gamepasses tab of the store. |
| `/shop` | `/market` | Generators, blocks, decoration, water bucket and Sell Wands. |
| `/sellwands` | `/sellwand`, `/wands` | Buy Sell Wands with Pearls. |
| `/boosterbackpack` | `/bb`, `/boosterbag`, `/boosters`, `/potionbag` | Store, activate, pause and merge your crate potions. |

### Pets, rings and fishing
| Command | Aliases | What it does |
|---|---|---|
| `/pets [equipbest\|forgeall\|hide\|show]` | `/pet` | Your pets: equip, forge and buy slots. |
| `/rings [zones\|forge]` | `/ring` | Equip the rings you found while mining. |
| `/ringzones` | `/ringzone` | Pick the zone your rings come from. |
| `/forge` | `/ringforge` | Fuse 2 rings into a starred ring. |
| `/fishgame` | `/fishminigame`, `/fg` | Play the fishing minigame you were offered. |

### Vaults, cosmetics and leaderboards
| Command | Aliases | What it does |
|---|---|---|
| `/pv [1-10]` | `/pvs`, `/vault`, `/vaults`, `/playervault` | Your Player Vaults (how many depends on your rank). |
| `/cosmetics [ah]` | `/cosmetic`, `/cos` | Wear or sell your cosmetic sets. |
| `/ah` | `/auctionhouse`, `/cosmeticah` | The Cosmetic Auction House. |
| `/leaderboards` | `/leaderboard`, `/lb`, `/lbs`, `/tops` | Every leaderboard's top 10 (menu). |
| `/moneytop` | `/baltop`, `/balancetop` | Money leaderboard in chat. |
| `/prestigetop` | `/ptop` | Prestige. |
| `/blocktop` | `/blockstop`, `/minetop` | Blocks mined. |
| `/croptop` | `/cropstop`, `/farmtop` | Crops harvested. |
| `/fishtop` | `/fishingtop` | Fish caught. |
| `/tokentop` | `/tokenstop` | Tokens. |
| `/pearltop` | `/pearlstop` | Pearls. |
| `/credittop` | `/creditstop` | Credits. |
| `/spenttop` | `/moneyspenttop`, `/spendtop` | Money spent. |
| `/report <player> <reason>` | | Report a player to staff. |

## Every permission node

### 1. Player command nodes (on for everyone)

Every player command has the node `abyssalgens.command.<command>`. Each is `default: true`, so everyone has it until you set it to `false`. One node also covers the command's aliases, for example `abyssalgens.command.balance` covers `/bal` and `/money`.

| Group | Nodes |
|---|---|
| Menus | `abyssalgens.command.menu`, `.tutorial`, `.toggles`, `.kit` |
| Currencies | `abyssalgens.command.balance`, `.tokens`, `.pearls`, `.shards`, `.credits`, `.pay`, `.multi` |
| Tool | `abyssalgens.command.omnitool`, `.enchants`, `.selector`, `.abilities`, `.armor` |
| Prestige | `abyssalgens.command.prestige`, `.level`, `.prestigeshop`, `.milestones` |
| Island | `abyssalgens.command.island`, `.istop`, `.gens`, `.genmenu`, `.genslots`, `.collector`, `.sell` |
| Warps | `abyssalgens.command.warps`, `.warp`, `.mine`, `.farm`, `.lake`, `.afk`, `.case`, `.pwarp` (covers `/pwarp` and `/pwarps`) |
| Store | `abyssalgens.command.crates`, `.store`, `.ranks`, `.gamepasses`, `.shop`, `.sellwands`, `.boosterbackpack` |
| Pets and rings | `abyssalgens.command.pets`, `.rings`, `.ringzones`, `.forge`, `.fishgame` |
| Other | `abyssalgens.command.pv`, `.cosmetics`, `.ah`, `.report` |
| Leaderboards | `abyssalgens.command.leaderboards`, `.moneytop`, `.prestigetop`, `.blocktop`, `.croptop`, `.fishtop`, `.tokentop`, `.pearltop`, `.credittop`, `.spenttop` |

(`.tutorial` means `abyssalgens.command.tutorial`, and so on.)

Examples:
```
lp group default permission set abyssalgens.command.pay false
lp user Steve permission set abyssalgens.command.ah false
```

**Admin subcommands keep their own checks.** For example, `/balance give` still needs `abyssalgens.admin`, whatever the `balance` node says.

### 2. Rank command nodes (the rank gives them)

| Node | Command |
|---|---|
| `abyssalgens.command.fly` | `/fly` |
| `abyssalgens.command.feed` | `/feed` |
| `abyssalgens.command.nick` | `/nick` |
| `abyssalgens.command.sell.hand` | `/sell hand` |
| `abyssalgens.command.sell.all` | `/sell all` |
| `abyssalgens.command.fix.hand` | `/fix hand` |
| `abyssalgens.command.fix.all` | `/fix all` |
| `abyssalgens.command.enderchest` | `/enderchest` |
| `abyssalgens.command.craft` | `/craft` |

**How these are decided, in order:**
1. A node set on the player or one of their groups wins. `true` gives the command to anyone. `false` takes it away, even from a rank that has it.
2. Otherwise, the player's store rank decides (the rank commands table).
3. Otherwise, ops have them and nobody else does.

```
lp group media permission set abyssalgens.command.fly true
lp user Steve permission set abyssalgens.command.nick false
```

### 3. Amount nodes (any number)

| Node | What it sets |
|---|---|
| `abyssalgens.vaults.<n>` | Player vaults (most 10) |
| `abyssalgens.pwarps.<n>` | Player warps |
| `abyssalgens.petslots.<n>` | Extra pet slots (14 pet slots at most in total) |
| `abyssalgens.petstorage.<n>` | Pet storage |
| `abyssalgens.ringstorage.<n>` | Ring storage |
| `abyssalgens.genslots.<n>` | Extra gen slots |

**The highest number wins:** the player gets the larger of their rank's number and the node's number. A node never lowers a rank. If a player has several nodes for the same perk, the highest counts.

```
lp group media permission set abyssalgens.pwarps.3 true
lp user Steve permission set abyssalgens.petstorage.500 true
```

Changes made in LuckPerms apply within 2 seconds, with no relog.

### 4. Copy-paste: every rank's perks as LuckPerms nodes (optional)

**You don't need this.** `store.yml` already gives every perk to the rank groups. Use it only if you want the perks written on the groups in LuckPerms too, or as a template for another group:

```
lp group tide permission set abyssalgens.pwarps.2 true
lp group tide permission set abyssalgens.petslots.2 true
lp group tide permission set abyssalgens.petstorage.75 true
lp group tide permission set abyssalgens.ringstorage.25 true
lp group tide permission set abyssalgens.genslots.15 true
lp group tide permission set abyssalgens.vaults.2 true
lp group tide permission set abyssalgens.command.fly true
lp group tide permission set abyssalgens.command.feed true
lp group tide permission set abyssalgens.command.nick true
lp group tide permission set abyssalgens.command.sell.hand true
lp group tide permission set abyssalgens.command.fix.hand true

lp group coral permission set abyssalgens.pwarps.3 true
lp group coral permission set abyssalgens.petslots.2 true
lp group coral permission set abyssalgens.petstorage.100 true
lp group coral permission set abyssalgens.ringstorage.50 true
lp group coral permission set abyssalgens.genslots.25 true
lp group coral permission set abyssalgens.vaults.3 true
lp group coral permission set abyssalgens.command.fly true
lp group coral permission set abyssalgens.command.feed true
lp group coral permission set abyssalgens.command.nick true
lp group coral permission set abyssalgens.command.sell.hand true
lp group coral permission set abyssalgens.command.fix.hand true
lp group coral permission set abyssalgens.command.fix.all true
lp group coral permission set abyssalgens.command.enderchest true
lp group coral permission set abyssalgens.command.craft true

lp group riptide permission set abyssalgens.pwarps.4 true
lp group riptide permission set abyssalgens.petslots.3 true
lp group riptide permission set abyssalgens.petstorage.150 true
lp group riptide permission set abyssalgens.ringstorage.75 true
lp group riptide permission set abyssalgens.genslots.30 true
lp group riptide permission set abyssalgens.vaults.4 true
lp group riptide permission set abyssalgens.command.fly true
lp group riptide permission set abyssalgens.command.feed true
lp group riptide permission set abyssalgens.command.nick true
lp group riptide permission set abyssalgens.command.sell.hand true
lp group riptide permission set abyssalgens.command.sell.all true
lp group riptide permission set abyssalgens.command.fix.hand true
lp group riptide permission set abyssalgens.command.fix.all true
lp group riptide permission set abyssalgens.command.enderchest true
lp group riptide permission set abyssalgens.command.craft true

lp group tsunami permission set abyssalgens.pwarps.5 true
lp group tsunami permission set abyssalgens.petslots.4 true
lp group tsunami permission set abyssalgens.petstorage.200 true
lp group tsunami permission set abyssalgens.ringstorage.100 true
lp group tsunami permission set abyssalgens.genslots.35 true
lp group tsunami permission set abyssalgens.vaults.5 true
lp group tsunami permission set abyssalgens.command.fly true
lp group tsunami permission set abyssalgens.command.feed true
lp group tsunami permission set abyssalgens.command.nick true
lp group tsunami permission set abyssalgens.command.sell.hand true
lp group tsunami permission set abyssalgens.command.sell.all true
lp group tsunami permission set abyssalgens.command.fix.hand true
lp group tsunami permission set abyssalgens.command.fix.all true
lp group tsunami permission set abyssalgens.command.enderchest true
lp group tsunami permission set abyssalgens.command.craft true

lp group kraken permission set abyssalgens.pwarps.7 true
lp group kraken permission set abyssalgens.petslots.5 true
lp group kraken permission set abyssalgens.petstorage.250 true
lp group kraken permission set abyssalgens.ringstorage.150 true
lp group kraken permission set abyssalgens.genslots.40 true
lp group kraken permission set abyssalgens.vaults.7 true
lp group kraken permission set abyssalgens.command.fly true
lp group kraken permission set abyssalgens.command.feed true
lp group kraken permission set abyssalgens.command.nick true
lp group kraken permission set abyssalgens.command.sell.hand true
lp group kraken permission set abyssalgens.command.sell.all true
lp group kraken permission set abyssalgens.command.fix.hand true
lp group kraken permission set abyssalgens.command.fix.all true
lp group kraken permission set abyssalgens.command.enderchest true
lp group kraken permission set abyssalgens.command.craft true

lp group leviathan permission set abyssalgens.pwarps.10 true
lp group leviathan permission set abyssalgens.petslots.6 true
lp group leviathan permission set abyssalgens.petstorage.300 true
lp group leviathan permission set abyssalgens.ringstorage.200 true
lp group leviathan permission set abyssalgens.genslots.50 true
lp group leviathan permission set abyssalgens.vaults.10 true
lp group leviathan permission set abyssalgens.command.fly true
lp group leviathan permission set abyssalgens.command.feed true
lp group leviathan permission set abyssalgens.command.nick true
lp group leviathan permission set abyssalgens.command.sell.hand true
lp group leviathan permission set abyssalgens.command.sell.all true
lp group leviathan permission set abyssalgens.command.fix.hand true
lp group leviathan permission set abyssalgens.command.fix.all true
lp group leviathan permission set abyssalgens.command.enderchest true
lp group leviathan permission set abyssalgens.command.craft true
```

**Watch out with `parent add` inheritance:** a node set on a group also counts for the groups that inherit from it. That's fine for the `true` nodes above. Don't put a `false` command node on a store group that other groups inherit from.

### 5. Staff and admin nodes

| Node | Default | What it gives |
|---|---|---|
| `abyssalgens.admin` | op | Every admin command (list below). |
| `abyssalgens.kit.<rank>` (e.g. `abyssalgens.kit.kraken`) | nobody | That rank's kit, without the rank's other perks. |
| `abyssalgens.staff.<tool>` | nobody | One staff tool (`false` takes it away, ops included). Only these nodes give staff tools; a staff group gives none by itself. The full list and the LuckPerms commands per group are in STAFF_COMMANDS.md. |
| `abyssalgens.staff.*` | nobody | Every staff tool. |
| `abyssalgens.multi.<type>.<multi>` (e.g. `abyssalgens.multi.money.2`, `abyssalgens.multi.tokens.1.5`, `abyssalgens.multi.all.3`) | nobody | An extra multi. Type: `money`, `tokens`, `pearls`, `xp`, `shards` or `all`. It multiplies with every other multi and shows as "Permissions" in `/multi`. With several, the highest counts (per type, or `all` if higher). Online players only; changes show within 2 seconds. Works with `settemp` for timed boosts. |
| `abyssalgens.anticheat.alerts` | op | Anti-cheat alerts and `/anticheat`. Only this node; a staff group doesn't give it. |
| `abyssalgens.anticheat.bypass` | nobody | Anti-cheat movement checks skip this player (not for ops). Only for builders or flying staff. |

Staff commands (`/s`, `/staff`, `/punish`, `/ban` ...) have no `abyssalgens.command` node. The staff tools decide who can use them (STAFF_COMMANDS.md).

**What `abyssalgens.admin` (and ops) can do:**
- `/abyss ...` and `/wipe <player>`
- `/balance|tokens|pearls|shards|credits give|take|set <player> <amount>`
- `/genslots give|take|set <player> <amount>`
- `/gens give <player> <tier> [amount]`
- `/prestige give|take|set <player> <amount>`
- `/buy` (`/donate`, `/webstore`), for everyone: the webstore link in chat (click it). Link: `store.yml` → `store-url`; text: `buy-command.lines`. `/store` opens the store menu, `/shop` (`/market`) the shop.
- `/storeannounce <player> <what they bought>` (`/purchaseannounce`): tells the whole server about a store purchase, with the buyer's face drawn in chat next to the text from `store.yml` → `purchase-announce`. For Tebex, add it to the package after the give command:
  ```
  credits give {username} 5000
  storeannounce {username} 5,000x Credits
  ```
  It also starts a **GG wave** (`store.yml` → `gg-wave`): for 30 seconds a rainbow boss bar counts down, every "gg" in chat shows in moving rainbow glowing letters, and each player who says gg gets 1 Credit (once per wave).
- `/multi set <player> <money|tokens|pearls|xp|shards|all> <multi>`: an extra "Admin" multi (e.g. `2` or `1.5`, up to 1,000,000). It multiplies with the player's other multis, is saved and works on offline players. `/wipe` removes it. `1` removes it. `/multi reset <player> [type|all]` removes it too.
- `/selector <ore|crop|fish> <player>`
- `/istop refresh`
- Enter any island; build at spawn in Creative.

**More admin actions.** These also need `abyssalgens.admin`. The `admin`, `manager`, `dev` and `owner` staff groups don't get them by themselves any more:
- `/crates give <player> <key> [amount]`
- `/pv <number> <player>` (open someone's vault)
- `/kit check|reset <player>`
- `/nick <name|off> <player>` (change someone's nickname)
- `/pwarp delete <name>` on any warp
- `/cosmetics clear <player>`, `/case release|lock|open|resetwinners`
- `/fishgame start <reel|jump|frenzy> [player]`
- Take down AH listings; take prizes in the crate preview.
- 10 vaults, and entering the case while it's locked.
- Every cosmetic. This one is the node `abyssalgens.staff.cosmetics`; admins have it unless it's set `false`.

**Hand out admin with care:** `abyssalgens.admin` gives control over everyone's currencies and stats. Give it only to owners:
```
lp group owner permission set abyssalgens.admin true
```

## Notes
- **`/buy`:** `/store` and `/shop` both list `/buy` as an alias. `/store` comes first, so `/buy` opens the store. `/shop` still works, as does `/market`.
- **Command clashes:** if EssentialsX (or another plugin) also has `/fly`, `/feed`, `/nick`, `/fix`, `/enderchest`, `/craft` or `/sell`, the server may pick theirs. `/abyssalgens:fly` (and so on) always reaches this plugin. To let ours own them, add them to Essentials' `disabled-commands`.
