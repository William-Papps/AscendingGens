# Story, sect, trial and realm screens: the API

Contract between the UI branch (`feature/story-ui`) and the Chronicle, story, sect, trial and tribulation systems.
Engines own state and rules; this code owns every title, story boss bar, menu, icon and emblem. Cherry-pick the commit
that added this file to compile against it; the signatures stay stable while the art behind them improves.

## Shared screen space

| Surface | Owner | How to use it |
|---|---|---|
| Title / subtitle | `present.Presentation` | `StoryUi` methods below, or `show(player, Moment)` for your own cinematic. Never `player.showTitle`. |
| Story boss bar (one) | `present.Presentation` | `bar(player, BarChannel, BarView)`; highest channel wins: `TRIBULATION` > `TRIAL` > `OBJECTIVE`. Never `player.showBossBar`. |
| Prestige boss bar | `Leveling` | Steps aside by itself while a trial or tribulation is on screen. |
| Action bar | earnings line | `note(player, text, ms)` borrows it for at most 3 s, as feedback to the player's own action. |
| Sidebar | `BoardManager` | Nobody else draws there. |
| Chat | - | At most one line per finished chapter. |

Title priority, highest first: `TRIBULATION`, `TRIAL`, `BREAKTHROUGH`, `CHAPTER`, `UNLOCK`, `STORY`, `NOTE`. Strictly
higher cuts in; the rest queue (oldest first, max 6, dropped after 20 s of waiting).

A cinematic reserves the stage: `Presentation.get().hold(player, "my-system", Priority.TRIAL, maxMs)` and
`release(player, "my-system")` in its cleanup. Titles below that priority wait for it and then appear.

## What engines call

```java
StoryUi ui = StoryUi.get();                       // null only in unit tests
ui.chronicle(source);  ui.sects(source);          // register your ChronicleSource / SectSource once, at start

ui.objective(p, new BarView.Objective("chapter.mine", "Mine blocks", 57, 100));   // every count change is fine
ui.clearObjective(p);
ui.line(p, null, "Something is waking.");         // or a speaker: "Shen Yue"
ui.chapterComplete(p, "chapter.mine", "Mine blocks", "Crate key");
ui.arcComplete(p, "arc.shard", 1, "The Shard Wakes");
ui.unlock(p, "sects", "Sects");

ui.trialIntro(p, "boss.stone_husk", "Stone Husk", "#B9A98A", "It wants your shard.");
ui.trial(p, new BarView.Trial("boss.stone_husk", "Stone Husk", "#B9A98A", hp, max, phase, phases));
ui.clearTrial(p);
ui.trialWon(p, "boss.stone_husk", "Stone Husk", "#B9A98A");

ui.sectJoined(p, "dragon", "Dragon Sect", "#7DF0C4");
ui.weekWon(p, "dragon", "Dragon Sect", "#7DF0C4", place);

ui.breakthrough(p, realm);                        // Realms already calls it

ui.openChronicle(p);  ui.openSects(p);  ui.openWar(p);   // your commands open these
```

Screens read `ChronicleSource.arcs(player)` and `SectSource` (see their javadoc) and never change state themselves, except
`SectSource.join`.

## Asset ids

| Id | Meaning |
|---|---|
| `arc.shard`, `arc.writing`, `arc.rival` | story arcs 1-3 |
| `chapter.mine`, `.generator`, `.sell`, `.realm`, `.rune`, `.harvest`, `.fish`, `.sect`, `.enchant`, `.prestige` | goals by kind |
| `boss.stone_husk`, `boss.ink_wraith`, `boss.shen_yue` | arc bosses |
| `sect.dragon.emblem`, `sect.phoenix.emblem`, `sect.tiger.emblem` | sects |
| `unlock.<system>` | `runes`, `dao`, `mutations`, `bloodlines`, `companions`, `artefacts`, `constellations`, `sects`, `chronicle`, `trials`, `tribulation` |

Need another? Send the UI session the id and what it means; an unknown id shows a plain mark, never an error.
