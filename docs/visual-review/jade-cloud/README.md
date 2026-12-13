# Actual Minecraft client evidence

Captured in the isolated Java 1.21.11 development client, local server port 25580.
The environment, existing armour, HUD and other inherited assets in these images are
not part of the new work. No shaders or generated concept renders are substituted for
these captures.

- `jade-cloud-family-refined.png`: three original tool models in the existing test area.
- `jade-cloud-held-refined.png`: pickaxe first-person scale after reducing obstruction.
- `jade-cloud-inventory-refined.png`: real inventory-scale readability.
- `jade-cloud-grip-final.png`: final pickaxe third-person grip.
- `jade-cloud-thirdperson-clear.png`: earlier grip, retained to document the problem.

Assessment: coherent jade/gold/ivory materials and distinguishable silhouettes; the
fine seal details disappear at small inventory sizes. Relief depth was reduced to avoid
chunky gold ridges. These are working prototypes, not comparable to fully sculpted
premium equipment from every angle. The next geometry pass should use deliberate
shaft, collar and blade volumes rather than only image-derived relief.

To inspect without changing progression, use the local console:

```text
give DevTester minecraft:iron_pickaxe[minecraft:item_model="ascending:jade_cloud/pickaxe"]
give DevTester minecraft:iron_hoe[minecraft:item_model="ascending:jade_cloud/hoe"]
give DevTester minecraft:fishing_rod[minecraft:item_model="ascending:jade_cloud/rod"]
```

Load the rebuilt pack in the isolated client and use `dev/devenv.py key reload` after
copying an updated archive. Temporary tagged display entities from this review were
removed after screenshots; the development world architecture was not modified.
