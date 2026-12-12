# Phase 4D – Ranks, Store & Gamepasses, Tab and nametags

## Install
1. Put `build/libs/AbyssalGens-1.0.0.jar` in `plugins/` and restart.
2. A new `store.yml` is created. Open it and set **`store-url`** to your Minehut store / Tebex link.

## Ranks (6, ocean themed)
| Rank | Credits | Money | Tokens | Pearls |
|---|---|---|---|---|
| Tide | 500 | x1.25 | x1.25 | x1.1 |
| Coral | 1,250 | x1.5 | x1.5 | x1.2 |
| Riptide | 2,500 | x1.75 | x1.75 | x1.35 |
| Tsunami | 4,000 | x2 | x2 | x1.5 |
| Kraken | 6,500 | x2.5 | x2.5 | x1.75 |
| **Leviathan** | **10,000** | **x3** | **x3** | **x2** |

- **Rank upgrades:** buying a higher rank only costs the difference. For example, Kraken → Leviathan is 3,500 Credits.
- **Animated tag:** each rank has a sliding colour gradient tag. It shows in chat, on Tab, above the player's head and on the scoreboard.
- **Chat:** messages are written in the rank's colour, and the player's name gets the rank gradient.
- **Multipliers:** rank multis multiply with everything else. They show as "Rank" in `/multi`.

## Store (`/store`, `/ranks`, `/gamepasses`)
Tabs along the top: **Credits**, **Ranks** and **Gamepasses**. Buying a rank or gamepass asks for a second click to confirm.

- **Credits tab:** clicking a pack sends the store link in chat.

  | Price | Credits |
  |---|---|
  | $5 | 500 |
  | $10 | 1,000 + 100 |
  | $25 | 2,500 + 600 |
  | $50 | 5,000 + 1,500 |
  | $100 | 10,000 + 3,750 = 13,750 |

- **Gamepasses** (bought with Credits, kept forever):

  | Gamepass | Credits | Effect |
  |---|---|---|
  | Extra Pet Slot | 1,500 | Unlocks the 8th pet slot |
  | 2x Tokens | 2,500 | Doubles every Token you earn |
  | 2x Money | 2,500 | Doubles every dollar you earn |
  | +50% Pearls | 2,000 | 50% more Pearls from fishing |

**Real money never goes through the plugin.** In your Minehut store / Tebex, make each package run a console command:
```
credits give {player} 1100
abyss setrank {player} leviathan
abyss gamepass {player} double_money
```
(Use whatever player placeholder your store uses instead of `{player}`.)

## Tab and above heads
- **Tab:** an animated rank tag, the player's name and `[P123]` for prestige. There is an animated ABYSSAL GENS header, the online count and a `/store` footer.
- **Above heads:** the rank tag, then `✦ Prestige 123 • $1.2M`. It sits above the normal name. You don't see your own; everyone else does.
- Formats can be changed in `store.yml` under `chat:`, `tab:` and `nametag:`. Each one can also be turned off there, for example if another plugin already handles chat.

## Admin
| Command | What it does |
|---|---|
| `/abyss setrank <player> <rank\|none>` | Sets a player's rank. |
| `/abyss gamepass <player> <id> [remove]` | Gives or removes a gamepass. Ids: `pet_slot`, `double_tokens`, `double_money`, `pearl_boost`. |
| `/credits give <player> <amount>` | Gives Credits. |

## Quick test
1. `/credits give <you> 20000`, open `/store`, then buy Tide and upgrade to Leviathan.
2. Chat a message. Check Tab and `/multi`, where you should see `Rank x3`.
3. Buy every gamepass. `/multi` should show `Gamepasses x2` on Tokens and Money and `x1.5` on Pearls, and `/pets` should show 8 slots.
4. Get a second account to look at you. They should see your rank, prestige and money above your head.

## Also fixed
- The jar's default `config.yml` was missing a space after `prefix:`. That would have broken the config on a fresh install. Your server's existing config isn't affected.
