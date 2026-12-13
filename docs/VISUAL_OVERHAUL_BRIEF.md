# Visual overhaul brief (for the Codex / ChatGPT visual session)

> Start here. The functional game is complete and tested with placeholders. This brief says what you own, what the
> plugin expects from you, how to see your work in game, and what to do first. Details live in the linked documents.

## 1. What you own, what you must not change

| You own | Shared contract (you fill values, the technical side adds entries) | Don't change |
|---|---|---|
| `resourcepack/` (pack, generators, zip) | `src/main/resources/assets.yml` (fill `model` / `glyph`) | gameplay configs, `src/`, `sim/` |
| `docs/ART_DIRECTION.md`, `docs/ASSET_INVENTORY.md`, `docs/visual-review/` | `docs/ASSET_SPECIFICATION.md` (update each ID's status) | ids and model keys used by code (see §4) |
| `art/` (old procedural experiments: reuse or delete) | `src/main/resources/ui-palette.yml` (text colours, §3) | `layouts.yml` element names (slots may move) |

Gameplay code asks only for **asset IDs** (263 of them: 251 placeholders, 12 "not delivered" glyphs). Give an ID a
model or glyph in `assets.yml` and the game uses it without code changes.

## 2. Current state you are redesigning

* **Identity:** "AscendingGens — From Mortal to Divine", cultivation anime; palette jade green, gold, ivory, celestial
  purple (`ART_DIRECTION.md`).
* **Names changed on 2026-12-13** from the inherited ocean theme to cultivation names everywhere players read them:
  ranks Disciple, Adept, Elder, Sage, Saint, Emperor; currencies Spirit Stones (◆), Qi (⛃), Spirit Pearls (◉),
  Soul Shards (❖), Insight, Celestial Jade (✦); 28 tool tiers (Bamboo … Eternal Dao), 30 armour sets, 91 pets,
  zones, generators, enchants. The **pictures behind these names are still the inherited ocean art**: list and keys in
  `ASSET_SPECIFICATION.md` §15. The new rank vouchers (`voucher_rank_<id>`) have no art at all yet.
* **Menus:** 12 AscendingGens menus use named layouts (`layouts.yml`) and background glyphs
  `gui.<menu>.background`; the inherited menus (shop, enchants, pets ...) use `gui-skins.yml`.
* **Animations:** a four-stage framework (anticipation, manifestation, impact, aftermath) with quality levels and
  budgets; 43 techniques, 26 of them on generated template sequences in `fx-sequences.yml` that need a real design
  (`ASSET_SPECIFICATION.md` §14). Data-driven: timings, models, colours, sounds are YAML.

## 3. Recolouring text without code: `ui-palette.yml`

Every text colour the plugin uses (172 values, with usage counts; the top ones are labelled: jade bright for titles,
gold for Celestial Jade, a colour per currency ...) is listed in `src/main/resources/ui-palette.yml` as
`"#current": "#new"`. Change the right-hand value and `/abyss reload`: chat, menus, item names and lore, scoreboard,
boss bars and holograms all change. A unit test (`PaletteTest`) fails if new code adds a colour that isn't listed.
Particle and technique colours are not text; they are in `fx-sequences.yml` / `techniques.yml`.

## 4. Keys the code depends on

* AscendingGens art: asset IDs only (`assets.yml`). Rename an ID only together with the code that asks for it.
* Inherited art: model keys in the `abyssal:` namespace (`abyssal:<tier>_pickaxe`, `atl_<set>_<n>`, `ms_*`, pet and
  crate item keys, `voucher_rank_<id>`). They still use old ocean words internally; that's fine. If you want new key
  names, list old → new and the technical side switches the code.
* Fonts: the `ascending:` fonts and the space provider (U+F801–F808 / U+F811–F818), see `TECHNICAL_HANDOVER.md` §4.

## 5. See your work in the game

```
py dev\devenv.py deploy              # build output to the local dev server (port 25580, isolated)
py dev\devenv.py server              # start it; then: py dev\devenv.py client
py resourcepack\zip-pack.py          # re-zip the pack; py dev\devenv.py packserve serves it locally
py dev\devenv.py tour                # screenshots of every menu (25) and animation (19) into run\shots\tour-*.png
```

In game: `/showroom` previews every system's items, menus and animations (`TECHNICAL_HANDOVER.md` §7);
`/showroom profile apply <new|early|mid|late|end|complete>` loads a player state for reviewing a stage; `/fx quality` checks
the reduced animation levels. Never judge a visual without an in-game screenshot.

## 6. Art rules (compliance)

From `MINECRAFT_COMPLIANCE.md`: all art must be **original** (Mojang owns copies and derivatives of its textures, so
no recoloured vanilla textures or edited Minecraft logos/fonts); no cape-like cosmetics; everything suitable for all
ages; nothing may look official or Mojang/Microsoft-made. Branding is "AscendingGens" only.

## 7. Suggested order

1. Pack foundation: fonts, space provider, one menu background (`/ascend` hub) end to end, shared `ui.common.*`.
2. Rank vouchers (no art yet) and currency icons for the new names; rank tag colours are in `store.yml`
   (`colors`), text colours in `ui-palette.yml`.
3. Cultivation identity: realm emblems, cultivation menu, breakthrough and tribulation effects.
4. Signature techniques: Dragon's Descent (four stages), Golden Lotus, Thunder Palm; then the 26 template sequences.
5. System menus and icons in unlock order (runes → Dao → mutations → bloodlines → companions → artefacts →
   constellations → collection, techniques).
6. Tools, armour and pets under their new names; then the world (spawn, mine, farm, lake), which is still the ocean
   build with sea-life ambience.

## 8. Checklist per delivered asset

- [ ] Original art in `resourcepack/`; size, format and anchor as in `ASSET_SPECIFICATION.md` §1.
- [ ] `assets.yml` value filled (`model` or `glyph`).
- [ ] Status updated in `ASSET_SPECIFICATION.md`.
- [ ] Pack re-zipped (`zip-pack.py`), SHA-1 updated.
- [ ] Seen in game (showroom or tour) with a screenshot in `docs/visual-review/`.
