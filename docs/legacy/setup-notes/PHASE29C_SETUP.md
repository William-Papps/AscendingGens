# Phase 29C: Big pet nerf, separate Token and Money multis

## Install
1. Stop the server.
2. Upload `build/libs/AbyssalGens-*.jar` to `/plugins`.
3. Start the server. `pets.yml` goes from v6 to v7: the file is replaced and the old one is backed up. Players keep all their pets and forge levels. Only the numbers change.

## What changed
**1. Every pet in every egg is 4× weaker.**
Each pet's bonus (its multi minus 1) is now a quarter of what it was.

| Pet | Before | Now |
|---|---|---|
| Cod | x1.11 | x1.03 |
| Throne Wyrm | x119 | x30.5 |
| Huge Leviathan | x378 | x95.25 |

**2. Forge levels are much weaker.**

| Forge level | Before | Now |
|---|---|---|
| Golden | x3 | x2 |
| Rainbow | x9 | x3.5 |
| Void | x25 | x6 |
| Celestial | x50 | x10 |

Combined, the strongest pet (Celestial Huge Leviathan) goes from x18,900 to x952, about 20× weaker. A Celestial Cod goes from x55.5 to x10.3.

**3. Money is 25% of Tokens.**
The pet multi now counts in full for Tokens only. Money gets 25% of the bonus.

| Token multi | Money multi |
|---|---|
| x9 | x3 |
| x101 | x26 |

**4. Every pet shows both multis.**
Each place a pet's multi appears now shows both numbers, like `x9 Tokens | x3 Money`. That covers:
- the pets menu (equipped and owned)
- the egg menu pet list and your total pet multi
- the egg selector (best and Huge pet)
- the next-egg preview
- hatch results
- the delete menu
- `/pets best`
## Tuning (`pets.yml`)
- `settings.money-share: 0.25` sets how much of the Token bonus Money gets. 1 makes them equal, and 0 means pets give no Money.
- `forge-levels → multiplier` sets each forge level.
- `multi:` on each pet is its Token multi at Normal level.

## Test
- [ ] Open /pets: each pet shows `xN Tokens | xM Money`, and Money is lower.
- [ ] `/multi`: the Pets source is much lower than before, and Money is lower than Tokens.
- [ ] Old pets are still there with their forge level, just weaker.
- [ ] Hatch a pet: the reveal shows both numbers.
