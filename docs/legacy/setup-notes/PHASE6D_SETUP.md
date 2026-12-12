# Phase 6D – Resource Pack (custom tool skins)

## What's new
- **30 custom textures:** 10 ocean themes × Pickaxe, Hoe and Rod. All are original 16×16 pixel art.
- **The 10 themes, in upgrade order:** Driftwood → Coral → Kelp → Prismarine → Pearl → Glacier → Gilded Tide → Amethyst Abyss → Magma Vent → Leviathan.
- **Rods** have their own "cast" texture (no line hanging) while you fish.
- **`tools.yml` (version 2)** uses the new skin names and models. It updates itself, and the old file is kept as `tools-old.yml`. Players keep their upgrade levels; only the names and looks change.
- **When the pack is off**, every tool falls back to a normal vanilla item (wood → stone → copper → iron → … → netherite), so nobody sees broken textures.

## Files (in the project folder)
| File | What it is |
|---|---|
| `resourcepack/AbyssalGens-Pack.zip` | the pack to upload |
| `resourcepack/AbyssalGens-Pack.sha1.txt` | its SHA-1 |
| `resourcepack/build-pack.ps1` | rebuilds the pack; edit the colours at the top, then run `powershell -File resourcepack\build-pack.ps1` |

## Setup (about 2 minutes)
1. Upload `build\libs\AbyssalGens-1.0.0.jar` and restart. `config.yml` gets a new `resource-pack:` section (version 5).
2. **Host the pack.** It needs a direct download link. The easiest is **https://mc-packs.net**:
   - Upload `AbyssalGens-Pack.zip`.
   - Copy the **Download URL** and the **SHA-1** it shows.
3. Fill in `plugins/AbyssalGens/config.yml`:
   ```yaml
   resource-pack:
     enabled: true
     url: "https://download.mc-packs.net/pack/....zip"
     sha1: "f84b226f169df789a1f98bea959eb0c83b6f3902"
     required: false   # true = players must accept the pack to join
   ```
4. Run `/abyss reload` (or restart), then rejoin. You'll be asked to accept the pack.

**Other options:**
- You can set the pack in Minehut's **server.properties** (`resource-pack` and `resource-pack-sha1`) instead. In that case set only `enabled: true` and leave `url` empty.
- If you rebuild the pack, the SHA-1 changes. Upload the new zip and update `sha1`.

## Notes
- A player who declines the pack sees a purple/black cube for their tool. They get a chat tip on how to turn the pack on. Set `required: true` if you want everyone to have it.
- `enabled: false` turns the custom looks off everywhere straight away, even if players still have the pack.

## Test checklist
- [ ] The pack prompt appears on join, and accepting it shows the custom skins on the Omnitool.
- [ ] Tool Upgrades shows the right skin for each tier.
- [ ] Casting the rod switches to the cast texture.
- [ ] With `enabled: false`, tools are vanilla items.
