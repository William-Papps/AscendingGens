# Phase 23C: Fishing minigames

This is the last of the three parts.

## How it works
- **Offers:** while you fish in the pond (auto fishing or by hand), a catch now and then brings up a minigame. You see a **🎣 MINIGAME!** title and a chat message.
- **To play:** **sneak**, or click **[PLAY]** in chat (or type `/fishgame`), within 15 seconds. If nobody answers, it swims away.
- **AFK fishers never get one:** they don't sneak, so only active players earn the extra Pearls.
- **Your rod keeps auto fishing** while you play.

## Rewards: about 2 minutes of fishing
- **A full game pays Pearls worth about 2 minutes of your own fishing.** The plugin tracks your average Pearls per catch and how many catches you make in 2 minutes. Lure and Tidal Wave count.
- **It scales with your multi:** better multis, pets, boosters, the hotspot and fishing events all raise your average, so they raise the reward too.
- **The reward follows your score.** Half a game pays half, and a great game pays up to **125%**.
- **The offer message** shows what it's worth, and `/fishgame info` shows what a full game is worth right now.

## The 3 minigames
| Game | How to play | Full reward | 125% |
|---|---|---|---|
| **Reel Rush** | A ◆ sweeps across a bar at the top of the screen. **Left-click** when it's in the green zone. The zone gets smaller and the ◆ faster after each reel. 3 misses ends it. 20 seconds. | 5 reels | 5 reels with no misses |
| **Jumping Fish** | 3D fish leap out of the water around your bobber. **Left-click** them in mid-air. Golden Koi count double. 25 seconds. | 8 fish | 10 fish |
| **Fish Frenzy** | A menu full of water. Fish pop up and swim away: **click** them. Golden Koi +3, **pufferfish -2**. It gets faster as it goes. Closing the menu ends the game. 20 seconds. | 20 points | 25 points |

- **Boss bar:** every game shows your score and the time left at the top of the screen.
- **Cooldown:** after a game there are 150 seconds before the next offer.
- **How often:** each catch has a 2% chance to bring one, and you need 10 catches before the first.

## Commands
- `/fishgame` (also `/fg`): play the minigame you were offered.
- `/fishgame info`: what a full game is worth for you right now.
- **Admins:** `/fishgame start <reel|jump|frenzy> [player]` starts one straight away, for testing.

## Settings (optional)
Everything has defaults in the code. To change them, add this to `config.yml`:
```yaml
fishing-minigames:
  enabled: true
  chance: 2.0            # % chance per pond catch to get an offer
  min-catches: 10        # catches before the first offer (to learn your average)
  cooldown-seconds: 150  # after a game
  offer-seconds: 15      # time to sneak and start it
  reward-minutes: 2.0    # a full game pays this many minutes of your fishing
  games:
    reel: true
    jump: true
    frenzy: true
```

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** no change. Keep SHA-1 `b79fb568e44186aff8c07633791ebd1898750192`.

## Test
1. **Each game:** cast into the pond, then run `/fishgame start reel`, `/fishgame start jump` and `/fishgame start frenzy` one at a time. Play each one, and check the boss bar, the result title and the Pearls you got.
2. **Worth:** run `/fishgame info` after 10 or more catches. A full game should match about 2 minutes of your fishing.
3. **Offers:** to see one quickly, set `fishing-minigames.chance: 50` and restart. Fish until you get the 🎣 MINIGAME! title, then sneak to start it. Set it back afterwards.
4. **Swims away:** ignore an offer for 15 seconds and check it says it swam away.
5. **Fish Frenzy:** close the menu mid-game and check it ends and pays for the score you had.
