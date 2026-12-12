# Phase 18L: 120 Atlantic armor sets with 3D hats

## What's new
- **/armor now has 120 sets.** There are 30 Atlantic themes, and each comes in tiers I–IV.
- **Every helmet is a detailed 3D hat**, built from hundreds of small pieces. It sits on your head the way a carved pumpkin does.
- **The chestplate, leggings and boots** have their own painted textures in the theme's colours and pattern.

### The 30 themes, in unlock order
1. Castaway
2. Seashell
3. Beachcomber
4. Kelpwood
5. Crabclaw
6. Sea Captain
7. Coral Crown
8. Pufferfish
9. Sea Turtle
10. Squall
11. Moon Jelly
12. Pearl Clam
13. Riptide
14. Sharkbite
15. Lighthouse
16. Deep Diver
17. Seahorse
18. Sunken Gold
19. Whalesong
20. Prismarine
21. Nautilus
22. Narwhal
23. Stormcaller
24. Siren
25. Anglerfish
26. Abyssal
27. Kraken
28. Leviathan
29. Poseidon
30. Atlantis

### How the tiers differ
- **I:** the theme's own colours.
- **II:** silver trim, and a ring of pearls round the hat.
- **III:** gold trim, and a front medallion with a gem.
- **IV:** glowing prism trim, and a floating halo (or orbiting gem shards) above the hat.

### Menus
- The **Sets** menu shows each set's hat.
- So does the **Next set** preview in /armor.

## Balance (nothing lost)
- **The new list:** 120 sets replace the old 100.
- **Each level is still worth the same.** The max multis were raised so every level gives exactly what it did before:
  - Money: x150 → **x409**
  - XP: x250 → **x754**
  - Tokens: x100 → **x251**
  - Shards: x25 → **x47.6**
- **Players keep their progress.** They stay on the same set number and level. The set just has a new name and look.
- **Cost:** the cost formula is unchanged. The 20 extra sets go up to about 2B Shards for the very last level.

## Install (jar and pack)
1. **Pack:**
   - Upload `resourcepack/AbyssalGens-Pack.zip` to mc-packs.net.
   - In `config.yml` → `resource-pack`, set the new `url` and `sha1: 29e82f16fd9fc6c6a90d6ac3f4056c4f8e1abfa3`.
   - This zip still includes the animated chat and the 3D Christmas tools.
2. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
3. **armor.yml:** it updates itself to version 2. Your old file is saved as `armor-old.yml`. If you had changed any settings in it, copy them across.
4. **Client:** rejoin and accept the pack.

## Test
1. Run `/armor`, then open **Sets**.
   - Every icon should be a 3D hat.
   - Scroll through all 120.
2. Look at yourself in F5.
   - The hat should sit on your head.
   - The chest, legs and boots should show the set's textures, not vanilla leather.
3. Get a few sets ahead (or set your armor set with an admin command) and check some hats:
   - a tier I hat, for example Sea Captain;
   - a tier IV hat, which should have a glowing halo;
   - some big ones: Lighthouse, Diver, Kraken, Atlantis.
4. Check that the armor is still locked: you can't take it off, and it can't be dropped or lost.

**Without the pack:** players who decline the pack, and servers with `resource-pack.enabled: false`, see plain vanilla armor in the set's material instead.
