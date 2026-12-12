# Phase 14C - Anti-cheat

Drop the new `AbyssalGens.jar` into `plugins/` and restart. It works right away with no config.

## What it catches
| Check | Catches | What happens |
|---|---|---|
| **Fly** | flying up higher than a jump, hovering, gliding down slowly, walking on water | flagged, pulled back to the last spot on the ground |
| **Speed** | moving faster than sprint-jumping allows (Speed potions, ice and Dolphin's Grace are allowed for) | flagged, pulled back |
| **Timer** | sending more than ~23 movement packets a second (measured over 10 s) | flagged |
| **Nuker / FastBreak** | more than 3 mine/farm blocks in one tick, or more than 24 a second | those breaks are **refused**: no block, no reward |
| **Reach** | breaking blocks more than 6.2 blocks away | refused |
| **AutoClicker** | more than 30 clicks a second | flagged |

Things that never false-flag:
- Creative and spectator mode, `/fly`, elytra, Riptide, vehicles, Levitation and Slow Falling.
- Water, ladders, vines, cobwebs, scaffolding, slime blocks and beds.
- The moments after a teleport, join, respawn, knockback or damage.

## Alerts (no spam)
- Who gets them:
  - staff rank **Mod and higher** (`/setrank`);
  - ops;
  - anyone with `abyssalgens.anticheat.alerts`.
- A player only triggers an alert once their violation level (VL) passes that check's level. A single odd move isn't reported.
- **One alert per player per check every 20 seconds.** Anything in between is counted and shown as "+N more" on the next alert.
- **At most 15 alerts a minute server-wide.** After that, one "alerts are being held back" note is sent.
- Click an alert to `/tp` to the player.
- VLs drop by 0.2 a second, so a clean player goes back to 0 by themselves.
- Every flag, including ones that didn't make an alert, is written to `plugins/AbyssalGens/anticheat.log`.

## Commands (Mod+)
| Command | |
|---|---|
| `/ac alerts` | turn your alerts on/off |
| `/ac info <player>` | their VLs per check, and their ping |
| `/ac reset <player>` | clear their VLs |
| `/ac top` | the most suspicious players online |

## Settings (optional)
Add these to `config.yml`. All of them are optional, and the values shown are the defaults:
```yaml
anticheat:
  enabled: true
  alert-rank: mod             # lowest staff rank that gets alerts
  alert-cooldown-seconds: 20
  max-alerts-per-minute: 15
  setback: true               # pull flyers/speeders back
  kick-vl: 0                  # kick when a check's VL reaches this (0 = never kick)
  decay-per-second: 0.2
  log: true
  speed-max-bps: 8.6
  timer-max-packets: 235      # per 10 seconds
  nuker-max-per-tick: 3
  nuker-max-per-second: 24
  max-reach: 6.2
  max-cps: 30
  checks: {fly: true, speed: true, timer: true, nuker: true, reach: true, autoclicker: true}
```
Kicking is off by default. Watch the alerts for a few days first, then set `kick-vl` (e.g. 40) if you want it.

## Test checklist
- [ ] Normal mining, farming, fishing, parkour and swimming give no alerts (check `/ac info <you>`)
- [ ] Give a Mod rank: they get alerts, and Helpers don't
- [ ] A fly or speed client gets pulled back and one alert shows; repeating within 20 s shows "+N more", not new lines
- [ ] `/ac alerts` toggles your alerts
