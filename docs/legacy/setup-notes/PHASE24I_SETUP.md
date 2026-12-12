# Phase 24I: /pay for every currency

## The commands
Both kinds work for every currency: **Money, Tokens, Pearls, Shards and Credits**.

| Command | What it sends |
|---|---|
| `/money pay <player> <amount>` | Money (also `/bal pay`, `/balance pay`) |
| `/tokens pay <player> <amount>` | Tokens |
| `/pearls pay <player> <amount>` | Pearls |
| `/shards pay <player> <amount>` | Shards |
| `/credits pay <player> <amount>` | Credits (**new**: Credits couldn't be paid before) |
| `/pay <player> <amount>` | Money |
| `/pay <player> <amount> <currency>` | Any currency, e.g. `/pay Steve 1k tokens` |
| `/pay <currency> <player> <amount>` | The same, with the currency first |

- **Aliases:** `/send` and `/transfer` work too.
- **Currency names:** `money`, `tokens`, `pearls` (or `rubies`), `shards`, `credits`. Singular works too (`token`, `pearl`, and so on).
- **Amounts:** `100`, `1.5k`, `2m`, `3b` and so on.
- **Rules:** the receiver must be online, you can't pay yourself, and you need enough.
- **Tab complete:** works for player names, amounts and currencies.

## Credits
Credits are your store currency. If you **don't** want players trading them, set this in `config.yml`:
```yaml
pay:
  allow-credits: false
```

## If /pay opens EssentialsX's pay instead
EssentialsX has its own `/pay`, which only does Money. Normally Essentials lets other plugins' commands win.
- **If it doesn't:** add `pay` to `overridden-commands` in `plugins/Essentials/config.yml`. (That list forces *Essentials'* version, so make sure `pay` is **not** in it.)
- **Or** put this in the server's `commands.yml`:
  ```yaml
  aliases:
    pay:
    - "abyssalgens:pay $1-"
  ```
- **Either way,** `/abyssalgens:pay` always works.

## Install
1. **Jar:** delete the old jar, upload `build/libs/AbyssalGens-1.0.0.jar`, then restart.
2. **Pack:** no change.

## Test
1. **Two players:** with two players online, try `/pay <other> 1k`, `/pay <other> 500 tokens`, `/pay pearls <other> 100` and `/credits pay <other> 1`.
2. **Errors:** try paying more than you have, paying yourself, and paying someone offline. Each should give a clear error.
