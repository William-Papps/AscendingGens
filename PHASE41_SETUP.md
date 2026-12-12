# Phase 41: A 3D model for every tool level

Every upgrade level of every tool now has its **own 3D model**. That's 28 tools × 5 levels for the pickaxe, the hoe and the rod: 420 looks, plus a cast version of every rod.

## How the levels change
Each level is a bit bigger than the one before, and adds new parts:

| Level | What it adds |
|---|---|
| **I** | The plain tool. |
| **II** | A wrapped grip, a metal collar under the head and bright sharpened edges. The rod gets line guides. |
| **III** | A pommel on the end of the handle, a set gem in the head and a ridge along the top. The rod gets a crystal tip and a gem on the reel. |
| **IV** | More points: a spike on top of the pickaxe, and a back spur on the hoe, whose blade splits into two teeth. The rod gets a fancy lure. Theme decorations appear too: rope, coral, kelp, crystals, pearls, ice, gold trim, lava cracks, runes, tentacles, a trident and more. |
| **V** | It glows: the gem, the pommel, the rod tip and the lure give off light in the dark. The pickaxe also gets extra spikes. |

- Later tools start bigger and fancier, so tool 28 at level I already beats tool 1 at level V. Tools 11–28 get their theme decorations from level III.
- The hoe is shaped like the normal Minecraft hoe: the head runs left from the top of the handle and the blade hangs down at its end.
- The rod shows its line and bobber in the menu. When you cast, the line comes off the model.
- Players on 1.20.6–1.21.3 see the 3D models too.

## Wearing a level
- Your Omnitool shows the **newest level you've bought** and changes as soon as you buy the next one.
- In **Tool Upgrades**, every slot now shows **that level's own model**.
- Click any level you own to wear exactly that one, and its lore says "✔ Wearing this look".
- If you pick a lower level of your current tool, you keep it until you buy your next upgrade. A level of an older tool stays on until you click another level.
- Players who had picked an older tool before this update now see its level V.
- Ascend resets the look like before. A worn Christmas skin still shows over everything.
- The Omnitool menu, Perks and Abilities show the level you're wearing.

## Settings
- Art in `resourcepack/custom/tools` (custom-models.yml) still replaces a tool's look at every level.
- To go back to the old flat tools (for example if you keep the old pack), add `tool-level-models: false` under `resource-pack:` in `config.yml`, then run `/abyss reload`.

## Install
1. **Pack first.** The models are new, and players with the old pack would see purple-and-black cubes.
   - Upload the new `resourcepack/AbyssalGens-Pack.zip` (7.1 MB) to the same place as before.
   - In `config.yml`, set `resource-pack: sha1:` to `c4ab297d1a60b5b14d6775e6f9cf614be0021531`.
2. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.

## Test
- [ ] Open **Tool Upgrades** for the pickaxe, the hoe and the rod. Each slot shows its own model, and I → V clearly gets bigger and fancier. Check a later page too (tools 11–28).
- [ ] Hold the Omnitool in first person and in F5 for all 3 modes (press F to switch). It should sit in your hand like a normal tool.
- [ ] Buy an upgrade. Your tool changes to the new level straight away.
- [ ] Click a lower level you own. You wear it and its lore says "✔ Wearing this look". Click your newest level to go back.
- [ ] Cast the rod. The line on the model disappears while the real line is out.
- [ ] Hold a level V tool somewhere dark. The gem should glow.
