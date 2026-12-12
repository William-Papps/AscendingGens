# Phase 14D - Real pets

Drop the new `AbyssalGens.jar` into `plugins/` and restart. Nothing to configure.

## What changed
Your equipped pets were floating item icons. Now they are **real mobs** that follow you:
- Pets with a spawn egg icon are that mob (as a baby where it has one).
- The other pets are the closest-looking mob. For example: octopus is a squid, kraken is a small elder guardian, hermit crab is an armadillo, seagull is a parrot, Poseidon's Steed is a skeleton horse.
- Each pet has its name above its head, with its forge colour (Golden, Rainbow ...).
- **Walking pets** walk after you with their own pathfinding. If you get more than 14 blocks ahead, change height a lot, fly or glide, they hop next to you.
- **Fish and flying pets** (fish, squid, dolphin, guardian, allay, parrot, bee, ghast, phantom ...) swim or fly beside you at shoulder height and bob up and down.
- Big mobs are shrunk to pet size. **Huge** pets are 1.7x bigger and glow.
- Forged pets give off sparkles in their forge colour. Rainbow pets cycle colours, and forge level 3 and up also glow.
- How many pets follow you is still the `followers` setting, and `/pets` hide still hides them.

## Pets are only for looks
They can't be hurt, set on fire, pushed, leashed, ridden, fed, renamed or bred, and they don't attack, target anyone, drop items, lay eggs, teleport by themselves (endermen) or turn into other mobs (piglins in the overworld).

They are never saved with the world. They're removed when you log out or the server stops, and any left over from a crash are cleaned up on start. On Peaceful, hostile pets (drowned, wither skeleton ...) show as a fox or allay instead, because hostile mobs vanish there.

## Test checklist
- [ ] Equip a few pets: real mobs follow you, with names
- [ ] Sprint, jump down a cliff and `/fly`: they keep up or hop next to you
- [ ] `/mine` or `/is home` (a long teleport) or a world change: they come with you
- [ ] Hit them, lead them or right-click them: nothing happens
- [ ] Forged pets have coloured sparkles, and huge pets are big and glowing
- [ ] Unequip, or hide pets: they vanish. Log out and back in: they come back
