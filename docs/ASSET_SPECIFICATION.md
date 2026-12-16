# Asset specification — technical handover to the visual workflow

Every replaceable visual in AscendingGens, by **stable asset ID**. Gameplay code only asks the registry for an ID
(`src/main/resources/assets.yml`, code: `com.ascendinggens.assets.Assets`); replacing art never touches economy,
progression, persistence or gameplay code. Ownership: see CLAUDE.md, "Ownership boundaries".

A unit test (`AssetContractTest`) fails when an ID is in `assets.yml` but not in a table below (or the reverse), so this
document is always complete. Inherited Gens art (namespace `abyssal`, still shipped) is listed in
[`ASSET_INVENTORY.md`](ASSET_INVENTORY.md) and is all to be replaced.

**Reviewing art in-game:** `py dev\devenv.py tour complete` screenshots every menu (11 AscendingGens, 14 inherited) and
every technique at its last evolution stage plus the breakthrough and a tribulation, into `run/shots/tour-*.png` with
an index of the commands to see each one live. `/showroom profile apply new|early|mid|late|end|complete` sets the test
player to any stage (`complete`: every collectible owned and maxed).

**Techniques:** all 43 enchants that proc have a technique with icon and core assets (section 14 lists the 26 generated
in the QA pass). The 9 always-on enchants never proc and have none.

## 1. Conventions

| Topic | Rule |
|---|---|
| Minecraft version | Java 1.21.11 (pack format 75); Paper server. Keep the pack working from format 32 (overlays already handle 32–45 and 64–75). |
| Namespace | `ascending` for all new art: `resourcepack/pack/assets/ascending/...`. Don't put new art in `abyssal`. |
| Delivering an item asset | Put `assets/ascending/items/<path>.json` (item model definition) + `models/item/<path>.json` + `textures/item/<path>.png`, then set `model: "ascending:<path>"` for the ID in `assets.yml`. The plugin sets the `item_model` component; the placeholder material stays as the base item (it decides vanilla behaviour, not looks). |
| Legacy clients | The plugin also writes `custom_model_data` floats from the model key (`CustomModels.legacyId`: Java `String.hashCode` mapped into 1,000,000–8,999,999). Only the inherited `legacy/` overlay uses them; new art doesn't need to. |
| Item textures | PNG, RGBA, transparent background, square. 16×16 reads as vanilla; up to 64×64 is fine for icons (shown at 16 GUI px; 64 is 1:1 at GUI scale 4). Animated textures: `.png.mcmeta` with `animation`. |
| 3D models / display entities | Blockbench "Java Block/Item" JSON. Display entities (`ItemDisplay`) render the item model; the plugin scales/rotates them with `Transformation` and client interpolation, so model the asset at a natural 1-block size, centred on the model origin, facing +Z (north = −Z). Keep each under ~1,000 elements. Attachment points are listed per asset. |
| Font glyphs (GUI backgrounds, bars, inline icons) | Bitmap providers in a font of namespace `ascending` (suggested `ascending:ui`). Register the glyph in `assets.yml` under `glyphs:` with `font`, `char` (hex code point, private use area U+E000–U+F7FF), `width` and `top` (GUI px). The font must also contain the **space provider**: U+F801–U+F808 advance −1, −2, −4 … −128 px; U+F811–U+F818 advance +1 … +128 px (the plugin builds offsets from these). |
| Menu backgrounds | One glyph per menu, drawn in the chest title. Size **176 GUI px wide × (114 + 18 × rows) tall** (6 rows = 222). In the font: `"height": <that height>`, `"ascent": 13` (the title baseline is 13 px below the menu top, so ascent 13 puts the glyph's top on the menu's top edge). The glyph is opaque art covering the vanilla chest texture; leave the 3-px rounded corners transparent like vanilla. Higher resolution is allowed (e.g. 352×444 texture with height 222), sampled nearest-neighbour. |
| Menu geometry (GUI px, from the menu's top-left) | Slot `(row r, column c)` item area: x `8 + 18c`, y `18 + 18r`, 16×16 (the visible socket incl. border is x `7 + 18c`, y `17 + 18r`, 18×18). Chest area ends at y `17 + 18·rows`. The game's grey "Inventory" label is drawn at x 8, y `18·rows + 20` (dark grey `#404040`: keep a light area behind it). Player inventory sockets start at y `18·rows + 30`, hotbar at `18·rows + 88`. |
| Menu layouts | Every AscendingGens menu's element positions are in `src/main/resources/layouts.yml` (menu id → element → slot or slot list). A redesign moves elements there; gameplay code refers to elements by name. Menu ids: `cultivation`, `runes`, `rune_family` (more as systems land). Background glyph per menu: `gui.<menu id>.background`. |
| Glyph overlays (bars etc.) | A glyph whose top must sit at menu y = `top` uses `"ascent": 13 − top` (may be negative). Horizontal placement is done by the plugin with the space glyphs. |
| Text | Body text stays the vanilla font. Display/heading fonts may be added as `ascending:<name>` glyph fonts. |
| Placeholders | Vanilla materials named in `assets.yml`. When the resource pack is off (or a player declines it) every interface still works with placeholders. |

## 2. Cultivation realms

Nine major realms (`src/main/resources/realms.yml`). Emblems appear as menu icons (16 GUI px), in chat hovers and are
held by the breakthrough animation's seal. They should grow visibly more precious with each realm (realm colours in
`ART_DIRECTION.md`).

| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `realm.emblem.mortal` | Emblem of realm 1, Mortal (stone, humble start) | item icon 32–64 px, transparent | WHEAT_SEEDS | delivered |
| `realm.emblem.qi_awakening` | Realm 2, Qi Awakening (pale jade) | item icon | EMERALD | delivered |
| `realm.emblem.foundation_establishment` | Realm 3, Foundation Establishment (jade) | item icon | POLISHED_DEEPSLATE | delivered |
| `realm.emblem.core_formation` | Realm 4, Core Formation (gold) | item icon | GOLD_INGOT | delivered |
| `realm.emblem.nascent_soul` | Realm 5, Nascent Soul (pale gold) | item icon | ECHO_SHARD | delivered |
| `realm.emblem.spirit_ascension` | Realm 6, Spirit Ascension (lilac) | item icon | PHANTOM_MEMBRANE | delivered |
| `realm.emblem.immortal` | Realm 7, Immortal (celestial purple) | item icon | TOTEM_OF_UNDYING | delivered |
| `realm.emblem.celestial_sovereign` | Realm 8, Celestial Sovereign (violet and gold) | item icon | NETHER_STAR | delivered |
| `realm.emblem.divinity` | Realm 9, Divinity (white-gold, endless ranks) | item icon; may be animated | BEACON | delivered |
| `realm.emblem.locked` | A realm not reached yet (shown instead of its emblem) | item icon | GRAY_DYE | delivered |

### Interface: Cultivation (`/realm`, also `/cultivation`)

Purpose: see your realm and stage at a glance, how far the next stage is, and the whole ladder ahead with what each
realm unlocks. 6 rows. Code: `com.ascendinggens.realm.bukkit.CultivationMenu`.

| Slot(s) | Content | Asset ID |
|---|---|---|
| 4 | Current realm: name, stage, prestige, what it unlocked | `realm.emblem.<key>` |
| 18–26 | The ladder, Mortal (18) → Divinity (26); reached realms show their emblem, the rest the locked icon | `realm.emblem.<key>` / `realm.emblem.locked` |
| 9–17 | Path markers above the ladder: reached up to the current realm, locked beyond | `ui.cultivation.path.reached` / `ui.cultivation.path.locked` |
| 29, 30, 32, 33 | The four stages of the current realm (Early, Middle, Late, Peak) | `ui.cultivation.stage.reached` / `.current` / `.locked` |
| 31 | Progress to the next stage (percent, prestige needed) | `ui.cultivation.progress` |
| 45 | Back to the main menu | `ui.common.back` |
| 49 | Close | `ui.common.close` |
| 53 | How cultivation works | `ui.common.info` |
| all others | Filler (hidden when a background glyph is delivered) | `ui.common.filler` |

Background glyph (optional, recommended): 176×222, slot geometry as in §1; make the ladder row read as an ascending
path and give slot 4 a prominent frame.

| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `ui.cultivation.stage.reached` | A completed stage of the current realm | item icon | LIME_STAINED_GLASS_PANE | delivered |
| `ui.cultivation.stage.current` | The stage the player is in | item icon (may be animated) | YELLOW_STAINED_GLASS_PANE | delivered |
| `ui.cultivation.stage.locked` | A stage not reached yet | item icon | GRAY_STAINED_GLASS_PANE | delivered |
| `ui.cultivation.progress` | Progress to the next stage | item icon | EXPERIENCE_BOTTLE | delivered |
| `ui.cultivation.path.reached` | Lit path marker above a reached realm | item icon | GOLD_NUGGET | delivered |
| `ui.cultivation.path.locked` | Unlit path marker | item icon | IRON_NUGGET | delivered |
| `gui.cultivation.background` | Background of the Cultivation menu | glyph 176×222, ascent 13, height 222 | none (plain chest + fillers) | not delivered |

## 3. Shared interface parts

| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `ui.common.filler` | Empty slot filler in menus without a background glyph | item icon (usually fully transparent once a background exists) | BLACK_STAINED_GLASS_PANE | placeholder |
| `ui.common.close` | Close button | item icon | BARRIER | delivered |
| `ui.common.back` | Back / previous menu | item icon | ARROW | delivered |
| `ui.common.previous` | Previous page of a paged menu (also milestone tracks, slot 17; next at 35) | item icon | SPECTRAL_ARROW | delivered |
| `ui.common.next` | Next page of a paged menu | item icon | TIPPED_ARROW | delivered |
| `ui.common.info` | Help / how this works | item icon | BOOK | delivered |

## 4. Animations

Animations are choreographed in code (`com.ascendinggens.fx`: anticipation → manifestation → impact → aftermath) and
use display entities whose look comes from these assets. Timings, paths and scales are fixed by the code; the art
must fit the sizes given.

### Heavenly Tribulation (entering Foundation Establishment or higher) — `com.ascendinggens.tribulation.Tribulations`

Anticipation 2.5 s: a dark vortex gathers 14 blocks up. Manifestation: 2–8 waves (16 ticks apart) of lightning
(vanilla lightning effect + particle bolts) closing in, the last on the cultivator. Impact 0.4 s: heavenly beam, flash,
the formation seal expands. Aftermath 2 s. Previews: `/showroom tribulation play <realm>`.

### Breakthrough (entering a new realm) — `com.ascendinggens.realm.bukkit.BreakthroughFx`

Total 4.5 s. Anticipation 1.5 s: qi motes spiral in around the player. Manifestation 1.5 s: the seal rises from the
ground under the player and turns; a pillar of light grows upward. Impact 0.25 s: flash, burst, sound. Aftermath
1.25 s: the pillar thins and fades, the seal sinks; everything is removed.

| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `fx.breakthrough.pillar` | Pillar of heavenly light (block display, scaled to 0.6 × 6 × 0.6 blocks, centred on the player) | block/item model, translucent, unlit (full brightness); ideally a soft vertical beam texture | WHITE_STAINED_GLASS | delivered |
| `fx.tribulation.formation` | Heavenly Tribulation: the formation seal that locks under the cultivator at the heavenly beam (item display lying flat, scaled 0 → 5 blocks while it turns half a circle, then fades). A circular formation with transparency; emissive | flat item model | ENCHANTING_TABLE | delivered |
| `fx.breakthrough.seal` | The formation seal under the player (block display, scaled to 3 × 0.05 × 3 blocks, rotating about Y) | flat model or a block whose top face is a circular formation texture with transparency | GOLD_BLOCK | delivered |

## 5. Spiritual techniques

A technique is the identity and animation of an enchant's mechanic (`techniques.yml`; code
`com.ascendinggens.technique`). Its **icon** is its enchant's flat 16x16 shop icon (`abyssal:ench_<enchant>`, one picture for
`/enchants` and `/techniques`; `art/ui/enchant_icons.py`, rules in UI_DESIGN_STANDARDS section 9). It also needs the **models** its choreography
moves. Choreographies, timings and scales are fixed in code (`technique/bukkit/fx/*Fx.java`); art must fit the sizes
below. All animation entities are full-bright display entities, visible only to nearby players, removed at the end.
Preview any of them: `/showroom technique play <id>` (7 blocks ahead) or `/showroom technique all`.

| ID | Purpose | Format / size | Placeholder | Status |
|---|---|---|---|---|
| `technique.qi_gathering.icon` | Qi Gathering icon (frequent small proc: jade qi drawn into the cultivator) | item icon | LIME_DYE | delivered |
| `technique.thunder_palm.icon` | Thunder Palm icon (blast) | item icon | LIGHTNING_ROD | delivered |
| `technique.thunder_palm.palm` | The spirit palm that charges above the block and slams down | item model, flat (shown lying face-down), origin at the palm centre, scaled 0 → 1.4 → 1.8 blocks; glowing gold/white with electric detail; emissive | GLOWSTONE_DUST | delivered |
| `technique.wind_slash.icon` | Wind Slash icon (layer) | item icon | FEATHER | delivered |
| `technique.wind_slash.blade` | The crescent wind blade that sweeps across the layer | item model, a crescent ~3 blocks wide at scale 3.2; cutting edge towards +Z, flat side up; translucent pale jade/white | IRON_SWORD | delivered |
| `technique.golden_lotus.icon` | Golden Lotus icon (jackpot) | item icon | SUNFLOWER | delivered |
| `technique.golden_lotus.petal` | One of eight lotus petals (block display: a plate 0.55 × 1.3 × 0.06 blocks, hinged at its base) | block model or block texture used on all faces; gold, petal-shaped alpha if possible | GOLD_BLOCK | delivered |
| `technique.golden_lotus.core` | The radiant seed/core at the lotus centre (billboard, scale up to 1.5) | item icon/model, bright gold-white, emissive | GLOWSTONE | delivered |
| `technique.dragons_descent.icon` | Dragon's Descent icon (ultimate) | item icon | DRAGON_HEAD | delivered |
| `technique.dragons_descent.head` | The spirit dragon's head | item model, about 1.6 blocks at scale 1; origin at the skull centre, snout towards +Z; jade with gold horns; emissive eyes. Animated textures welcome | DRAGON_HEAD | delivered |
| `technique.dragons_descent.body` | A body segment (5–14 of them, scaled 1.25 → 0.5 head to tail) | item model about 1 block; front towards +Z, overlapping neighbours by ~30%; serpentine scales | EMERALD_BLOCK | delivered |
| `technique.dragons_descent.tail` | The tail tip | item model, front towards +Z, a fin or flame tip | EMERALD | delivered |
| `technique.dragons_descent.limb` | A body segment with a clawed leg (used for two segments: fore and hind legs) | item model like the body segment, front towards +Z | EMERALD_BLOCK | delivered |

Choreography summaries (ticks, 20 = 1 s):

| Technique | Trigger (enchant) | Stages (A / M / I / Af) | What moves |
|---|---|---|---|
| Qi Gathering | `token_greed` (PROC_BONUS) | 0 / 10 / 1 / 3 | particles only: 2–5 motes curve from the block into the caster's chest |
| Thunder Palm | `explosive` (EXPLOSION) | 8 / 4 / 4 / 10 | palm grows 2.6 blocks above, slams onto the block; spark sphere of the blast radius, 2–6 lightning arcs |
| Wind Slash | `shockwave` (LAYER) | 5 / 7 / 2 / 8 | blade glides 12 blocks along the caster's facing (2 behind the block to 10 past), crescent particle trail 9 blocks wide |
| Golden Lotus | `jackpot` (JACKPOT) | 16 / 22 / 4 / 28 | 8 petals rise closed (8°), bloom open (62°), close and sink; core rises, flares at the jackpot |
| Dragon's Descent | `abyssal_surge` (CHARGE ultimate) | 30 / 60 / 6 / 34 | cloud vortex 16 above; dragon spirals down 1.25 turns (radius 9 → 3, height 16 → 6), dives onto the block at IMPACT, then climbs away 22 blocks and shrinks out. Segments teleport-interpolate every 2 ticks along the path; 14 / 9 / 5 segments by quality |

## 6. Spiritual Runes

`runes.yml`, code `com.ascendinggens.rune`. 6 families × 8 rarities = 48 rune icons, plus the menus. Rarer runes must
look progressively more precious (Common → Primordial). Discoveries of Legendary+ play `RuneDiscoveryFx`: the rune's
item model rises 1.4 blocks in front of the player, turns 1.5 times and scales to 1.1–1.55 blocks, inside 1–4 rings of
the rarity colour (asset: the rune's own icon/model; a 3D model is welcome).

Menus (layouts.yml): **runes** (6 rows: info, families[6], luck/bulk/speed/mastery upgrades, roll, roll-all, auto,
back, close) and **rune_family** (4 rows: rarities[8], back, close). Previews: `/showroom rune menu`,
`/showroom rune discover <rarity> <family>`, `/showroom rune rolls [n]`.

| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `rune.qi.common` | Common Qi Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | WHITE_DYE | delivered |
| `rune.qi.uncommon` | Uncommon Qi Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | LIME_DYE | delivered |
| `rune.qi.rare` | Rare Qi Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | LIGHT_BLUE_DYE | delivered |
| `rune.qi.epic` | Epic Qi Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | PURPLE_DYE | delivered |
| `rune.qi.legendary` | Legendary Qi Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | YELLOW_DYE | delivered |
| `rune.qi.mythic` | Mythic Qi Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | RED_DYE | delivered |
| `rune.qi.divine` | Divine Qi Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | GLOWSTONE_DUST | delivered |
| `rune.qi.primordial` | Primordial Qi Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | MAGENTA_DYE | delivered |
| `rune.earth.common` | Common Earth Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | WHITE_DYE | delivered |
| `rune.earth.uncommon` | Uncommon Earth Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | LIME_DYE | delivered |
| `rune.earth.rare` | Rare Earth Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | LIGHT_BLUE_DYE | delivered |
| `rune.earth.epic` | Epic Earth Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | PURPLE_DYE | delivered |
| `rune.earth.legendary` | Legendary Earth Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | YELLOW_DYE | delivered |
| `rune.earth.mythic` | Mythic Earth Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | RED_DYE | delivered |
| `rune.earth.divine` | Divine Earth Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | GLOWSTONE_DUST | delivered |
| `rune.earth.primordial` | Primordial Earth Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | MAGENTA_DYE | delivered |
| `rune.life.common` | Common Life Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | WHITE_DYE | delivered |
| `rune.life.uncommon` | Uncommon Life Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | LIME_DYE | delivered |
| `rune.life.rare` | Rare Life Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | LIGHT_BLUE_DYE | delivered |
| `rune.life.epic` | Epic Life Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | PURPLE_DYE | delivered |
| `rune.life.legendary` | Legendary Life Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | YELLOW_DYE | delivered |
| `rune.life.mythic` | Mythic Life Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | RED_DYE | delivered |
| `rune.life.divine` | Divine Life Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | GLOWSTONE_DUST | delivered |
| `rune.life.primordial` | Primordial Life Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | MAGENTA_DYE | delivered |
| `rune.fortune.common` | Common Fortune Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | WHITE_DYE | delivered |
| `rune.fortune.uncommon` | Uncommon Fortune Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | LIME_DYE | delivered |
| `rune.fortune.rare` | Rare Fortune Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | LIGHT_BLUE_DYE | delivered |
| `rune.fortune.epic` | Epic Fortune Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | PURPLE_DYE | delivered |
| `rune.fortune.legendary` | Legendary Fortune Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | YELLOW_DYE | delivered |
| `rune.fortune.mythic` | Mythic Fortune Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | RED_DYE | delivered |
| `rune.fortune.divine` | Divine Fortune Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | GLOWSTONE_DUST | delivered |
| `rune.fortune.primordial` | Primordial Fortune Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | MAGENTA_DYE | delivered |
| `rune.spirit.common` | Common Spirit Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | WHITE_DYE | delivered |
| `rune.spirit.uncommon` | Uncommon Spirit Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | LIME_DYE | delivered |
| `rune.spirit.rare` | Rare Spirit Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | LIGHT_BLUE_DYE | delivered |
| `rune.spirit.epic` | Epic Spirit Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | PURPLE_DYE | delivered |
| `rune.spirit.legendary` | Legendary Spirit Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | YELLOW_DYE | delivered |
| `rune.spirit.mythic` | Mythic Spirit Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | RED_DYE | delivered |
| `rune.spirit.divine` | Divine Spirit Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | GLOWSTONE_DUST | delivered |
| `rune.spirit.primordial` | Primordial Spirit Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | MAGENTA_DYE | delivered |
| `rune.celestial.common` | Common Celestial Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | WHITE_DYE | delivered |
| `rune.celestial.uncommon` | Uncommon Celestial Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | LIME_DYE | delivered |
| `rune.celestial.rare` | Rare Celestial Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | LIGHT_BLUE_DYE | delivered |
| `rune.celestial.epic` | Epic Celestial Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | PURPLE_DYE | delivered |
| `rune.celestial.legendary` | Legendary Celestial Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | YELLOW_DYE | delivered |
| `rune.celestial.mythic` | Mythic Celestial Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | RED_DYE | delivered |
| `rune.celestial.divine` | Divine Celestial Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | GLOWSTONE_DUST | delivered |
| `rune.celestial.primordial` | Primordial Celestial Rune | item icon; rarity must read at a glance (frame/glow), family by symbol/colour | MAGENTA_DYE | delivered |
| `ui.runes.info` | Runes overview (stored rolls, energy, luck, pity) | item icon | ENCHANTED_BOOK | delivered |
| `ui.runes.locked` | A sealed family / runes not unlocked | item icon | BARRIER | delivered |
| `ui.runes.undiscovered` | A rune not found yet ("???") | item icon | GRAY_DYE | delivered |
| `ui.runes.roll` | Roll once | item icon | AMETHYST_SHARD | delivered |
| `ui.runes.roll_all` | Roll every stored roll | item icon | AMETHYST_CLUSTER | delivered |
| `ui.runes.auto_on` | Auto roll on | item icon | LIME_CANDLE | delivered |
| `ui.runes.auto_off` | Auto roll off | item icon | GRAY_CANDLE | delivered |
| `ui.runes.upgrade.luck` | Rune Luck upgrade | item icon | RABBIT_FOOT | delivered |
| `ui.runes.upgrade.bulk` | Rune Bulk upgrade | item icon | BUNDLE | delivered |
| `ui.runes.upgrade.speed` | Rune Speed upgrade | item icon | SUGAR | delivered |
| `ui.runes.upgrade.mastery` | Rune Mastery upgrade | item icon | NETHER_STAR | delivered |
| `gui.runes.background` | Runes menu background (5 rows) | glyph 176×204 | none | not wanted: the owner chose the plain chest (2026-12-15) |
| `gui.rune_family.background` | Rune family collection background (4 rows) | glyph 176×186 | none | not delivered |

## 7. Dao Mastery

`dao.yml`, code `com.ascendinggens.dao`. Menu **dao** (layouts.yml: info, daos[6], back, close). Previews:
`/showroom interface dao`, `/showroom dao set <dao> <level>`.

| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `dao.earth` | Dao of Earth (mining → Tokens) | item icon; one symbol per Dao, mastery shown by glint at level 50+ | COARSE_DIRT | delivered |
| `dao.life` | Dao of Life (farming → XP) | item icon; one symbol per Dao, mastery shown by glint at level 50+ | OAK_SAPLING | delivered |
| `dao.fortune` | Dao of Fortune (selling → Money) | item icon; one symbol per Dao, mastery shown by glint at level 50+ | GOLD_NUGGET | delivered |
| `dao.fate` | Dao of Fate (rune rolls → rune luck) | item icon; one symbol per Dao, mastery shown by glint at level 50+ | ENDER_EYE | delivered |
| `dao.creation` | Dao of Creation (generator upgrades → generator drop value) | item icon; one symbol per Dao, mastery shown by glint at level 50+ | CRAFTER | delivered |
| `dao.destruction` | Dao of Destruction (enchant procs → proc chance) | item icon; one symbol per Dao, mastery shown by glint at level 50+ | TNT | delivered |
| `ui.dao.info` | Dao Mastery overview | item icon | KNOWLEDGE_BOOK | delivered |
| `ui.dao.locked` | Dao not unlocked yet | item icon | BARRIER | delivered |
| `gui.dao.background` | Dao Mastery menu background (4 rows) | glyph 176×186 | none | not delivered |

## 8. Techniques with new mechanics (data-driven animations)

Twelve techniques run on new enchant mechanics (`AscendMechanics`; enchants.yml v26) and are animated by
**`src/main/resources/fx-sequences.yml`**: stage lengths, sounds, particle geometry (ring, sphere, line, spiral,
burst), display models from these asset IDs and their moves are all data. The visual workflow can retime, recolour,
re-sound or re-model any of them there without code (`/showroom technique play <id>` to check).

| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `technique.phantom_step.icon` | Phantom Step icon | item icon | FEATHER | delivered |
| `technique.spirit_touch.icon` | Spirit Touch icon | item icon | LILY_OF_THE_VALLEY | delivered |
| `technique.moon_tide.icon` | Moon Tide icon | item icon | HEART_OF_THE_SEA | delivered |
| `technique.spirit_wolves.icon` | Spirit Wolves icon | item icon | BONE | delivered |
| `technique.spirit_wolves.wolf` | spirit wolf (item display, ~1.4 blocks at scale 1.4, facing +Z), runs from behind-left to the target | item model | WOLF_ARMOR | delivered |
| `technique.heavenly_storm.icon` | Heavenly Storm icon | item icon | TRIDENT | delivered |
| `technique.eternal_blossom.icon` | Eternal Blossom icon | item icon | PINK_PETALS | delivered |
| `technique.eternal_blossom.flower` | blossom that grows to 1.8 blocks over 16 ticks, then shrinks; may be animated | item model | PINK_TULIP | delivered |
| `technique.jade_fortune.icon` | Jade Fortune icon | item icon | EMERALD | delivered |
| `technique.jade_fortune.jade` | jade gem that rises and spins (billboard) | item model | EMERALD | delivered |
| `technique.phoenix_rebirth.icon` | Phoenix Rebirth icon | item icon | BLAZE_ROD | delivered |
| `technique.phoenix_rebirth.phoenix` | phoenix (billboard), rises 3 blocks scaling to 2.4, flames | item model | BLAZE_POWDER | delivered |
| `technique.sword_formation.icon` | Sword Formation icon | item icon | IRON_SWORD | delivered |
| `technique.sword_formation.sword` | one sword of the formation, spins 540° at 4 blocks up then plunges; a ring of many swords is welcome in one model | item model | IRON_SWORD | delivered |
| `technique.heavens_judgment.icon` | Heavens Judgment icon | item icon | LIGHTNING_ROD | delivered |
| `technique.heavens_judgment.seal` | heaven seal 9 blocks above (billboard, scale 3) from which judgment strikes | item model | SUNFLOWER | delivered |
| `technique.void_devourer.icon` | Void Devourer icon | item icon | ENDER_EYE | delivered |
| `technique.void_devourer.core` | the void core (billboard, scale 1.8), dark with a purple rim | item model | ENDER_EYE | delivered |
| `technique.creation_destruction.icon` | Creation Destruction icon | item icon | END_CRYSTAL | delivered |
| `technique.creation_destruction.taiji` | yin-yang disc (scale 2, spins 720°) | item model | QUARTZ_BLOCK | delivered |

## 9. Generator Mutations

`mutations.yml`, code `com.ascendinggens.mutation`. Golden → Spiritbound → Celestial → Corrupted (unstable) →
Voidborn → Immortal → Primordial. **Generator appearance today:** the generator block is the tier's vanilla block
(generators.yml); a mutated stack shows a coloured dust aura (the mutation colour) every production cycle and a
"<Name> Mutation" line under its hologram. **Wanted from the visual workflow:** per-mutation looks for mutated
generators (e.g. an item display overlay or block-model variant keyed by `mutation.<key>`; the code can place an
`ItemDisplay` of that asset on the stack once a model exists), and the index icons. Menu **mutations**
(layouts.yml: info, mutations[7], back, close). Previews: `/showroom interface mutations`,
`/showroom mutation force <key|none>` (look at one of your generators).

| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `mutation.golden` | Golden mutation: icon in the index; the visual workflow may also give mutated generators their own appearance (see below) | item icon | GOLD_BLOCK | delivered |
| `mutation.spiritbound` | Spiritbound mutation: icon in the index; the visual workflow may also give mutated generators their own appearance (see below) | item icon | PRISMARINE | delivered |
| `mutation.celestial` | Celestial mutation: icon in the index; the visual workflow may also give mutated generators their own appearance (see below) | item icon | AMETHYST_BLOCK | delivered |
| `mutation.corrupted` | Corrupted mutation: icon in the index; the visual workflow may also give mutated generators their own appearance (see below) | item icon | CRYING_OBSIDIAN | delivered |
| `mutation.voidborn` | Voidborn mutation: icon in the index; the visual workflow may also give mutated generators their own appearance (see below) | item icon | OBSIDIAN | delivered |
| `mutation.immortal` | Immortal mutation: icon in the index; the visual workflow may also give mutated generators their own appearance (see below) | item icon | BEACON | delivered |
| `mutation.primordial` | Primordial mutation: icon in the index; the visual workflow may also give mutated generators their own appearance (see below) | item icon | NETHER_STAR | delivered |
| `ui.mutations.info` | Mutations overview | item icon | SPAWNER | delivered |
| `ui.mutations.locked` | Mutations not unlocked | item icon | BARRIER | delivered |
| `ui.mutations.undiscovered` | A mutation not found yet | item icon | GRAY_DYE | delivered |
| `gui.mutations.background` | Mutations menu background (4 rows) | glyph 176×186 | none | not delivered |

## 10. Phase 3: Bloodlines, Spirit Companions, Divine Artefacts, the /ascend hub

Code `com.ascendinggens.collect` (shared CollectionSystem) — configs `bloodlines.yml`, `companions.yml`,
`artefacts.yml`, `essence.yml`. Menus (layouts.yml): **bloodlines**, **companions**, **artefacts** (info, entries[7],
back, close; artefacts also `lotus`), **hub** (one element per system). Companion followers are item displays of
`companion.<key>.s<stage>` (falling back to `companion.<key>`), scale 0.5 + 0.12 per stage, re-spawned when the
companion evolves. Previews: `/showroom interface <bloodlines|companions|artefacts|hub>`, `/showroom <id> set <key>
[level]`, `/showroom <id> all [level]`, `/showroom essence give [n]`, `/showroom profile apply end`.

| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `bloodline.azure_dragon` | Azure Dragon bloodline icon | item icon | LIGHT_BLUE_BANNER | delivered |
| `bloodline.golden_phoenix` | Golden Phoenix bloodline icon | item icon | YELLOW_BANNER | delivered |
| `bloodline.heavenly_tiger` | Heavenly Tiger bloodline icon | item icon | ORANGE_BANNER | delivered |
| `bloodline.ancient_tortoise` | Ancient Tortoise bloodline icon | item icon | GREEN_BANNER | delivered |
| `bloodline.void_serpent` | Void Serpent bloodline icon | item icon | PURPLE_BANNER | delivered |
| `bloodline.celestial_emperor` | Celestial Emperor bloodline icon | item icon | WHITE_BANNER | delivered |
| `companion.spirit_serpent` | Spirit Serpent: menu icon and the follower model when no stage model exists (item display ~0.5–1 block, floats behind the right shoulder, facing the player's direction). Add `companion.spirit_serpent.s0` … `.s4` for the evolution stages (Hatchling → Primordial) | item model | TURTLE_SCUTE | delivered |
| `companion.phoenix` | Phoenix: menu icon and the follower model when no stage model exists (item display ~0.5–1 block, floats behind the right shoulder, facing the player's direction). Add `companion.phoenix.s0` … `.s4` for the evolution stages (Hatchling → Primordial) | item model | BLAZE_POWDER | delivered |
| `companion.celestial_fox` | Celestial Fox: menu icon and the follower model when no stage model exists (item display ~0.5–1 block, floats behind the right shoulder, facing the player's direction). Add `companion.celestial_fox.s0` … `.s4` for the evolution stages (Hatchling → Primordial) | item model | SWEET_BERRIES | delivered |
| `companion.heavenly_tiger` | Heavenly Tiger: menu icon and the follower model when no stage model exists (item display ~0.5–1 block, floats behind the right shoulder, facing the player's direction). Add `companion.heavenly_tiger.s0` … `.s4` for the evolution stages (Hatchling → Primordial) | item model | ORANGE_DYE | delivered |
| `companion.ancient_tortoise` | Ancient Tortoise: menu icon and the follower model when no stage model exists (item display ~0.5–1 block, floats behind the right shoulder, facing the player's direction). Add `companion.ancient_tortoise.s0` … `.s4` for the evolution stages (Hatchling → Primordial) | item model | TURTLE_HELMET | delivered |
| `companion.jade_qilin` | Jade Qilin: menu icon and the follower model when no stage model exists (item display ~0.5–1 block, floats behind the right shoulder, facing the player's direction). Add `companion.jade_qilin.s0` … `.s4` for the evolution stages (Hatchling → Primordial) | item model | EMERALD | delivered |
| `companion.void_spirit` | Void Spirit: menu icon and the follower model when no stage model exists (item display ~0.5–1 block, floats behind the right shoulder, facing the player's direction). Add `companion.void_spirit.s0` … `.s4` for the evolution stages (Hatchling → Primordial) | item model | ENDER_PEARL | delivered |
| `artefact.celestial_hourglass` | Celestial Hourglass artefact icon | item icon | CLOCK | delivered |
| `artefact.emperors_seal` | Emperors Seal artefact icon | item icon | GOLDEN_HELMET | delivered |
| `artefact.mirror_of_souls` | Mirror Of Souls artefact icon | item icon | GLASS_PANE | delivered |
| `artefact.lotus_of_eternity` | Lotus Of Eternity artefact icon | item icon | PINK_TULIP | delivered |
| `artefact.eye_of_heaven` | Eye Of Heaven artefact icon | item icon | ENDER_EYE | delivered |
| `artefact.primordial_core` | Primordial Core artefact icon | item icon | HEART_OF_THE_SEA | delivered |
| `artefact.book_of_fate` | Book Of Fate artefact icon | item icon | WRITTEN_BOOK | delivered |
| `ui.bloodlines.info` | Bloodlines menu: info | item icon | BOOK | delivered |
| `ui.bloodlines.locked` | Bloodlines menu: locked | item icon | BARRIER | delivered |
| `ui.bloodlines.unknown` | Bloodlines menu: unknown | item icon | GRAY_DYE | delivered |
| `ui.companions.info` | Companions menu: info | item icon | BOOK | delivered |
| `ui.companions.locked` | Companions menu: locked | item icon | BARRIER | delivered |
| `ui.companions.unknown` | Companions menu: unknown | item icon | GRAY_DYE | delivered |
| `ui.artefacts.info` | Artefacts menu: info | item icon | BOOK | delivered |
| `ui.artefacts.locked` | Artefacts menu: locked | item icon | BARRIER | delivered |
| `ui.artefacts.unknown` | Artefacts menu: unknown | item icon | GRAY_DYE | delivered |
| `ui.artefacts.lotus` | Activate the Lotus of Eternity | item icon | PINK_PETALS | delivered |
| `ui.hub.cultivation` | /ascend hub: cultivation | item icon | NETHER_STAR | delivered |
| `ui.hub.techniques` | /ascend hub: techniques | item icon | ENCHANTED_BOOK | delivered |
| `ui.hub.runes` | /ascend hub: runes | item icon | AMETHYST_SHARD | delivered |
| `ui.hub.dao` | /ascend hub: dao | item icon | KNOWLEDGE_BOOK | delivered |
| `ui.hub.companions` | /ascend hub: companions | item icon | ALLAY_SPAWN_EGG | delivered |
| `ui.hub.mutations` | /ascend hub: mutations | item icon | SPAWNER | delivered |
| `ui.hub.bloodlines` | /ascend hub: bloodlines | item icon | RED_BANNER | delivered |
| `ui.hub.artefacts` | /ascend hub: artefacts | item icon | TOTEM_OF_UNDYING | delivered |
| `ui.hub.constellations` | /ascend hub: constellations | item icon | END_CRYSTAL | delivered |
| `ui.hub.locked` | /ascend hub: locked | item icon | GRAY_DYE | delivered |
| `gui.bloodlines.background` | Bloodlines menu (5 rows) | glyph 176×204 | none | not delivered |
| `gui.companions.background` | Companions menu (5 rows) | glyph 176×204 | none | not delivered |
| `gui.artefacts.background` | Artefacts menu (5 rows) | glyph 176×204 | none | not delivered |
| `gui.hub.background` | /ascend hub (5 rows) | glyph 176×204 | none | not delivered |

## 11. Heavenly Constellations

`constellations.yml`, code `com.ascendinggens.constellation`. Menu **constellations** (6 rows; layouts.yml:
`path.<key>` = five slots from star 1 at the bottom to star 5 at the top, one column per path; info, reset, back,
close). Previews: `/showroom interface constellations`, `/showroom profile apply end`.

| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `constellation.fortune` | A lit star of the Fortune path (5 per path) | item icon | GOLD_NUGGET | delivered |
| `constellation.creation` | A lit star of the Creation path (5 per path) | item icon | PRISMARINE_CRYSTALS | delivered |
| `constellation.destruction` | A lit star of the Destruction path (5 per path) | item icon | FIRE_CHARGE | delivered |
| `constellation.fate` | A lit star of the Fate path (5 per path) | item icon | ENDER_EYE | delivered |
| `constellation.spirit` | A lit star of the Spirit path (5 per path) | item icon | AMETHYST_SHARD | delivered |
| `constellation.eternity` | A lit star of the Eternity path (5 per path) | item icon | SLIME_BALL | delivered |
| `constellation.divinity` | A lit star of the Divinity path (5 per path) | item icon | NETHER_STAR | delivered |
| `ui.constellations.info` | Overview: star points, bonuses | item icon | ENCHANTED_BOOK | delivered |
| `ui.constellations.locked` | Not unlocked | item icon | BARRIER | delivered |
| `ui.constellations.next` | The next star you can light | item icon | LIGHT_GRAY_STAINED_GLASS_PANE | delivered |
| `constellation.fortune.unlit` | A star of the Fortune path that can't be lit yet (rim in the path's colour) | item icon | GRAY_STAINED_GLASS_PANE | delivered |
| `constellation.creation.unlit` | A star of the Creation path that can't be lit yet (rim in the path's colour) | item icon | GRAY_STAINED_GLASS_PANE | delivered |
| `constellation.destruction.unlit` | A star of the Destruction path that can't be lit yet (rim in the path's colour) | item icon | GRAY_STAINED_GLASS_PANE | delivered |
| `constellation.fate.unlit` | A star of the Fate path that can't be lit yet (rim in the path's colour) | item icon | GRAY_STAINED_GLASS_PANE | delivered |
| `constellation.spirit.unlit` | A star of the Spirit path that can't be lit yet (rim in the path's colour) | item icon | GRAY_STAINED_GLASS_PANE | delivered |
| `constellation.eternity.unlit` | A star of the Eternity path that can't be lit yet (rim in the path's colour) | item icon | GRAY_STAINED_GLASS_PANE | delivered |
| `constellation.divinity.unlit` | A star of the Divinity path that can't be lit yet (rim in the path's colour) | item icon | GRAY_STAINED_GLASS_PANE | delivered |
| `ui.constellations.reset` | Reset every star (hourly) | item icon | CLOCK | delivered |
| `gui.constellations.background` | Constellation star tree (6 rows: seven columns of five stars rising upward) | glyph 176×222 | none | not wanted: the owner chose the plain chest (2026-12-15) |

## 12. Evolving techniques

Techniques evolve with mastery (activations per player; `techniques.yml` `mastery-stages: [100, 1000, 10000]`):
stage I–IV (0–3). Every technique model looks for **`<asset>.s<stage>`** first (e.g.
`technique.dragons_descent.head.s3` for the primordial dragon) and falls back to the base asset; register the stage
variants in assets.yml when they exist. Data-driven sequences scale their models +15% per stage (`stage-scale` per
cue). Dragon's Descent: spirit serpent (I) → jade dragon (II) → golden celestial dragon (III) → primordial dragon
(IV): +2 segments and +20% size per stage, trail jade → bright jade → gold → primordial pink.
Preview: `/showroom technique play <id> [radius] [stage 0-3]`, `/showroom interface techniques`.

| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `ui.techniques.info` | Technique mastery overview | item icon | ENCHANTED_BOOK | delivered |
| `gui.techniques.background` | Technique mastery menu (6 rows, 36 techniques per page, previous 45, back 48, close 49, next 53) | glyph 176×222 | none | not delivered |

## 13. Collection Log

`collection.yml`, code `collect/bukkit/CollectionLog`. Menu **collection** (layouts.yml: score, categories[6],
milestones[7], back, close). Preview: `/showroom interface collection`.

| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `ui.collection.score` | Collection score | item icon | NETHER_STAR | delivered |
| `ui.collection.runes` | Category: runes | item icon | AMETHYST_SHARD | delivered |
| `ui.collection.mutations` | Category: mutations | item icon | SPAWNER | delivered |
| `ui.collection.companions` | Category: companions | item icon | ALLAY_SPAWN_EGG | delivered |
| `ui.collection.bloodlines` | Category: bloodlines | item icon | RED_BANNER | delivered |
| `ui.collection.artefacts` | Category: artefacts | item icon | TOTEM_OF_UNDYING | delivered |
| `ui.collection.evolved_techniques` | Category: evolved techniques | item icon | ENCHANTED_BOOK | delivered |
| `ui.collection.claimed` | Milestone claimed | item icon | LIME_DYE | delivered |
| `ui.collection.ready` | Milestone ready to claim | item icon | CHEST | delivered |
| `ui.collection.locked` | Milestone not reached | item icon | GRAY_DYE | delivered |
| `ui.hub.collection` | /ascend hub: collection log | item icon | BOOKSHELF | delivered |
| `ui.hub.mastery` | /ascend hub: technique mastery | item icon | EXPERIENCE_BOTTLE | delivered |
| `gui.collection.background` | Collection Log menu (5 rows) | glyph 176×204 | none | not delivered |

## 14. Techniques for every enchant that procs (QA pass)

26 more techniques, one per enchant that procs and had no animation, each a data-driven sequence in
`fx-sequences.yml` generated from a per-mechanic template (rise, aura, chain, echo, line, bond, pulse, ultimate,
jackpot, splash, spiral, ring). Each has an icon and one core model; the sequences are starting points for the visual
redesign (timings, colours, particles and sounds are all in the YAML). Preview: `/showroom technique play <id>` or
`py dev\devenv.py tour`. Always-on enchants (Momentum, Green Thumb, Demolition, Bountiful, Lure, Lucky Catch, Rune
Attunement, Still Water) never proc, so they have no technique.

| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `technique.wisdom_sprout.icon` | Prospector icon (/techniques) | item icon | AMETHYST_SHARD | delivered |
| `technique.wisdom_sprout.core` | Prospector: rises and spins above the strike (billboard) | item model | AMETHYST_SHARD | delivered |
| `technique.pickaxe_common_keys.icon` | Key Finder icon (/techniques) | item icon | TRIPWIRE_HOOK | delivered |
| `technique.pickaxe_common_keys.core` | Key Finder: rises and spins above the strike (billboard) | item model | TRIPWIRE_HOOK | delivered |
| `technique.credit_finder.icon` | Credit Finder icon (/techniques) | item icon | AMETHYST_SHARD | delivered |
| `technique.credit_finder.core` | Credit Finder: rises and spins above the strike (billboard) | item model | AMETHYST_SHARD | delivered |
| `technique.overcharge.icon` | Overcharge icon (/techniques) | item icon | GLOWSTONE_DUST | delivered |
| `technique.overcharge.core` | Overcharge: aura model (not used: particles only) | item model | GLOWSTONE | delivered |
| `technique.chain_reaction.icon` | Chain Reaction icon (/techniques) | item icon | TNT_MINECART | delivered |
| `technique.chain_reaction.core` | Chain Reaction: shown at the last blast of the chain | item model | TNT | delivered |
| `technique.echo.icon` | Echo icon (/techniques) | item icon | ECHO_SHARD | delivered |
| `technique.echo.core` | Echo: echo shard shown with the second ring | item model | ECHO_SHARD | delivered |
| `technique.treasure_hunter.icon` | Treasure Hunter icon (/techniques) | item icon | CHEST | delivered |
| `technique.treasure_hunter.core` | Treasure Hunter: rises and spins above the strike (billboard) | item model | CHEST | delivered |
| `technique.token_seedling.icon` | Token Seedling icon (/techniques) | item icon | AMETHYST_SHARD | delivered |
| `technique.token_seedling.core` | Token Seedling: rises and spins above the strike (billboard) | item model | AMETHYST_SHARD | delivered |
| `technique.sweep.icon` | Sweep icon (/techniques) | item icon | STICKY_PISTON | delivered |
| `technique.sweep.core` | Sweep: blade along the line you face (fixed, ~1.2 blocks) | item model | WHITE_STAINED_GLASS_PANE | delivered |
| `technique.hoe_common_keys.icon` | Spirit Bond icon (/techniques) | item icon | LEAD | delivered |
| `technique.hoe_common_keys.core` | Spirit Bond: bond charm that rises and spins (billboard) | item model | LEAD | delivered |
| `technique.fertilizer.icon` | Fertilizer icon (/techniques) | item icon | GLOWSTONE_DUST | delivered |
| `technique.fertilizer.core` | Fertilizer: aura model (not used: particles only) | item model | GLOWSTONE | delivered |
| `technique.credit_seed.icon` | Verdant Pulse icon (/techniques) | item icon | MOSS_BLOCK | delivered |
| `technique.credit_seed.core` | Verdant Pulse: small block at the strike while the pulse rings spread | item model | MOSS_BLOCK | delivered |
| `technique.harvest_moon.icon` | Blood Moon icon (/techniques) | item icon | END_CRYSTAL | delivered |
| `technique.harvest_moon.core` | Blood Moon: ultimate sigil that rises to 3 blocks and grows to x2.2, spinning (billboard) | item model | END_CRYSTAL | delivered |
| `technique.golden_harvest.icon` | Golden Harvest icon (/techniques) | item icon | GOLD_BLOCK | delivered |
| `technique.golden_harvest.core` | Golden Harvest: jackpot treasure that rises and spins (fixed) | item model | GOLD_BLOCK | delivered |
| `technique.seed_pouch.icon` | Seed Pouch icon (/techniques) | item icon | CHEST | delivered |
| `technique.seed_pouch.core` | Seed Pouch: rises and spins above the strike (billboard) | item model | CHEST | delivered |
| `technique.combine_harvester.icon` | Combine Harvester icon (/techniques) | item icon | STICKY_PISTON | delivered |
| `technique.combine_harvester.core` | Combine Harvester: blade along the line you face (fixed, ~1.2 blocks) | item model | WHITE_STAINED_GLASS_PANE | delivered |
| `technique.demeters_gift.icon` | Harvest Festival icon (/techniques) | item icon | END_CRYSTAL | delivered |
| `technique.demeters_gift.core` | Harvest Festival: ultimate sigil that rises to 3 blocks and grows to x2.2, spinning (billboard) | item model | END_CRYSTAL | delivered |
| `technique.ruby_greed.icon` | Pearl Greed icon (/techniques) | item icon | AMETHYST_SHARD | delivered |
| `technique.ruby_greed.core` | Pearl Greed: rises and spins above the strike (billboard) | item model | AMETHYST_SHARD | delivered |
| `technique.double_hook.icon` | Double Hook icon (/techniques) | item icon | COD_BUCKET | delivered |
| `technique.double_hook.core` | Double Hook: fish that leaps out of the water (billboard) | item model | COD | delivered |
| `technique.credit_pearl.icon` | Spirit Catalyst icon (/techniques) | item icon | BREWING_STAND | delivered |
| `technique.credit_pearl.core` | Spirit Catalyst: catalyst core inside the spiral (billboard) | item model | DRAGON_BREATH | delivered |
| `technique.feeding_frenzy.icon` | Feeding Frenzy icon (/techniques) | item icon | GLOWSTONE_DUST | delivered |
| `technique.feeding_frenzy.core` | Feeding Frenzy: aura model (not used: particles only) | item model | GLOWSTONE | delivered |
| `technique.net_cast.icon` | Net Cast icon (/techniques) | item icon | TNT_MINECART | delivered |
| `technique.net_cast.core` | Net Cast: shown at the last blast of the chain | item model | TNT | delivered |
| `technique.sunken_chest.icon` | Sunken Chest icon (/techniques) | item icon | CHEST | delivered |
| `technique.sunken_chest.core` | Sunken Chest: rises and spins above the strike (billboard) | item model | CHEST | delivered |
| `technique.pirates_booty.icon` | Pirate's Booty icon (/techniques) | item icon | GOLD_BLOCK | delivered |
| `technique.pirates_booty.core` | Pirate's Booty: jackpot treasure that rises and spins (fixed) | item model | GOLD_BLOCK | delivered |
| `technique.siren_song.icon` | Siren's Charm icon (/techniques) | item icon | NAUTILUS_SHELL | delivered |
| `technique.siren_song.core` | Siren's Charm: charm shell inside the ring (billboard) | item model | NAUTILUS_SHELL | delivered |
| `technique.leviathans_call.icon` | Leviathan's Call icon (/techniques) | item icon | END_CRYSTAL | delivered |
| `technique.leviathans_call.core` | Leviathan's Call: ultimate sigil that rises to 3 blocks and grows to x2.2, spinning (billboard) | item model | END_CRYSTAL | delivered |

## 15. Cultivation rename (2026-12-13): inherited art that now has new names

The owner renamed everything players see from the ocean theme to the cultivation theme. Gameplay ids and model keys
were kept where art already exists, so the current pack still loads, but its pictures show the old ocean subjects.
For the visual session:

| What | New names (in order) | How the art is found | Status |
|---|---|---|---|
| Store ranks | Disciple, Adept, Elder, Sage, Saint, Emperor (ids `disciple` … `emperor`) | rank tag colours in `store.yml`; vouchers by model key `voucher_rank_<id>` / `voucher_temprank_<id>` | **new ids: no voucher models yet** (falls back to the vanilla item) |
| Currencies | Spirit Stones (◆), Qi (⛃), Spirit Pearls (◉), Soul Shards (❖), Insight (XP), Celestial Jade (✦) | symbols in `Currency.java`; icons in menus | inherited icons (coins, prisms, pearls) |
| Tool tiers (28 per tool) | Bamboo … Eternal Dao (`tools.yml`) | `ascending:tools/<theme>_<tool>`, staged per tier | **delivered: original 3D (2026-12-14)**, [TOOL_CATALOGUE.md](TOOL_CATALOGUE.md) |
| Armour sets (30) | Wanderer … Divine Ascendant (`armor.yml`) | `ascending:<family>_<tier>`, `renderer: obj3` | **delivered: original worn 3D (2026-12-14)**, [ARMOUR_CATALOGUE.md](ARMOUR_CATALOGUE.md) |
| Pets (91) and eggs (13) | `pets.yml` names | ids and models kept | inherited sea-creature models |
| Zones, enchants, perks, generators | see their config files | ids and models kept | inherited art |

Recommended: give the new rank vouchers models first (they show no custom art now), then redraw tools, armour and
pets under their new names; rename model keys only together with the code that asks for them.

## 16. Equipment in 3D (2026-12-14)

Armour and tools are delivered as original 3D (pipeline: [ARMOUR_RENDERING.md](ARMOUR_RENDERING.md), checklists:
[ARMOUR_CATALOGUE.md](ARMOUR_CATALOGUE.md), [TOOL_CATALOGUE.md](TOOL_CATALOGUE.md)). New asset IDs:

| ID | Purpose | Kind | Placeholder | Status |
|---|---|---|---|---|
| `tool.builder.pickaxe` | /shop building pickaxe (Netherite, Efficiency XXV): look only | item model | NETHERITE_PICKAXE | delivered (`ascending:tools/builder_pickaxe`) |
| `tool.builder.axe` | /shop building axe | item model | NETHERITE_AXE | delivered (`ascending:tools/builder_axe`) |
| `tool.builder.shovel` | /shop building shovel | item model | NETHERITE_SHOVEL | delivered (`ascending:tools/builder_shovel`) |
| `tool.builder.hoe` | /shop building hoe | item model | NETHERITE_HOE | delivered (`ascending:tools/builder_hoe`) |

## 17. 3D generators (2026-12-14)

`IslandManager.updateGenModel` shows each stack's `gen.tier.<level>` model as an item display enclosing its block (the block stays for interaction) and a mutated stack's `mutation.<key>.overlay`; config `resource-pack.generator-models` (default **false** since 2026-12-15 at the owner's request: generators show as their vanilla blocks; set it to true to see the models). Built by `art/assets/generators.py`.

| ID | Purpose | Kind | Placeholder | Status |
|---|---|---|---|---|
| `gen.tier.1` | Sandstone Generator: 3D generator (tier 1) | item model (item display) | SANDSTONE | delivered |
| `gen.tier.2` | Clay Generator: 3D generator (tier 2) | item model (item display) | CLAY | delivered |
| `gen.tier.3` | Mud Generator: 3D generator (tier 3) | item model (item display) | MUD_BRICKS | delivered |
| `gen.tier.4` | Tea Leaf Generator: 3D generator (tier 4) | item model (item display) | DRIED_KELP_BLOCK | delivered |
| `gen.tier.5` | Spirit Moss Generator: 3D generator (tier 5) | item model (item display) | MOSS_BLOCK | delivered |
| `gen.tier.6` | Bamboo Generator: 3D generator (tier 6) | item model (item display) | BAMBOO_BLOCK | delivered |
| `gen.tier.7` | Willow Branch Generator: 3D generator (tier 7) | item model (item display) | STRIPPED_OAK_WOOD | delivered |
| `gen.tier.8` | Beast Bone Generator: 3D generator (tier 8) | item model (item display) | BONE_BLOCK | delivered |
| `gen.tier.9` | Pebble Generator: 3D generator (tier 9) | item model (item display) | COBBLESTONE | delivered |
| `gen.tier.10` | Carp Pond Generator: 3D generator (tier 10) | item model (item display) | CYAN_TERRACOTTA | delivered |
| `gen.tier.11` | Koi Generator: 3D generator (tier 11) | item model (item display) | ORANGE_TERRACOTTA | delivered |
| `gen.tier.12` | Turtle Generator: 3D generator (tier 12) | item model (item display) | LIME_TERRACOTTA | delivered |
| `gen.tier.13` | Pufferfish Generator: 3D generator (tier 13) | item model (item display) | YELLOW_TERRACOTTA | delivered |
| `gen.tier.14` | Salmon Generator: 3D generator (tier 14) | item model (item display) | RED_TERRACOTTA | delivered |
| `gen.tier.15` | Calligraphy Ink Generator: 3D generator (tier 15) | item model (item display) | BLACK_CONCRETE | delivered |
| `gen.tier.16` | Azure Jade Generator: 3D generator (tier 16) | item model (item display) | PRISMARINE | delivered |
| `gen.tier.17` | Azure Jade Brick Generator: 3D generator (tier 17) | item model (item display) | PRISMARINE_BRICKS | delivered |
| `gen.tier.18` | Ink Jade Generator: 3D generator (tier 18) | item model (item display) | DARK_PRISMARINE | delivered |
| `gen.tier.19` | Lapis Generator: 3D generator (tier 19) | item model (item display) | LAPIS_BLOCK | delivered |
| `gen.tier.20` | Moonstone Generator: 3D generator (tier 20) | item model (item display) | SEA_LANTERN | delivered |
| `gen.tier.21` | Glacier Generator: 3D generator (tier 21) | item model (item display) | PACKED_ICE | delivered |
| `gen.tier.22` | Blue Ice Generator: 3D generator (tier 22) | item model (item display) | BLUE_ICE | delivered |
| `gen.tier.23` | Copper Generator: 3D generator (tier 23) | item model (item display) | WAXED_COPPER_BLOCK | delivered |
| `gen.tier.24` | Exposed Copper Generator: 3D generator (tier 24) | item model (item display) | WAXED_EXPOSED_COPPER | delivered |
| `gen.tier.25` | Weathered Copper Generator: 3D generator (tier 25) | item model (item display) | WAXED_WEATHERED_COPPER | delivered |
| `gen.tier.26` | Oxidized Copper Generator: 3D generator (tier 26) | item model (item display) | WAXED_OXIDIZED_COPPER | delivered |
| `gen.tier.27` | Iron Generator: 3D generator (tier 27) | item model (item display) | IRON_BLOCK | delivered |
| `gen.tier.28` | Gold Generator: 3D generator (tier 28) | item model (item display) | GOLD_BLOCK | delivered |
| `gen.tier.29` | Redstone Generator: 3D generator (tier 29) | item model (item display) | REDSTONE_BLOCK | delivered |
| `gen.tier.30` | Quartz Generator: 3D generator (tier 30) | item model (item display) | QUARTZ_BLOCK | delivered |
| `gen.tier.31` | Pine Pavilion Generator: 3D generator (tier 31) | item model (item display) | SPRUCE_PLANKS | delivered |
| `gen.tier.32` | Elder's Study Generator: 3D generator (tier 32) | item model (item display) | DARK_OAK_PLANKS | delivered |
| `gen.tier.33` | Pill Furnace Generator: 3D generator (tier 33) | item model (item display) | POLISHED_BLACKSTONE_BRICKS | delivered |
| `gen.tier.34` | Emerald Generator: 3D generator (tier 34) | item model (item display) | EMERALD_BLOCK | delivered |
| `gen.tier.35` | Diamond Generator: 3D generator (tier 35) | item model (item display) | DIAMOND_BLOCK | delivered |
| `gen.tier.36` | Amethyst Generator: 3D generator (tier 36) | item model (item display) | AMETHYST_BLOCK | delivered |
| `gen.tier.37` | Obsidian Generator: 3D generator (tier 37) | item model (item display) | OBSIDIAN | delivered |
| `gen.tier.38` | Crying Obsidian Generator: 3D generator (tier 38) | item model (item display) | CRYING_OBSIDIAN | delivered |
| `gen.tier.39` | Netherite Generator: 3D generator (tier 39) | item model (item display) | NETHERITE_BLOCK | delivered |
| `gen.tier.40` | Gilded Generator: 3D generator (tier 40) | item model (item display) | GILDED_BLACKSTONE | delivered |
| `gen.tier.41` | Cloud Spiral Generator: 3D generator (tier 41) | item model (item display) | LIGHT_BLUE_GLAZED_TERRACOTTA | delivered |
| `gen.tier.42` | Thunder Halberd Generator: 3D generator (tier 42) | item model (item display) | CYAN_GLAZED_TERRACOTTA | delivered |
| `gen.tier.43` | Purpur Generator: 3D generator (tier 43) | item model (item display) | PURPUR_BLOCK | delivered |
| `gen.tier.44` | End Stone Generator: 3D generator (tier 44) | item model (item display) | END_STONE_BRICKS | delivered |
| `gen.tier.45` | Qi Conduit Generator: 3D generator (tier 45) | item model (item display) | BLUE_GLAZED_TERRACOTTA | delivered |
| `gen.tier.46` | Mountain Slate Generator: 3D generator (tier 46) | item model (item display) | DEEPSLATE_TILES | delivered |
| `gen.tier.47` | Sculk Generator: 3D generator (tier 47) | item model (item display) | SCULK | delivered |
| `gen.tier.48` | Sculk Catalyst Generator: 3D generator (tier 48) | item model (item display) | SCULK_CATALYST | delivered |
| `gen.tier.49` | Reinforced Generator: 3D generator (tier 49) | item model (item display) | REINFORCED_DEEPSLATE | delivered |
| `gen.tier.50` | Ochre Froglight Generator: 3D generator (tier 50) | item model (item display) | OCHRE_FROGLIGHT | delivered |
| `gen.tier.51` | Verdant Froglight Generator: 3D generator (tier 51) | item model (item display) | VERDANT_FROGLIGHT | delivered |
| `gen.tier.52` | Pearlescent Froglight Generator: 3D generator (tier 52) | item model (item display) | PEARLESCENT_FROGLIGHT | delivered |
| `gen.tier.53` | Magma Generator: 3D generator (tier 53) | item model (item display) | MAGMA_BLOCK | delivered |
| `gen.tier.54` | Shroomlight Generator: 3D generator (tier 54) | item model (item display) | SHROOMLIGHT | delivered |
| `gen.tier.55` | Crimson Generator: 3D generator (tier 55) | item model (item display) | CRIMSON_HYPHAE | delivered |
| `gen.tier.56` | Warped Generator: 3D generator (tier 56) | item model (item display) | WARPED_HYPHAE | delivered |
| `gen.tier.57` | Basalt Generator: 3D generator (tier 57) | item model (item display) | SMOOTH_BASALT | delivered |
| `gen.tier.58` | Calcite Generator: 3D generator (tier 58) | item model (item display) | CALCITE | delivered |
| `gen.tier.59` | Tuff Generator: 3D generator (tier 59) | item model (item display) | TUFF_BRICKS | delivered |
| `gen.tier.60` | Budding Amethyst Generator: 3D generator (tier 60) | item model (item display) | BUDDING_AMETHYST | delivered |
| `gen.tier.61` | Rebirth Altar Generator: 3D generator (tier 61) | item model (item display) | RESPAWN_ANCHOR | delivered |
| `gen.tier.62` | Lodestone Generator: 3D generator (tier 62) | item model (item display) | LODESTONE | delivered |
| `gen.tier.63` | Dragon's Breath Generator: 3D generator (tier 63) | item model (item display) | PURPUR_PILLAR | delivered |
| `gen.tier.64` | Sky Pillar Generator: 3D generator (tier 64) | item model (item display) | CHISELED_QUARTZ_BLOCK | delivered |
| `gen.tier.65` | Undying Generator: 3D generator (tier 65) | item model (item display) | CHISELED_DEEPSLATE | delivered |
| `gen.tier.66` | Nether Star Generator: 3D generator (tier 66) | item model (item display) | CHISELED_TUFF_BRICKS | delivered |
| `gen.tier.67` | Golden Apple Generator: 3D generator (tier 67) | item model (item display) | HONEYCOMB_BLOCK | delivered |
| `gen.tier.68` | Heavy Core Generator: 3D generator (tier 68) | item model (item display) | WAXED_CHISELED_COPPER | delivered |
| `gen.tier.69` | Creaking Generator: 3D generator (tier 69) | item model (item display) | CREAKING_HEART | delivered |
| `gen.tier.70` | Mace Generator: 3D generator (tier 70) | item model (item display) | RAW_GOLD_BLOCK | delivered |
| `gen.tier.71` | Experience Generator: 3D generator (tier 71) | item model (item display) | DEEPSLATE_EMERALD_ORE | delivered |
| `gen.tier.72` | Ancient Generator: 3D generator (tier 72) | item model (item display) | ANCIENT_DEBRIS | delivered |
| `gen.tier.73` | Dragon Egg Generator: 3D generator (tier 73) | item model (item display) | BEDROCK | delivered |
| `gen.tier.74` | Echo Generator: 3D generator (tier 74) | item model (item display) | SCULK_SHRIEKER | delivered |
| `gen.tier.75` | Dao Heart Generator: 3D generator (tier 75) | item model (item display) | BEACON | delivered |
| `mutation.golden.overlay` | Golden mutation overlay around a mutated generator | item model (item display) | GLASS | delivered |
| `mutation.spiritbound.overlay` | Spiritbound mutation overlay around a mutated generator | item model (item display) | GLASS | delivered |
| `mutation.celestial.overlay` | Celestial mutation overlay around a mutated generator | item model (item display) | GLASS | delivered |
| `mutation.corrupted.overlay` | Corrupted mutation overlay around a mutated generator | item model (item display) | GLASS | delivered |
| `mutation.voidborn.overlay` | Voidborn mutation overlay around a mutated generator | item model (item display) | GLASS | delivered |
| `mutation.immortal.overlay` | Immortal mutation overlay around a mutated generator | item model (item display) | GLASS | delivered |
| `mutation.primordial.overlay` | Primordial mutation overlay around a mutated generator | item model (item display) | GLASS | delivered |

## 18. Spirit companion stages (2026-12-14)

`Companions.follow` shows `companion.<key>.s<stage>` at the player's shoulder (falls back to `companion.<key>`). Built by `art/assets/companions.py`; creatures face +z.

| ID | Purpose | Kind | Status |
|---|---|---|---|
| `companion.spirit_serpent.s0` | Spirit Serpent, Hatchling stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.spirit_serpent.s1` | Spirit Serpent, Adept stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.spirit_serpent.s2` | Spirit Serpent, Ascended stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.spirit_serpent.s3` | Spirit Serpent, Celestial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.spirit_serpent.s4` | Spirit Serpent, Primordial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.phoenix.s0` | Phoenix, Hatchling stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.phoenix.s1` | Phoenix, Adept stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.phoenix.s2` | Phoenix, Ascended stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.phoenix.s3` | Phoenix, Celestial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.phoenix.s4` | Phoenix, Primordial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.celestial_fox.s0` | Celestial Fox, Hatchling stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.celestial_fox.s1` | Celestial Fox, Adept stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.celestial_fox.s2` | Celestial Fox, Ascended stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.celestial_fox.s3` | Celestial Fox, Celestial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.celestial_fox.s4` | Celestial Fox, Primordial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.heavenly_tiger.s0` | Heavenly Tiger, Hatchling stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.heavenly_tiger.s1` | Heavenly Tiger, Adept stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.heavenly_tiger.s2` | Heavenly Tiger, Ascended stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.heavenly_tiger.s3` | Heavenly Tiger, Celestial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.heavenly_tiger.s4` | Heavenly Tiger, Primordial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.ancient_tortoise.s0` | Ancient Tortoise, Hatchling stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.ancient_tortoise.s1` | Ancient Tortoise, Adept stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.ancient_tortoise.s2` | Ancient Tortoise, Ascended stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.ancient_tortoise.s3` | Ancient Tortoise, Celestial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.ancient_tortoise.s4` | Ancient Tortoise, Primordial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.jade_qilin.s0` | Jade Qilin, Hatchling stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.jade_qilin.s1` | Jade Qilin, Adept stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.jade_qilin.s2` | Jade Qilin, Ascended stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.jade_qilin.s3` | Jade Qilin, Celestial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.jade_qilin.s4` | Jade Qilin, Primordial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.void_spirit.s0` | Void Spirit, Hatchling stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.void_spirit.s1` | Void Spirit, Adept stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.void_spirit.s2` | Void Spirit, Ascended stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.void_spirit.s3` | Void Spirit, Celestial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |
| `companion.void_spirit.s4` | Void Spirit, Primordial stage (follower) | item model (item display, scale 0.5 + 0.12 x stage) | delivered |

## 19. Sounds (2026-12-14)

`assets.yml sounds:` maps a sound ID to the pack's event (`ascending:<id with _>`) and a vanilla fallback; code calls `Assets.play(...)` or `WorldFx.sound("<id>", ...)`. All are original, synthesised by `art/sounds/synth.py` (zither plucks, bells, gongs, thunder, qi swells, wooden taps; A minor pentatonic).

| ID | Purpose | Kind | Status |
|---|---|---|---|
| `fx.breakthrough.rise` | fx breakthrough rise | sound (ogg) | delivered |
| `fx.breakthrough.bell` | fx breakthrough bell | sound (ogg) | delivered |
| `fx.tribulation.thunder` | fx tribulation thunder | sound (ogg) | delivered |
| `fx.gong` | fx gong | sound (ogg) | delivered |
| `technique.proc.small` | technique proc small | sound (ogg) | delivered |
| `technique.proc.medium` | technique proc medium | sound (ogg) | delivered |
| `technique.proc.large` | technique proc large | sound (ogg) | delivered |
| `mutation.spark` | mutation spark | sound (ogg) | delivered |
| `pet.hatch` | pet hatch | sound (ogg) | delivered |
| `companion.evolve` | companion evolve | sound (ogg) | delivered |
| `realm.stage` | realm stage | sound (ogg) | delivered |
| `ui.click` | ui click | sound (ogg) | delivered |
| `ui.open` | ui open | sound (ogg) | delivered |
| `reward.jackpot` | reward jackpot | sound (ogg) | delivered |
| `vfx.sound.howl` | Spirit Wolves: the howl before the run (synthesised by `art/vfx/sounds.py`; not yet judged by ear) | sound (ogg) | delivered |
| `vfx.sound.roar` | Dragon's Descent and Call of the River Dragon: the roar (synthesised by `art/vfx/sounds.py`; not yet judged by ear) | sound (ogg) | delivered |
| `vfx.sound.blade` | Thousand Sword Formation: the ring locks into formation (synthesised by `art/vfx/sounds.py`; not yet judged by ear) | sound (ogg) | delivered |
| `vfx.sound.impact` | The ground impact of the ultimates (dragon, great sword, river dragon) (synthesised by `art/vfx/sounds.py`; not yet judged by ear) | sound (ogg) | delivered |
| `companion.phoenix.s0.body` | Phoenix follower part (body, stage 0); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s0.wing_r` | Phoenix follower part (wing r, stage 0); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s0.wing_l` | Phoenix follower part (wing l, stage 0); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s1.body` | Phoenix follower part (body, stage 1); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s1.wing_r` | Phoenix follower part (wing r, stage 1); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s1.wing_l` | Phoenix follower part (wing l, stage 1); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s2.body` | Phoenix follower part (body, stage 2); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s2.wing_r` | Phoenix follower part (wing r, stage 2); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s2.wing_l` | Phoenix follower part (wing l, stage 2); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s3.body` | Phoenix follower part (body, stage 3); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s3.wing_r` | Phoenix follower part (wing r, stage 3); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s3.wing_l` | Phoenix follower part (wing l, stage 3); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s4.body` | Phoenix follower part (body, stage 4); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s4.wing_r` | Phoenix follower part (wing r, stage 4); wings pivot at the model origin | item model (animated item display) | delivered |
| `companion.phoenix.s4.wing_l` | Phoenix follower part (wing l, stage 4); wings pivot at the model origin | item model (animated item display) | delivered |

## VFX library (enchantment animations)

Sprites and rig bones of the cinematic enchantment effects, built by `art/vfx/build.py` (sources: `art/vfx/`, editable rigs: `art/vfx/models/*.bbmodel`). See `docs/VFX_PIPELINE.md`.

<!-- vfx:begin (generated by art/vfx/build.py; edit there) -->
| ID | Purpose | Format | Placeholder | Status |
|---|---|---|---|---|
| `vfx.circle.heaven_outer` | Celestial formation, outer wheel (trigrams, seal glyphs) | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.circle.heaven_inner` | Celestial formation, inner wheel (octagram, lotus, taiji) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.circle.vortex` | Sky vortex: cloud arms winding into a glowing eye | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | WHITE_DYE | delivered |
| `vfx.circle.sword_array` | Sword formation array: a ring of blades around crossed swords | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.circle.judgment_crown` | Heaven's Judgment: the crown wheel, highest and widest | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | GOLD_BLOCK | delivered |
| `vfx.circle.judgment_wheel` | Heaven's Judgment: the middle wheel | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | GOLD_BLOCK | delivered |
| `vfx.circle.judgment_sun` | Heaven's Judgment: the sun wheel, lowest | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GOLD_BLOCK | delivered |
| `vfx.ring.dust` | Rolling dust wreath at an impact | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GUNPOWDER | delivered |
| `vfx.circle.seal_jade` | Small sealing circle (jade) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.ring.shock_jade` | Shockwave front with a streaked wake (jade) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.ring.soft_jade` | Thin expanding ripple (jade) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.star_jade` | Impact flash, four long rays (jade) | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.burst_jade` | Radial burst of energy shards (jade) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.slash_jade` | Crescent slash (jade) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.orb_jade` | Mote of spirit energy (jade) | card sprite, 32x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.shard_jade` | Sliver of light / speed line (jade) | cross sprite, 16x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.pillar_jade` | Pillar of light standing on the ground (jade) | pillar sprite, 32x128 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.bolt_jade` | Lightning bolt striking the ground (jade) | pillar sprite, 48x128 px, emissive, dissolve `_f1.._f3`, flipbook `_0.._1` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ground_jade` | Line of energy racing along the ground (jade) | flat sprite, 24x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ribbon_jade` | Trail ribbon: bright head, wavering tail (jade) | cross sprite, 96x24 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.decal.crack_jade` | Glowing ground cracks around a scorched crater (jade) | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | CRACKED_STONE_BRICKS | delivered |
| `vfx.flame.spirit_jade` | Looping spirit flame (jade) | cross sprite, 32x48 px, emissive, looping texture, 4 frames x 3 ticks | SOUL_TORCH | delivered |
| `vfx.circle.seal_gold` | Small sealing circle (gold) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.ring.shock_gold` | Shockwave front with a streaked wake (gold) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.ring.soft_gold` | Thin expanding ripple (gold) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.star_gold` | Impact flash, four long rays (gold) | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.burst_gold` | Radial burst of energy shards (gold) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.slash_gold` | Crescent slash (gold) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.orb_gold` | Mote of spirit energy (gold) | card sprite, 32x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.shard_gold` | Sliver of light / speed line (gold) | cross sprite, 16x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.pillar_gold` | Pillar of light standing on the ground (gold) | pillar sprite, 32x128 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.bolt_gold` | Lightning bolt striking the ground (gold) | pillar sprite, 48x128 px, emissive, dissolve `_f1.._f3`, flipbook `_0.._1` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ground_gold` | Line of energy racing along the ground (gold) | flat sprite, 24x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ribbon_gold` | Trail ribbon: bright head, wavering tail (gold) | cross sprite, 96x24 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.decal.crack_gold` | Glowing ground cracks around a scorched crater (gold) | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | CRACKED_STONE_BRICKS | delivered |
| `vfx.flame.spirit_gold` | Looping spirit flame (gold) | cross sprite, 32x48 px, emissive, looping texture, 4 frames x 3 ticks | TORCH | delivered |
| `vfx.circle.seal_azure` | Small sealing circle (azure) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.ring.shock_azure` | Shockwave front with a streaked wake (azure) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.ring.soft_azure` | Thin expanding ripple (azure) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.star_azure` | Impact flash, four long rays (azure) | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.burst_azure` | Radial burst of energy shards (azure) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.slash_azure` | Crescent slash (azure) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.orb_azure` | Mote of spirit energy (azure) | card sprite, 32x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.shard_azure` | Sliver of light / speed line (azure) | cross sprite, 16x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.pillar_azure` | Pillar of light standing on the ground (azure) | pillar sprite, 32x128 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.bolt_azure` | Lightning bolt striking the ground (azure) | pillar sprite, 48x128 px, emissive, dissolve `_f1.._f3`, flipbook `_0.._1` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ground_azure` | Line of energy racing along the ground (azure) | flat sprite, 24x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ribbon_azure` | Trail ribbon: bright head, wavering tail (azure) | cross sprite, 96x24 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.decal.crack_azure` | Glowing ground cracks around a scorched crater (azure) | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | CRACKED_STONE_BRICKS | delivered |
| `vfx.flame.spirit_azure` | Looping spirit flame (azure) | cross sprite, 32x48 px, emissive, looping texture, 4 frames x 3 ticks | SOUL_TORCH | delivered |
| `vfx.circle.seal_violet` | Small sealing circle (violet) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.ring.shock_violet` | Shockwave front with a streaked wake (violet) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.ring.soft_violet` | Thin expanding ripple (violet) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.star_violet` | Impact flash, four long rays (violet) | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.burst_violet` | Radial burst of energy shards (violet) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.slash_violet` | Crescent slash (violet) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.orb_violet` | Mote of spirit energy (violet) | card sprite, 32x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.shard_violet` | Sliver of light / speed line (violet) | cross sprite, 16x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.pillar_violet` | Pillar of light standing on the ground (violet) | pillar sprite, 32x128 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.bolt_violet` | Lightning bolt striking the ground (violet) | pillar sprite, 48x128 px, emissive, dissolve `_f1.._f3`, flipbook `_0.._1` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ground_violet` | Line of energy racing along the ground (violet) | flat sprite, 24x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ribbon_violet` | Trail ribbon: bright head, wavering tail (violet) | cross sprite, 96x24 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.decal.crack_violet` | Glowing ground cracks around a scorched crater (violet) | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | CRACKED_STONE_BRICKS | delivered |
| `vfx.flame.spirit_violet` | Looping spirit flame (violet) | cross sprite, 32x48 px, emissive, looping texture, 4 frames x 3 ticks | SOUL_TORCH | delivered |
| `vfx.circle.seal_fire` | Small sealing circle (fire) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.ring.shock_fire` | Shockwave front with a streaked wake (fire) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.ring.soft_fire` | Thin expanding ripple (fire) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.star_fire` | Impact flash, four long rays (fire) | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.burst_fire` | Radial burst of energy shards (fire) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.slash_fire` | Crescent slash (fire) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.orb_fire` | Mote of spirit energy (fire) | card sprite, 32x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.shard_fire` | Sliver of light / speed line (fire) | cross sprite, 16x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.pillar_fire` | Pillar of light standing on the ground (fire) | pillar sprite, 32x128 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.bolt_fire` | Lightning bolt striking the ground (fire) | pillar sprite, 48x128 px, emissive, dissolve `_f1.._f3`, flipbook `_0.._1` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ground_fire` | Line of energy racing along the ground (fire) | flat sprite, 24x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ribbon_fire` | Trail ribbon: bright head, wavering tail (fire) | cross sprite, 96x24 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.decal.crack_fire` | Glowing ground cracks around a scorched crater (fire) | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | CRACKED_STONE_BRICKS | delivered |
| `vfx.flame.spirit_fire` | Looping spirit flame (fire) | cross sprite, 32x48 px, emissive, looping texture, 4 frames x 3 ticks | TORCH | delivered |
| `vfx.circle.seal_white` | Small sealing circle (white) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.ring.shock_white` | Shockwave front with a streaked wake (white) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.ring.soft_white` | Thin expanding ripple (white) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.star_white` | Impact flash, four long rays (white) | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.burst_white` | Radial burst of energy shards (white) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.slash_white` | Crescent slash (white) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.orb_white` | Mote of spirit energy (white) | card sprite, 32x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.shard_white` | Sliver of light / speed line (white) | cross sprite, 16x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.pillar_white` | Pillar of light standing on the ground (white) | pillar sprite, 32x128 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.bolt_white` | Lightning bolt striking the ground (white) | pillar sprite, 48x128 px, emissive, dissolve `_f1.._f3`, flipbook `_0.._1` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ground_white` | Line of energy racing along the ground (white) | flat sprite, 24x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ribbon_white` | Trail ribbon: bright head, wavering tail (white) | cross sprite, 96x24 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.decal.crack_white` | Glowing ground cracks around a scorched crater (white) | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | CRACKED_STONE_BRICKS | delivered |
| `vfx.flame.spirit_white` | Looping spirit flame (white) | cross sprite, 32x48 px, emissive, looping texture, 4 frames x 3 ticks | TORCH | delivered |
| `vfx.circle.seal_water` | Small sealing circle (water) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.ring.shock_water` | Shockwave front with a streaked wake (water) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.ring.soft_water` | Thin expanding ripple (water) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.star_water` | Impact flash, four long rays (water) | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.burst_water` | Radial burst of energy shards (water) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.slash_water` | Crescent slash (water) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.orb_water` | Mote of spirit energy (water) | card sprite, 32x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.shard_water` | Sliver of light / speed line (water) | cross sprite, 16x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.pillar_water` | Pillar of light standing on the ground (water) | pillar sprite, 32x128 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.bolt_water` | Lightning bolt striking the ground (water) | pillar sprite, 48x128 px, emissive, dissolve `_f1.._f3`, flipbook `_0.._1` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ground_water` | Line of energy racing along the ground (water) | flat sprite, 24x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ribbon_water` | Trail ribbon: bright head, wavering tail (water) | cross sprite, 96x24 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.decal.crack_water` | Glowing ground cracks around a scorched crater (water) | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | CRACKED_STONE_BRICKS | delivered |
| `vfx.flame.spirit_water` | Looping spirit flame (water) | cross sprite, 32x48 px, emissive, looping texture, 4 frames x 3 ticks | SOUL_TORCH | delivered |
| `vfx.circle.seal_leaf` | Small sealing circle (leaf) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.ring.shock_leaf` | Shockwave front with a streaked wake (leaf) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.ring.soft_leaf` | Thin expanding ripple (leaf) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.star_leaf` | Impact flash, four long rays (leaf) | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.burst_leaf` | Radial burst of energy shards (leaf) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.slash_leaf` | Crescent slash (leaf) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.orb_leaf` | Mote of spirit energy (leaf) | card sprite, 32x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.shard_leaf` | Sliver of light / speed line (leaf) | cross sprite, 16x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.pillar_leaf` | Pillar of light standing on the ground (leaf) | pillar sprite, 32x128 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.bolt_leaf` | Lightning bolt striking the ground (leaf) | pillar sprite, 48x128 px, emissive, dissolve `_f1.._f3`, flipbook `_0.._1` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ground_leaf` | Line of energy racing along the ground (leaf) | flat sprite, 24x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ribbon_leaf` | Trail ribbon: bright head, wavering tail (leaf) | cross sprite, 96x24 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.decal.crack_leaf` | Glowing ground cracks around a scorched crater (leaf) | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | CRACKED_STONE_BRICKS | delivered |
| `vfx.flame.spirit_leaf` | Looping spirit flame (leaf) | cross sprite, 32x48 px, emissive, looping texture, 4 frames x 3 ticks | TORCH | delivered |
| `vfx.circle.seal_pink` | Small sealing circle (pink) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.ring.shock_pink` | Shockwave front with a streaked wake (pink) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.ring.soft_pink` | Thin expanding ripple (pink) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.star_pink` | Impact flash, four long rays (pink) | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.burst_pink` | Radial burst of energy shards (pink) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.slash_pink` | Crescent slash (pink) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.orb_pink` | Mote of spirit energy (pink) | card sprite, 32x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.shard_pink` | Sliver of light / speed line (pink) | cross sprite, 16x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.pillar_pink` | Pillar of light standing on the ground (pink) | pillar sprite, 32x128 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.bolt_pink` | Lightning bolt striking the ground (pink) | pillar sprite, 48x128 px, emissive, dissolve `_f1.._f3`, flipbook `_0.._1` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ground_pink` | Line of energy racing along the ground (pink) | flat sprite, 24x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ribbon_pink` | Trail ribbon: bright head, wavering tail (pink) | cross sprite, 96x24 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.decal.crack_pink` | Glowing ground cracks around a scorched crater (pink) | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | CRACKED_STONE_BRICKS | delivered |
| `vfx.flame.spirit_pink` | Looping spirit flame (pink) | cross sprite, 32x48 px, emissive, looping texture, 4 frames x 3 ticks | TORCH | delivered |
| `vfx.circle.seal_blood` | Small sealing circle (blood) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.ring.shock_blood` | Shockwave front with a streaked wake (blood) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.ring.soft_blood` | Thin expanding ripple (blood) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.star_blood` | Impact flash, four long rays (blood) | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.burst_blood` | Radial burst of energy shards (blood) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.slash_blood` | Crescent slash (blood) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.orb_blood` | Mote of spirit energy (blood) | card sprite, 32x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.shard_blood` | Sliver of light / speed line (blood) | cross sprite, 16x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.pillar_blood` | Pillar of light standing on the ground (blood) | pillar sprite, 32x128 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.bolt_blood` | Lightning bolt striking the ground (blood) | pillar sprite, 48x128 px, emissive, dissolve `_f1.._f3`, flipbook `_0.._1` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ground_blood` | Line of energy racing along the ground (blood) | flat sprite, 24x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ribbon_blood` | Trail ribbon: bright head, wavering tail (blood) | cross sprite, 96x24 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.decal.crack_blood` | Glowing ground cracks around a scorched crater (blood) | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | CRACKED_STONE_BRICKS | delivered |
| `vfx.flame.spirit_blood` | Looping spirit flame (blood) | cross sprite, 32x48 px, emissive, looping texture, 4 frames x 3 ticks | TORCH | delivered |
| `vfx.circle.seal_void` | Small sealing circle (void) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.ring.shock_void` | Shockwave front with a streaked wake (void) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.ring.soft_void` | Thin expanding ripple (void) | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.star_void` | Impact flash, four long rays (void) | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.burst_void` | Radial burst of energy shards (void) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.flash.slash_void` | Crescent slash (void) | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.orb_void` | Mote of spirit energy (void) | card sprite, 32x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.mote.shard_void` | Sliver of light / speed line (void) | cross sprite, 16x32 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.pillar_void` | Pillar of light standing on the ground (void) | pillar sprite, 32x128 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.beam.bolt_void` | Lightning bolt striking the ground (void) | pillar sprite, 48x128 px, emissive, dissolve `_f1.._f3`, flipbook `_0.._1` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ground_void` | Line of energy racing along the ground (void) | flat sprite, 24x96 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.streak.ribbon_void` | Trail ribbon: bright head, wavering tail (void) | cross sprite, 96x24 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.decal.crack_void` | Glowing ground cracks around a scorched crater (void) | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | CRACKED_STONE_BRICKS | delivered |
| `vfx.flame.spirit_void` | Looping spirit flame (void) | cross sprite, 32x48 px, emissive, looping texture, 4 frames x 3 ticks | SOUL_TORCH | delivered |
| `vfx.sword.spirit_azure` | Sword of light, point down (azure) | cross sprite, 24x96 px, emissive, dissolve `_f1.._f3` | IRON_SWORD | delivered |
| `vfx.sword.spirit_gold` | Sword of light, point down (gold) | cross sprite, 24x96 px, emissive, dissolve `_f1.._f3` | IRON_SWORD | delivered |
| `vfx.sword.spirit_white` | Sword of light, point down (white) | cross sprite, 24x96 px, emissive, dissolve `_f1.._f3` | IRON_SWORD | delivered |
| `vfx.sword.spirit_jade` | Sword of light, point down (jade) | cross sprite, 24x96 px, emissive, dissolve `_f1.._f3` | IRON_SWORD | delivered |
| `vfx.mote.feather_fire` | Loose feather or petal (fire) | card sprite, 16x32 px, emissive, dissolve `_f1.._f3` | FEATHER | delivered |
| `vfx.mote.feather_gold` | Loose feather or petal (gold) | card sprite, 16x32 px, emissive, dissolve `_f1.._f3` | FEATHER | delivered |
| `vfx.mote.feather_white` | Loose feather or petal (white) | card sprite, 16x32 px, emissive, dissolve `_f1.._f3` | FEATHER | delivered |
| `vfx.mote.feather_pink` | Loose feather or petal (pink) | card sprite, 16x32 px, emissive, dissolve `_f1.._f3` | FEATHER | delivered |
| `vfx.mote.feather_leaf` | Loose feather or petal (leaf) | card sprite, 16x32 px, emissive, dissolve `_f1.._f3` | FEATHER | delivered |
| `vfx.cloud.puff_dust` | Puff of dust | card sprite, 48x48 px, emissive, dissolve `_f1.._f3`, flipbook `_0.._2` | GUNPOWDER | delivered |
| `vfx.cloud.puff_white` | Puff of mist or steam | card sprite, 48x48 px, emissive, dissolve `_f1.._f3` | WHITE_DYE | delivered |
| `vfx.cloud.puff_smoke` | Puff of smoke | card sprite, 48x48 px, emissive, dissolve `_f1.._f3` | GUNPOWDER | delivered |
| `vfx.cloud.bank_storm` | Auspicious cloud bank (storm grey) | card sprite, 96x48 px, emissive, dissolve `_f1.._f3` | WHITE_DYE | delivered |
| `vfx.cloud.bank_white` | Auspicious cloud bank (white) | card sprite, 96x48 px, emissive, dissolve `_f1.._f3` | WHITE_DYE | delivered |
| `vfx.void.hole` | Void Devourer: the singularity | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | ENDER_PEARL | delivered |
| `vfx.void.accretion` | Void Devourer: accretion disc winding into the singularity | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | ENDER_EYE | delivered |
| `vfx.sky.moon_blood` | Blood Moon: the moon | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | REDSTONE_BLOCK | delivered |
| `vfx.sky.rays_blood_long` | Blood Moon: long rays of the glory | card sprite, 128x128 px, emissive, dissolve `_f1.._f3` | REDSTONE | delivered |
| `vfx.sky.rays_blood_short` | Blood Moon: short rays and halo ring | card sprite, 128x128 px, emissive, dissolve `_f1.._f3` | REDSTONE | delivered |
| `vfx.sky.moon_silver` | Moonlit Ripple: the moon | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | QUARTZ_BLOCK | delivered |
| `vfx.sky.lantern` | Harvest Festival: sky lantern | card sprite, 24x32 px, emissive, dissolve `_f1.._f3` | LANTERN | delivered |
| `vfx.plant.golden_ear` | Golden Harvest: the giant golden ear of grain | cross sprite, 24x96 px, emissive, dissolve `_f1.._f3` | WHEAT | delivered |
| `vfx.plant.sprout` | A seedling (Qi Seedling, Fertilizer) | cross sprite, 16x24 px, emissive, dissolve `_f1.._f3` | WHEAT_SEEDS | delivered |
| `vfx.circle.taiji` | Creation and Destruction: yin and yang | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | ENDER_EYE | delivered |
| `vfx.water.fish` | A leaping fish, head right (Double Hook, Feeding Frenzy, Net Cast) | card sprite, 32x16 px, emissive, dissolve `_f1.._f3` | COD | delivered |
| `vfx.water.koi` | A leaping koi, head right | card sprite, 32x16 px, emissive, dissolve `_f1.._f3` | TROPICAL_FISH | delivered |
| `vfx.water.net` | Net Cast: the net of light | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | COBWEB | delivered |
| `vfx.icon.key` | Key Finder: the key | card sprite, 16x32 px, emissive, dissolve `_f1.._f3` | TRIPWIRE_HOOK | delivered |
| `vfx.decal.palm` | Thunder Palm: the palm print | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | AMETHYST_SHARD | delivered |
| `vfx.plant.blossom_outer` | Eternal Blossom: outer ring of petals, from above | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | PINK_PETALS | delivered |
| `vfx.plant.blossom_inner` | Eternal Blossom: inner petals and heart, from above | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | PINK_PETALS | delivered |
| `vfx.plant.lotus_gold_outer` | Golden Lotus: the outermost petals lying open | flat sprite, 96x96 px, emissive, dissolve `_f1.._f3` | SUNFLOWER | delivered |
| `vfx.plant.lotus_pad` | A lotus leaf on the water | flat sprite, 64x64 px, emissive, dissolve `_f1.._f3` | LILY_PAD | delivered |
| `vfx.circle.tide_outer` | Call of the River Dragon: the great seal on the water | flat sprite, 128x128 px, emissive, dissolve `_f1.._f3` | HEART_OF_THE_SEA | delivered |
| `vfx.spirit.fox` | Fox Spirit Charm: the fox spirit, head right; its tails sway (looping texture) | card sprite, 64x64 px, emissive, looping texture, 8 frames x 2 ticks | FOX_SPAWN_EGG | delivered |
| `vfx.sky.gate` | Dragon Gate Carp: the Dragon Gate | card sprite, 96x96 px, emissive, dissolve `_f1.._f3` | CRIMSON_FENCE_GATE | delivered |
| `vfx.sky.gate_veil` | Dragon Gate Carp: the film of light inside the gate | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | GLOWSTONE_DUST | delivered |
| `vfx.circle.coin_jade` | Jade Fortune: the rune seal standing on edge like a coin | card sprite, 64x64 px, emissive, dissolve `_f1.._f3` | EMERALD | delivered |
| `vfx.rig.lotus.core` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `core` | rig bone (4 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.in_0` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `in_0` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.in_1` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `in_1` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.in_2` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `in_2` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.in_3` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `in_3` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.in_4` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `in_4` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.in_5` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `in_5` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.mid_0` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `mid_0` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.mid_1` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `mid_1` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.mid_2` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `mid_2` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.mid_3` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `mid_3` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.mid_4` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `mid_4` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.mid_5` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `mid_5` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.mid_6` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `mid_6` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.lotus.mid_7` | Golden Lotus: the flower (seed pod and two whorls of petals): bone `mid_7` | rig bone (2 elements, shared 128px texture `vfx/rig/lotus.png`, dissolve `_f1.._f3`) | PINK_PETALS | delivered |
| `vfx.rig.crystal.crystal` | Jade Finder: a crystal of Celestial Jade: bone `crystal` | rig bone (31 elements, shared 128px texture `vfx/rig/crystal.png`, dissolve `_f1.._f3`) | EMERALD | delivered |
| `vfx.rig.cache.base` | Treasure Hunter: the buried spirit cache (lacquer and gold): bone `base` | rig bone (12 elements, shared 128px texture `vfx/rig/cache.png`, dissolve `_f1.._f3`) | CHEST | delivered |
| `vfx.rig.cache.lid` | Treasure Hunter: the buried spirit cache (lacquer and gold): bone `lid` | rig bone (5 elements, shared 128px texture `vfx/rig/cache.png`, dissolve `_f1.._f3`) | CHEST | delivered |
| `vfx.rig.cache_river.base` | Riverbed Cache: the chest from the river bed (drowned wood and jade): bone `base` | rig bone (12 elements, shared 128px texture `vfx/rig/cache_river.png`, dissolve `_f1.._f3`) | TRAPPED_CHEST | delivered |
| `vfx.rig.cache_river.lid` | Riverbed Cache: the chest from the river bed (drowned wood and jade): bone `lid` | rig bone (5 elements, shared 128px texture `vfx/rig/cache_river.png`, dissolve `_f1.._f3`) | TRAPPED_CHEST | delivered |
| `vfx.rig.wolf.body` | Spirit Wolves: the spirit wolf: bone `body` | rig bone (6 elements, shared 256px texture `vfx/rig/wolf.png`, dissolve `_f1.._f3`) | WOLF_SPAWN_EGG | delivered |
| `vfx.rig.wolf.head` | Spirit Wolves: the spirit wolf: bone `head` | rig bone (10 elements, shared 256px texture `vfx/rig/wolf.png`, dissolve `_f1.._f3`) | WOLF_SPAWN_EGG | delivered |
| `vfx.rig.wolf.jaw` | Spirit Wolves: the spirit wolf: bone `jaw` | rig bone (1 elements, shared 256px texture `vfx/rig/wolf.png`, dissolve `_f1.._f3`) | WOLF_SPAWN_EGG | delivered |
| `vfx.rig.wolf.tail` | Spirit Wolves: the spirit wolf: bone `tail` | rig bone (3 elements, shared 256px texture `vfx/rig/wolf.png`, dissolve `_f1.._f3`) | WOLF_SPAWN_EGG | delivered |
| `vfx.rig.wolf.leg_fl` | Spirit Wolves: the spirit wolf: bone `leg_fl` | rig bone (3 elements, shared 256px texture `vfx/rig/wolf.png`, dissolve `_f1.._f3`) | WOLF_SPAWN_EGG | delivered |
| `vfx.rig.wolf.leg_fr` | Spirit Wolves: the spirit wolf: bone `leg_fr` | rig bone (3 elements, shared 256px texture `vfx/rig/wolf.png`, dissolve `_f1.._f3`) | WOLF_SPAWN_EGG | delivered |
| `vfx.rig.wolf.leg_bl` | Spirit Wolves: the spirit wolf: bone `leg_bl` | rig bone (3 elements, shared 256px texture `vfx/rig/wolf.png`, dissolve `_f1.._f3`) | WOLF_SPAWN_EGG | delivered |
| `vfx.rig.wolf.leg_br` | Spirit Wolves: the spirit wolf: bone `leg_br` | rig bone (3 elements, shared 256px texture `vfx/rig/wolf.png`, dissolve `_f1.._f3`) | WOLF_SPAWN_EGG | delivered |
| `vfx.rig.dragon.head` | Dragon's Descent: the celestial jade dragon: bone `head` | rig bone (41 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon.jaw` | Dragon's Descent: the celestial jade dragon: bone `jaw` | rig bone (8 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon.whisker_l` | Dragon's Descent: the celestial jade dragon: bone `whisker_l` | rig bone (1 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon.whisker_l2` | Dragon's Descent: the celestial jade dragon: bone `whisker_l2` | rig bone (2 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon.whisker_r` | Dragon's Descent: the celestial jade dragon: bone `whisker_r` | rig bone (1 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon.whisker_r2` | Dragon's Descent: the celestial jade dragon: bone `whisker_r2` | rig bone (2 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon.seg_n` | Dragon's Descent: the celestial jade dragon: bone `seg_n` | rig bone (3 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon.seg_a` | Dragon's Descent: the celestial jade dragon: bone `seg_a` | rig bone (3 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon.seg_b` | Dragon's Descent: the celestial jade dragon: bone `seg_b` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon.leg_l` | Dragon's Descent: the celestial jade dragon: bone `leg_l` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon.foot_l` | Dragon's Descent: the celestial jade dragon: bone `foot_l` | rig bone (5 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon.leg_r` | Dragon's Descent: the celestial jade dragon: bone `leg_r` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon.foot_r` | Dragon's Descent: the celestial jade dragon: bone `foot_r` | rig bone (5 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon.tail` | Dragon's Descent: the celestial jade dragon: bone `tail` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.head` | Call of the River Dragon: the azure river dragon: bone `head` | rig bone (41 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.jaw` | Call of the River Dragon: the azure river dragon: bone `jaw` | rig bone (8 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.whisker_l` | Call of the River Dragon: the azure river dragon: bone `whisker_l` | rig bone (1 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.whisker_l2` | Call of the River Dragon: the azure river dragon: bone `whisker_l2` | rig bone (2 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.whisker_r` | Call of the River Dragon: the azure river dragon: bone `whisker_r` | rig bone (1 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.whisker_r2` | Call of the River Dragon: the azure river dragon: bone `whisker_r2` | rig bone (2 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.seg_n` | Call of the River Dragon: the azure river dragon: bone `seg_n` | rig bone (3 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.seg_a` | Call of the River Dragon: the azure river dragon: bone `seg_a` | rig bone (3 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.seg_b` | Call of the River Dragon: the azure river dragon: bone `seg_b` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.leg_l` | Call of the River Dragon: the azure river dragon: bone `leg_l` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.foot_l` | Call of the River Dragon: the azure river dragon: bone `foot_l` | rig bone (5 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.leg_r` | Call of the River Dragon: the azure river dragon: bone `leg_r` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.foot_r` | Call of the River Dragon: the azure river dragon: bone `foot_r` | rig bone (5 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_azure.tail` | Call of the River Dragon: the azure river dragon: bone `tail` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon_azure.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.head` | Dragon Gate Carp: the carp become a golden dragon: bone `head` | rig bone (41 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.jaw` | Dragon Gate Carp: the carp become a golden dragon: bone `jaw` | rig bone (8 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.whisker_l` | Dragon Gate Carp: the carp become a golden dragon: bone `whisker_l` | rig bone (1 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.whisker_l2` | Dragon Gate Carp: the carp become a golden dragon: bone `whisker_l2` | rig bone (2 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.whisker_r` | Dragon Gate Carp: the carp become a golden dragon: bone `whisker_r` | rig bone (1 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.whisker_r2` | Dragon Gate Carp: the carp become a golden dragon: bone `whisker_r2` | rig bone (2 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.seg_n` | Dragon Gate Carp: the carp become a golden dragon: bone `seg_n` | rig bone (3 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.seg_a` | Dragon Gate Carp: the carp become a golden dragon: bone `seg_a` | rig bone (3 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.seg_b` | Dragon Gate Carp: the carp become a golden dragon: bone `seg_b` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.leg_l` | Dragon Gate Carp: the carp become a golden dragon: bone `leg_l` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.foot_l` | Dragon Gate Carp: the carp become a golden dragon: bone `foot_l` | rig bone (5 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.leg_r` | Dragon Gate Carp: the carp become a golden dragon: bone `leg_r` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.foot_r` | Dragon Gate Carp: the carp become a golden dragon: bone `foot_r` | rig bone (5 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_gold.tail` | Dragon Gate Carp: the carp become a golden dragon: bone `tail` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon_gold.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.head` | Core Formation breakthrough: the dragon of the storm: bone `head` | rig bone (41 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.jaw` | Core Formation breakthrough: the dragon of the storm: bone `jaw` | rig bone (8 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.whisker_l` | Core Formation breakthrough: the dragon of the storm: bone `whisker_l` | rig bone (1 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.whisker_l2` | Core Formation breakthrough: the dragon of the storm: bone `whisker_l2` | rig bone (2 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.whisker_r` | Core Formation breakthrough: the dragon of the storm: bone `whisker_r` | rig bone (1 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.whisker_r2` | Core Formation breakthrough: the dragon of the storm: bone `whisker_r2` | rig bone (2 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.seg_n` | Core Formation breakthrough: the dragon of the storm: bone `seg_n` | rig bone (3 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.seg_a` | Core Formation breakthrough: the dragon of the storm: bone `seg_a` | rig bone (3 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.seg_b` | Core Formation breakthrough: the dragon of the storm: bone `seg_b` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.leg_l` | Core Formation breakthrough: the dragon of the storm: bone `leg_l` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.foot_l` | Core Formation breakthrough: the dragon of the storm: bone `foot_l` | rig bone (5 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.leg_r` | Core Formation breakthrough: the dragon of the storm: bone `leg_r` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.foot_r` | Core Formation breakthrough: the dragon of the storm: bone `foot_r` | rig bone (5 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.rig.dragon_storm.tail` | Core Formation breakthrough: the dragon of the storm: bone `tail` | rig bone (4 elements, shared 512px texture `vfx/rig/dragon_storm.png`, dissolve `_f1.._f3`) | DRAGON_HEAD | delivered |
| `vfx.trib.glow` | Soft glow, any colour | light quad, 96x96 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.orb` | Bright mote with a white heart, any colour | light quad, 64x64 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.glint` | Four-pointed glint, any colour | light quad, 64x64 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.beam` | Column of light, any colour | light post, 64x256 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.rays` | Fan of light shafts, any colour | light quad, 256x256 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.ring` | Thin ring of light, any colour | light quad, 192x192 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.ripple` | Rings on water, any colour | light quad, 192x192 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.wall` | Shockwave: a ring-shaped wall of light, any colour | light tube, 512x96 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.streak` | Rushing thread of energy (head at +X), any colour | light quad, 192x24 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.rain` | Streak of rain or falling light, any colour | light quad, 16x96 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.swirl` | Energy winding in to a centre, any colour | light quad, 256x256 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.canopy` | Storm over a tribulation (seen from below) | light quad, 320x320 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.canopy_lit` | The storm lit from inside, any colour | light quad, 320x320 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.ink` | Ink spreading in the air behind heaven's handwriting (dark, takes no colour) | light quad, 256x256 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.sigil_outer` | Heavenly formation, inscribed outer ring, any colour | light quad, 384x384 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.sigil_inner` | Heavenly formation, inner star, any colour | light quad, 320x320 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.breath_circle` | Qi Awakening: lotus on the ground | light quad, 384x384 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.earth_array` | Foundation: the array under the pillars | light quad, 448x448 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.seal_print` | Foundation: the print of the great seal | light quad, 320x320 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.chain` | Chain of light along X, any colour | light quad, 256x32 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.mandala_outer` | Core Formation: burning inscribed wheel | light quad, 448x448 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.mandala_mid` | Core Formation: lotus lattice | light quad, 384x384 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.mandala_inner` | Core Formation: sun blades | light quad, 256x256 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.halo` | Core Formation: halo behind the cultivator | light quad, 256x256 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.bolt_0` | Lightning from the sky, any colour | light post, 160x480 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.bolt_1` | Lightning from the sky, any colour | light post, 160x480 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.bolt_2` | Lightning from the sky, any colour | light post, 160x480 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.bolt_3` | Lightning from the sky, any colour | light post, 160x480 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.arc_0` | Electric arc along X, any colour | light quad, 256x64 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.smoke_0` | Bank of storm cloud (dark, takes no colour) | light quad, 128x128 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.puff_0` | Puff of mist, storm or smoke, any colour | light quad, 96x96 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.arc_1` | Electric arc along X, any colour | light quad, 256x64 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.smoke_1` | Bank of storm cloud (dark, takes no colour) | light quad, 128x128 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.puff_1` | Puff of mist, storm or smoke, any colour | light quad, 96x96 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.arc_2` | Electric arc along X, any colour | light quad, 256x64 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.smoke_2` | Bank of storm cloud (dark, takes no colour) | light quad, 128x128 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.puff_2` | Puff of mist, storm or smoke, any colour | light quad, 96x96 px, tint = colour x opacity | GLOWSTONE_DUST | delivered |
| `vfx.trib.flames` | Aura: a ring of flames, any colour | light tube, 256x96 px, tint = colour x opacity, loops 6 frames x 2 ticks | GLOWSTONE_DUST | delivered |
| `vfx.trib.sun` | Core Formation: the burning pill | light quad, 112x112 px, tint = colour x opacity, loops 8 frames x 2 ticks | GLOWSTONE_DUST | delivered |
| `vfx.trib.glyph_qi` | Heaven's handwriting: Qi Awakening (breath), any colour | light quad, 160x160 px, tint = colour x opacity, flipbook `_0.._11` | GLOWSTONE_DUST | delivered |
| `vfx.trib.glyph_ji` | Heaven's handwriting: Foundation Establishment (foundation), any colour | light quad, 160x160 px, tint = colour x opacity, flipbook `_0.._11` | GLOWSTONE_DUST | delivered |
| `vfx.trib.glyph_dan` | Heaven's handwriting: Core Formation (elixir), any colour | light quad, 160x160 px, tint = colour x opacity, flipbook `_0.._11` | GLOWSTONE_DUST | delivered |
| `vfx.trib.glyph_ying` | Heaven's handwriting: Nascent Soul (infant), any colour | light quad, 160x160 px, tint = colour x opacity, flipbook `_0.._11` | GLOWSTONE_DUST | delivered |
| `vfx.trib.glyph_ling` | Heaven's handwriting: Spirit Ascension (spirit), any colour | light quad, 160x160 px, tint = colour x opacity, flipbook `_0.._11` | GLOWSTONE_DUST | delivered |
| `vfx.trib.glyph_xian` | Heaven's handwriting: Immortal (immortal), any colour | light quad, 160x160 px, tint = colour x opacity, flipbook `_0.._11` | GLOWSTONE_DUST | delivered |
| `vfx.trib.glyph_tian` | Heaven's handwriting: Celestial Sovereign (heaven), any colour | light quad, 160x160 px, tint = colour x opacity, flipbook `_0.._11` | GLOWSTONE_DUST | delivered |
| `vfx.trib.glyph_shen` | Heaven's handwriting: Divinity (god), any colour | light quad, 160x160 px, tint = colour x opacity, flipbook `_0.._11` | GLOWSTONE_DUST | delivered |
| `vfx.trib.petal` | Qi Awakening: one petal of the great lotus | light model, 6 bent strips, 1.5 blocks long and 0.75 wide, root at the origin, tint = opacity | PINK_PETALS | delivered |
| `vfx.trib.crane_body` | Spirit crane: body | light plane along Z (beak +Z), 2 blocks long, tint = opacity | FEATHER | delivered |
| `vfx.trib.crane_wing_in` | Spirit crane: inner wing | light plane, hinge at the origin, 0.875 blocks along +X, leading edge +Z, tint = opacity | FEATHER | delivered |
| `vfx.trib.crane_wing_out` | Spirit crane: outer wing | light plane, hinge at the origin, 1.250 blocks along +X, leading edge +Z, tint = opacity | FEATHER | delivered |
| `vfx.rig.trib_pillar.body` | Foundation breakthrough: earth pillar: bone `body` | rig bone (9 elements, shared 512px texture `vfx/rig/trib_pillar.png`) | POLISHED_DEEPSLATE | delivered |
| `vfx.rig.trib_pillar.script` | Foundation breakthrough: earth pillar: bone `script` | rig bone (4 elements, shared 512px texture `vfx/rig/trib_pillar.png`) | POLISHED_DEEPSLATE | delivered |
| `vfx.rig.trib_seal.body` | Foundation breakthrough: the great seal of heaven: bone `body` | rig bone (10 elements, shared 1024px texture `vfx/rig/trib_seal.png`) | EMERALD_BLOCK | delivered |
| `vfx.rig.trib_seal.beast` | Foundation breakthrough: the great seal of heaven: bone `beast` | rig bone (26 elements, shared 1024px texture `vfx/rig/trib_seal.png`) | EMERALD_BLOCK | delivered |
| `vfx.rig.trib_seal.script` | Foundation breakthrough: the great seal of heaven: bone `script` | rig bone (1 elements, shared 1024px texture `vfx/rig/trib_seal.png`) | EMERALD_BLOCK | delivered |
| `vfx.rig.trib_shard.s0` | Foundation breakthrough: pieces of the great seal: bone `s0` | rig bone (3 elements, shared 256px texture `vfx/rig/trib_shard.png`) | EMERALD | delivered |
| `vfx.rig.trib_shard.s1` | Foundation breakthrough: pieces of the great seal: bone `s1` | rig bone (2 elements, shared 256px texture `vfx/rig/trib_shard.png`) | EMERALD | delivered |
| `vfx.rig.trib_shard.s2` | Foundation breakthrough: pieces of the great seal: bone `s2` | rig bone (2 elements, shared 256px texture `vfx/rig/trib_shard.png`) | EMERALD | delivered |
| `vfx.rig.swords.jian` | Thousand Sword Formation: bone `jian` | rig bone (10 elements, shared 512px texture `vfx/rig/swords.png`, dissolve `_f1.._f3`) | IRON_SWORD | delivered |
| `vfx.rig.swords.blade` | Thousand Sword Formation: bone `blade` | rig bone (9 elements, shared 512px texture `vfx/rig/swords.png`, dissolve `_f1.._f3`) | IRON_SWORD | delivered |
| `vfx.rig.swords.needle` | Thousand Sword Formation: bone `needle` | rig bone (10 elements, shared 512px texture `vfx/rig/swords.png`, dissolve `_f1.._f3`) | IRON_SWORD | delivered |
| `vfx.rig.swords.great` | Thousand Sword Formation: bone `great` | rig bone (12 elements, shared 512px texture `vfx/rig/swords.png`, dissolve `_f1.._f3`) | IRON_SWORD | delivered |
| `vfx.rig.phoenix.body` | Phoenix Rebirth: the fire phoenix: bone `body` | rig bone (7 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.neck` | Phoenix Rebirth: the fire phoenix: bone `neck` | rig bone (1 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.head` | Phoenix Rebirth: the fire phoenix: bone `head` | rig bone (6 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.crest` | Phoenix Rebirth: the fire phoenix: bone `crest` | rig bone (2 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.beak_low` | Phoenix Rebirth: the fire phoenix: bone `beak_low` | rig bone (1 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.wing_l1` | Phoenix Rebirth: the fire phoenix: bone `wing_l1` | rig bone (1 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.wing_l1f` | Phoenix Rebirth: the fire phoenix: bone `wing_l1f` | rig bone (6 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.wing_l2` | Phoenix Rebirth: the fire phoenix: bone `wing_l2` | rig bone (1 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.wing_l2f` | Phoenix Rebirth: the fire phoenix: bone `wing_l2f` | rig bone (6 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.wing_r1` | Phoenix Rebirth: the fire phoenix: bone `wing_r1` | rig bone (1 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.wing_r1f` | Phoenix Rebirth: the fire phoenix: bone `wing_r1f` | rig bone (6 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.wing_r2` | Phoenix Rebirth: the fire phoenix: bone `wing_r2` | rig bone (1 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.wing_r2f` | Phoenix Rebirth: the fire phoenix: bone `wing_r2f` | rig bone (6 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.tail_c` | Phoenix Rebirth: the fire phoenix: bone `tail_c` | rig bone (2 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.tail_l` | Phoenix Rebirth: the fire phoenix: bone `tail_l` | rig bone (2 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.tail_l2` | Phoenix Rebirth: the fire phoenix: bone `tail_l2` | rig bone (2 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.tail_r` | Phoenix Rebirth: the fire phoenix: bone `tail_r` | rig bone (2 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
| `vfx.rig.phoenix.tail_r2` | Phoenix Rebirth: the fire phoenix: bone `tail_r2` | rig bone (2 elements, shared 512px texture `vfx/rig/phoenix.png`, dissolve `_f1.._f3`) | BLAZE_POWDER | delivered |
<!-- vfx:end -->
