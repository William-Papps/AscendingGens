# Phase 18B: Cosmetic Auction House

Players can now sell the cosmetics they win from the Christmas Case to each other for Credits, all inside `/cosmetics`.

## Selling
1. `/cosmetics` → open a category → **click a cosmetic you own**. This opens its options:
   - **Wear It / Take Off** (Emojis show how to use them in chat).
   - **Sell on the AH**, which shows the cheapest price it's listed for right now.
2. Pick a price with the **−/+ 10, 100, 1,000** buttons. Shift-click moves 10x as much. The price starts at the cheapest current listing, or 300.
3. Click **List it**. While it's listed, the cosmetic **leaves your cosmetics** (and comes off you if you were wearing it).

## Your listings
- Find them under `/cosmetics` → **My Listings**.
- Click a listing to take it down. You get the cosmetic back.
- Up to **10 listings** each.

## Buying
- Open the AH with `/cosmetics` → **Cosmetic AH**, or `/cosmetics ah`.
- **Filter:** the hopper switches between Everything, Rank Styles, Chat Colors, Emojis and Glows. There are pages if there are lots of listings.
- **Buying:** click a listing, then **click again** to buy it.
- **Limits:** you can't buy your own listings or something you already have.
- **The seller is paid straight away**, even if they're offline. If they're online they get a "Sold!" message.

## Staff
- **Selling:** Admin+ staff own every cosmetic, but they can only sell ones they actually won. Their free staff copies can't be listed.
- **Removing listings:** admins can **shift-click** any listing in the AH to take it down. The item goes back to the seller.

## Settings (config.yml, optional)
```yaml
cosmetics:
  ah:
    min-price: 10
    max-price: 1000000
    max-listings: 10
    tax-percent: 0      # % the server keeps from each sale
```
Listings are saved in `plugins/AbyssalGens/cosmetic-ah.yml`.

## Test
1. Upload the new jar and restart.
2. With an alt that won something from the case: `/cosmetics` → click it → **Sell on the AH** → set a price → **List it**. It should be gone from the alt's cosmetics and show in **My Listings**.
3. On another account: `/cosmetics ah` → click the listing twice. The buyer gets the cosmetic and the alt gets the Credits.
4. List another one, then take it down in **My Listings**. It comes back.
