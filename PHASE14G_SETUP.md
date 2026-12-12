# Phase 14G - Leaderboards

Drop the new `AbyssalGens.jar` into `plugins/` and restart. Nothing to configure.

## Chat leaderboards
Each command shows the **top 10 in chat**, then **your position** (and how far you are from the next place), then a clickable link to the GUI.

| Board | Command | Also |
|---|---|---|
| Money | `/moneytop` | `/baltop`, `/money top` |
| Prestige | `/prestigetop` | `/ptop` |
| Crops harvested | `/croptop` | `/farmtop` |
| Blocks mined | `/blocktop` | `/minetop` |
| Fish caught | `/fishtop` | `/fishingtop` |
| Tokens | `/tokentop` | `/tokens top` |
| Pearls | `/pearltop` | `/pearls top` |
| Credits | `/credittop` | `/credits top` |
| Money spent | `/spenttop` | `/moneyspenttop` |

If EssentialsX is installed, check that `/baltop` gives ours. If it doesn't, use `/moneytop`.

## /leaderboards GUI
Aliases: `/lb`, `/leaderboard`, `/tops`.

- The main page has all 9 boards. Hover a board to see its **top 10** and **your position and amount**. It glows if you're in the top 10.
- Click a board for its own page:
  - the top 10 as player heads on a podium, with online status and the gap to the place above;
  - your own head with your position, the gap to the next place, and the gap to the top 10.
- `/leaderboards pearls` (or any board name) opens that board's page straight away.

## How it counts
- **Offline players count.** Every player file is read in the background every 5 minutes. Change it with `leaderboards.refresh-minutes` in config.yml.
- Online players always show their live numbers.
- Players with 0 on a board aren't listed.
- **Money spent** is new. It counts everything bought with Money from now on: gens, upgrades, shops and the rest. `/pay` and admin `/money take` don't count. It starts at 0 for everyone and resets on `/wipe`.

## Test checklist
- [ ] `/pearltop`: top 10 in chat, plus your position line
- [ ] `/tokens top` shows the Tokens board
- [ ] `/leaderboards`: 9 boards; hover shows the top 10 and you; clicking opens the heads page
- [ ] Buy a generator: `/spenttop` goes up
- [ ] An offline player with lots of money still shows on `/moneytop`
