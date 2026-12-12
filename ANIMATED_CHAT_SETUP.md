# Phase 18K: truly animated chat, slower animations

## Chat lines now move
Minecraft can't change a chat line after the server sends it. So the animation now runs on each player's screen, using a text shader in the resource pack.

- **With a set on:** your rank tag, prestige, name, the set's symbol and your message keep moving in the chat box, in the set's style:
  - Candy Cane: stripes drift along.
  - Holly: fairy lights chase.
  - Pink: a heartbeat pulse.
  - Northern Lights: aurora curtains sway.
  - The other sets move the same way as their head tag.
- **Ranks and staff without a set:** your tag, name and prestige (and staff messages) get a white shine passing through.
- **Everything else** (other players' plain chat, menus, signs) looks exactly as before.
- **Versions:** it works on Minecraft **1.21.7–1.21.11**. Other versions, and players who decline the pack, still see the coloured letters, just not moving.

## Slower
- **Letters:** the head tag, chat bubble and case-menu previews now step 3× slower (every 0.3 s).
- **Bob and glow:** the bob and the glow behind the tag take twice as long.
- **Particles:** the particle ring circles about 2.5× slower and spawns half as often.
- **Chat animation:** it's gentle too. A shine passes about every 6–8 seconds, and colours drift slowly.

## Install (jar + pack this time)
1. **Pack:** upload `resourcepack/AbyssalGens-Pack.zip` to mc-packs.net and set `config.yml` → `resource-pack` `url` and `sha1: 0067ec26a70bdff78570e34607ac8969c5b55777`.
   - This zip also includes the 3D Christmas tool skins.
2. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
3. **Client:** rejoin and accept the pack.

## Test
1. Wear a set (try Candy Cane or Northern Lights) and type in chat. The line should keep moving in the chat box, and also when you open chat (T).
2. Check other chat, menus, item names and signs look normal.
3. Check the head tag, bubble and particles are calmer than before.

**If text breaks:** if all text looks wrong, or the pack fails to load (an error toast saying "Resource reload failed"), tell me your Minecraft version. Remove the pack url to go back to normal in the meantime.
