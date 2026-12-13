# Minecraft commercial-use compliance (pre-launch evaluation)

> Evaluated 2026-12-13 against the official **Minecraft Usage Guidelines** (minecraft.net/en-us/usage-guidelines) and
> the **Minecraft EULA** (minecraft.net/en-us/eula), both read on that date. This is a technical reading, not legal
> advice. Mojang states that it "can't give advice" on whether a specific project complies; for a launch with real
> money, have a lawyer review this list. Nothing in the game was changed by this evaluation: every finding that touches
> monetisation is an **owner decision**.

## 1. The rules that apply to a paid Java server

The guidelines' "Servers and hosting" section lists the allowed ways to make money:

| Rule (paraphrased, guidelines "Servers and hosting") | Applies to AscendingGens |
|---|---|
| Charging for access is allowed if the price is the same for everyone | No paid access today. OK. |
| Donations are allowed if the donor gets nothing only they can use; server-wide goal rewards are fine | Store purchases are sales, not donations. Global boosters help everyone (OK). |
| **"Selling entitlements that affect gameplay provided they don't ruin other players' experience or give a competitive advantage in the game"** | **See finding A.** |
| Cosmetics may be sold, except capes or anything that looks like a player cape | No cape cosmetics found. OK. |
| Virtual currency may be sold if it has no real-world value, can't be cashed out or moved to other servers, and doesn't look like Minecoins | Celestial Jade: no cash-out, single server, original name. OK (see C3 on /pay). |
| Everything must be **suitable for all ages**; gambling is named as unsuitable | **See finding B.** |
| Players who pay real money must get an online payment and purchase history | Tebex keeps purchase records; see C1. |
| All content and pricing must be visible **before** a player joins | Needs a public store page; see C2. |
| You are responsible for player data privacy | Needs a privacy notice; see C4. |
| Don't hide or alter Minecraft's own dialogs (EULA, warnings) | Nothing does. OK. |
| Influencers promoting the server must disclose the relationship | Process item; see C5. |
| Access only for genuine paid Minecraft accounts | Production must run `online-mode=true` (the dev server is `false` on purpose, bound to 127.0.0.1). See C6. |

General rules ("Essential guidelines", "Naming guidelines", EULA):

| Rule | Status |
|---|---|
| Don't imply you are official or associated with Mojang/Microsoft; show **"NOT AN OFFICIAL MINECRAFT [SERVICE]. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT"** prominently on the product, listing, website and related materials | **To do** before launch (website, Tebex store, server listings, Discord). See C7. |
| Say who runs the server and give a real contact method (not chat or forum links) | **To do** (an email address on the website and store). |
| "Minecraft" may only be a secondary part of a name | "AscendingGens" doesn't use it. OK. Taglines like "a Minecraft Gens server" are fine as a secondary description. |
| Don't use Minecraft's logo, fonts or textures in branding; don't redistribute Mojang's game files | Branding is original. **The resource pack must contain only original art**: Mojang owns copies and derivatives of its textures (EULA "Content"). Brief for the visual session: `VISUAL_OVERHAUL_BRIEF.md`. |
| Plugins (mods) are fine if original; no play-to-earn | The plugin is original code; nothing pays out real-world value. OK. |

## 2. Findings

### A. Paid gameplay advantages: likely non-compliant as configured (owner decision)

The guidelines allow paid gameplay entitlements only if they don't "give a competitive advantage". AscendingGens is a
progression race: prestige, Spirit Stones and Domain leaderboards (`/leaderboards`, `/istop`), and the owner gives
Celestial Jade to the season's Domain Top. Measured advantages (`ECONOMY_SIMULATION.md` §10, `MULTI_SEASON_ECONOMY.md`):

| Paid entitlement | Effect | Measured |
|---|---|---|
| Ranks Disciple … Emperor (×1.1 … ×2 rewards, +2…+6 pet slots, +15…+50 Gen Slots, fishing luck) | direct reward multiplier | top rank alone: about 3× a free player's day-14 prestige |
| Jade pet slots, AFK pad levels, Perk Tickets (random perks up to +375%), ring slot | more production | all purchases together: about 26× |

Because Celestial Jade is sold for real money, everything it buys counts as a paid entitlement, even though free
players can also earn Jade. This conflicts with the owner's intended model ("paying supporters progress faster").

Options for the owner (none applied):
1. **Convenience and cosmetics only:** ranks keep tags, chat colour, /fly, kits of cosmetics, vault and storage space,
   commands; reward multipliers and production slots become free progression (or apply to everyone).
2. **No competitive surface:** keep the boosts but remove competition from them: no leaderboards or Domain Top
   rewards that paid boosts can influence (for example, leaderboards on time-normalised or boost-free stats). This
   reduces but may not remove the risk: Mojang decides what counts as a competitive advantage.
3. **Keep as is and accept the risk**, knowing Mojang reserves the right to judge "if the way you are monetizing your
   server is consistent with our brand" and many Gens servers operate this way.

### B. Paid random rewards: high risk (owner decision)

Random rewards that real money can buy (directly, or through Celestial Jade that is sold for money):

| Item | Where | Contents |
|---|---|---|
| Monthly Crate key | `crates.yml keys.monthly.store-price: 1000` (Jade) | abilities, permanent/1-week ranks, boosters, Soul Shards |
| Perk Tickets | `perks.yml roll-packs` (Jade) | a random perk and tier (gameplay bonus) |
| Seasonal-rank and store-rank prizes inside crates | `crates.yml` | ranks worth real money |

The guidelines require all monetisation to be suitable for all ages and name gambling as unsuitable; paid loot boxes
are also regulated in some countries (for example Belgium and the Netherlands). Odds are already shown in every
crate preview (`CratePreviewMenu`, "Chance: x%"), which is good practice but doesn't remove the issue.

Options: sell crate keys and Perk Tickets only for in-game currencies that can't be bought; or replace paid random
items with fixed-content bundles; or geo-restrict and age-gate (complex). None applied.

### C. Process items before launch (no game change needed)

1. **Purchase history:** use Tebex's customer purchase history (and keep its receipts on); mention it on the store
   page. A per-player Celestial Jade ledger exists in game: `/jade history` (added for this; see §3).
2. **Pricing before joining:** the public Tebex store must list every rank, pack and item with its price and what it
   does, reachable without logging in to the server.
3. **Jade transfers:** `/pay` can send Celestial Jade (`config.yml pay.allow-credits: true`). The guidelines only
   forbid moving currency to other servers or cashing it out, but player-to-player transfers make real-money trading
   easy; add a server rule against it (or turn transfers off, an owner decision).
4. **Privacy:** publish a privacy notice (what is stored: UUID, name, IP in punishment logs, purchases; how long;
   contact). The plugin keeps player files, profiles, admin and punishment logs.
5. **Influencers:** require sponsored creators to disclose the relationship (FTC guidelines).
6. **Accounts:** run production with `online-mode=true` (or a proxy that authenticates). See `DEPLOYMENT.md`.
7. **Disclaimer and contact:** add the disclaimer text and an email contact to the website footer, the Tebex store,
   server-list pages, the Discord and the in-game `/buy` message (`store.yml buy-command.lines`, an owner text).
8. **All-ages content:** the cultivation theme is suitable; keep chat filtering and punishments on (they exist:
   `punish.yml`).

## 3. Technical changes made for compliance (no monetisation change)

* `/jade history`: every player can see their recent Celestial Jade gains and spends (source, amount, balance,
  time). Data: `plugins/AscendingGens/jade-ledger/<uuid>.log`. This backs C1 for in-game purchases.

## 4. Summary for the owner

| Area | Status |
|---|---|
| Name, branding, plugin, EULA dialogs, capes, currency naming | compliant |
| Disclaimer, contact, public pricing, privacy notice, influencer rule, online mode | to do before launch (process) |
| Paid gameplay advantages (A) | likely conflicts with "no competitive advantage"; owner decision |
| Paid random rewards (B) | high risk; owner decision |
