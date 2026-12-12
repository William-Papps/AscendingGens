# Floating block pets, /toggles, 60s summary, /prefix

## Setup
1. Put the new `AbyssalGens.jar` in `plugins/` and restart the server. Don't use `/reload`.
2. That's all. The old mob pets are cleaned up by themselves when the server starts.

Optional: in `staff.yml`, `prefix-min-rank: admin` sets the lowest staff rank that can use `/prefix`. It's admin if the line isn't there.

## What's new
### Pets are now flying mini blocks
- Pets are no longer animals. Each one is a small **spinning cube** that floats behind you at shoulder height. It bobs up and down and glides after you smoothly.
- What the cube looks like:
  - If the pet's icon is a full block, the cube is made of that block.
  - Otherwise it's a **glass cube** tinted in its egg's colour, with the pet's icon spinning inside.
- The pet's name floats above it, with its forge-level colour. Huge pets are 1.7× bigger and labelled **HUGE**.
- Huge and Void+ pets glow (Rainbow pets cycle colours) and sparkle.
- There's nothing to hit, push or ride, and the pets are never saved with the world.

### /toggles (also /toggle, /settings)
A menu where every switch is on by default. Click a switch to flip it.

| Toggle | What it controls |
|---|---|
| 60s Earnings Summary | The summary line every minute |
| Level Up Messages | The new "LEVEL UP! You are now Level X" line and its sound. It's sent at most once every 3s. |
| Big Proc Messages | Chat lines for big procs |
| Proc Sounds | The chimes when enchants proc |
| Reward Action Bar | The +Money/+Tokens line |
| Floating Pets | Your pets |
| Prestige Announcements | Other players' prestige broadcasts |
| Hatch Announcements | Huge and Void+ hatch broadcasts |
| Fishing Event Alerts | Frenzy and hotspot alerts |
| Milestone Reminders | Milestone reminders |
| Charity Shares | The action bar when someone's Charity enchant shares rewards with you. You still get the reward. |
| Sidebar Scoreboard | The scoreboard on the right |

- **Turn everything on** resets every switch.
- **Quiet mode** turns off every message, sound and announcement. Pets, the sidebar and the action bar stay on.
- Toggles are saved per player.

### 60-second earnings summary
- Every 60 seconds you get one line in chat:
  `⏱ Last 60s » $Money ◆Tokens ◉Pearls | N procs (hover)`
- **Hover over it** to see your totals, how many actions you did, and **every enchant that procced, with its count**, the most frequent first.
- You don't get the line if you earned nothing in that minute. You can turn it off in `/toggles`.

### /prefix (Admin and above)
- `/prefix` opens a menu of **18 animated styles**. Each one shows a preview of your tag, your name and a chat message.
- The styles are: Inferno, Ocean, Abyss, Toxic, Royal, Sakura, Galaxy, Sunset, Frost, Blood, Gold, Emerald, Rainbow, Void, Candy, Lava, Aurora, Monochrome.
- The style you pick recolours your **staff tag, name, chat message, prestige badge, head tag and tab-list entry**. It slides like the normal rank colours.
- Shortcuts:
  - `/prefix <style>` sets a style straight away (tab-completes);
  - `/prefix reset` goes back to your rank's own colours.
- If your staff rank drops below the minimum, the style turns off by itself.
- To give yourself access as an op, give yourself the rank first: `/setrank <you> admin`.

## Test checklist
- [ ] Equip pets. Spinning mini cubes float behind you, glide smoothly, and show their names. A Huge pet is bigger.
- [ ] `/toggles` → **Floating Pets** off: the pets vanish. Turn it on and they come back.
- [ ] `/toggles` → **Sidebar Scoreboard** off: the sidebar goes. It stays off after you rejoin.
- [ ] Turn off **Proc Sounds** and **Reward Action Bar**, then mine. It's silent and there's no action bar.
- [ ] Level up and the LEVEL UP line shows. Turn the toggle off and it stops.
- [ ] Mine for a minute and the summary line arrives. Hover over it and the procced enchants are listed.
- [ ] `/setrank <you> admin`, then `/prefix`: pick **Rainbow** and chat. The tag, name and message are all rainbow. `/prefix reset` reverts them.
- [ ] As a Mod, `/prefix` says only Admin and above can use it.
