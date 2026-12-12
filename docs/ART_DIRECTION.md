# AscendingGens — Art Direction

> **Owner: the visual development workflow (Codex, 2026-12-13).** Technical sessions don't produce final art; they
> integrate art through the asset IDs in [`ASSET_SPECIFICATION.md`](ASSET_SPECIFICATION.md). See CLAUDE.md,
> "Ownership boundaries".

> **We are reusing the engine, not the artwork.** AscendingGens must look and feel like an entirely separate,
> professionally developed game. A complete, original resource pack is a **core development requirement**, not an
> optional cosmetic pass. (Project owner, 2026-12-13.)

Progress against this document: [`ASSET_INVENTORY.md`](ASSET_INVENTORY.md). In-game evidence:
[`visual-review/`](visual-review/).

## 1. What must be original

Every custom graphical asset inherited from the original Gens server is replaced by a new AscendingGens design: GUI
backgrounds, menu frames and borders, navigation buttons, upgrade icons, currency icons, generator textures, custom
item textures, enchantment / technique icons, rank icons, progress bars, sidebar graphics, custom font glyphs, logos,
resource icons, decorative elements, custom models, animation assets and loading screens where applicable.

* Vanilla Minecraft textures may stay where they fit.
* **Never** recolour, re-hue or lightly modify an inherited custom asset, and never keep an inherited layout and only
  change its colours. Create the design from scratch.
* The inherited **delivery infrastructure** (pack hosting, SHA-1 checks, font-glyph menu backgrounds, custom model
  data, the zip tooling) may be reused.
* No copyrighted anime/game artwork and no unlicensed third-party assets. Reference images are mood only.

## 2. Artistic direction

Premium cultivation-anime games, eastern fantasy, celestial mythology. Elegant, mystical, premium.

**Motifs:** jade gemstones · ornate gold detailing · ancient spiritual symbols (original, not real script) · celestial
formations and constellations · flowing energy / qi · elegant eastern architecture · cloud motifs · lotus flowers ·
spiritual dragons · heavenly light · refined dark backgrounds.

**Avoid:** generic Minecraft-server graphics, neon, random gradients, bulky borders, amateur pixel art, clutter.

### Palette

| Role | Name | Hex |
|---|---|---|
| Background | Deep charcoal | `#121015` (base) · `#1B1820` (raised) · `#0A090C` (deepest) |
| Primary | Jade | `#3FCB8E` · light `#9FEBC6` · deep `#14714D` |
| Primary | Gold | `#E2B655` · light `#FFE3A1` · deep `#9C6F25` |
| Text / highlight | Ivory | `#F3EAD7` · muted `#B9AE98` |
| Accent | Celestial purple | `#9B7BFF` · deep `#4B2F9E` |

**Rarity colours** (supporting, used for frames, glows and gem cores — always on charcoal, never as large fills):

| Common | Uncommon | Rare | Epic | Legendary | Mythic | Divine |
|---|---|---|---|---|---|---|
| Ivory `#CFC6B4` | Jade `#3FCB8E` | Azure `#5AA9E6` | Celestial `#9B7BFF` | Gold `#E2B655` | Crimson `#E0566A` | White-gold `#FFF3C4` + halo |

**Realm colours** follow the ascent from earth to heaven: Mortal (stone ivory) → Qi Awakening (pale jade) → Foundation
(jade) → Core Formation (gold) → Nascent Soul (pale gold) → Spirit Ascension (lilac) → Immortal (celestial purple) →
Celestial Sovereign (deep violet with gold) → Divinity (white-gold with halo).

Rarer and more powerful things look progressively more impressive: more gold filigree, stronger inner light, more
layers of halo, finally animated light.

## 3. Interfaces

Each interface is designed for its own job, not stamped from one template:

1. What is the player trying to do here? 2. What information matters most? 3. How can the layout be clearer than a
grid of slots? 4. How does the theme show? 5. Is it still intuitive with normal Minecraft clicks?

* Strong visual hierarchy: one focal element, then primary actions, then details.
* Readable typography: vanilla font for body text (ivory on charcoal), original display glyphs for headings.
* Intentional spacing: empty slots are composition, not filler. Decor never looks clickable; clickable slots always
  read as sockets.
* Clear states: locked / available / active / maxed are distinguishable without reading the tooltip.
* Every major system gets a recognisable interface of its own: cultivation, runes, bloodlines, companions, artefacts,
  constellations, generators, spiritual techniques. Shared language: charcoal lacquer panels, thin gold filigree
  frames, jade sockets, ivory labels.

## 4. Asset pipeline

Source of truth: [`art/`](../art/README.md) — editable generators and source files, never hand-edited PNGs only.

* **Procedural vector art** (Java2D, antialiased, multi-layer: base, shading, filigree, glow) for GUI panels, frames,
  emblems, icons, symbols and formations. Shared toolkit: palette, jade/gold material shaders, cloud, lotus, filigree
  and halo primitives.
* **Resolution:** GUI art is authored at `RES` texels per GUI pixel (default 2) so panels are smooth instead of blocky;
  font glyphs declare their GUI height so the game scales them. Item icons 64×64.
* **Hand-authored pixel art** only where a crisp 16-px read is better (small inventory items), drawn deliberately.
* **Models:** Blockbench-compatible JSON item models for 3D items (generators, artefacts, companions).
* **Namespace:** `ascending` (`assets/ascending/...`). Inherited art stays in `abyssal` until replaced, then removed.
* Generated output goes to `resourcepack/pack/assets/ascending/`; `py resourcepack/zip-pack.py` builds the zip.

## 5. Quality control (every graphical milestone)

1. Create the original assets. 2. Build the pack. 3. Load it in the dev client (`dev/devenv.py`). 4. Capture in-game
screenshots. 5. Inspect alignment, readability, proportions, visual quality. 6. Refine weak designs. 7. Verify the
interactive slots still work (`agdev click`). 8. Commit, with the screenshots in `docs/visual-review/`.

A pack that loads is not proof of good design. An interface that renders is not proof it looks professional.
Placeholder graphics are never presented as finished.
