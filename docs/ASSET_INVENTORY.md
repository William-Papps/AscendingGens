# Asset inventory — inherited art vs original AscendingGens art

Rules: [`ART_DIRECTION.md`](ART_DIRECTION.md). Every inherited custom asset is replaced by an original design; an
asset counts as **original** only after it has been checked in the dev client and a screenshot is in
[`visual-review/`](visual-review/). Inherited files are deleted once their replacement is verified.

Status: **inherited** (original Gens art, still shipped) · **interim** (inherited design recoloured, *not acceptable as
final*) · **original** (new AscendingGens design, verified in-game) · **tech** (not artwork; kept).

_Counted 2026-12-13 from `resourcepack/pack` (namespace `abyssal`)._

## Interface

| Asset | Files | Generator / source | Used by (plugin) | Status |
|---|---:|---|---|---|
| Menu backgrounds (perks, enchants, compass ×2, pets, rings ×9, selectors ×3) | 17 | `resourcepack/icons/GuiGen.java` | `util/GuiSkins`, font `abyssal:gui` | **interim** — the inherited layouts and ocean shapes recoloured to jade/gold (commit d7530cd). Each menu needs its own new layout. |
| Sidebar logo (32 frames, 154x30) | 32 | `art/ui/sidebar_logo.py` | `scoreboard/BoardSkin`, font `abyssal:board` | **redrawn 2026-12-16, ready for owner review**: jade ASCENDING over gold GENS in hand-drawn pixel capitals, no background or ornaments, one shine per loop. [In game](visual-review/ui/sidebar-logo.png) |
| Sidebar divider, header and the unused panel rows and cap | 18 | `resourcepack/icons/BoardGen.java` | same | **interim**: only the divider is drawn in game |
| Main menu buttons (`menu_*`, 52) | 52 | `art/assets/icons.py` menu (props: `art/assets/props.py`) | `menu/MainMenu` | **original 3D (2026-12-14)** |
| Pet, ring, perk-roll, settings, milestone and Domain-top buttons (`petui_*`, `ringui_*`, `perkui_roll/ticket*`, `gui_*` categories and toggles, `ms_cat/done/ready/claim/credits/overview`, `istop_*` buttons) | 95 | `art/assets/icons.py` buttons | `util/CustomModels` | **original 3D (2026-12-14)** |
| Interface chrome tied to the textured backgrounds (slot frames, roulette lights and pointers, pity meter, tier pips, milestone step markers, placement numbers, dots) | ~70 | `resourcepack/icons/IconGen.java` | menus | inherited — redesign with the menu backgrounds (interfaces phase) |
| Progress / placement icons (`istop*`, `gui_pity*`, `gui_tier*`) | ~35 | `IconGen.java` | various menus | inherited |
| Chat text animation shaders (`chatfx_64`, `chatfx_69`) | 4 | `resourcepack/chatfx.ps1` | `store/SetFx` | tech |
| Pack icon (`pack.png`) and pack description | 2 | `build-pack.ps1` | client pack list | inherited (description updated) |

## Items and icons

| Asset | Files | Generator / source | Status |
|---|---:|---|---|
| Enchant icons (`ench_<id>` + `_ready`, `_max`, `_locked`; the 52 enchants in `enchants.yml`) | 52 | `art/ui/enchant_icons.py`, `art/ui/enchant_grids.txt` | **original flat 16x16 pixel art (2026-12-15), ready for owner review**: also the technique icons; review sheets in `visual-review/enchant-shop/` |
| Every other menu icon (main menu, crates, vouchers, pets, eggs, milestones, rings, Domain Top, perks, Ascension systems) | 734 | `art/ui/menu_icons.py`, `menu_grids.txt`, `pet_grids.txt` | **flat 16x16 or the vanilla item (2026-12-15), ready for owner review**: replaces the 3D icons listed below for the same items; review sheets in `visual-review/menus/` |
| Enchant shop buttons (`shop_*`) | 28 | `art/ui/enchant_icons.py` | **original flat 16x16 (2026-12-15)**: tool tabs, +n buttons, Max, Prestige, badges |
| Legacy enchant icons (`ench_*` of enchants that no longer exist) | 100 | `art/assets/icons.py` enchants | unused: no menu shows them |
| Perk cards and ability badges (`perk_*`, `ability_*`) | 46 + 6 | `art/assets/icons.py` perks, buttons | **original 3D (2026-12-14)**: school medallions with emblems |
| Vouchers (rank, timed rank, perk tickets, ability box, generator slots), crate elixirs, rings | 15 + 6 + 10 | `art/assets/icons.py` vouchers, elixirs, rings | **original 3D (2026-12-14)**; rank vouchers now exist for the current ranks (Disciple … Emperor); the unused ocean-rank vouchers were removed. Ring-zone tiles (`ringzone_1..18`, `_locked`): `icons.py ringzones`, original 3D |
| Other currency and resource icons (keys, crates) | ~30 | `IconGen.java`, `build-pack.ps1` | inherited |
| Zone / selector tiles (38 ores, 38 crops, 45 pond catches × locked / open / selected) | 363 | `art/assets/zones.py` | **original 3D (2026-12-14)** |
| Omnitool 3D skins (pickaxe / hoe / rod × 28 upgrade tiers × stages) | 560 textures, 420 item defs | `resourcepack/pets/ToolGen.java` | **superseded** — `tools.yml` uses the original 3D tools from `art/pickaxes` and `art/hoes_rods` ([TOOL_CATALOGUE.md](TOOL_CATALOGUE.md)); the old files stay only as unused fallbacks |
| Pets (3D models and menu icons) | 91 + 91 | `art/assets/pets.py` (sources `art/assets/pets/`) | **original 3D (2026-12-14)**, matching the pets' cultivation names |
| Egg icons (and locked looks), Dragon Egg | 26 + 1 | `art/assets/eggs.py` (sources `art/assets/eggs/`) | **original 3D (2026-12-14)** |
| Fish (8 rarities) | 8 | `art/assets/icons.py` fish | **original 3D (2026-12-14)** |
| Christmas skins / sets (`xmas_*`, `set_*`, `christmas_case`) | ~30 | `resourcepack/xmas3d.ps1` | inherited (seasonal) |
| Item models (JSON) for all of the above | 2,089 | generators above | follow their textures |

## World / entities

| Asset | Files | Generator / source | Status |
|---|---:|---|---|
| Atlantis armour sets (equipment textures, humanoid + leggings) | 240 | `resourcepack/atlantis/AtlantisGen.java` | **superseded** — all 120 sets are original worn 3D armour from `art/armour/` ([ARMOUR_CATALOGUE.md](ARMOUR_CATALOGUE.md)); flat textures kept as shader-less fallbacks |
| Generator block appearances | 75 + 7 overlays | `art/assets/generators.py` | **original 3D (2026-12-14)**: item displays over the vanilla blocks |
| Legacy overlay (pack formats 32–45) | 14 | `build-pack.ps1` | tech |

## Original AscendingGens assets

Namespace `ascending`, sources in [`art/`](../art/README.md).

| Asset | Source | Status | Review |
|---|---|---|---|
| "Ascendant" display typeface (A–Z, 0–9, punctuation) | `art/.../Typeface.java` | experiment, superseded (not in pack) | [source render](visual-review/source/typeface.png) |
| Logo: Ascension Seal emblem + wordmark + tagline | `art/.../Logo.java` | experiment, superseded (not in pack) | [source render](visual-review/source/logo.png) |
| Nine cultivation-realm emblems | `art/.../RealmEmblems.java` | experiment, superseded (not in pack) | [source render](visual-review/source/realm_emblems.png) |
