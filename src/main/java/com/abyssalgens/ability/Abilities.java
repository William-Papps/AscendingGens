package com.abyssalgens.ability;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.data.Toggle;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Text;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Phase 17A: tool abilities. One equipped per tool; it fires by itself the next time you earn something with that
 * tool once its cooldown is over (Auto Abilities toggle), or from the Activate button. The cooldown is shared by
 * both abilities of a tool (swapping doesn't skip it) and counts from the moment it fires.
 */
public final class Abilities implements Listener {

    private static final long PERIOD = 5L; // ticks

    /** One running ability. */
    private static final class Running {
        final Ability ability;
        final long ends;
        final long length;
        final BossBar bar;
        final List<Mannequin> clones = new ArrayList<>();
        /** Where each clone is walking to (entity id). */
        final Map<UUID, Location> targets = new HashMap<>();
        int harvestTimer;

        Running(Ability ability, long ends, long length, BossBar bar) {
            this.ability = ability;
            this.ends = ends;
            this.length = length;
            this.bar = bar;
        }
    }

    private static final class State {
        final Map<ToolMode, Running> running = new EnumMap<>(ToolMode.class);
        /** When each tool's ability can fire again (ms). */
        final Map<ToolMode, Long> readyAt = new EnumMap<>(ToolMode.class);
        /** Tools whose "ready" message still has to be sent (manual mode). */
        final Map<ToolMode, Boolean> remind = new EnumMap<>(ToolMode.class);
    }

    private final AbyssalGens plugin;
    private final NamespacedKey cloneKey;
    private final Map<UUID, State> states = new HashMap<>();
    private BukkitTask task;
    private BukkitTask walkTask;

    public Abilities(AbyssalGens plugin) {
        this.plugin = plugin;
        this.cloneKey = new NamespacedKey(plugin, "ability_clone");
    }

    // ------------------------------------------------------------------ settings

    public int duration(Ability a) {
        return Math.max(1, plugin.getConfig().getInt("abilities." + a.id() + ".duration", a.defaultDuration));
    }

    public int cooldown(Ability a) {
        return Math.max(duration(a), plugin.getConfig().getInt("abilities." + a.id() + ".cooldown", a.defaultCooldown));
    }

    public double power(Ability a) {
        return Math.max(1, plugin.getConfig().getDouble("abilities." + a.id() + ".power", a.defaultPower));
    }

    private int harvestTicks() {
        return Math.max(2, plugin.getConfig().getInt("abilities.psycho_clone.harvest-ticks", 10));
    }

    // ------------------------------------------------------------------ lifecycle

    public void start() {
        if (task != null) task.cancel();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, PERIOD, PERIOD);
        if (walkTask != null) walkTask.cancel();
        walkTask = Bukkit.getScheduler().runTaskTimer(plugin, this::walkClones, 2L, 2L);
        // clones are never saved, but a crash can leave some in loaded chunks
        for (World world : Bukkit.getWorlds()) {
            for (Mannequin m : world.getEntitiesByClass(Mannequin.class)) if (isClone(m)) m.remove();
        }
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        if (walkTask != null) walkTask.cancel();
        walkTask = null;
        for (Map.Entry<UUID, State> e : states.entrySet()) {
            Player player = Bukkit.getPlayer(e.getKey());
            for (Running r : e.getValue().running.values()) end(player, r, false);
        }
        states.clear();
    }

    private State state(UUID id) { return states.computeIfAbsent(id, k -> new State()); }

    // ------------------------------------------------------------------ queries

    public boolean isActive(Player player, Ability a) {
        State s = states.get(player.getUniqueId());
        Running r = s == null ? null : s.running.get(a.mode);
        return r != null && r.ability == a;
    }

    /** Seconds until this tool's ability can fire again (0 = ready). */
    public long cooldownLeft(Player player, ToolMode mode) {
        State s = states.get(player.getUniqueId());
        Long at = s == null ? null : s.readyAt.get(mode);
        return at == null ? 0 : Math.max(0, (at - System.currentTimeMillis() + 999) / 1000);
    }

    /** Seconds the running ability of this tool has left (0 = none running). */
    public long activeLeft(Player player, ToolMode mode) {
        State s = states.get(player.getUniqueId());
        Running r = s == null ? null : s.running.get(mode);
        return r == null ? 0 : Math.max(0, (r.ends - System.currentTimeMillis() + 999) / 1000);
    }

    public Ability running(Player player, ToolMode mode) {
        State s = states.get(player.getUniqueId());
        Running r = s == null ? null : s.running.get(mode);
        return r == null ? null : r.ability;
    }

    /** Reward multiplier from running abilities (RewardEngine). */
    public double rewardMulti(Player player, ToolMode mode, Reward reward) {
        State s = states.get(player.getUniqueId());
        if (s == null || s.running.isEmpty()) return 1;
        double m = 1;
        for (Running r : s.running.values()) {
            switch (r.ability) {
                case XP_BOOSTER -> { if (reward == Reward.XP) m *= power(r.ability); }
                case TOKEN_BOOSTER -> { if (reward == Reward.TOKENS) m *= power(r.ability); }
                case LUCK_OF_THE_SEA -> { if (reward == Reward.PEARLS && mode == ToolMode.ROD) m *= power(r.ability); }
                default -> { }
            }
        }
        return m;
    }

    /** Proc chance multiplier (Dragon Fury, pickaxe only). */
    public double procFactor(Player player, ToolMode mode) {
        return mode == ToolMode.PICKAXE && isActive(player, Ability.DRAGON_FURY) ? power(Ability.DRAGON_FURY) : 1;
    }

    /** How many times faster fish bite (Tidal Wave). */
    public double fishSpeed(Player player) {
        return isActive(player, Ability.TIDAL_WAVE) ? power(Ability.TIDAL_WAVE) : 1;
    }

    // ------------------------------------------------------------------ firing

    /** Called whenever a player earns something with a tool: fires the equipped ability if auto is on and it's ready. */
    public void onUse(Player player, PlayerData data, ToolMode mode) {
        if (!data.on(Toggle.AUTO_ABILITIES)) return;
        Ability a = Ability.parse(data.equippedAbility(mode));
        if (a == null || !data.hasAbility(a.id())) return;
        if (cooldownLeft(player, mode) > 0 || running(player, mode) != null) return;
        fire(player, data, a);
    }

    /** Fires the ability now if it's owned, equipped and ready. Returns a reason it couldn't, or null. */
    public String activate(Player player, PlayerData data, ToolMode mode) {
        Ability a = Ability.parse(data.equippedAbility(mode));
        if (a == null || !data.hasAbility(a.id())) return "You have no " + mode.display() + " ability equipped.";
        if (running(player, mode) != null) return a.display + " is already running.";
        long left = cooldownLeft(player, mode);
        if (left > 0) return a.display + " is ready in " + time(left) + ".";
        fire(player, data, a);
        return null;
    }

    private void fire(Player player, PlayerData data, Ability a) {
        State s = state(player.getUniqueId());
        long now = System.currentTimeMillis();
        long length = duration(a) * 1000L;
        s.readyAt.put(a.mode, now + cooldown(a) * 1000L);
        s.remind.put(a.mode, true);
        BossBar bar = BossBar.bossBar(barText(a, duration(a)), 1f, color(a), BossBar.Overlay.PROGRESS);
        player.showBossBar(bar);
        Running r = new Running(a, now + length, length, bar);
        s.running.put(a.mode, r);
        if (a == Ability.PSYCHO_CLONE) spawnClones(player, data, r);

        player.playSound(player.getLocation(), switch (a) {
            case PSYCHO_CLONE -> Sound.ENTITY_EVOKER_PREPARE_SUMMON;
            case DRAGON_FURY -> Sound.ENTITY_ENDER_DRAGON_GROWL;
            case TIDAL_WAVE -> Sound.ITEM_TRIDENT_RIPTIDE_3;
            case LUCK_OF_THE_SEA -> Sound.BLOCK_CONDUIT_ACTIVATE;
            default -> Sound.BLOCK_BEACON_ACTIVATE;
        }, 0.7f, 1.2f);
        player.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, player.getLocation().add(0, 1, 0), 30, 0.5, 0.8, 0.5, 0.3);
        player.sendActionBar(Text.parse(a.styled() + " <gray>activated! <white>" + duration(a) + "s"));
    }

    private static BossBar.Color color(Ability a) {
        return switch (a) {
            case XP_BOOSTER -> BossBar.Color.GREEN;
            case PSYCHO_CLONE, DRAGON_FURY -> BossBar.Color.RED;
            case TOKEN_BOOSTER, TIDAL_WAVE -> BossBar.Color.BLUE;
            case LUCK_OF_THE_SEA -> BossBar.Color.PURPLE;
        };
    }

    private net.kyori.adventure.text.Component barText(Ability a, long seconds) {
        return Text.parse(a.styled() + " <gray>• <white>" + seconds + "s");
    }

    public static String time(long seconds) {
        return seconds >= 60 ? (seconds / 60) + "m " + (seconds % 60) + "s" : seconds + "s";
    }

    // ------------------------------------------------------------------ ticking

    private void tick() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, State>> it = states.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, State> e = it.next();
            Player player = Bukkit.getPlayer(e.getKey());
            State s = e.getValue();
            Iterator<Map.Entry<ToolMode, Running>> rit = s.running.entrySet().iterator();
            while (rit.hasNext()) {
                Running r = rit.next().getValue();
                if (player == null || now >= r.ends) {
                    end(player, r, true);
                    rit.remove();
                    continue;
                }
                long left = (r.ends - now + 999) / 1000;
                r.bar.name(barText(r.ability, left));
                r.bar.progress((float) Math.max(0, Math.min(1, (r.ends - now) / (double) r.length)));
                if (r.ability == Ability.PSYCHO_CLONE) tickClones(player, r);
            }
            if (player == null) continue;
            // manual mode: say when it's ready again
            PlayerData data = plugin.data().get(player.getUniqueId());
            if (data == null) continue;
            for (Map.Entry<ToolMode, Boolean> re : s.remind.entrySet()) {
                if (!re.getValue()) continue;
                ToolMode mode = re.getKey();
                Long at = s.readyAt.get(mode);
                if (at == null || now < at || s.running.containsKey(mode)) continue;
                re.setValue(false);
                Ability a = Ability.parse(data.equippedAbility(mode));
                if (a != null && !data.on(Toggle.AUTO_ABILITIES)) {
                    Text.send(plugin, player, a.styled() + " <gray>is ready! <white>/abilities <gray>to use it.");
                }
            }
        }
    }

    private void end(Player player, Running r, boolean message) {
        for (Mannequin m : r.clones) {
            if (m.isValid()) {
                m.getWorld().spawnParticle(Particle.POOF, m.getLocation().add(0, 1, 0), 10, 0.2, 0.5, 0.2, 0.02);
                m.remove();
            }
        }
        r.clones.clear();
        r.targets.clear();
        if (player != null) {
            player.hideBossBar(r.bar);
            if (message) player.sendActionBar(Text.parse(r.ability.styled() + " <gray>ended."));
        }
    }

    // ------------------------------------------------------------------ Psycho Clone

    private void spawnClones(Player player, PlayerData data, Running r) {
        int count = (int) Math.round(power(Ability.PSYCHO_CLONE));
        ResolvableProfile profile = ResolvableProfile.resolvableProfile(player.getPlayerProfile());
        var hoe = plugin.toolUpgrades().item(plugin.toolUpgrades().worn(data, ToolMode.HOE));
        for (int i = 0; i < count; i++) {
            Location at = clonePos(player, i, count);
            Mannequin m = player.getWorld().spawn(at, Mannequin.class, c -> {
                c.setProfile(profile);
                c.setImmovable(true);
                c.setInvulnerable(true);
                c.setGravity(false);
                c.setSilent(true);
                c.setPersistent(false);
                c.setDescription(Text.parse("<#FF5252><bold>Psycho Clone"));
                c.getEquipment().setItemInMainHand(hoe);
                c.getPersistentDataContainer().set(cloneKey, PersistentDataType.STRING, player.getUniqueId().toString());
            });
            m.getWorld().spawnParticle(Particle.LARGE_SMOKE, at.clone().add(0, 1, 0), 15, 0.3, 0.6, 0.3, 0.02);
            r.clones.add(m);
        }
    }

    /** Where clone i of count first appears: a small ring around the player, on the ground. */
    private Location clonePos(Player player, int i, int count) {
        double a = Math.PI * 2 * i / count;
        Location base = player.getLocation();
        Location at = base.clone().add(Math.cos(a) * 1.5, 0, Math.sin(a) * 1.5);
        at.setY(ground(at.getWorld(), at.getBlockX(), at.getBlockZ(), base.getBlockY()));
        at.setDirection(new org.bukkit.util.Vector(Math.cos(a), 0, Math.sin(a)));
        return at;
    }

    private double cloneSpeed() {
        return Math.max(0.05, plugin.getConfig().getDouble("abilities.psycho_clone.walk-speed", 0.2)); // blocks per tick
    }

    /**
     * The y a clone stands at in column x,z, starting near `near`: the top of the first solid block going down
     * (crops, grass and other plants are walked through). Keeps `near` if nothing solid is close.
     */
    private static int ground(World world, int x, int z, int near) {
        for (int y = near + 2; y >= near - 4; y--) {
            var b = world.getBlockAt(x, y, z);
            if (b.getType().isSolid() && !b.getRelative(0, 1, 0).getType().isSolid()
                    && !b.getRelative(0, 2, 0).getType().isSolid()) return y + 1;
        }
        return near;
    }

    /**
     * A new spot for a clone to walk to: a random spot 5-14 blocks away in a random direction. On the farm it
     * has to be a crop the owner can still harvest (so each clone heads off on its own path through the crops);
     * off the farm it wanders around where it is.
     */
    private Location pickTarget(Player owner, Mannequin m) {
        var rnd = java.util.concurrent.ThreadLocalRandom.current();
        var farm = plugin.gameplay().region("farm");
        Location from = m.getLocation();
        World world = m.getWorld();
        boolean onFarm = farm != null && farm.near(from, 2);
        Location fallback = null;
        for (int tries = 0; tries < 12; tries++) {
            double a = rnd.nextDouble(Math.PI * 2), d = rnd.nextDouble(5, 14);
            int x = (int) Math.floor(from.getX() + Math.cos(a) * d), z = (int) Math.floor(from.getZ() + Math.sin(a) * d);
            if (onFarm) {
                x = Math.max(farm.minX(), Math.min(farm.maxX(), x));
                z = Math.max(farm.minZ(), Math.min(farm.maxZ(), z));
            }
            if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
            int y = ground(world, x, z, from.getBlockY());
            Location at = new Location(world, x + 0.5, y, z + 0.5);
            if (fallback == null) fallback = at;
            if (!onFarm) return at;
            var crop = world.getBlockAt(x, y, z);
            if (crop.getType() == plugin.gameplay().farmBase && !plugin.regen().isPending(crop)
                    && (owner == null || !plugin.views().isHarvested(owner, crop))) return at;
        }
        return fallback;
    }

    /** Every 2 ticks: each clone walks a step towards its own target, then picks a new one. */
    private void walkClones() {
        double step = cloneSpeed() * 2;
        for (Map.Entry<UUID, State> e : states.entrySet()) {
            Running r = e.getValue().running.get(ToolMode.HOE);
            if (r == null || r.ability != Ability.PSYCHO_CLONE) continue;
            Player owner = Bukkit.getPlayer(e.getKey());
            for (Mannequin m : r.clones) {
                if (!m.isValid()) continue;
                Location at = m.getLocation();
                Location target = r.targets.get(m.getUniqueId());
                if (target == null || target.getWorld() != at.getWorld()
                        || horizontal(at, target) < 0.35) {
                    target = pickTarget(owner, m);
                    if (target == null) continue;
                    r.targets.put(m.getUniqueId(), target);
                }
                double dx = target.getX() - at.getX(), dz = target.getZ() - at.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);
                double f = Math.min(1, step / Math.max(1e-6, dist));
                double nx = at.getX() + dx * f, nz = at.getZ() + dz * f;
                int y = ground(at.getWorld(), (int) Math.floor(nx), (int) Math.floor(nz), at.getBlockY());
                if (Math.abs(y - at.getY()) > 1.01) { // a wall or a drop: go somewhere else
                    r.targets.remove(m.getUniqueId());
                    continue;
                }
                Location next = new Location(at.getWorld(), nx, y, nz);
                next.setDirection(new org.bukkit.util.Vector(dx, 0, dz));
                m.teleport(next);
            }
        }
    }

    private static double horizontal(Location a, Location b) {
        double dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private void tickClones(Player player, Running r) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        r.harvestTimer += (int) PERIOD;
        if (r.harvestTimer < harvestTicks() || data == null) return;
        r.harvestTimer = 0;
        var farm = plugin.gameplay().region("farm");
        for (Mannequin m : r.clones) {
            if (!m.isValid()) continue;
            m.swingMainHand();
            // cut the crops the clone is walking through (your view: they disappear and grow back like yours)
            Location at = m.getLocation();
            boolean cut = false;
            if (farm != null && farm.near(at, 1)) {
                var feet = at.getBlock();
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++)
                        for (int dy = -1; dy <= 0; dy++)
                            cut |= plugin.views().harvestFor(player, feet.getRelative(dx, dy, dz));
            }
            m.getWorld().spawnParticle(cut ? Particle.HAPPY_VILLAGER : Particle.COMPOSTER,
                    at.clone().add(0, 0.3, 0), 4, 0.5, 0.1, 0.5, 0);
            plugin.rewards().reward(player, data, ToolMode.HOE, 1, null, 1, 1, "<#FF5252>Psycho Clone");
        }
    }

    public boolean isClone(Entity entity) {
        return entity instanceof Mannequin && entity.getPersistentDataContainer().has(cloneKey, PersistentDataType.STRING);
    }

    // ------------------------------------------------------------------ events

    /** /wipe: ends anything running (clones too) and clears the cooldowns. */
    public void forget(Player player) {
        State s = states.remove(player.getUniqueId());
        if (s == null) return;
        for (Running r : s.running.values()) end(player, r, false);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        State s = states.get(event.getPlayer().getUniqueId());
        if (s == null) return;
        for (Running r : s.running.values()) end(event.getPlayer(), r, false);
        s.running.clear(); // the cooldown stays, so relogging doesn't reset it
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (isClone(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() == EquipmentSlot.HAND && isClone(event.getRightClicked())) event.setCancelled(true);
    }
}
