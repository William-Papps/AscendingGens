# Phase 8C – Pearl Hotspot schedule, hologram and catch pop-ups

## What changed

### Hotspot: every 30 minutes, for 10 minutes
- The hotspot is no longer always on. It shows up **every 30 minutes** and stays for **10 minutes**.
  While it's up it still moves around the pond every 2 minutes.
- When it starts, everyone sees a chat message with the boost and its X/Z position, plus a beacon sound.
  When it ends, a chat message says when it comes back.
- The first one comes 30 minutes after the server starts. Use `/abyss hotspot` to start one sooner.

### Hotspot hologram
A floating hologram sits right above the glowing ring and moves with it:
```
🔥 PEARL HOTSPOT 🔥
x3 Pearls
Fish inside the ring!
7:32 left
```

### Fish pop-up on every catch
- On every catch, a fish (cod, salmon, tropical fish or pufferfish) jumps out of the water toward you.
- Text above it shows the Pearls you got from that catch, for example `+1.2K ◆ Pearls`.
  Inside the hotspot it also says `🔥 Hotspot x3`.
- Only you see your own pop-ups, so a busy pond doesn't get cluttered. They disappear after about 1.5 seconds.

## Config (`gameplay.yml`)
Your current gameplay.yml doesn't have these keys yet, but they fall back to the defaults below, so you don't need to change anything.
To change them, add or edit:
```yml
fishing:
  hotspot:
    enabled: true
    every-minutes: 30      # how often it shows up
    duration-minutes: 10   # how long it stays
    radius: 3
    move-seconds: 120
    pearl-multiplier: 3
  catch-popup: true        # fish pop-up on each catch
```

## Admin commands
| Command | What it does |
|---|---|
| `/abyss hotspot` | Starts the hotspot now, or moves it if it's already up |
| `/abyss hotspot start [minutes]` | Starts a fresh one (custom length optional) |
| `/abyss hotspot stop` | Ends it and schedules the next one |
| `/abyss hotspot status` | Shows whether it's on or when the next one comes |

## Test checklist
1. Run `/abyss hotspot status`. It should say "off (next in about 30 min)" after a restart.
2. Run `/abyss hotspot`. Check for the chat announcement with coordinates, the glowing ring, and the hologram above it with a countdown.
3. Fish inside the ring. Check that the fish pop-up shows the Pearls and "🔥 Hotspot x3", and that Pearls are about 3x higher than outside it.
4. Fish outside the ring. The pop-up should show the Pearls without the hotspot line.
5. Have a second player fish next to you. Check that each of you only sees your own pop-ups.
6. Run `/abyss hotspot stop`. The hologram and ring should go away, and you should get the "cooled down" message.
7. Optional: run `/abyss hotspot start 1` and wait a minute to check that it ends by itself.
