# AscendingGens original art (superseded experiments)

> **Status:** procedural art experiments from a technical session (typeface, logo, realm emblems). The owner judged
> them below the target standard; final art is now made by the visual development workflow. Nothing here is written
> into the resource pack. The visual session owns this folder and may reuse or delete it.

Editable sources for every original asset (rules: [`docs/ART_DIRECTION.md`](../docs/ART_DIRECTION.md)).
Plain Java2D, compiled as the Gradle `art` source set; never packed into the plugin jar.

```powershell
.\gradlew.bat art                       # regenerate the pack art into resourcepack/pack/assets/ascending
.\gradlew.bat art --args="--preview"    # also write review sheets to build/art-preview
py resourcepack\zip-pack.py             # rebuild AscendingGens-Pack.zip + SHA-1
```

| File | What |
|---|---|
| `Pal.java` | the palette: charcoal, jade, gold, ivory, celestial purple, rarity colours |
| `Layer.java` | ARGB canvas: antialiased drawing, blur, glow, masks, high-quality downscaling |
| `Materials.java` | engraved metal (gold, jade, ivory, celestial), gemstones, lacquered charcoal |
| `Motifs.java` | auspicious clouds, lotus, petals, mountains, heavenly rays, sparkles, stars |
| `Typeface.java` | "Ascendant", the original display typeface, built from strokes |
| `Logo.java` | the Ascension Seal emblem and the wordmark |
| `RealmEmblems.java` | the nine cultivation-realm emblems |
| `ArtMain.java` | entry point |

Work at a large size and scale down with `Layer.scaled` (progressive halving), so thin gold lines stay clean.
Review every asset in `build/art-preview` first, then in the dev client (`dev/README.md`).
