# Armour design bible (production reference)

Every one of the 30 families has its own silhouette, helm, shoulders, chest/waist, legs/boots, palette and identity.
The four tiers of a family evolve: same identity, visibly more geometry, ornament, gems and animation per tier (never a
recolour). Players should read a wearer's progression stage at a glance. Source scripts: `art/armour/<family>/build.py`
(one script builds all four tiers), toolkit `tools/objcubed/setkit.py`, pipeline `docs/ARMOUR_RENDERING.md`.

## Progression stages, budgets and effects

| Stage | Families | Character | Body-box faces (obj³) tier I → IV | Effects |
|---|---|---|---:|---|
| Mortal | Wanderer, Apprentice, Bamboo Weaver, Herbalist, Tigerclaw | cloth, straw, leather, wood, bronze buckles | 60 → 100 | none (IV may add one dull bronze/stone accent) |
| Cultivation | Outer Sect, Plum Blossom, Mountain Monk, Jade Tortoise, Temple Bell | sect uniforms, first armour plates, first spirit stone | 90 → 140 | IV: one soft gem pulse |
| Jade & spiritual | Moon Lotus, Inner Sect, Azure Wind, Iron Wolf, Crimson Lantern | polished plates, spirit gems | 110 → 170 | gem pulse; IV: a second effect (flicker, glint) |
| Soul-forged | Sect Warden, Sunfire Crane, Golden Pagoda, Cloud Walker | forged plate, soul fire, motifs as sculpture | 130 → 200 | flowing glow, flicker; IV: animated engraving |
| Immortal | Jade Talisman, Golden Sutra, Frost Sword, Heavenly Thunder | ornate immortal regalia | 150 → 230 | pulses, glints, animated script |
| Celestial | Vermilion Phoenix, Starfall, Void Sage | elemental/cosmic, floating ornaments | 170 → 250 | fire, twinkle, nebula shimmer, travelling glints |
| Divine | Crimson Dragon, Heavenly Qilin, Dao Sovereign | mythic beasts and the Dao itself | 190 → 270 | holy fire, rotating glints, pearl glow |
| Primordial | Divine Ascendant | the summit: halo, opal, electrum, crystal | 260 → 300 | halo glints, crystal pulses, multiple rings |

Helmets are vanilla item models (cheap): they may be richer than the budget suggests. Limbs: ≤ ~60% of the body budget.

## Families

| # | Family | Identity and silhouette | Palette | Signature pieces (tier I → IV adds) |
|---|---|---|---|---|
| 1 | Wanderer | road-worn traveller | flax, straw, brown leather, faded indigo | headband → conical straw hat (douli), straw rain cape over the shoulders, rope belt with gourd, bedroll on back, wrapped boots; IV wide hat with tassel, fringed cape, bronze buckle |
| 2 | Apprentice | sect errand disciple | slate blue-grey, white, light wood | topknot crown (small guan), cross-collar robe, cloth sash, wooden training bracers, scroll satchel; IV lacquered wood shoulder plates, bronze disciple badge |
| 3 | Bamboo Weaver | woven bamboo armour | bamboo green, cane tan, dark twine | wide woven bamboo hat, slatted bamboo cuirass and shoulder slats, leaf charms; IV layered slat pauldrons, carved leaf crest |
| 4 | Herbalist | wandering healer | moss green, bark brown, linen | wide-brim hat with sprigs, leaf-shaped shoulder plates, herb pouches and gourds on belt, basket on back; IV mortar charm, dried-flower garland |
| 5 | Tigerclaw | martial brawler | tiger orange, black stripes, bone | tiger-ear headband with fang crest, tiger-head pauldrons with fangs, fur collar, claw gauntlets; IV bronze claws, tiger mask helm |
| 6 | Outer Sect | uniformed outer disciple | white, sky blue, silver | silver hair crown, cloud collar, sect emblem plate, shoulder guards, sword belt; IV first spirit stone pulse in the emblem |
| 7 | Plum Blossom | blossom swordswoman/man | plum pink, ivory, dark wood | blossom hairpin crown, five-petal blossom pauldrons, branch motifs, petal skirt; IV pink spirit bud pulse |
| 8 | Mountain Monk | mountain ascetic | saffron, maroon, wood beads, bronze | bead-crowned headband, kasaya draped over one shoulder, huge prayer-bead mala across the chest, arm wraps; IV bronze bell, glowing centre bead |
| 9 | Jade Tortoise | immovable defender | shell green, umber, bronze | domed shell helm, hexagonal tortoise-shell back plate, rounded shell pauldrons, hex scale pattern; IV jade shell gems |
| 10 | Temple Bell | bronze temple guardian | bronze, verdigris, red cord | bell-shaped helm, flared bell pauldrons, small bells on the belt, engraved bands; IV ringing glint |
| 11 | Moon Lotus | lunar lotus cultivator | moon white, silver, pale lavender | lotus crown, lotus-petal pauldrons, crescent moon ornaments, moonstones; IV moon halo glint |
| 12 | Inner Sect | elite disciple | deep blue, silver, crystal | layered cloud-collar armour, crystal sect seal, sword sheath on the back, winged guan; IV seal pulse + sword glint |
| 13 | Azure Wind | wind-step cultivator | sky blue, white, silver | swept-back wind-blade plates, streaming scarf plates, spiral wind motifs, feathered helm; IV wind glint |
| 14 | Iron Wolf | pack warrior | steel grey, dark fur, amber | wolf-head helm with snout, fur mantle, jagged pauldrons, chains; amber eyes pulse |
| 15 | Crimson Lantern | lantern-night guardian | crimson, gold, black lacquer | round lantern pauldrons with tassels, lantern on the belt, lacquer plates; flickering amber cores |
| 16 | Sect Warden | sect enforcer | dark steel, purple, soul cyan | tower pauldrons with soul-flame braziers, heavy plate, chains, warden's crest helm; soul-fire flicker |
| 17 | Sunfire Crane | crane of the rising sun | white, crane red, gold | crane-head crest with long beak, crane-wing pauldrons, sun disc on the back; sun flame glint |
| 18 | Golden Pagoda | living pagoda | gold, temple red, jade roof tiles | multi-tier pagoda helm, upturned-eave pauldrons, hanging bells; glints along the eaves |
| 19 | Cloud Walker | sky walker | cloud white, pale blue, silver | cloud-puff pauldrons and cloud boots, cloud collar, floating wisps; drifting shimmer |
| 20 | Jade Talisman | sect guardian of talismans | jade, ivory, antique gold, charcoal, vermilion | domed lamellar helm with cloud crest, heart mirror, layered lamellar pauldrons, talismans; jade pulse, crest glint |
| 21 | Golden Sutra | living scripture | gold, saffron, ink | sutra scroll bands, prayer-wheel pauldrons, dharma wheel on the back, script plates; animated script glow |
| 22 | Frost Sword | sword immortal of ice | ice blue, silver, white | blade-shaped pauldrons, floating sword array on the back, ice-shard crown; frost shimmer |
| 23 | Heavenly Thunder | storm immortal | storm navy, electric gold, violet | ring of thunder drums on the back, lightning horns, storm-cloud pauldrons; crackling bolts |
| 24 | Vermilion Phoenix | phoenix of rebirth | vermilion, orange, gold | phoenix-head crest, flame-feather pauldrons, cascading tail feathers; fire flicker |
| 25 | Starfall | falling-star sage | midnight blue, silver, star white | star-studded plates, orbiting star ornaments, comet-tail plates; twinkle |
| 26 | Void Sage | sage of the void | void black, violet, teal | hooded mask, void rings, floating shards, eye of the void; nebula shimmer |
| 27 | Crimson Dragon | dragon lord | crimson, gold, black | dragon helm with horns, dragon-head pauldrons, scale armour, spine ridge, dragon pearl; pearl glow, scale glint |
| 28 | Heavenly Qilin | holy qilin | jade, gold, white flame | antlered helm, flame mane, scale plates, hoof boots; holy fire |
| 29 | Dao Sovereign | master of the Dao | black, white, imperial gold | imperial crown with bead curtains, taiji disc, floating bagua ring, long robes; rotating bagua glint |
| 30 | Divine Ascendant | the summit | opal, electrum, indigo, crystal | crowned helm with eclipse halo (I) → double halo, larger wings, crystal mantle, primordial core |
