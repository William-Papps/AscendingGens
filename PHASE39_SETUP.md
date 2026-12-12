# Phase 39: chat and tab cosmetics deleted

## Install
1. Stop the server.
2. If you might want the sets back one day, download `plugins/AbyssalGens` (player files and `cosmetic-ah.yml`) first. The deletion can't be undone.
3. Upload `build/libs/AbyssalGens-1.0.0.jar` to `/plugins` and delete the old jar.
4. Start the server.

## What changed
**The 10 cosmetic sets are gone:** Yellow, Green, Blue, Pink, Black, Gingerbread, Candy Cane, Frostbite, Holly and Northern Lights. They changed the rank tag colour, name and prestige colour, chat colour, glow, the halo and sparks above the head, and the chat bubbles. All of that is removed, so everyone shows their base look: their LuckPerms rank prefix (with its own shine) and normal chat.

- **Owned copies are deleted with no refund.** A player loses them, and anything they were wearing, the next time they join. They get a message that chat and tab cosmetics were removed and their Omnitool skins are still theirs. Players who are offline lose nothing they can see in the meantime, because sets don't exist any more.
- **`/ah` listings of sets are deleted** on start, with no refund. The console logs it.
- **The Christmas Case** only has the 3 Omnitool skins now.

**What's kept:**
- **Omnitool skins:** Candy Cane Hoe, Rudolph Pickaxe and Christmas Lights Rod. You can still win, wear, sell and buy them on the `/ah`.
- **Armor sets** (`/armor`) haven't changed.

## Test
- [ ] Join on an account that owned or wore a set. You get the removal message, your chat and tag look normal, and you have no glow, halo or chat bubbles.
- [ ] `/cosmetics` only shows the 3 Omnitool skins. Owned skins still work on the Omnitool.
- [ ] `/ah` (Cosmetic AH) only lists skins.
- [ ] The Christmas Case preview shows only the 3 skins, and opening one gives a skin.
- [ ] `/armor` works as before.
