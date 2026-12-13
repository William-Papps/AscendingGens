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
| Sidebar (logo ×32 frames, 15 panel rows, cap, divider, header) | 50 | `resourcepack/icons/BoardGen.java` | `scoreboard/BoardSkin`, font `abyssal:board` | **interim** — inherited tablet layout re-themed (commit 4e7cd5e). Needs an original logo and sidebar design. |
| Menu buttons / navigation / category icons (`menu_*`, `gui_*`, `ms_*`, `perkui_*`, `petui_*`, `ringui`) | ~190 | `resourcepack/icons/IconGen.java` | `util/CustomModels` | inherited |
| Progress / placement icons (`istop*`, `gui_pity*`, `gui_tier*`) | ~35 | `IconGen.java` | various menus | inherited |
| Chat text animation shaders (`chatfx_64`, `chatfx_69`) | 4 | `resourcepack/chatfx.ps1` | `store/SetFx` | tech |
| Pack icon (`pack.png`) and pack description | 2 | `build-pack.ps1` | client pack list | inherited (description updated) |

## Items and icons

| Asset | Files | Generator / source | Status |
|---|---:|---|---|
| Enchant icons (`ench_*`, 40 enchants, plus per-currency variants) | ~120 | `IconGen.java` | inherited — becomes **spiritual technique** icons |
| Perk / ability icons (`perk_*`, `ability_*`) | ~60 | `IconGen.java` | inherited |
| Currency and resource icons (Tokens, Pearls, Shards, Credits, keys, vouchers, crates) | ~60 | `IconGen.java`, `build-pack.ps1` | inherited |
| Rank icons and vouchers (Tide … Leviathan) | 14+ | `IconGen.java` | inherited (ocean rank names too) |
| Zone / selector icons (ores, crops, fish per tier and state) | 124 textures, 363 item defs | `resourcepack/icons/ZoneGen.java` | inherited |
| Omnitool 3D skins (pickaxe / hoe / rod × 28 upgrade tiers × stages) | 560 textures, 420 item defs | `resourcepack/pets/ToolGen.java` | inherited |
| Pets (3D models and menu icons) | 91 + 91 | `art/assets/pets.py` (sources `art/assets/pets/`) | **original 3D (2026-12-14)**, matching the pets' cultivation names |
| Egg icons (and locked looks), Dragon Egg | 26 + 1 | `art/assets/eggs.py` (sources `art/assets/eggs/`) | **original 3D (2026-12-14)** |
| Fish | 8 | `build-pack.ps1` | inherited |
| Christmas skins / sets (`xmas_*`, `set_*`, `christmas_case`) | ~30 | `resourcepack/xmas3d.ps1` | inherited (seasonal) |
| Item models (JSON) for all of the above | 2,089 | generators above | follow their textures |

## World / entities

| Asset | Files | Generator / source | Status |
|---|---:|---|---|
| Atlantis armour sets (equipment textures, humanoid + leggings) | 240 | `resourcepack/atlantis/AtlantisGen.java` | inherited |
| Generator block appearances | — | vanilla blocks via `generators.yml` | vanilla (original generator art planned with Generator Mutations) |
| Legacy overlay (pack formats 32–45) | 14 | `build-pack.ps1` | tech |

## Original AscendingGens assets

Namespace `ascending`, sources in [`art/`](../art/README.md).

| Asset | Source | Status | Review |
|---|---|---|---|
| "Ascendant" display typeface (A–Z, 0–9, punctuation) | `art/.../Typeface.java` | experiment, superseded (not in pack) | [source render](visual-review/source/typeface.png) |
| Logo: Ascension Seal emblem + wordmark + tagline | `art/.../Logo.java` | experiment, superseded (not in pack) | [source render](visual-review/source/logo.png) |
| Nine cultivation-realm emblems | `art/.../RealmEmblems.java` | experiment, superseded (not in pack) | [source render](visual-review/source/realm_emblems.png) |
