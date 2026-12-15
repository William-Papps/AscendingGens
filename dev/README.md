# Local development & visual testing

Everything here runs on your own machine. The dev server binds `127.0.0.1` only, so nobody else can join it.
Nothing touches the live server or your normal `.minecraft` settings, worlds or accounts.

## One-time setup

```powershell
py dev\devenv.py setup        # downloads Paper 1.21.11 into run\server and writes a localhost-only config
```

Then read the [Minecraft EULA](https://aka.ms/MinecraftEULA) and set `eula=true` in `run\server\eula.txt`
(or run `py dev\devenv.py setup --accept-eula`). The server will not start without it.

## Daily loop

```powershell
py dev\devenv.py deploy       # gradlew build, copy AbyssalGens + the dev-only DevTools jar into run\server\plugins
py dev\devenv.py server       # start the server (run it in its own terminal; type `stop` to stop it)
py dev\devenv.py client       # start the installed 1.21.11 client as DevTester, straight into the dev server
```

To load a new build: `py dev\devenv.py deploy`, then `py dev\devenv.py rcon stop`, then start the server again.

## Scripted screenshots

The client runs with its own game folder (`run\client`). It keeps rendering in the background
(`pauseOnLostFocus:false`), so screenshots don't need the window in front.

| Command | What it does |
|---|---|
| `py dev\devenv.py rcon <command>` | runs a server console command and prints the reply |
| `py dev\devenv.py look x y z yaw pitch [world]` | moves the test player's camera to that position |
| `py dev\devenv.py sudo <command>` | the test player runs a command (opens plugin menus, uses techniques) |
| `py dev\devenv.py rcon agdev click DevTester <slot> [left\|right\|shift_left]` | clicks a slot in the open menu |
| `py dev\devenv.py rcon agdev title DevTester` | lists the open menu's title and filled slots |
| `py dev\devenv.py rcon agdev cast DevTester [seconds]` | casts a real line where the player looks; the server log gets where the technique pieces appeared (`CAST DONE`) |
| `py dev\devenv.py key f1` | toggles the HUD (also `f3`, `esc`, `e`) |
| `py dev\devenv.py key reload` | sends F3+T to reload the isolated client's local resource packs |
| `py dev\devenv.py shot <name> [--corner]` | presses F2 in the client and copies the image to `run\shots\<name>.png` (`--corner` parks the menu cursor) |
| `py dev\devenv.py burst <name> <n> <seconds>` | n screenshots in a row, for animations |
| `py dev\devenv.py wait ready\|join` | waits for the server / the test player |
| `py dev\devenv.py sudo showroom ...` | previews any system (`/showroom` lists them) |

Example: inspect the FX test formation.

```powershell
py dev\devenv.py look 0 100 6 180 20
py dev\devenv.py rcon fx test world 0 100 0
py dev\devenv.py shot fx-formation
```

## A playable world

The flat dev world has no mine, farm or pond. Build the full set of functional areas once (inherited builder; the
art is placeholder, the mechanics are real: per-player mine and farm regeneration, the fishing pond, AFK pads, warps,
regions written to `gameplay.yml`):

```powershell
py dev\devenv.py rcon "abyss buildspawn confirm"     # 3-5 minutes; regions mine / farm / pond are set when it ends
```

Then `/is create <name>` (or `/domain create`) gives a Domain; `/showroom domain generator [tier] [amount]` places
generators where you look.

## End-to-end tests

`dev/devtools` contains a scenario harness (`e2e/E2E.java`) that drives the real plugin with the connected test
client: block breaks through `Player#breakBlock` (BlockBreakEvent, anti-cheat, per-player views, RewardEngine),
commands through `performCommand`, fishing with a real hook and auto-fishing. Each step logs PASS / FAIL / SKIP to
the console and `run/server/plugins/AscendingGensDevTools/e2e.log`.

```powershell
py dev\devenv.py e2e loop       # new player -> Domain -> generators -> mining -> techniques -> farming -> fishing ->
                                # prestige -> realms -> runes -> Dao -> companions -> mutations -> artefacts ->
                                # collection log -> snapshot (28 steps)
py dev\devenv.py e2e verify     # state equals the snapshot (run after a relog or a restart)
py dev\devenv.py e2e zones      # every corner of the mine and farm pays, scenery doesn't; selector NPCs, Pet Egg, AFK pads
py dev\devenv.py e2e crashprep  # buys a rune upgrade and records it ...
py dev\devenv.py kill           # ... hard-kills the DEV server (only the paper.jar process on the dev port) ...
py dev\devenv.py e2e crashcheck # ... and after a restart checks the upgrade and its cost survived together
py dev\devenv.py e2e seasonprep # season reset test: purchases + progression + items on the test player, then
                                # rcon "agadmin season plan" / "agadmin season confirm <code>", rejoin, and:
py dev\devenv.py e2e seasoncheck    # purchases kept, seasonal state reset, items cleared, milestones pay again
py dev\devenv.py e2e seasonrestored # after "agadmin season restore latest" + restart: everything is back
```

Season reset tests change the dev data: copy `run/server/plugins/AscendingGens`, the `island_*` folders and
`spawn/playerdata` aside first (or restore the reset's own backup afterwards). See `docs/SEASON_RESET.md`.

Exit code 0 when every step passed. The loop resets the test player to a new profile first (dev data only).

## Menu crawl and client input (regression checks)

```powershell
py dev\devenv.py rcon "agdev menucrawl DevTester run1"   # opens all 47 player menus, clicks every button once
```

Writes `run/server/plugins/AscendingGensDevTools/menucrawl-<name>.txt`: each menu's buttons, where each click led and
any server error (`PROBLEMS n` at the end). Diff two runs (for example two builds from the same data backup) to see
a GUI regression. Clicks are real: purchases happen (dev data only).

`py dev\play.py` sends real input to the dev client without focusing it: `key 1 e esc`, `attack 10`, `use`,
`hold w 1.5` (walk), `slot <i>` / `inv <i>` (menu clicks; not while the fullscreen client is minimised). Run
`py dev\play.py bind` once (attack on J, use on K, then `py dev\rejoin.py`); `unbind` restores the mouse.
`py dev\devenv.py look` teleports in the spawn world: on a Domain add the world, `look x y z yaw pitch minecraft:island_<id>`.
See [docs/REGRESSION_AUDIT_2026-12-14.md](../docs/REGRESSION_AUDIT_2026-12-14.md).

## Bots, multiplayer and load tests

`dev/bots` holds dev-only Mineflayer bots (`npm install` there once; Mineflayer 4.39 supports 1.21.11). They only
connect to the local dev server and just stay online: the server-side harness drives them through the real paths.

```powershell
py dev\devenv.py bots 9          # whitelists Bot01..Bot09 and starts them (events: run\bots.log); `bots stop` ends them
py dev\devenv.py e2e multi       # needs 3 bots: isolation, permissions, Domain privacy, /pay, concurrent purchases,
                                 # simultaneous mining, Domain teams, witness blessings, disconnects (11 checks)
py dev\devenv.py e2e load 60 8   # every online player mines 8 actions/s for 60 s; prints tick times and heap
py dev\devenv.py e2e genload 1000  # 1,000 generator stacks on the test player's Domain; tick time with the owner away
```

The dev server allows 120 players. Measured results: `docs/TECHNICAL_READINESS_REPORT.md`.

## Visual tour (for the visual workflow)

```powershell
py dev\devenv.py tour complete   # every menu + every technique at its last evolution stage + breakthrough + tribulation
```

Writes `run\shots\tour-*.png` and `run\shots\tour-index.md` (each screenshot with the in-game command to see it live).
Profiles: `/showroom profile apply new|early|mid|late|end|complete|reset` (`complete` = every collectible owned and
maxed, milestones left unclaimed).

## Resource pack

`py dev\devenv.py packserve` serves `resourcepack\` on `http://127.0.0.1:8765/`. To test the pack the way players get it,
set `resource-pack.enabled: true`, `url: http://127.0.0.1:8765/AbyssalGens-Pack.zip` and the `sha1` from
`resourcepack\AbyssalGens-Pack.sha1.txt` in `run\server\plugins\AbyssalGens\config.yml`. The dev client already accepts
server packs for the dev server entry, so the pack loads without a prompt.

## How it works

* **Server:** Paper 1.21.11 (the version the plugin targets), offline mode so the dev client can join without a
  Microsoft login. It is safe because the server binds 127.0.0.1 only and the whitelist holds only `DevTester`.
  RCON uses a random password in `run\server\rcon.secret`.
* **Client:** `devenv.py client` reads the 1.21.11 version file already in `%APPDATA%\.minecraft`, downloads any
  missing library or asset from Mojang (hash-checked) and starts the game directly, as `DevTester`, in `run\client`.
* **DevTools plugin** (`dev/devtools`): `/agdev sudo|click|close|title|clear`, console/RCON only. It is a separate jar
  and must never be installed on a live server.
* `run\` is gitignored.

## World replacement tools

* `py dev/worldlab.py ...` — isolated Paper server without the gameplay plugin (ports 25590/25591) for looking at
  worlds written by `worldforge/` (see `docs/world/WORLD_REPLACEMENT.md`).
* `py dev/sectserver.py setup|server|join|e2e ...` — a full copy of the dev server with the replacement world
  (`run/server-sect`, ports 25582/25583). `run/server` is never changed by it.
