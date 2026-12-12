# Phase 19C: enchant proc messages (how much each enchant gave you)

## Proc messages
- **A chat line when your enchants proc,** showing what each one gave you. For example (names made up):

  `✦ Procs » ☄ Token Blast +1.2M ⛃ | ✸ Golden Harvest (x3 multi) +540K $ | ⚿ Key Finder +1 Rare Key`

- **The amounts are what you really got.** Every multi is counted: enchants, perk, prestige, pets, armor, boosters, abilities, fishing events and the hotspot.
- **What each kind of enchant shows:**

  | Enchant kind | Shows |
  |---|---|
  | Blast, layer, extra catch | Everything that ore, crop or fish pays (Tokens, Money, XP, Pearls...). |
  | Bonus procs (Token, XP, Pearl, Shard...) | What they added. |
  | Multiplier procs | The multi, e.g. "(x3 multi)", and the extra it added. |
  | Credit procs | The Credits. |
  | Key finders | The keys found. |
  | Overload | "rolled every enchant again!" |

- **No chat spam:** procs are gathered and sent as **one line, at most once a second**. If one enchant procs several times, it shows "x2" with the amounts added together. This holds for fast mining, AFK pads and Psycho Clones too.
- **Hover the line** to see every enchant in full, with currency names. A line shows up to 6 enchants; the rest are in the hover.
- **Replaces the old message:** the old "Big Proc Messages" chat line (just the names) is gone. The proc sounds and the action bar are unchanged.

## Turning it off
- **All proc messages:** the **bell** in the enchant menu (bottom middle). Click to turn them on or off. The same switch is in `/toggles` as **Enchant Proc Messages**.
- **One enchant:** click the enchant in the enchant menu. Its upgrade page has a **bell** (right of Prestige Enchant) that turns its message on or off.
  - Enchants you turned off say "Proc message turned off" in their lore.
  - Right-clicking the main bell turns every enchant of that tool back on.
- **Saved:** the settings are kept, also through `/wipe`.
- **Server-wide:** `gameplay.yml` `proc-messages: false` still turns them off for everyone.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** no change. Keep the 20B pack, SHA-1 `67aed671a179475f7a7969dce2d85d215a568c01`.

## Test
1. **Mine, farm and fish** for a bit. Check the "✦ Procs" lines show each enchant with an amount, and hover one.
2. **Compare:** the Token amounts should roughly match the jump in your Tokens or the action bar.
3. **AFK pad:** stand on one and check chat gets at most one proc line a second.
4. **Main bell:** in the enchant menu, click the bell. The lines should stop. Click again to turn them back on.
5. **One enchant:** click an enchant, then its bell. That enchant should disappear from the lines while the others still show.
6. **/toggles:** check **Enchant Proc Messages** matches the bell.
