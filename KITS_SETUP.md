# AbyssalXGens: rank kits (/kit)

Each store rank (store.yml, which are your LuckPerms groups) has one kit. A player can only claim the kit of their **highest** rank.

## Player commands

| Command | What it does |
|---|---|
| `/kit` (aliases `/kits`, `/rankkit`) | Opens the kit menu. It shows every kit with its rewards, its cooldown and its state, and refreshes every second. |
| `/kit claim` | Claims the kit of your highest rank. |
| `/kit <rank>` | Claims that kit. Only works for your highest rank's kit. |
| `/kit list` | Lists every kit and its state in chat. |

**Kit states:**

| State | Meaning |
|---|---|
| Ready | The kit glows. Click it to claim. |
| Cooldown | Shows the time left and the date it unlocks. |
| Claimed | A once-only kit that has already been claimed. |
| Lower rank | You have a higher rank's kit instead. |
| Locked | You don't have this rank. The Ranks button opens `/ranks`. |

## Default kits (kits.yml version 2, 2026-12-08)

The owner's kits. There is no Uncommon key, so the kits use Common, Rare, Epic and Legendary keys, Monthly Crates, Perk Tickets and Credits.

| Rank | Rewards | Cooldown |
|---|---|---|
| Tide | 2 Common, 2 Rare, 1 Perk Ticket | 30d |
| Coral | 5 Common, 5 Rare, 5 Epic, 2 Perk Tickets | 30d |
| Riptide | 15 Common, 10 Rare, 10 Epic, 5 Legendary, 3 Perk Tickets | 30d |
| Tsunami | 25 Common, 15 Rare, 15 Epic, 10 Legendary, 5 Perk Tickets | 30d |
| Kraken | 40 Common, 30 Rare, 25 Epic, 20 Legendary, 1 Monthly Crate, 10 Perk Tickets | 30d |
| Leviathan | 50 Common, 40 Rare, 35 Epic, 30 Legendary, 2 Monthly Crates, 15 Perk Tickets, 250 Credits | 30d |

- **Updating an old kits.yml:** a version 1 kits.yml (the old Rare Key kits) gets these rewards once on the next start. Each kit's cooldown and `enabled` stay as they were, and the file's version goes to 2. After that, your own edits are never overwritten.
- **Keys** go straight into the player's `/crates` keys, so a full inventory doesn't matter.
- **Perk Tickets** come as a voucher item (right-click to use), the same as from crates, because crates.yml has `prizes-as-items: true`.
- **Credits** are added straight to the player's Credits.
- **A rank added to store.yml later** gets a kit sized on the old Rare Key curve (1, 2, 3, 5, 10, 20, 30, 40, 50, plus Monthly Crates for the top two). Change it in kits.yml.
## plugins/AbyssalGens/kits.yml

```yaml
version: 2
timed-ranks: false        # true = ranks won from crates (timed LuckPerms groups) also unlock kits
default-cooldown: 30d     # for kits that don't set their own
kits:
  kraken:
    cooldown: 30d         # 12h, 1d, 7d, 2w, 30d, 1mo, or once (only ever one claim)
    rewards:              # same format as crates.yml prizes
    - {type: KEY, key: common, amount: 40}
    - {type: KEY, key: rare, amount: 30}
    - {type: KEY, key: epic, amount: 25}
    - {type: KEY, key: legendary, amount: 20}
    - {type: KEY, key: monthly, amount: 1}
    - {type: PERK_TICKETS, amount: 10}
  # enabled: false        # turns a kit off
```

- Any crates.yml prize type works as a reward, for example `{type: CREDITS, amount: 50}` or `{type: PERK_TICKETS, amount: 3}`.
- After editing, run `/abyss reload`.
- The console warns about a bad cooldown, an unknown key id, or a kit for a rank that doesn't exist.
- **Adding a rank to store.yml** gives it a kit automatically. Existing kits are never rewritten, so your edits stay.

## Eligibility (LuckPerms)

- The plugin looks at the player's own LuckPerms groups. The highest store rank among them is their kit.
- **Crate ranks:** with `timed-ranks: false` (the default), a rank won from a crate does not count. That prevents a loop of key → crate rank → kit → more keys.
- **Giving one kit to a player or group:** the node `abyssalgens.kit.<rank>` counts as having that rank, for kits only. For example:
  ```
  lp user Steve permission set abyssalgens.kit.kraken true
  ```
- Ops do not get every kit automatically.

## Cooldowns and duplicates

- **Saving:** cooldowns are stored per player and per kit in `plugins/AbyssalGens/kit-claims.yml`.
  - They survive restarts.
  - `/wipe` does not reset them.
- **No double claims:** a claim is recorded before the rewards are given, so a fast double click, two claims at once, or reconnecting can't claim a kit twice.
- **Changing rank:** if a player ranks up, the new rank's kit is ready straight away. The old kit's cooldown is kept.

## Admin commands

Usable with the LuckPerms node `abyssalgens.admin` (ops have it unless it's set `false`) and from the console. A staff group alone doesn't count.

| Command | What it does |
|---|---|
| `/kit check <player>` | Shows their highest eligible rank and every kit's state and cooldown. |
| `/kit reset <player> [kit\|all]` | Clears their cooldown for one kit or all kits. |

## Command conflicts

If EssentialsX (or another kit plugin) also has `/kit`, `/abyssalgens:kit` always reaches this one. To let ours own `/kit`, add `kit` to Essentials' `disabled-commands`.
