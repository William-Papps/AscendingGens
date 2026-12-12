# Custom art: tool skins, enchant pictures and pets

Put your art in `resourcepack\custom\` and run the build script. That folder is **never deleted**: the script only rebuilds `resourcepack\pack\`. The script makes:
- the resource pack, with all the model files written for you;
- `resourcepack\custom-models.yml`, which tells the plugin which items get your art.

## The folders
```
resourcepack\custom\
  tools\      pickaxe_11.png, hoe_3.png, rod_12.png (+ rod_12_cast.png)
  enchants\   token_greed.png, explosive.png ...
  pets\       turtle.png  (flat)   or   kraken.json + its textures (3D, from Blockbench)
  assets\     anything else, copied into the pack as-is (advanced)
  IDS.txt     every file name you can use
```
**File names matter.** Open `custom\IDS.txt` to find the exact names. It lists:
- every tool number (1-28 per tool);
- every enchant id;
- all 252 pet ids.

Names are lower case, like `token_greed.png` or `huge_turtle.png`.

### Tool skins (`custom\tools\`)
- Name the file `pickaxe_N.png`, `hoe_N.png` or `rod_N.png`. N is the tool number in Tool Upgrades, 1-28.
  - Tools 1-10 already have pack art; yours replaces it.
  - Tools **11-28** have no art yet, so they're the best place to start.
- Size: **16×16** (vanilla style) or **32×32**. Draw the tool diagonally like vanilla tools, with a transparent background.
- Rods: also make `rod_N_cast.png`, the rod with the line out. Without it, the normal picture is used for both.

### Enchant pictures (`custom\enchants\`)
- Name the file `<enchant id>.png`, for example `token_greed.png` or `credit_finder.png`.
- Size: 16×16 or 32×32, like an inventory icon.

### Pets (`custom\pets\`)
Pets with custom art float next to you as **your model** instead of the glass cube. Your art also shows in `/pets`, the egg menu and the hatch reveal.
- **Flat pet:** `<pet id>.png`, a 16×16 or 32×32 picture. Easy, and it looks like a floating item.
- **3D pet (better):** make it in **Blockbench** (free, blockbench.net):
  1. New → **Java Block/Item**. Build the pet out of cubes and paint the texture.
  2. In **Display**, set the **Fixed** view to look right. That's the view the floating pet uses.
  3. File → Export → **Export Block/Item Model**. Save it as `<pet id>.json` in `custom\pets\`.
  4. Save the texture PNG in the same folder. The script fixes the texture paths for you.
- Huge pets have their own ids (for example `huge_turtle`). Give them their own file, even if it's a copy.
- Want animated, walking pets? That needs a paid plugin like ModelEngine. These models float and spin.

## Making the art
| Tool | Price | Good for |
|---|---|---|
| Aseprite | paid | pixel art (the best) |
| LibreSprite / Piskel | free | pixel art |
| Blockbench | free | 3D pets, and can paint pixel textures too |

Tips:
- Keep the vanilla style: an outline that's darker than the fill, 2-3 shades per colour, and no blur or anti-aliasing.
- Save as PNG with a transparent background.

## Building and using it
1. Run the build script:
   ```
   powershell -File resourcepack\build-pack.ps1
   ```
   It prints "Custom art: X tool skins, Y enchant icons, Z pets".
2. Upload the new `resourcepack\AbyssalGens-Pack.zip` (for example to mc-packs.net). Put its link and the new SHA-1 into `config.yml` → `resource-pack` (`enabled: true`).
3. Copy `resourcepack\custom-models.yml` to `plugins\AbyssalGens\` on the server.
4. Restart, or run `/abyss reload`. Players get the new pack when they join.

Good to know:
- Custom looks only show while `resource-pack.enabled` is true. With the pack off, everything keeps its normal Minecraft look, so nobody sees purple-black "missing" cubes.
- `custom-models.yml` overrides `model:` lines in `tools.yml`. You never need to edit `enchants.yml` or `pets.yml`, so updates that replace those files keep your art.
- Wrong file name? The script warns you about tool files that aren't named `pickaxe_N`, `hoe_N` or `rod_N`. A pet or enchant name with a typo just won't show up. Check it against `IDS.txt`.
