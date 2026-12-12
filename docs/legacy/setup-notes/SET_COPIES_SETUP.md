# Phase 18G: Multiple copies of a set, sell extras on /ah

## Winning a set again
- **No more refund:** winning a set you already have no longer gives ⛃ 100 Credits back. You get **another copy** of it.
- **The chat message:** for example "You won Blue Set (another copy! you have x2 - sell extras with /ah)".
- **The case menu:** the hover says **✔ You have x2**, and the info item says "Already have it? You get another copy to sell on the /ah".

## Copies everywhere
- **/cosmetics:** each set's icon shows how many you have as the item stack number, plus **Copies: xN** in the hover.
- **A set's options:** the set shows **Copies: xN**.
- **Wearing it:** any number of copies is the same set.

## Selling
- **Listing:** **Sell on the AH** lists **one copy**. The rest stay yours.
  - The sell button says how many you keep, or warns "It's your only copy!".
  - Selling your last copy takes the set off you if you're wearing it, the same as before.
- **Buying:** you can buy a set **even if you already own it**. It's just another copy. The AH shows "You have xN already."
- **Taking a listing down:** you get the copy back.
- **New command:** `/ah` (also `/auctionhouse`) opens the Cosmetic AH directly. `/cosmetics ah` still works.

## Admin: /cosmetics clear <player>
- **Click:** removes one copy.
- **Shift-click:** removes every copy of that set.
- **Remove All:** still takes everything.

## Saving
- **How:** each copy is saved as its own entry in the player file (`cosmetics.owned`).
- **Old files:** they load as 1 copy of each set, so nothing is lost.

## Test
1. Upload the new jar (delete the old one) and restart.
2. Open cases until you get a set you already have: you get "another copy" and no Credits.
3. `/cosmetics`: that set shows x2. Click it → **Sell on the AH** → list it. You still have x1.
4. `/ah` on another account: buy it, even if that account already has the set.
