# Deployment

How to put AscendingGens on a real server. For local development and the scripted dev client see
[`dev/README.md`](../dev/README.md).

## Requirements

| | |
|---|---|
| Server | Paper **1.21.11** (the plugin uses Paper APIs: Adventure, display entities, `item_model`) |
| Java | 21 or newer |
| Soft dependencies | LuckPerms (ranks in chat/sidebar), Multiverse-Core (optional). The plugin runs without both. |
| Memory | Each Domain is its own world, loaded while it is in use and unloaded when idle (`islands.yml`); size the heap for the number of Domains loaded at once. |
| Resource pack host | Any direct-download URL (the pack zip). Optional: every interface works with vanilla placeholders. |

## Build

```powershell
.\gradlew build
```

The jar is `build\libs\AscendingGens-1.0.0.jar` (tests run as part of the build; a failing test stops it).

## First install

1. Stop the server. Copy the jar into `plugins/`.
2. Start once. The plugin writes `plugins/AscendingGens/` with every config file.
3. A server that ran the old plugin: on first start the old data folder (`plugins/AbyssalGens`) is moved to
   `plugins/AscendingGens` automatically (see [`MIGRATION.md`](MIGRATION.md)). Back it up first anyway.
4. Set the spawn world, warps and regions (`/abyss buildspawn`, `/abyss setwarp`, `/abyss setregion`, see the
   inherited `PHASE*_SETUP.md` notes), or bring your own map.
5. Permissions: players need nothing special. Staff: `abyssalgens.admin` (admin commands and `/agadmin`),
   `ascendinggens.showroom` (developer showroom, **staff only**: it can grant items and states).

## Resource pack

1. Build the pack (owned by the visual workflow): `py resourcepack/zip-pack.py` writes `AscendingGens-Pack.zip` and
   its SHA-1.
2. Upload the zip to a host that serves the file directly.
3. In `config.yml` → `resource-pack`: `enabled: true`, `url`, `sha1`, and `required` if you want to force it.
4. Reload with `/abyss reload` or restart.

New art is delivered through asset IDs only (`assets.yml`, [`ASSET_SPECIFICATION.md`](ASSET_SPECIFICATION.md)), so
a new pack never needs a plugin change unless new IDs are added.

## Data and backups

| Path (under `plugins/AscendingGens/`) | What |
|---|---|
| `players/` | inherited player data (currencies, prestige, tools, pets ...) |
| `profiles/<uuid>.yml` | AscendingGens systems (runes, Dao, mutations, bloodlines, companions, artefacts, constellations, essence, technique mastery, collection log) |
| `profiles/<uuid>.yml.bak` | the previous good copy, written on every save |
| `profiles/<uuid>.yml.corrupt-<time>` | a profile that failed to parse is moved aside; the `.bak` copy is tried next, otherwise the systems start fresh |
| `profiles/backups/` | copies taken by `/agadmin reset` and `/agadmin restore` |
| `islands/`, Domain worlds `island_<id>` | Domains and their generators |

Profiles are written atomically (temp file + move), saved every 60 s when changed, on quit and on shutdown.
Back up the whole `plugins/AscendingGens` folder and the Domain worlds daily; a stopped server is the safest copy.

## Staff tools

| Command | Use |
|---|---|
| `/agadmin inspect <player>` | realm, runes, Dao, essence, bloodlines, companions, artefacts, constellations, mutations, collection score |
| `/agadmin reset <player> <system\|all>` | clears one system (backup first) |
| `/agadmin restore <player>` | restores the last good profile copy (player offline) |
| `/agadmin stats` | online players, FX runtime (active effects, budgets, load cap) |
| `/runes give`, `/dao set`, `/prestige ...` | system-specific admin commands |
| `/fx quality <minimal\|reduced\|full>` | lower animation cost for everyone under load |

## Updating

1. Back up `plugins/AscendingGens` and the Domain worlds.
2. Replace the jar and restart (no `/reload`).
3. Config files carry a `version:`. When a new version adds keys, the plugin updates the file and keeps your values;
   read the console on the first start.

## Tuning

Every economy number is provisional and lives in a config file: `realms.yml`, `runes.yml`, `dao.yml`,
`mutations.yml`, `tribulations.yml`, `essence.yml`, `bloodlines.yml`, `companions.yml`, `artefacts.yml`,
`constellations.yml`, `collection.yml`, `techniques.yml`, `enchants.yml`. Bonus groups are capped (`docs/STATS.md`).
Before changing the economy run `.\gradlew simulate` (14-day simulation, [`ECONOMY_SIMULATION.md`](ECONOMY_SIMULATION.md)).

## Ethical monetisation

`store.yml` sells cosmetics, convenience and ranks only. Never sell rune luck, rolls, essence, mutations, stat
bonuses or anything else that changes competitive progression ([`FEATURE_ROADMAP.md`](FEATURE_ROADMAP.md)).
