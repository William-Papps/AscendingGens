# Jade Cloud tool prototype

Original sources generated with the built-in imagegen tool on 2026-12-13, not extracted
from the reference archive. Pickaxe, harvesting hoe and fishing rod share jade seals,
ivory cutting edges, antique gold fittings and charcoal lacquer. Sources are preserved
under `source/`.

Prompt set: production Minecraft texture, one complete orthographic front-side-profile
tool on transparency, roughly 64x64 logical pixel grid, jade/ivory/antique gold/charcoal,
gold inlay and jade pendant, no perspective, text, logos or separate particles. Pickaxe:
asymmetric crescent mining head and central hexagonal seal. Hoe: long left-facing
harvesting blade and short ivory counterweight. Rod: curved jade upper shaft, hexagonal
reel and visible line/float. Each image was generated separately with these constraints.

Rebuild from repository root:

```powershell
java art/jade-cloud/BakeJade.java
python resourcepack/zip-pack.py
```

The converter crops transparent margins, fits to 56 texels inside a 64x64 RGBA atlas,
uses nearest-neighbour sampling and thresholds alpha. Horizontal pixel runs become
textured cuboids with material-dependent depth (gold raised furthest). This is a relief
model, not a fully sculpted all-angle tool. The rod's cast variant removes the depicted
line/float so Minecraft's real bobber can take over. Its item definition selects that
variant using the vanilla fishing-rod cast property.

Model keys: `ascending:jade_cloud/pickaxe`, `ascending:jade_cloud/hoe`,
`ascending:jade_cloud/rod`. These are additive showroom prototypes; existing progression
tiers are not replaced until stage variants and gameplay visual checks are accepted.
The full inherited pack generator does not own these files: run this converter after
it and before zip-pack when performing a full rebuild.
