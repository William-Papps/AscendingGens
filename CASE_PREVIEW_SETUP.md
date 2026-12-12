# Phase 18F: Equal chances, spread-out layout, /warps preview, animated case

## Every set is the same chance
- **Chances:** all 10 sets are now **10%** each.
- **Rarity:** Common, Rare, Epic and Legendary are still shown as a label. Epic and Legendary wins are still announced.

## Spread-out layout
The sets sit in a 3-4-3 diamond with gaps between them, Commons on top and Northern Lights last:

```
 .  #  .  #  .  #  .
 #  .  #  .  #  .  #
 .  #  .  #  .  #  .
```

The bottom row has three buttons:
- **Go to the Case** (left): warps to the room.
- **Open a Case** (middle).
- **Your Cosmetics** (right).

## Animated
While the menu is open, it updates every 2 ticks:
- **Set names:** each set's name slides through its colours.
- **The hover:** the preview moves (Rank Style and Chat Color), and the Glow dot shows the current glow colour, cycling for multi-colour sets. So hovering a set shows it animated.
- **The title item:** it animates red, white and green.
- **The border:** red, green and gold lights chase round the edge.
- **The spin:** the prizes slide in their colours too.

## Preview from /warps
- **Left-click** the Christmas Case in `/warps`: warps there, the same as before.
- **Right-click** it: opens the case menu to preview every set, chance and Winners list, **even while the case is locked**.
- **While locked:** the **Open a Case** button stays locked for players, and the info says "preview only, coming soon!".

## Test
1. Upload the new jar (delete the old AbyssalGens jar first) and restart.
2. In `/warps`, right-click the Christmas Case: the preview opens. Hover a set and watch the colours move.
3. Every set says **Chance: 10%**.
4. On a normal player, while the case is locked, the preview works but **Open a Case** says it's locked.
