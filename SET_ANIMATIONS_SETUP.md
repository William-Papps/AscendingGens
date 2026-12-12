# Phase 18J: animated chat, chat bubbles and head tags

## What changed
Every letter now gets its own colour, 10 times a second. Before, the whole tag slid one gradient about 3 times a second. Each set has its own style:

| Set | Style |
|---|---|
| Yellow | **Sunburst**: a quick sunbeam sweeps through, and glints pop on random letters |
| Green | **Breeze**: light rolls through the letters like wind through grass |
| Blue | **Ripple**: bright wave crests move along like water |
| Pink | **Heartbeat**: a "ba-dum" pulse that ripples out from the middle |
| Black | **Shadow**: smoky greys, a thin silver glint, and letters that flicker out |
| Gingerbread | **Icing**: white icing drizzles slide across, with a warm glaze shine |
| Candy Cane | **Stripes**: red and white barber-pole stripes march along |
| Frostbite | **Frost**: icy colours drift, and frost crystals glint on and off |
| Holly | **Fairy Lights**: red, green and gold chase along like Christmas lights |
| Northern Lights | **Aurora**: colour curtains sway and flow, with stars glinting |

Ranks and staff tags without a set also animate letter by letter now, with a white shine that sweeps through.

## Above your head (with a set on)
- **Halo:** a row of the set's symbols floats on top (for example ❅ ❆ ❄ ❆ ❅ for Frostbite). A twinkle runs along it and each symbol breathes.
- **Sparks:** a spark either side of your rank tag twinkles in turn.
- **Cascade:** the shine runs down the tag line by line (rank, then prestige).
- **Movement:** the tag slowly bobs and swells, and a soft glow in the set's colours breathes behind it.
- **Particle ring:** two sparkles in the set's colours circle the tag. Some sets also give off their own particle: Yellow wax sparks, Green happy sparks, Blue glow, Pink hearts, Black smoke, Frostbite snowflakes, Northern Lights end-rod stars.

## Chat
- **Chat lines:** your rank, name, prestige and message are drawn letter by letter in your set's style, with the set's symbol in front of the message.
  - A line can't move once it's in the chat box (Minecraft doesn't allow that). Each message is caught at a different moment of the animation, so no two look the same.
- **Hover:** hovering your name in chat shows which set you're wearing.
- **Chat bubbles:** with a set on, every message also pops up above your head in an animated bubble.
  1. It bounces in.
  2. Its letters keep moving in your set's style, with twinkling sparks either side, while it bobs.
  3. After 3–8 seconds (longer messages stay longer) it floats up and shrinks away.
  - A new message replaces the old bubble.
- **Previews:** the case menu shows each set's real animation when you hover (Rank Style, Head Tag halo and Chat Color lines). The Chat Bubble line is a short description.

## Settings (`store.yml`, optional, all on by default)
```yaml
nametag:
  set-effects: true      # halo, sparks, bobbing glow and particle ring
chat-bubbles:
  enabled: true
  max-length: 90         # longer messages are cut short in the bubble (the chat line stays whole)
```
You don't need to add these: leaving them out means "on".

## Install
1. Delete the old AbyssalGens jar.
2. Upload `build/libs/AbyssalGens-1.0.0.jar`.
3. Restart.

No pack change in this phase. If you haven't uploaded the 18I pack yet (3D tool skins), it's still `resourcepack/AbyssalGens-Pack.zip` with SHA-1 `66b11beb2fa1738abbfe205c342e2b43fd89ff33`.

## Test
1. `/cosmetics`: wear a set (try Frostbite, Candy Cane and Northern Lights).
2. Press F5: check the halo, sparks, bob, glow and particle ring above your head.
3. Type in chat:
   - The line is coloured letter by letter with the set's symbol in front.
   - A bubble pops up above your head and keeps animating, then floats away.
   - Hover your name to see the set.
4. Take the set off: the halo, particles and bubbles stop. Your rank tag still has the shine.
5. Hover sets in the case menu to see their animations.
