# Phase 24A: Milestone textures

`/milestones` now uses custom textures from the pack.

## The milestone badges (in each category)
Every milestone is a hexagon badge with its category's colour around the edge.

| State | Badge |
|---|---|
| **Claimed** | A big green **check mark** with a sparkle. |
| **Reached, ready to claim** | A glowing gold badge with a bobbing **"!"** and shining sparkles (animated). Click it to claim. |
| **Not reached yet** | A dark badge with a **padlock** and a **progress ring** around it. The ring fills in 8 steps in the category's colour as you get closer to that goal. |

- The info item at the top right of each category now explains the badges.

## The other buttons
- **Category buttons** (in `/milestones` and at the top right of each category) are shining hex badges:
  - Mining: a pickaxe
  - Farming: a hoe
  - Fishing: a fish
  - Prestige: a gold star
- **Your Milestones** (the bottom of `/milestones`) is a checklist with a spinning gold seal.
- **Claim All** is a stack of gold coins with a check mark.
- **Credits from milestones** is a gold Credit coin.
- **Back** uses the same back arrow as the pet menus.

Without the pack, the menus look the same as before.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** upload `resourcepack/AbyssalGens-Pack.zip`, and set the new SHA-1 in `config.yml`:
   `cb753bddfed00cd35c3d7becba96e029a019578e`

## Test
1. **Main menu:** run `/milestones` and check the four category badges and the checklist at the bottom.
2. **States:** open a category and check:
   - claimed milestones show the check;
   - reached ones show the gold "!";
   - the rest show a padlock. The next goal's ring should be partly filled.
3. **Claim:** click a gold "!" badge. It should turn into a check.
4. **Buttons:** check Claim All, Credits and Back show their new icons.
