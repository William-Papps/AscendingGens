# Phase 42: Fish settings in config.yml

As you asked, fishing stays simple: **every catch just gives Pearls straight away**, and the fish that jumps out of the water shows how many you got. There's no fish bag, nothing goes into your inventory, and fish have no buffs.

What changed is that the fish settings were hidden code defaults. They're now written in `config.yml`, so you can change them.

## The new `fishing-luck` section
```yaml
fishing-luck:
  hotspot: 50            # luck % while fishing in the hotspot
  event-per-x: 10        # luck % per x of a fishing event (a x4 event = +40%)
  luck-of-the-sea: 100   # luck % while the Luck of the Sea ability is on
  per-rank: 5            # luck % per store rank (1st rank +5%, 2nd +10%, ...)
  announce-secret: true  # tell the whole server about a Secret catch
  rarities:
    common:    {chance: 70,   pearls: 1,    name: "Driftfin Cod"}
    uncommon:  {chance: 18,   pearls: 1.25, name: "Reedback Perch"}
    rare:      {chance: 8,    pearls: 1.75, name: "Azure Tang"}
    epic:      {chance: 2.8,  pearls: 3,    name: "Orchid Betta"}
    legendary: {chance: 0.9,  pearls: 5,    name: "Golden Koi"}
    mythic:    {chance: 0.25, pearls: 10,   name: "Ember Dragonfish"}
    divine:    {chance: 0.04, pearls: 25,   name: "Seraph Angelfish"}
    secret:    {chance: 0.01, pearls: 100,  name: "Voidscale Leviathan"}
```
- **chance:** the % of catches that are this fish. Common gets whatever is left of 100, but never less than 10.
- **pearls:** this fish's Pearl multiplier, on top of all your Pearl multis.
- **name:** the fish's name in the pop-up, the big-catch title, the Secret announcement and the fishing minigames.
- **Luck** makes Uncommon and rarer fish more likely: Rare and up get chance × (1 + luck), and Uncommon gets half of that.

These are the same values as before, so nothing plays differently until you change them. After editing, run `/abyss reload`.

## Install
1. Delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart. No pack change.
2. Your `config.yml` updates itself to version 15 on start and gets the `fishing-luck` section at the bottom. Nothing else in it changes.

## Test
- [ ] After the restart, `config.yml` has the `fishing-luck` section and says `config-version: 15`.
- [ ] Fish as normal. Every catch gives Pearls and the jumping fish shows the amount.
- [ ] Set `secret: chance` to `50`, then `/abyss reload` and fish for a bit. Secrets come often and are announced to the server. Set it back to `0.01` and `/abyss reload`.
- [ ] Change a `name` (e.g. `common`), `/abyss reload`, and the pop-up shows the new name.
