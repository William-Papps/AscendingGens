# Phase 18A: Christmas Case + /cosmetics

## The Christmas Case warp
- **Where:** a small floating snow island south of spawn at **0, 100, 600**. It's built **by itself on the first start**.
- **What's there:** the case chest in the middle on a candy-cane floor, a big decorated Christmas tree with a star, two small trees, presents, lamp posts and a fence around the edge.
- **Effects:** snow falls around the chest, red, green and white sparkles circle it, and an animated **❄ CHRISTMAS CASE ❄** hologram floats above it.
- **Getting there:** `/case`, `/warp case`, or the chest at the top of `/warps`.
- **Rebuilding:** `/abyss buildcase` builds it again (for example if you want a fresh copy).

## Opening it
- **Preview:** right-click (or left-click) the chest. It shows **every prize with its chance** and whether you already own it.
- **Open a Case:** costs **⛃ 300 Credits**. A row of prizes slides past the arrows, slows down and stops on what you won.
  - You get the prize the moment you pay, so closing the menu early loses nothing.
  - "Open another" in the result screen spins again.
- **Duplicates:** win something you already own and you get **⛃ 100 Credits** back.
- **Big wins:** sets and Legendary wins are announced to everyone.

## Locked until you release it
- **Locked:** players see 🔒 LOCKED and can't open it. Admins can still open it to test.
- `/case release` opens it to everyone and announces it in chat.
- `/case lock` locks it again.
- `/case open` (admin) opens the case menu from anywhere.

## What you can win (45 prizes)

| Category | The 10 |
|---|---|
| **Rank Styles**: your rank tag, name and prestige (✦P0) in sliding colours | Pink, Black, Yellow, Blue, Green, Candy Cane, Frostbite, Northern Lights, Gingerbread, Holly |
| **Chat Colors**: your messages in sliding colours | Pink, Black, Yellow, Blue, Green, Snowfall, Candy Cane, Mistletoe, Starlight, Midnight Frost |
| **Emojis**: type the code in chat | ☃ `:snowman:` ❄ `:snowflake:` ★ `:star:` ❤ `:heart:` ♛ `:crown:` ♫ `:music:` ⚡ `:zap:` ☠ `:skull:` ✿ `:flower:` ⚔ `:swords:` |
| **Glows**: coloured glowing outline | Pink, Shadow (black), Yellow, Blue, Green, Red, Snow, Ice, Candy Cane (red/white, changes colour), Rainbow (changes colour) |
| **Full Sets** (Legendary) | Pink, Black, Yellow, Blue, Green: that Rank Style plus that Chat Color in one win |

- **Rarity:** each prize is Common, Rare, Epic or Legendary. Rarer prizes are less likely, and the exact % is shown in the preview. Each full set is about 0.6%.
- **Single parts:** the 5 set colours can also be won one part at a time (Epic).
- **A Rank Style works for everyone:** a staff tag, a store rank tag, or "[MEMBER]" if you have no rank.

## /cosmetics
- **Categories:** Rank Styles, Chat Colors, Emojis, Glows and Sets. Click something you own to wear it, and click again to take it off.
- **Wearing:** you can wear one Rank Style, one Chat Color and one Glow at a time. Every emoji you own works in chat.
- **Sets:** clicking a set wears both parts (or just the part you own).
- **Your Look:** the top item previews your look. **Take Everything Off** resets you to your rank colours.
- **Christmas Case button:** warps you to the case.

## Staff
- **Admin+ staff own every cosmetic.** This also covers ops and `abyssalgens.admin`. `/staff cosmetics` opens them all.
- `/cosmetics clear <player>` (admin, works on offline players): shows everything that player has won. Click one to remove it, or **Remove All** (click twice).

## /prefix is gone
The old `/prefix` name styles are removed. Rank Styles and Chat Colors in `/cosmetics` replace them, and staff can wear any of them.

## Settings (config.yml, optional)
```yaml
cosmetics:
  case:
    price: 300              # Credits per case
    duplicate-refund: 100   # Credits back for something you already own
    released: false         # set by /case release and /case lock
```

## Test
1. Upload the new jar and restart. The console should say "Built the Christmas Case area".
2. `/case`: check the island and the hologram. Right-click the chest to see the preview with chances.
3. As an admin, open one and watch the spin. Then `/cosmetics` → wear a Rank Style, Chat Color and Glow, and type `:snowman:` in chat.
4. With a non-admin alt: the case says locked. Run `/case release` and it can open it. Run `/cosmetics clear <alt>` to remove its prizes.

**Next (18B):** the cosmetic Auction House in /cosmetics (list your cosmetics for Credits).
