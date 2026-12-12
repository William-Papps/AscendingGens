# Abyssal Gens — Phase 1 Setup

Phase 1 adds the core plugin (`AbyssalGens.jar`): 4 currencies, gen-slot tracking, the animated blue scoreboard,
the flying sea life, and a void ocean world generator. It also covers the plugin list and the spawn build.

---

## 1. Plugins to install (Minehut dashboard → Plugins)

| Plugin | Needed? | What it's for |
|---|---|---|
| **FastAsyncWorldEdit (FAWE)** | Required | Building spawn fast. It replaces WorldEdit, so don't install both. |
| **WorldGuard** | Required | Spawn protection, PvP off, no crop trampling |
| **LuckPerms** | Required | Ranks. The scoreboard "Rank" line reads it. |
| **Multiverse-Core** | Required | Creates and loads the `spawn` world |
| **Citizens** | Install now, used in Phase 2 | Ore, Crop and Fish Selector NPCs |
| **DecentHolograms** | Optional | Floating text above the 3 entrances |
| EssentialsX | Optional | If you add it, block its economy commands (see below) |

**Don't install:** Skript, TAB, or any other scoreboard plugin. They would fight over the sidebar.
You don't need Vault or an economy plugin for Phase 1 because AbyssalGens stores the currencies itself.

> **If you install EssentialsX**, add these to `plugins/Essentials/config.yml`, then restart:
> ```yaml
> disabled-commands:
>   - balance
>   - bal
>   - money
>   - pay
> ```

### Upload AbyssalGens
1. In IntelliJ, open the **Gradle** tab and run **Tasks → build → build**.
   You can also run `.\gradlew.bat build` in the terminal.
2. The jar is created at `build/libs/AbyssalGens-1.0.0.jar`.
3. On Minehut, open **File Manager → plugins**, upload the jar, then restart the server.

---

## 2. Create the void ocean world

Run these in-game as an op:

```
/mv create spawn normal -g AbyssalGens
/mv tp spawn
```

On Multiverse 5, if `-g` isn't accepted, use `--generator AbyssalGens`.

The world is completely empty, and every block in it is **Warm Ocean** biome, so all water shows up bright aqua.
AbyssalGens then locks it to clear noon with no mob spawns. Make it the main spawn with:

```
/mv setspawn            (stand on the spawn pad after you build it)
/mvconfig firstspawnworld spawn
```

---

## 3. Spawn build guide (FAWE)

**Layout.** Every walking surface is at **Y = 100**, and the main island is centred on **0, 0**.

```
                 MINE (north, z -80 to -130)
                       │
 POND (west) ── MAIN ISLAND (0,0) ── FARM (east, x 72 to 152)
```

Tip: give yourself the wand with `//wand`, or type the positions in the way they're written below.
`//g` is short for `//generate`.

### 3.1 Main island (floating upside-down cone)
```
//pos1 -42,70,-42
//pos2 42,100,42
//g 55%prismarine,25%dark_prismarine,20%stone (x^2+z^2) < ((y+1)/2)^2 + 0.08*perlin(7,x,y,z,2,3,0.5)
```
Add a soil top layer and grass:
```
//pos1 -42,97,-42
//pos2 42,99,42
//replace prismarine,dark_prismarine,stone dirt
//pos1 -42,100,-42
//pos2 42,100,42
//replace prismarine,dark_prismarine,stone grass_block
```
Build the spawn pad. Stand at **0, 101, 0** and run:
```
//cyl 70%prismarine_bricks,30%dark_prismarine 10 1
//cyl sea_lantern 2 1
```
Optional: paint a sandy coastline by hand with `/brush sphere sand 2`, then `/mask grass_block`.
Run `/mask` with nothing after it to turn the mask off again.

### 3.2 Bridges (the three entrances)
Each bridge is 5 blocks wide, with prismarine wall railings on both sides.
```
# East -> Farm
//pos1 38,100,-2
//pos2 73,100,2
//set 80%prismarine_bricks,20%dark_prismarine
//pos1 38,101,-3
//pos2 73,101,-3
//set prismarine_wall
//pos1 38,101,3
//pos2 73,101,3
//set prismarine_wall

# North -> Mine
//pos1 -2,100,-80
//pos2 2,100,-38
//set 80%prismarine_bricks,20%dark_prismarine
//pos1 -3,101,-80
//pos2 -3,101,-38
//set prismarine_wall
//pos1 3,101,-80
//pos2 3,101,-38
//set prismarine_wall

# West -> Pond
//pos1 -78,100,-2
//pos2 -38,100,2
//set 80%prismarine_bricks,20%dark_prismarine
//pos1 -78,101,-3
//pos2 -38,101,-3
//set prismarine_wall
//pos1 -78,101,3
//pos2 -38,101,3
//set prismarine_wall
```
Put a sea lantern post every 6 blocks along the railings, and build an archway by hand at each entrance.
The DecentHolograms text can go on the archways later.

### 3.3 Farm (east), a flat 81×81 field
```
# Island underneath (square cone)
//pos1 72,80,-40
//pos2 152,99,40
//g 70%prismarine,30%dark_prismarine max(abs(x),abs(z)) < (y+1)/2 + 0.1*perlin(3,x,y,z,2,3,0.5)

# Farmland
//pos1 72,100,-40
//pos2 152,100,40
//set farmland

# 4 crop zones (tiers for the Crop Selector in Phase 2)
//pos1 72,101,-40
//pos2 91,101,40
//set wheat[age=7]
//pos1 92,101,-40
//pos2 111,101,40
//set carrots[age=7]
//pos1 112,101,-40
//pos2 131,101,40
//set potatoes[age=7]
//pos1 132,101,-40
//pos2 152,101,40
//set beetroots[age=3]

# Water channels every 9 rows (for looks; -r means real world coordinates)
//pos1 72,100,-40
//pos2 152,100,40
//g -r water (z+40)%9==4
//pos1 72,101,-40
//pos2 152,101,40
//g -r air (z+40)%9==4
```

### 3.4 Mine (north), a 51×51 walled quarry
```
# Island underneath
//pos1 -30,70,-135
//pos2 30,89,-75
//g 70%prismarine,30%dark_prismarine max(abs(x),abs(z)) < (y+1)/2 + 0.1*perlin(5,x,y,z,2,3,0.5)

# Ore body (Phase 2 makes it insta-break and regenerate)
//pos1 -25,90,-130
//pos2 25,99,-80
//set 55%stone,15%coal_ore,10%copper_ore,8%iron_ore,6%gold_ore,4%lapis_ore,2%diamond_ore

# Walls with a glowing stripe
//pos1 -26,90,-131
//pos2 26,101,-79
//walls prismarine_bricks
//pos1 -26,99,-131
//pos2 26,99,-79
//walls sea_lantern

# Entrance gap where the bridge meets the wall
//pos1 -2,100,-79
//pos2 2,101,-79
//set air
```
Fill the gap's floor at y=100 with prismarine bricks so the bridge connects.

### 3.5 Fishing pond (west)
```
# Island underneath (round cone)
//pos1 -145,75,-35
//pos2 -75,99,35
//g 60%prismarine,25%dark_prismarine,15%stone (x^2+z^2) < ((y+1)/2)^2 + 0.08*perlin(9,x,y,z,2,3,0.5)

# Sand bowl, then water inside it
//pos1 -145,92,-35
//pos2 -75,100,35
//g 85%sand,15%gravel x^2+z^2 < 0.8
//g water x^2+z^2 < 0.55 && y > -0.5

# Grass ring around the edge
//pos1 -145,100,-35
//pos2 -75,100,35
//g grass_block x^2+z^2 >= 0.62 && x^2+z^2 < 0.8

# Seagrass and glowing sea pickles on the pond floor
//pos1 -135,94,-25
//pos2 -85,94,25
//replace water 90%water,7%seagrass,3%sea_pickle[pickles=4,waterlogged=true]

# Lily pads
//pos1 -145,101,-35
//pos2 -75,101,35
//g lily_pad x^2+z^2 < 0.5 && random() < 0.03

# Wooden dock
//pos1 -95,100,-2
//pos2 -79,100,2
//set spruce_planks
```

### 3.6 Ocean floor, surrounding cliffs, border and ceiling
Stand at **0, 40, 0** and run:
```
//cyl dark_prismarine 195 1
```
Then stand at **0, 41, 0** and run:
```
//cyl water 195 6
```
Now add the seabed decoration:
```
//pos1 -195,41,-195
//pos2 195,41,195
//replace water 92%water,4%seagrass,2%sea_pickle[pickles=4,waterlogged=true],1%tube_coral_block,1%brain_coral_block
```
Build the cliff wall so nobody can see the edge of the world. Stand at **0, 40, 0** first.
FAWE takes a thickness as the last number:
```
//hcyl 60%prismarine,30%dark_prismarine,7%stone,3%sea_lantern 195 160 4
```
If your FAWE version rejects the thickness, run it 4 times with radius `192`, `193`, `194` and `195`.

Add the barrier ceiling and the world border:
```
//pos1 -200,200,-200
//pos2 200,200,200
//set barrier
/worldborder center 0 0
/worldborder set 400
```

### 3.7 Flying sea life (automatic)
The plugin spawns them by itself. There are dolphins, tropical fish in random colours, turtles,
glow squid, axolotls and pufferfish. They circle and bob above spawn, facing the way they swim, and players can't hurt or bucket them.
- Stand where you want the centre to be, then run `/abyss ambience setcenter`
- Change the types and counts in `plugins/AbyssalGens/config.yml` under `ambience.creatures`, then run `/abyss reload`

### 3.8 WorldGuard protection
Run these in-game:
```
/rg flag __global__ -w spawn build deny
/rg flag __global__ -w spawn pvp deny
/rg flag __global__ -w spawn trample-blocks deny
/rg flag __global__ -w spawn mob-spawning deny
/rg flag __global__ -w spawn fall-damage deny
/rg flag __global__ -w spawn natural-hunger-drain deny
```
Ops can still build. Phase 2 will handle breaking in the mine and farm itself.

---

## 4. Commands and testing checklist

| Command | Who | Does |
|---|---|---|
| `/bal` `/tokens` `/rubies` `/credits` | everyone | Your balance |
| `/tokens <player>` | everyone | Someone else's balance |
| `/tokens pay <player> <amount>` | everyone | Pay (Money/Tokens/Rubies; Credits can't be traded) |
| `/tokens give\|take\|set <player> <amount>` | op | Admin edit (works on offline players) |
| `/genslots [player]` | everyone | View gen slots |
| `/genslots add\|set\|setused <player> <n>` | op | Admin edit |
| `/abyss reload` | op | Reload config.yml |
| `/abyss ambience respawn\|clear\|setcenter` | op | Control the flying sea life |

Amounts can be written as `500`, `1.5k`, `2m`, `3b`, `1t`, `1qa`.

**Check that Phase 1 works:**
1. Join the server. The sidebar should show an animated blue "ABYSSAL GENS" title, your name, your rank, `0/20` gen slots and 4 currencies.
2. Run `/tokens give <you> 2.5m`. The scoreboard should show `2.5M` within half a second.
3. Run `/bal pay <friend> 100` and check that both of you get a message.
4. Run `/rubies set <you> 0`, then rejoin. The value should still be there (data saves on quit).
5. Run `/genslots add <you> 5`. The scoreboard should show `0/25`.
6. Fly up at spawn. Sea creatures should be circling, and hitting one should do nothing.

Player data is stored in `plugins/AbyssalGens/players/<uuid>.yml`.
