# Phase 22A: crate prizes as items, 1,000 Credits in the Monthly crate

Your request is split into three parts:
- **22A (this one):** crate prizes as right-click items with custom textures, and the Monthly 1,000 Credits prize.
- **22B (next):** `/boosterbackpack`.
- **22C (after that):** Is Top 2, with trophies by rank and your position on the scoreboard.

## Crate prizes are now items
These crate prizes now go into your inventory as items, each with its own texture:

| Prize | Item |
|---|---|
| Potions | A potion bottle in the reward's colour, with its symbol (coin, diamond, pearl, star, shard; rainbow for All Rewards). |
| Perk Tickets | Perk Ticket Voucher |
| 1-week ranks | Rank Voucher with a crown in the rank's colour, plus a small hourglass |
| Permanent ranks | Rank Voucher with a crown in the rank's colour |
| Abilities | **Ability Crate** (see below) |
| Gen Slots (new) | +Gen Slot Voucher |

- **To use one,** right-click it in your hand, or right-click it in your inventory screen (press E).
- **Shift-right-click** uses the whole stack.
- **Perk Tickets and Gen Slots** always claim the whole stack on a normal right-click.
- **Ability Crate:** right-click to open it. You get an **Ability Voucher** for one ability you don't own yet. Right-click that voucher to unlock the ability.
  - If you already own every ability, the crate gives Credits.
  - Claiming a duplicate Ability Voucher also gives Credits.
- **Ranks** work like before when claimed: a 1-week rank adds a week, and a rank you already have (or better) gives Perk Tickets or Credits.
- **Items stack to 64.** Potions can't be drunk like normal potions, so nothing is wasted.
- **Full inventory:** the item drops at your feet, and only you can pick it up.
- **Vouchers can be traded,** because they're normal items.
- **Still given straight away:** Shards, Credits, keys, generators and global boosters.
- **Crate preview:** the preview shows the new textures too.

## Gen Slot vouchers (new prize)
| Crate | Prize |
|---|---|
| Epic | +1 Gen Slot |
| Legendary | +2 Gen Slots |
| Abyssal | +3 Gen Slots |

Gen Slots are counted for the island owner. A team member who claims one adds it to their own slots, not the owner's.

## Monthly crate: 1,000 Credits at 0.5%
- **New prize:** 1,000 Credits.
- **Chances are now exact:** the Monthly weights add up to exactly 100, so each weight is its % chance. To make room, the 50 Credits prize went from 10% to 9.5%.

## Also in this jar
- **Old egg holograms are removed automatically.** The plugin now also finds old "Abyssal Pet Egg" holograms from earlier versions and removes them on its own.

## Settings
- `crates.yml` is now **version 5**. Your old file is saved as `crates-old.yml`, so copy over any changes you made.
- `prizes-as-items: false` brings back the old behaviour, where everything applies straight away.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** upload `resourcepack/AbyssalGens-Pack.zip`, and set the new SHA-1 in `config.yml`:
   `220e2fa0c02834dab13871d5b5faf322f6288c8e`

## Test
1. **Get keys:** `/keys give <you> epic 20`. Open them in `/crates` and check the potions, Perk Tickets, ranks and Gen Slots arrive as items with their textures.
2. **Use in hand:** right-click a potion in your hand. Check it shows in `/crates` → Active Potions.
3. **Use in inventory:** press E, then right-click a potion in your inventory. Then shift-right-click a stack.
4. **Gen Slots:** right-click a Gen Slot voucher and check your slots went up (`/genslots`).
5. **Abilities:** `/keys give <you> monthly 10`. Open them, right-click an Ability Crate, then right-click the Ability Voucher you got. Check `/abilities`.
6. **Monthly preview:** right-click the Monthly crate in `/crates` and check 1,000 Credits shows at 0.5%.
