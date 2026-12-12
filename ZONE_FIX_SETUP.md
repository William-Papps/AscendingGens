# Fix: warps land on top of spawn, and the Mine is unbreakable stone

## What was wrong
The Mine, Farm and Lake are built in the world, but the server lost the **saved spots** that point to them:
- the regions in `gameplay.yml`;
- the warps and spawn pads in `config.yml`.

With those gone, two things broke:
- **Warps** fell back to the old Mine/Farm areas from before the zones moved. Those areas are in the middle of spawn, so you landed on top of it.
- **The Mine** wasn't counted as a mine any more. You saw the raw stone and couldn't break it, because the spawn protection treated it as spawn.

This usually happens when those two files are overwritten or reset, for example by re-uploading `config.yml` or `gameplay.yml` from an older copy. The builds themselves were fine.

## Setup
1. Put the new `AbyssalGens.jar` in `plugins/` and restart the server.
2. That's all. On startup the plugin checks whether the zones are built, and if the saved regions or warps don't match, it puts them back. The console then shows:
   `The Mine/Farm/Lake regions or warps didn't match the built zones - fixed them.`

If it ever happens again while the server is running, type this as an op. It fixes it straight away, with no rebuild:
```
/abyss fixzones
```

## Test checklist
- [ ] `/mine` lands you at the Mine entrance, not on spawn. You see your selected ore and can break it.
- [ ] `/farm` lands you at the Farm, and crops can be harvested.
- [ ] `/lake` lands you on the Lake plaza, and fishing gives Pearls.
- [ ] `/afk mine` and `/afk farm` land you on the red carpets.
- [ ] The Mine, Farm and Lake pads at spawn send you to the right zone.
