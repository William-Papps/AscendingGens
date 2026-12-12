# Phase 19B: custom icons for enchants, perks and abilities, a new perk roll, enchant symbols

## Enchant icons (135)
- **Every enchant has its own hand-drawn pixel-art medallion.** All 40 pickaxe enchants, 40 hoe enchants and 40 rod enchants, plus the key finders.
  - Each one has a shaded picture of what it does: a coin, a bomb, a magnet, a trident, a kraken tentacle, a breaking wave, a lantern, a dragon, and so on.
- **The rim shows the tier:**
  - Tier I: bronze.
  - Tier II: silver with rivets.
  - Tier III: gold with rivets.
  - Tier IV: amethyst with gem studs.
  - Tier V: rainbow and **animated**, with spinning sparkles.
- **The background colour shows the type:**

  | Colour | Type |
  |---|---|
  | Blue | Tokens |
  | Green | XP |
  | Pink | Shards |
  | Purple | Pearls |
  | Gold | Credits |
  | Orange | Explosive |
  | Brown | Layer |
  | Teal | Effect |
  | Red | Overload |
  | Sea blue | Fishing |
  | Ember | Momentum |
- **Key finders** are a key in the key's own colour.

## Enchant symbols
- **Every enchant also has its own symbol,** for example:
  - ⛃ Token Greed
  - ✹ Explosive
  - ♆ Poseidon's Fortune
  - ☾ Harvest Moon
  - ⌡ Lure
  - ❈ Kraken's Grasp
- **Colour:** each symbol is in its reward's colour.
- **Where it shows:**
  - before the name in the enchant menu;
  - in your tool's enchant list;
  - in the upgrade screen's title.
- **Unique per tool:** no two enchants on the same tool share a symbol. The key finders all use ⚷, coloured by key.
- To change one, add `symbol: "★"` to that enchant in `enchants.yml`.

## Perk cards (45)
- **Every perk is now a card with its own picture,** in the Perk menu, the Perk Index and the "are you sure?" screen.
- **The card border is its rarity colour,** with corner gems and rarity pips. Legendary cards have a gold glint sweeping across. Universal cards have an animated rainbow border.

## Abilities (6)
- **The 6 abilities have glowing, animated hexagon badges:**
  - XP Booster: an XP orb with an arrow.
  - Psycho Clone: three clones.
  - Token Booster: a token with an arrow.
  - Dragon Fury: a dragon breathing fire.
  - Tidal Wave: a breaking wave.
  - Luck of the Sea: a nautilus with a clover.
- They show in /abilities and in the Monthly Crate preview.

## New perk roll
- **The Roll button** is now a slot-machine lever, and the ticket packs are tickets (the biggest pack is gold).
- **When you roll:**
  1. Two golden pointers (bobbing up and down) mark the winning slot.
  2. A ring of lights runs around the reel, chasing and cycling through the rarity colours.
  3. The reel starts fast, slows down and clicks into place. The ticks get higher and add a bell near the end.
- **When it lands:**
  - The lights flash in the perk's rarity colour. Better perks flash longer, and Universal flashes rainbow.
  - Rare and up: a level-up sound.
  - Epic and up: a big title (e.g. **EPIC PERK!**) plus totem particles.
  - Legendary and up: fireworks and the challenge sound.
  - Universal: also a dragon growl.
- Turning the roll animation off still gives the instant result.

## Install (jar and pack)
1. **Pack:**
   - Upload `resourcepack/AbyssalGens-Pack.zip` to mc-packs.net.
   - In `config.yml` → `resource-pack`, set the new `url` and `sha1: 5a27e127b30e6017b7d2c2ba2ce46b519a95adcc`.
   - This pack still has everything from before (Atlantic armor, animated chat, Christmas tools).
2. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
3. **Client:** rejoin and accept the pack.

**Without the pack:** players who decline it (or `resource-pack.enabled: false`) see the old vanilla icons. The symbols still show.

## Test
1. Open the enchant menu on each tool. Check that:
   - every enchant has its medallion and its symbol before the name;
   - tier V ones shimmer.
2. Hover your tool and check that the enchant list shows the symbols.
3. Open the Perk menu and the Perk Index. Every perk should be a card.
4. Roll a perk. Watch the lights, the pointers, the slowdown and the flash at the end.
5. Open /abilities. The badges should glow.
