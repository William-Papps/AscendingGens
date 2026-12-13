# Custom worn armour on Paper 1.21.11

| Route | Shape and movement | Compatibility and cost |
|---|---|---|
| Vanilla equipment layers | Skin-tight UV-mapped materials move with the game's limb poses | Unmodified client and no extra entity per wearer. The equipment files select textures rather than arbitrary body geometry. [Equipment format](https://minecraft.wiki/w/Equipment) |
| Blockbench Java Block/Item | Editable rotated cuboids and deliberate UVs. The head item can be worn as modeled geometry. Blockbench animation timelines require a separate runtime. | Unmodified client. The helmet adds no server entity or pose updates. [Blockbench formats](https://blockbench.net/wiki/blockbench/formats/) |
| Paper ItemDisplay | Custom chest, shoulder, back and waist volumes. Server pose updates can interpolate; the display lacks direct client limb-bone access. | Unmodified client, one extra tracked entity in this proof. More separate parts would increase entity and update costs. [Paper display entities](https://docs.papermc.io/paper/dev/display-entities/) |
| Custom core shaders | Can remap geometry with the renderer's own animation, depending on the shader and model encoding. | Unmodified client can load core shaders; custom render code couples the pack to changes in Minecraft shaders and other packs. Measure on target clients before choosing it. [Minecraft 1.21.11 renderer changes](https://www.minecraft.net/en-us/article/minecraft-java-edition-1-21-11) |
| Armo | Converts Blockbench models to core-shader, JEM or hybrid output. The author lists Paper 1.21.11 and publishes a free example pack. | Its production conversion requires a license and its shader output needs validation against our existing pack. JEM alone needs a compatible client mod. [Armo formats, licence and setup](https://modrinth.com/plugin/armo/) |

The first proof combines the existing modeled crown and worn layers with
`ascending:divine_ascendant/torso_shell`, a 14-part model with pauldron shells,
raised chest and back mounts and waist tassets. `forge_torso.py` builds editable
Java item model JSON with authored UV rectangles. The crystal reuses the client
texture animation in the custom pack.

`agdev armorpose DevTester on` enables the local-only preview for two minutes.
`agdev armorpose DevTester off` removes it. The harness cleans up on shutdown,
disconnect, death, world changes and unsupported poses. The model does not get
equipped by the production progression system while pose fidelity and load are
still being evaluated.

The client captures use the actual DevTester player. The development server
temporarily mapped the test player's existing Wanderer I appearance to the
Divine Ascendant set so the normal equipment renderer supplied the worn layers.
The display rig drew only the new geometry. `dev/review_armor_motion.py` captures
front, crouch, walk, run and jump inputs from the dedicated client.

The teleport-following version visibly lagged during the jump. Mounting the
display as a passenger and updating its local pose kept the breastplate aligned
in the revised jump capture. Looking steeply down in first person, however,
put the shoulder surface directly across the camera. The wearer cannot have
both camera-specific visibility and vanilla third-person self-preview through
this harness. The next comparison should hide the shell from the wearer and
use a second vanilla client to check observer poses and any latency. Verify a
full crouch sequence and equipment transitions before enabling any production rig.

[Front view](visual-review/divine-body/divine-body-front.png) ·
[Rear view](visual-review/divine-body/divine-body-rear.png) ·
[Jump](visual-review/divine-body/divine-body-jump.png) ·
[Downward first-person obstruction](visual-review/divine-body/divine-body-first-person-down.png)

The converter now masks backdrop connected to the side edges of the three helmet
front panels. Intentional visor interior is protected by connectedness. Other
garment panels still need explicit component masks. Keep head and body UVs under
separate review as equipment shapes evolve.

Production gates are observer-client latency and clipping checks, model removal
on gear changes, and concurrent-wearer profiling. The Jade pickaxe geometry pass
now has a prototype socket, independently modeled crystal, layered shaft and
curved head. The held pose has been captured; check mining motion and ground
scale before replacing the old model.
The Jade hoe, rod, Jade Talisman and Wanderer body silhouettes and remaining
component masks are still open.
