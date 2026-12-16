# Implementation status

Progress against [`FEATURE_ROADMAP.md`](FEATURE_ROADMAP.md). Update this file with every milestone.

_Last updated: 2026-12-13 (realms milestone)_

## Breakthrough ceremonies (2026-12-16, branch `feature/heavenly-tribulation`)

New presentation for realm breakthroughs: authored sequences for Qi Awakening, Foundation Establishment and Core
Formation, a plainer interim one for the five realms above, a short version, and a small light for stages and ordinary
prestiges. Progression, blessing, witness share and essence are unchanged. Architecture, settings, limits and how to add
a realm: [`HEAVENLY_TRIBULATION.md`](HEAVENLY_TRIBULATION.md). **Next:** own sequences for Nascent Soul to Divinity.

## Enchant animation switches (2026-12-16)

Per player, saved in `fx_prefs` (kept across seasons). The enchant shop's top-right button switches every enchant
animation off (right-click resets single enchants); each enchant's upgrade page (right-click it) switches its own.
They cover the technique animation with its sounds and the blast / line particles and sounds, your own and other
players'. Titles (Overcharge, Jackpot) and proc chimes stay under `/toggles`. Showroom previews ignore them.
Checked with unit tests and a headless bot on a throwaway server (mining for 60 s: 440 effect displays with
animations on, 0 with all off). Not yet looked at in a client.

## Earnings action bar (2026-12-16)

While mining, farming and fishing the action bar shows balance and per-minute gain (last 60 s) of everything earned,
e.g. `10Td Qi (+2.95M/min) | 5M Insight (+5M/min)` (`com.ascendinggens.hud`), then momentum, running effects and the
fishing / AFK tag. No prestige progress (it stays on the boss bar). The enchant proc chat line is now off by default
(`Toggle.PROC_MESSAGES`), and so is the 60 s summary chat line (`Toggle.SUMMARY`). Checked in a client on AFK mining and farming; the
between-catches refresh while auto fishing has not been looked at.

## Phase 1 — Complete Core Identity

| Requirement | Status | Evidence / notes |
|---|---|---|
| Complete AscendingGens rebranding | **partial (text/identity done; art moved to the visual workflow)** | Done and checked in-game: plugin/jar/data folder renamed (old `plugins/AbyssalGens` moves automatically, tested on the dev server), `Brand` palette, chat prefix, welcome/ban/pack texts, menu title, store header, spawn holograms, every ocean UI accent recoloured to jade/gold (5 hex codes, ~500 uses), new animated sidebar logo (`BoardGen`: celestial jade tablet), tagline footer. Menu art (`GuiGen`, 17 backgrounds) reskinned to celestial temple stone, jade and gold; checked in-game (main menu, enchants). **Left:** ocean content names (ranks Tide…Leviathan, Pearls, Atlantis armour, sea-life ambience), permission nodes `abyssalgens.*` (kept on purpose). |
| Cultivation realms and ascension progression | **done (functional)** | `com.ascendinggens.realm`: 9 realms × 4 stages over prestige + endless Divinity ranks (`realms.yml`, provisional thresholds from the 14-day sim), 10 unit tests. Stage-up action bar; realm Breakthrough = ceremony, title, announcement (`HEAVENLY_TRIBULATION.md`). Realm on sidebar (`<realm>`), boss bar, chat tag with hover. `/realm` Cultivation menu (functional placeholder layout, spec §2), `/realm <player>`. Checked in-game 2026-12-13. Realm *gating* of systems lands with each system. |
| Centralised modifier and multiplier framework | **done** | `com.ascendinggens.modifier.ModifierEngine`; `gameplay/Multipliers` evaluates every legacy source through it; unit tests in `ModifierEngineTest`. |
| Reusable spiritual technique animation engine | **done (framework)** | `com.ascendinggens.fx` (stages, quality, budgets, guard, cleanup). First real choreography: the realm breakthrough. Techniques next. |
| Initial collection of polished custom enchantments | **in progress (5 techniques)** | Technique layer `com.ascendinggens.technique` (techniques.yml binds a technique to an enchant; one animation per action by priority, per-technique cooldowns, AFK pads quiet; 6 unit tests incl. flight path). Choreographies: Qi Gathering (token_greed), Thunder Palm (explosive), Wind Slash (shockwave), Golden Lotus (jackpot), Dragon's Descent (abyssal_surge: animated dragon flying a spiral-dive-climb path, 5–14 segments by quality). Enchants renamed (enchants.yml v25). All five checked in the dev client 2026-12-13 with placeholder models. Remaining: the other 13+ roadmap techniques, hoe and rod bindings. |
| Economy simulation tooling | **done** | `gradlew simulate` (`sim/src`), results in `sim/results`, write-up in `docs/ECONOMY_SIMULATION.md`. |
| Consistent interface design | **handed to the visual workflow** | Sidebar, all 17 textured menu backgrounds and the UI accent colours use the jade / gold / ivory / celestial-purple identity (screenshots in-game). Item icons (IconGen, ZoneGen, Atlantis armour) still carry ocean motifs. |

## Tooling

| Item | Status |
|---|---|
| Local Paper 1.21.11 dev server (localhost only, offline mode, whitelist, RCON) | done — `dev/devenv.py setup/server` |
| Dev client launcher (installed 1.21.11, isolated game dir, auto-join) | done — `dev/devenv.py client` |
| Background screenshots, camera poses, sudo, GUI clicks | done — `shot [--corner]`, `look`, `sudo`, `agdev click`, `wait ready\|join` |
| Resource pack served locally and loaded by the client | done — `packserve` + `_patch_plugin_config` |
| Developer showroom `/showroom` (registry; realm breakthroughs, Cultivation menu at any realm/stage, techniques one/all, FX formation) | done, grows with every system |
| Central asset registry (`assets.yml`, `com.ascendinggens.assets`) + `docs/ASSET_SPECIFICATION.md` + contract test | done |
| `devenv.py burst` (animation sequences) | done |
| Developer profiles (`/showroom profile apply early\|mid\|end\|reset`): prestige, balances, enchant levels, runes, Daos; later systems add hooks | done |
| Pack re-zip without the full build (`resourcepack/zip-pack.py`) | done |

## Phase 2 — Signature Gameplay

| System | Status | Notes |
|---|---|---|
| Spiritual Runes | **done (functional)** | `com.ascendinggens.rune`, `runes.yml`. Energy from active play (AFK 25%) banks rolls (cap 500); 6 families (unlocks by realm / lifetime rolls), 8 rarities (1 in 1 … 1 in 5M), pity (Legendary every 1,000 rolls), Luck/Bulk/Speed/Mastery upgrades (Tokens), duplicate mastery stars (log2 copies), additive modifier group `runes` (family cap +400%, group cap +1000%). Single / roll-all / auto rolling, Legendary+ discovery animation + broadcast. `/runes`, `/runes roll [n|all]`, `/runes give`. Menus on layouts.yml. 8 unit tests. Checked in-game 2026-12-13. Luck/energy hooks for Dao of Fate, Jade Fortune, artefacts. |
| Heavenly Tribulations | **done (functional)** | `com.ascendinggens.tribulation`, `tribulations.yml`: entering Foundation Establishment or higher is a tribulation (`HEAVENLY_TRIBULATION.md`); surviving grants a Tribulation Blessing (+15% rewards per tribulation realm for 120 s, additive group `blessing`), witnesses within 24 blocks get 25%. Showroom `tribulation play <realm>`. Checked in-game. |
| Generator Mutations | **done (functional, in-game check pending)** | `com.ascendinggens.mutation`, `mutations.yml`: 7 mutations (Golden … Primordial; Corrupted unstable), rolled per production cycle while the owner is online and past Nascent Soul; mutated stacks multiply drops (fair rounding), aura + hologram line; collection bonus to `generator_value` (group `mutations`, capped). `/mutations` index, showroom force/menu. 5 unit tests. Needs an island test (see Continue from here). |
| Dao Mastery | **done (functional, checked in-game)** | `com.ascendinggens.dao`, `dao.yml`: Earth (mining→Tokens), Life (farming→XP), Fortune (selling→Money), Fate (rune rolls→rune luck), Creation (generator upgrades→`generator_value`), Destruction (procs→`proc_chance`, bounded by proc-boost-cap). Levels 0–100, comprehension tiers, AFK 25%. New engine stats `generator_value` (IslandManager sale multiplier) and `proc_chance` (RewardEngine). `/dao`, `/dao set`. 4 unit tests. |
| Spiritual Techniques (30–40 distinct) | **52 enchants, 27 distinct mechanics, 17 techniques animated** | 11 new mechanic kinds in `AscendMechanics` (10 tests) glued into RewardEngine: HUNT (Spirit Wolves), FORMATION (Thousand Sword Formation), DEVOUR (Void Devourer), JUDGMENT (Heaven's Judgment, scales with realm), STORM (Heavenly Tribulation, time-driven), DUALITY (Creation and Destruction), STEP (Phantom Step, movement), BLOSSOM (Eternal Blossom), RHYTHM (Spirit Touch / Moon Tide), REBIRTH (Phoenix Rebirth), JADE (Jade Fortune → rune energy). 12 new enchants across pickaxe/hoe/rod (enchants.yml v26), modelled in the simulator. Data-driven animations: `fx-sequences.yml` (FxSequences: sound, flash, burst, ring, sphere, line, spiral, model, block, move cues; offsets in the caster's frame). Checked in-game. **Economy note:** the 14-day sim now runs ~2x faster than the target mid-season for regular players (D10 P94K vs 45K target); end of season stays in range. Provisional, for the economy review. |

## Phase 3 — Expanded Progression

| System | Status | Notes |
|---|---|---|
| Spirit Essence | **done** | `essence.yml`: found per active action after Core Formation (stat `essence_find`), from Mythic+ runes and tribulations; spent on bloodlines and companions. |
| Spiritual Bloodlines | **done (functional, checked in-game)** | `bloodlines.yml` on the shared `CollectionSystem` (`com.ascendinggens.collect`): 6 bloodlines awakened with essence (rising cost), one active (5 min switch cooldown), mastery levels 1–50 from actions while active, stat bonuses per level (group `bloodlines`, capped). |
| Spirit Companions | **done (functional, checked in-game)** | `companions.yml`: 7 companions, 1 active slot (2 from Immortal), levels 1–60 with 5 evolution stages, follower item display beside the player (stage models `companion.<key>.s<n>`), abilities: strike (Spirit Serpent), burst (Phoenix), sale (Jade Qilin), find (Void Spirit), stat companions (Fox, Tiger, Tortoise). Abilities grant fixed shares of the triggering action / sale directly (no loops). |
| Divine Artefacts | **done (functional, checked in-game)** | `artefacts.yml`: 7 artefacts found as rare drops (duplicates refine to level 10), 2/3/4 slots at Immortal/Sovereign/Divinity; Mirror of Souls (`mirror_chance`, max 50%, repeats the biggest proc once, never itself), Primordial Core (`mutation_chance`), Book of Fate (`rune_energy`), Eye of Heaven (`rune_luck`), Hourglass (`generator_value`), Emperor's Seal (money), Lotus of Eternity (active ability: +100% rewards 60 s, 15 min cooldown, group `lotus`). |
| Evolving techniques | **done (functional)** | Technique mastery (activations per player, profile `technique_mastery`), stages I–IV at 100/1,000/10,000 (`techniques.yml mastery-stages`), evolution title, stage passed to choreographies (Dragon's Descent grows segments/size/colour per stage; data-driven models +15% per stage), stage model variants `<asset>.s<stage>`. `/techniques` mastery menu. |
| Collection Log | **done (checked in-game)** | `collection.yml`: one score over distinct runes, mutations, companions, bloodlines, artefacts, evolved techniques; 7 milestones with one-time essence / rune rolls and permanent stat bonuses (group `collection`). `/collection`. |

## Phase 4 — Advanced Progression and Presentation

| System | Status | Notes |
|---|---|---|
| Heavenly Constellations | **done (functional, checked in-game)** | `constellations.yml`, `com.ascendinggens.constellation`: 7 paths × 5 stars, star points derived from prestige after Celestial Sovereign (1 + 1 per 50,000), completion bonuses, free hourly reset, star-tree menu (columns rising upward). 5 unit tests. |
| Cultivation Realms | **done** | see Phase 1 |
| /ascend hub | **done** | every system with its lock status (`ui/Hub`) |
| World design / Domains | **functional placeholders** | Player-facing text calls personal plots **Domains** (140 strings; `/domain` alias of `/is`); internal names, worlds (`island_<id>`), permissions and configs keep "island". Spawn/mine/farm/lake builds are the inherited functional `SpawnBuilder`; final environments belong to the visual workflow. |
| Visual presentation | handed to the visual workflow | |

## Phase 5 — Launch Preparation

| Item | Status | Notes |
|---|---|---|
| Admin tooling | **done** | `/agadmin inspect|reset <system|all>|restore|stats` (backups in profiles/backups), `/runes give`, `/dao set`, showroom tools, developer profiles |
| Persistence and recovery | **done** | profile store: atomic writes, .bak, corrupt-file quarantine, autosave, shutdown save; admin restore; legacy data-folder migration |
| Exploit prevention | **reviewed** | no system calls the reward pipeline (no loops); stat groups capped; Mirror ≤ 50% and never itself; star points / collection bonuses derived, not stored; rune rolls capped per click and bank-capped; essence/obtain/claim/buy check-and-take on the main thread; AFK pads reduced or excluded everywhere; teleports don't count for Phantom Step; devour never loses on idle |
| Performance | **done (first pass)** | FX budgets/quality (inherited framework), one technique animation per action, per-player 10-tick stat cache, companion followers move every 2 ticks with client interpolation, data-driven animations built per cast |
| Player onboarding | **done (first pass)** | breakthrough announces the systems it opens (clickable), `/ascend` hub with lock states, locked menus explain where they open; the inherited tutorial is unchanged |
| Deployment documentation | **done** | `docs/DEPLOYMENT.md` |
| Economy simulation of the new systems | **done** | `sim/.../Ascension.java` models runes, Dao, mutations, essence, bloodlines, companions (abilities), artefacts (Lotus, Mirror), constellations, Collection Log, blessing with the plugin's own maths. Systems retuned and the prestige curve re-fitted (ECONOMY_CHANGELOG.md): day 14 competitive P1.11M, regular P90K. Mid-season: regular 2-4x behind on days 4-10 (inherited unlock ladder around P10K). |
| Comprehensive gameplay testing | **partial** | unit tests + dev-client checks per system; not yet tested: mutations on a real Domain with generators, energy/Dao from real mining (the dev world has no mine region), multiplayer witness blessings |

## Shared foundations

* Onboarding: a breakthrough that opens a system announces it with a clickable command and points to /ascend.
* Performance: `Multipliers.stat(data, stat)` caches every engine stat per player for 10 ticks (hot paths).

* Profile store (`com.ascendinggens.profile`): per-player files, typed components, atomic writes, backups, corrupt-file quarantine.
* ActionBus (`com.ascendinggens.core`): actions, sales, generator upgrades, rune rolls.
* Feature unlocks by realm (`realms.yml` `features`), `Realms.unlocked`.
* Menu layouts (`layouts.yml`, `com.ascendinggens.ui.Layouts/AscendMenu`): elements by name, background glyph by asset.
* Modifier stats catalogue: [`STATS.md`](STATS.md) (rewards, generator_value, proc_chance, mining/farming/fishing, afk_rewards, rune_luck, rune_energy, mutation_chance, mirror_chance, essence_find).
* Shared collection engine (`com.ascendinggens.collect`): config, state, mastery, slots, essence/drop obtaining, menu, showroom, dev hooks.

## Known limitations

* The production spawn map is not in the repository. The dev server uses a flat world named `spawn`, so the mine,
  farm and pond regions from `gameplay.yml` are not built there.
* LuckPerms and Multiverse-Core are not installed on the dev server (both are soft dependencies).
* Drops piling on a generator without a collector show their name tags near the generator hologram (inherited).
* Generator mutations were checked on a real Domain (forced Celestial/Voidborn/Golden: particles, multiplier,
  hologram label, persistence over a restart). Natural mutation chance was covered by unit tests only.

## Direction changes (2026-12-13)

1. Original art only (no recolours of the inherited pack): the sidebar/menu reskins became interim.
2. **Technical first:** artwork moved to a separate visual workflow (Codex). Technical sessions build gameplay with
   placeholders behind asset IDs and document every asset in `ASSET_SPECIFICATION.md`. `art/` holds superseded
   procedural experiments (typeface, logo, realm emblems), not used by the pack. See CLAUDE.md.

## QA session (2026-12-13)

The functional game was evaluated and hardened. Full results: [`TECHNICAL_READINESS_REPORT.md`](TECHNICAL_READINESS_REPORT.md),
per-system review: [`DESIGN_REVIEW.md`](DESIGN_REVIEW.md), operations: [`OPERATIONS.md`](OPERATIONS.md).

* **Economy:**
  - Enchants repriced (every mid-game enchant used to be maxed on unlock); Bountiful nerfed (the P10K jump).
  - Cheaper first prestiges; curve re-fitted with casual pace in the objective.
  - Simulator: probe, prices, traces, returning and unoptimized archetypes, seed spreads, first-session checkpoints.
* **Techniques:**
  - 31 distinct mechanics (was 23).
  - Real area and directional payouts.
  - Six new interaction kinds: generators, mutations, companions, runes, patience, rarity.
  - Rebirth and Duality fixed.
* **Runes:** odds verified statistically; the menu shows the real chance at your luck.
* **Dev world:** mine, farm, pond via `rcon "abyss buildspawn confirm"`.
* **Tests:**
  - 28-step end-to-end loop, verify after relog and restart, hard-kill crash test.
  - Multiplayer suite with Mineflayer bots.
  - Load tests (10 / 25 / 50 players) and generator scaling; JFR profile.
* **Exploits:** 6 confirmed problems fixed (stockpiled collector sales with temporary bonuses, split-stack mutations,
  bloodline cooldown, wipe/reset leftovers, Lotus unequip, crash refund).
* **Admin:** `/agadmin` modifiers, runes, domain, economy, techniques, perf, validate, backup, season dryrun;
  admin log.
* **Onboarding:**
  - New-player chat fixed.
  - The tutorial's `/sell` step works for free players (plain `/sell` sells picked-up drops;
    `sell.inventory-for-everyone`).
* **Handover:** dev profiles `new|early|mid|late|end|complete`; `py dev\devenv.py tour` screenshots every menu and
  animation.
* **Store (owner decision):** ranks top out at ×2 (Disciple ×1.1 … Emperor ×2); the 2x Money, 2x Tokens and +50% Pearls
  gamepasses are removed and their owners refunded in Credits on join (`store.yml retired-gamepasses`, patched once
  into existing files). Credit sinks (perk tickets, pet slots, AFK pads, boosters) stay.
* **Credits (owner decision):** fixed rewards give at most 3,000 Credits a season (`config.yml season-credits`,
  `com.ascendinggens.store.SeasonCredits`): milestones 600 per track + Collection Log 600 = exactly the cap. Credit
  Finder enchants and GG waves are on top. Crates never give Credits (a duplicate permanent rank gives 20 Perk Tickets),
  rank kits never give Credits. Credits carry over between seasons.
* **Milestones:** quick early milestones on every track (P5, 250 blocks, 25 fish), 11 Monthly Crate keys spread
  through the tracks; track menus page past 40 (`ui.common.previous` / `next` at slots 17 / 35).

## Multi-season, compliance and visual handover (2026-12-13)

* `gradlew simulate --args="seasons 20"`: free players over 1–20 seasons, Jade income and permanent purchases, under
  the intended carry-over and today's `/wipe` (`MULTI_SEASON_ECONOMY.md`). Monetisation config unchanged.
* `MINECRAFT_COMPLIANCE.md`: evaluation against the Minecraft Usage Guidelines and EULA; owner decisions listed.
* `/jade history`: per-player Celestial Jade ledger (`jade-ledger/<uuid>.log`).
* `ui-palette.yml`: all text colours remappable without code; `VISUAL_OVERHAUL_BRIEF.md` for the visual session.
* Strike companion counter persisted in the profile.

## Season reset (2026-12-13)

* `/agadmin season plan | confirm <code> | status | resume | restore`: policy in `season-reset.yml` (purchased
  entitlements always kept; milestones and Collection Log claims reset so the Jade allowance repeats), one backup zip
  per reset (plugin data, Domain worlds, inventories), single-use confirmation codes, a journal that survives a crash
  (`resume`), restore before worlds load, results file for Domain Top rewards. Owner-review defaults are listed in
  `SEASON_RESET.md` §1. Tested on the dev server (e2e `seasonprep`, `seasoncheck`, `seasonrestored`) and in unit
  tests; the dev data was put back afterwards.

## Enchantment animation overhaul (2026-12-16, branch `vfx/enchant-cinematics`, not merged)

* All 43 techniques play a code choreography on the new display-entity pipeline (rigged dragon in three colours,
  phoenix, swords, lotus, wolf, crystal, caches; ~290 painted sprites). Five are tuned benchmarks, the rest are
  built and reviewed once or twice. Status per technique and the open list: [`VFX_CATALOGUE.md`](VFX_CATALOGUE.md);
  how it works and how to review: [`VFX_PIPELINE.md`](VFX_PIPELINE.md).
* `/fx`: per-player quality for own and others' techniques, reduced flash, sound volume, stored in the profile.
* Budgets with priority (an ultimate replaces an everyday effect when a budget is full).
* No gameplay, probability, reward, price or enchant ID was changed.

## Continue from here

The technical roadmap pass is complete; see [`TECHNICAL_HANDOVER.md`](TECHNICAL_HANDOVER.md) for the handover to the
visual workflow and [`DEPLOYMENT.md`](DEPLOYMENT.md) for running a real server. Technical follow-ups:

1. Owner decisions listed in `TECHNICAL_READINESS_REPORT.md` §10 (`/sell`, season targets,
   constellation/artefact thresholds), the season reset's review items (`SEASON_RESET.md` §1) and the compliance
   findings (`MINECRAFT_COMPLIANCE.md` §2), then act on them.

**Technical development is paused (2026-12-13):** the visual session (Codex) takes over the creative and visual
overhaul from `VISUAL_OVERHAUL_BRIEF.md`.
2. Visual redesign of the 26 generated template animations (specification section 14).
2. Playtest on a real map (mine/farm/lake regions) and with two clients (witness blessings, Domain teams).
3. **Done (2026-12-13):** every name players see is cultivation-themed (ranks, currencies, tools, armour, pets,
   zones, enchants, perks). Still ocean: the spawn build and its sea-life ambience (world art), and the inherited
   models behind the new names (`ASSET_SPECIFICATION.md` §15).
