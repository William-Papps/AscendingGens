package com.abyssalgens.pet;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.pet.PetDefs.Egg;
import com.abyssalgens.pet.PetDefs.ForgeLevel;
import com.abyssalgens.pet.PetDefs.Pet;
import com.abyssalgens.util.CustomModels.PetLook;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Each player's strongest equipped pets follow them around (display entities, not mobs: nothing to hit, push or
 * ride, and never saved with the world).
 * <p>
 * 20B: with the resource pack on, every pet is its own 3D model (resourcepack/pets/PetGen.java). Fish and sea
 * creatures swim along at shoulder height with a tail wiggle, birds and rays fly with a bigger bob, ghosts and
 * jellies hover, and crabs, frogs and other walkers hop along the ground behind you. They glide after you, turn to
 * face where they are going and look the way you look when you stand still. Bigger rarities are a bit bigger,
 * Huge pets much bigger. The name and forge level float above.
 * <p>
 * Without the pack (or for a pet with no art) they are the old spinning mini blocks: a cube of the pet's block, or a
 * glass cube tinted in its egg's colour with the pet's icon spinning inside.
 */
public final class PetFollowers implements Listener {

    private static final long PERIOD = 2L;
    private static final float CUBE = 0.45f;
    /** The cube stands on one corner, like a gem. */
    private static final Quaternionf TILT = new Quaternionf().rotateX(0.6155f).rotateZ((float) (Math.PI / 4));
    /** How far (blocks) a 3D pet's longest side reaches, by rarity: COMMON .. MYTHIC; Huge pets are x1.6 of Mythic. */
    private static final double[] SIZE = {0.7, 0.75, 0.8, 0.88, 0.95, 1.05};
    private static final double HUGE_SIZE = 1.6;
    /** Each update a 3D pet closes this share of the gap to its spot, so it trails behind smoothly. */
    private static final double FOLLOW = 0.4;

    private final AbyssalGens plugin;
    private final NamespacedKey petKey;
    private final Map<UUID, List<Floating>> shown = new HashMap<>();
    private BukkitTask task;
    private long tick;

    /** One following pet: either a cube (with an item inside or not) or a 3D model, plus its name. */
    private static final class Floating {
        final String key;
        final boolean huge;
        final BlockDisplay cube;  // cube look only
        final ItemDisplay item;   // the icon inside the cube, or the 3D model
        final TextDisplay name;
        final PetLook look;       // null = cube look
        final double scale;       // 3D model scale
        final int index;
        /** 3D pets: where the pet is now (x, y, z of its anchor), its yaw, and its walk cycle. */
        double x, y, z, yaw, walk;
        boolean placed;

        Floating(String key, boolean huge, BlockDisplay cube, ItemDisplay item, TextDisplay name, PetLook look,
                 double scale, int index) {
            this.key = key;
            this.huge = huge;
            this.cube = cube;
            this.item = item;
            this.name = name;
            this.look = look;
            this.scale = scale;
            this.index = index;
        }

        boolean model() { return look != null; }

        /** The display that carries the glow outline. */
        Display main() { return cube != null ? cube : item; }

        double size() { return model() ? look.length() * scale : CUBE * (huge ? 1.7 : 1); }

        boolean valid(World world) {
            return name.isValid() && (cube == null || cube.isValid()) && (item == null || item.isValid())
                    && main().getWorld() == world;
        }

        void remove() {
            if (cube != null) cube.remove();
            if (item != null) item.remove();
            name.remove();
        }

        List<Entity> entities() {
            List<Entity> out = new ArrayList<>(3);
            if (cube != null) out.add(cube);
            if (item != null) out.add(item);
            out.add(name);
            return out;
        }

        void teleport(Location at, boolean snap) {
            for (Entity e : entities()) {
                Display d = (Display) e;
                if (snap) d.setTeleportDuration(0);
                d.teleport(at);
                if (snap) d.setTeleportDuration(3);
            }
        }
    }

    public PetFollowers(AbyssalGens plugin) {
        this.plugin = plugin;
        this.petKey = new NamespacedKey(plugin, "pet_follower");
    }

    public void start() {
        stop();
        // anything left over from a crash (old mob pets included)
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) if (isPet(e)) e.remove();
        }
        for (Player p : Bukkit.getOnlinePlayers()) refresh(p);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::move, PERIOD, PERIOD);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        for (UUID id : new ArrayList<>(shown.keySet())) clear(id);
    }

    public boolean isPet(Entity e) {
        return e.getPersistentDataContainer().has(petKey, PersistentDataType.STRING);
    }

    /** Rebuilds a player's pets (call after equipping / forging / toggling). */
    public void refresh(Player player) {
        clear(player.getUniqueId());
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null || data.hidePets() || plugin.pets().followers() == 0) return;
        if (player.getGameMode() == GameMode.SPECTATOR) return;
        List<String> keys = plugin.pets().topEquipped(data, plugin.pets().followers());
        if (keys.isEmpty()) return;
        List<Floating> list = new ArrayList<>();
        for (int i = 0; i < keys.size(); i++) {
            String key = keys.get(i);
            Pet pet = plugin.pets().pet(PetManager.petId(key));
            if (pet == null) continue;
            ForgeLevel level = plugin.pets().level(PetManager.levelOf(key));
            try {
                list.add(spawn(player, key, pet, level, i));
            } catch (Throwable t) {
                plugin.getLogger().warning("Couldn't spawn pet " + pet.id() + ": " + t.getMessage());
            }
        }
        shown.put(player.getUniqueId(), list);
        hideFromOthers(player, list);
    }

    /** 20A: players with "Show Other Players' Pets" off never see these pets. */
    private void hideFromOthers(Player owner, List<Floating> list) {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.equals(owner)) continue;
            PlayerData d = plugin.data().get(viewer.getUniqueId());
            if (d == null || d.on(com.abyssalgens.data.Toggle.OTHER_PETS)) continue;
            for (Floating f : list) for (Entity e : f.entities()) viewer.hideEntity(plugin, e);
        }
    }

    /** 26A: every entity of this player's following pets (vanish hides them). */
    public List<Entity> entitiesOf(UUID owner) {
        List<Entity> out = new java.util.ArrayList<>();
        List<Floating> list = shown.get(owner);
        if (list != null) for (Floating f : list) out.addAll(f.entities());
        return out;
    }

    /** 20A: hides (or shows again) every other player's pets for this viewer, following their toggle. */
    public void applyVisibility(Player viewer) {
        PlayerData d = plugin.data().get(viewer.getUniqueId());
        boolean show = d == null || d.on(com.abyssalgens.data.Toggle.OTHER_PETS);
        for (Map.Entry<UUID, List<Floating>> e : shown.entrySet()) {
            if (e.getKey().equals(viewer.getUniqueId())) continue;
            for (Floating f : e.getValue()) {
                for (Entity ent : f.entities()) {
                    if (show) viewer.showEntity(plugin, ent);
                    else viewer.hideEntity(plugin, ent);
                }
            }
        }
    }

    private Floating spawn(Player owner, String key, Pet pet, ForgeLevel level, int index) {
        boolean glow = pet.huge() || level.level() >= 3;
        Color glowColor = level.level() > 0 ? glow(level, 0) : Color.WHITE;
        String label = level.level() > 0 ? level.styled(level.name() + " " + pet.name()) : "<white>" + pet.name();
        if (pet.huge()) label = "<gradient:#FFD54F:#FF8A65><bold>HUGE</bold></gradient> " + label;
        String model = plugin.models().pet(pet.id());
        if (model != null) return spawnModel(owner, key, pet, model, label, glow, glowColor, index);
        return spawnCube(owner, key, pet, label, glow, glowColor, index);
    }

    /** 20B: the pet's own 3D model, sized by rarity. */
    private Floating spawnModel(Player owner, String key, Pet pet, String model, String label, boolean glow,
                                Color glowColor, int index) {
        PetLook look = plugin.models().look(pet.id());
        int r = Math.max(0, Math.min(SIZE.length - 1, pet.rarity().ordinal()));
        double target = pet.huge() ? SIZE[SIZE.length - 1] * HUGE_SIZE : SIZE[r];
        target *= plugin.getConfig().getDouble("pets.model-size", 1.0);
        double scale = Math.max(0.2, Math.min(4, target / look.length()));
        float s = (float) scale;
        Location at = owner.getLocation();
        World world = at.getWorld();

        ItemStack stack = plugin.models().apply(new ItemStack(pet.icon().isItem() ? pet.icon() : Material.PAPER), model);
        ItemDisplay item = world.spawn(at, ItemDisplay.class, d -> {
            setup(d, owner, false);
            d.setItemStack(stack);
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(s, s, s), new Quaternionf()));
            d.setShadowRadius((float) (look.length() * scale * 0.35));
            d.setShadowStrength(0.6f);
            if (glow) {
                d.setGlowing(true);
                d.setGlowColorOverride(glowColor);
            }
        });
        float lift = (float) (look.top() * scale + 0.3);
        TextDisplay name = nameTag(world, at, owner, label, lift);
        return new Floating(key, pet.huge(), null, item, name, look, scale, index);
    }

    /** The old look: a little cube, with the pet's icon spinning inside unless the icon is itself a full block. */
    private Floating spawnCube(Player owner, String key, Pet pet, String label, boolean glow, Color glowColor, int index) {
        Location at = owner.getLocation().add(0, 1.5, 0);
        World world = at.getWorld();
        float size = CUBE * (pet.huge() ? 1.7f : 1f);
        boolean solid = pet.icon().isBlock() && pet.icon().isOccluding();
        Material cubeMat = solid ? pet.icon() : glass(plugin.pets().egg(pet.eggId()));

        BlockDisplay cube = world.spawn(at, BlockDisplay.class, d -> {
            setup(d, owner, true);
            d.setBlock(cubeMat.createBlockData());
            // centre the tilted cube on the entity so the spin turns it in place
            Vector3f half = TILT.transform(new Vector3f(size / 2, size / 2, size / 2));
            d.setTransformation(new Transformation(half.negate(), new Quaternionf(TILT),
                    new Vector3f(size, size, size), new Quaternionf()));
            if (glow) {
                d.setGlowing(true);
                d.setGlowColorOverride(glowColor);
            }
        });

        ItemDisplay item = null;
        if (!solid) {
            float s = size * 0.75f;
            ItemStack look = new ItemStack(pet.icon());
            item = world.spawn(at, ItemDisplay.class, d -> {
                setup(d, owner, true);
                d.setItemStack(look);
                d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                        new Vector3f(s, s, s), new Quaternionf()));
            });
        }
        TextDisplay name = nameTag(world, at, owner, label, size * 0.95f + 0.15f);
        return new Floating(key, pet.huge(), cube, item, name, null, 1, index);
    }

    private TextDisplay nameTag(World world, Location at, Player owner, String label, float lift) {
        return world.spawn(at, TextDisplay.class, d -> {
            setup(d, owner, true);
            d.text(Text.parse(label));
            d.setBillboard(Display.Billboard.CENTER);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            d.setShadowed(true);
            d.setTransformation(new Transformation(new Vector3f(0, lift, 0), new AxisAngle4f(),
                    new Vector3f(0.6f, 0.6f, 0.6f), new AxisAngle4f()));
        });
    }

    /** bright = always full light (cubes, names); 3D models use the world's light so their glowing parts stand out. */
    private void setup(Display d, Player owner, boolean bright) {
        d.setPersistent(false);
        d.getPersistentDataContainer().set(petKey, PersistentDataType.STRING, owner.getUniqueId().toString());
        d.setTeleportDuration(3);
        d.setViewRange(0.6f);
        if (bright) d.setBrightness(new Display.Brightness(15, 15));
        d.setShadowRadius(0);
    }

    /** The stained glass closest to the egg's colour. */
    private static Material glass(Egg egg) {
        Color c = egg == null ? Color.AQUA : egg.bukkitColor();
        DyeColor best = DyeColor.LIGHT_BLUE;
        double bestDist = Double.MAX_VALUE;
        for (DyeColor dye : DyeColor.values()) {
            Color d = dye.getColor();
            double dist = Math.pow(d.getRed() - c.getRed(), 2) + Math.pow(d.getGreen() - c.getGreen(), 2)
                    + Math.pow(d.getBlue() - c.getBlue(), 2);
            if (dist < bestDist) {
                bestDist = dist;
                best = dye;
            }
        }
        Material m = Material.matchMaterial(best.name() + "_STAINED_GLASS");
        return m == null ? Material.LIGHT_BLUE_STAINED_GLASS : m;
    }

    private void clear(UUID id) {
        List<Floating> list = shown.remove(id);
        if (list != null) list.forEach(Floating::remove);
    }

    /** 28A: pets.model-yaw-offset, read once per update instead of once per pet. */
    private double yawOffset;

    private void move() {
        tick++;
        yawOffset = plugin.getConfig().getDouble("pets.model-yaw-offset", 0);
        for (Map.Entry<UUID, List<Floating>> entry : new ArrayList<>(shown.entrySet())) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null) {
                clear(entry.getKey());
                continue;
            }
            List<Floating> list = entry.getValue();
            double spacing = 1.1;
            for (Floating f : list) spacing = Math.max(spacing, f.size() + 0.3);
            for (int i = 0; i < list.size(); i++) {
                Floating pet = list.get(i);
                if (!pet.valid(player.getWorld())) {
                    Bukkit.getScheduler().runTask(plugin, () -> { if (player.isOnline()) refresh(player); });
                    break;
                }
                Location at = pet.model() ? modelSpot(player, pet, i, list.size(), spacing) : spot(player, i, list.size());
                // far away (fell behind a fast flyer, etc.): snap instead of a long glide
                boolean far = pet.main().getLocation().distanceSquared(at) > 20 * 20;
                pet.teleport(at, far);
                if (tick % 5 == 0) sparkle(pet, at);
            }
        }
    }

    /** Forge-level sparkles (Golden, Rainbow, Void ...) and huge-pet sparkles. */
    private void sparkle(Floating pet, Location at) {
        ForgeLevel level = plugin.pets().level(PetManager.levelOf(pet.key));
        if (level.level() <= 0 && !pet.huge) return;
        Color color = level.level() > 0 ? glow(level, tick) : Color.WHITE;
        if (level.level() > 0 && "rainbow".equalsIgnoreCase(level.glow())) pet.main().setGlowColorOverride(color);
        double r = pet.size() * 0.6;
        Location c = at.clone();
        if (pet.model()) c.add(0, (pet.look.top() + pet.look.bottom()) / 2 * pet.scale, 0);
        at.getWorld().spawnParticle(Particle.DUST, c, 2, r, r, r, 0, new Particle.DustOptions(color, 0.8f));
    }

    /** Cube look: behind the player in a little arc, about shoulder height, bobbing and spinning. */
    private Location spot(Player player, int index, int count) {
        Location loc = player.getLocation();
        double yaw = Math.toRadians(loc.getYaw());
        Vector back = new Vector(Math.sin(yaw), 0, -Math.cos(yaw)); // opposite of where the player looks
        Vector side = new Vector(Math.cos(yaw), 0, Math.sin(yaw));
        double offset = (index - (count - 1) / 2.0) * 1.1;
        Location at = loc.clone().add(back.multiply(1.5)).add(side.multiply(offset));
        double bob = Math.sin((tick + index * 7) * 0.15) * 0.18;
        at.setY(loc.getY() + 1.5 + bob);
        at.setYaw((float) ((tick * 9 + index * 40) % 360));
        at.setPitch(0);
        return at;
    }

    /**
     * 3D look: each pet has a spot behind the player (in an arc, side by side) and glides a share of the way there
     * every update, so it trails along. Walkers stand on the ground and hop while they move; swimmers, flyers and
     * hoverers float at about shoulder height. They face where they are going, or the way the player looks.
     */
    private Location modelSpot(Player player, Floating pet, int index, int count, double spacing) {
        Location loc = player.getLocation();
        World world = loc.getWorld();
        PetLook look = pet.look;
        double bodyYaw = player.getBodyYaw();
        double yawRad = Math.toRadians(bodyYaw);
        Vector back = new Vector(Math.sin(yawRad), 0, -Math.cos(yawRad));
        Vector side = new Vector(Math.cos(yawRad), 0, Math.sin(yawRad));
        double rel = index - (count - 1) / 2.0;
        double offset = rel * spacing;
        // a little arc: the middle pet a step further back than the ones beside it
        double behind = 1.6 + pet.size() * 0.5 - Math.abs(rel) * 0.35;
        double tx = loc.getX() + back.getX() * behind + side.getX() * offset;
        double tz = loc.getZ() + back.getZ() * behind + side.getZ() * offset;

        boolean snap = !pet.placed || Math.pow(pet.x - tx, 2) + Math.pow(pet.z - tz, 2) > 16 * 16
                || Math.abs(pet.y - loc.getY()) > 12;
        double ox = pet.x, oz = pet.z;
        if (snap) {
            pet.x = tx;
            pet.z = tz;
            pet.yaw = bodyYaw;
        } else {
            pet.x += (tx - pet.x) * FOLLOW;
            pet.z += (tz - pet.z) * FOLLOW;
        }
        double dx = pet.x - ox, dz = pet.z - oz;
        double moved = snap ? 0 : Math.sqrt(dx * dx + dz * dz);

        // ---- height ----
        double ground = groundBelow(world, pet.x, loc.getY(), pet.z);
        double y;
        if (look.walks()) {
            if (Double.isNaN(ground)) ground = loc.getY();
            pet.walk += moved * 3.2;
            double hop = moved > 0.04 ? Math.abs(Math.sin(pet.walk)) * Math.min(0.2, 0.08 + pet.size() * 0.1) : 0;
            y = ground - look.bottom() * pet.scale + hop;
        } else {
            double t = tick + index * 9;
            double bob = switch (look.move()) {
                case "fly" -> Math.sin(t * 0.3) * 0.2;
                case "swim" -> Math.sin(t * 0.2) * 0.08;
                default -> Math.sin(t * 0.13) * 0.12;
            };
            double centre = loc.getY() + 1.25 + bob;
            y = centre - (look.top() + look.bottom()) / 2 * pet.scale;
            // never sink into the floor
            if (!Double.isNaN(ground)) y = Math.max(y, ground + 0.15 - look.bottom() * pet.scale);
        }
        if (snap) pet.y = y;
        else pet.y += (y - pet.y) * (look.walks() ? 0.8 : 0.5);

        // ---- facing ----
        double want = moved > 0.06 ? Math.toDegrees(Math.atan2(-dx, dz)) : bodyYaw;
        double turn = wrap(want - pet.yaw);
        pet.yaw = wrap(pet.yaw + Math.max(-35, Math.min(35, turn)));
        double face = pet.yaw + yawOffset;
        if ("swim".equals(look.move())) face += Math.sin((tick + index * 5) * (moved > 0.06 ? 0.9 : 0.45)) * 9;
        pet.placed = true;

        Location at = new Location(world, pet.x, pet.y, pet.z);
        at.setYaw((float) wrap(face));
        at.setPitch(0);
        return at;
    }

    /** The top of the first solid (or water) block within 6 blocks below a point near the player, or NaN. */
    private static double groundBelow(World world, double x, double playerY, double z) {
        Location start = new Location(world, x, playerY + 1.2, z);
        Block startBlock = start.getBlock();
        if (startBlock.getType().isOccluding()) return playerY; // inside a wall: stay level with the player
        RayTraceResult hit = world.rayTraceBlocks(start, new Vector(0, -1, 0), 6.5, FluidCollisionMode.ALWAYS, true);
        return hit == null ? Double.NaN : hit.getHitPosition().getY();
    }

    private static double wrap(double deg) {
        deg %= 360;
        if (deg >= 180) deg -= 360;
        if (deg < -180) deg += 360;
        return deg;
    }

    private static Color glow(ForgeLevel level, long tick) {
        if ("rainbow".equalsIgnoreCase(level.glow())) {
            java.awt.Color c = java.awt.Color.getHSBColor((tick % 60) / 60f, 0.8f, 1f);
            return Color.fromRGB(c.getRed(), c.getGreen(), c.getBlue());
        }
        try {
            return Color.fromRGB(Integer.parseInt(level.glow().replace("#", ""), 16));
        } catch (NumberFormatException e) {
            return Color.WHITE;
        }
    }

    // ------------------------------------------------------------------ player events

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            refresh(player);
            applyVisibility(player);
        }, 20L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        clear(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> { if (player.isOnline()) refresh(player); }, 5L);
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        // long jumps: rebuild next to the player
        if (event.getFrom().getWorld() != event.getTo().getWorld()) return;
        if (event.getFrom().distanceSquared(event.getTo()) < 32 * 32) return;
        Player player = event.getPlayer();
        if (!shown.containsKey(player.getUniqueId())) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> { if (player.isOnline()) refresh(player); }, 3L);
    }
}
