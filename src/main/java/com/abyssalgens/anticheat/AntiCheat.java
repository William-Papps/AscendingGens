package com.abyssalgens.anticheat;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Player;
import org.bukkit.entity.Shulker;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerAnimationType;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerRiptideEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.event.player.PlayerVelocityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Phase 14C: a light, server-side anti-cheat.
 * <ul>
 *   <li>FLY: rising higher than a jump, hovering, gliding down too slowly, walking on water</li>
 *   <li>SPEED: moving faster than sprint-jumping allows (with Speed effects, ice ...)</li>
 *   <li>TIMER: sending more movement packets than 20 a second</li>
 *   <li>NUKER: breaking several blocks in one tick, or too many a second (those breaks are refused)</li>
 *   <li>REACH: breaking blocks too far away (refused)</li>
 *   <li>AUTOCLICKER: swinging more than a human can click</li>
 * </ul>
 * Each check has a violation level (VL) that slowly goes down. Alerts go to players with the LuckPerms node
 * abyssalgens.anticheat.alerts (ops by default), at most one per player per check every few seconds,
 * with a server-wide cap, so chat never gets flooded. Everything is also logged to anticheat.log.
 * Settings: config.yml "anticheat.*" (all optional).
 */
public final class AntiCheat implements Listener {

    public enum Check {
        FLY("Fly", 6, true), SPEED("Speed", 6, true), TIMER("Timer", 4, true),
        NUKER("Nuker", 5, false), REACH("Reach", 3, false), AUTOCLICKER("AutoClicker", 6, false);

        final String display;
        final double alertVl;
        final boolean movement;

        Check(String display, double alertVl, boolean movement) {
            this.display = display;
            this.alertVl = alertVl;
            this.movement = movement;
        }

        public String display() { return display; }
        String key() { return name().toLowerCase(Locale.ROOT); }
    }

    /** Everything we track for one player. */
    private static final class State {
        final Map<Check, Double> vl = new EnumMap<>(Check.class);
        final Map<Check, Long> lastAlert = new EnumMap<>(Check.class);
        final Map<Check, Integer> suppressed = new EnumMap<>(Check.class);
        final Map<Check, Integer> buffer = new EnumMap<>(Check.class);
        long lastDecay = System.currentTimeMillis();
        int exemptUntil;           // server tick
        Location lastSafe;
        double lastGroundY;
        boolean groundBounce;
        int airTicks;
        double lastDy;
        final Deque<long[]> moves = new ArrayDeque<>();   // {millis, distance x 1000}
        final Deque<Long> packets = new ArrayDeque<>();
        final Deque<Long> breaks = new ArrayDeque<>();
        final Deque<Long> swings = new ArrayDeque<>();
        int breakTick = -1, breaksThisTick;
        // 28A: the block checks of the last spot looked at. A look-around packet (same spot) and the next packet's
        // "from" (the last "to") reuse them instead of reading the blocks again.
        World spotWorld;
        double spotX, spotY, spotZ;
        int spotTick;
        boolean spotGround, spotSpecial;

        boolean at(Location l, int now) {
            return spotWorld == l.getWorld() && spotX == l.getX() && spotY == l.getY() && spotZ == l.getZ()
                    && now - spotTick <= 2 && now >= spotTick;
        }
    }

    private final AbyssalGens plugin;
    private final Map<UUID, State> states = new HashMap<>();
    private final Set<UUID> alertsOff = new HashSet<>();
    private final Deque<Long> recentAlerts = new ArrayDeque<>();
    private long lastLimitNotice;
    private final File logFile;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public AntiCheat(AbyssalGens plugin) {
        this.plugin = plugin;
        this.logFile = new File(plugin.getDataFolder(), "anticheat.log");
    }

    // ================================================================== settings

    private ConfigurationSection cfg() {
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("anticheat");
        return s != null ? s : plugin.getConfig().createSection("anticheat");
    }

    // movement checks run on every move packet: read their settings once a second, not every packet
    private int cfgTick = Integer.MIN_VALUE;
    private boolean cEnabled, cSetbacks;
    private int cTimerMax;
    private double cSpeedMax;
    private final java.util.EnumMap<Check, Boolean> cChecks = new java.util.EnumMap<>(Check.class);

    private void refreshCfg() {
        int now = Bukkit.getCurrentTick();
        // cfgTick starts at MIN_VALUE: check that first (now - MIN_VALUE overflows and looked "fresh")
        if (cfgTick != Integer.MIN_VALUE && now - cfgTick < 20 && now >= cfgTick) return;
        cfgTick = now;
        ConfigurationSection c = cfg();
        cEnabled = c.getBoolean("enabled", true);
        cSetbacks = c.getBoolean("setback", true);
        cTimerMax = c.getInt("timer-max-packets", 235);
        cSpeedMax = c.getDouble("speed-max-bps", 8.6);
        for (Check check : Check.values()) cChecks.put(check, c.getBoolean("checks." + check.key(), true));
    }

    private boolean enabled() { refreshCfg(); return cEnabled; }
    private boolean enabled(Check c) { return enabled() && cChecks.getOrDefault(c, true); }
    private boolean setbacks() { refreshCfg(); return cSetbacks; }
    private long alertCooldownMs() { return (long) (cfg().getDouble("alert-cooldown-seconds", 20) * 1000); }
    private int maxAlertsPerMinute() { return cfg().getInt("max-alerts-per-minute", 15); }
    private double kickVl() { return cfg().getDouble("kick-vl", 0); }

    // ================================================================== helpers

    private State state(Player p) {
        return states.computeIfAbsent(p.getUniqueId(), k -> new State());
    }

    private static int tick() {
        return Bukkit.getCurrentTick();
    }

    /** Stops movement checks for a while (teleports, knockback, joining ...). */
    public void exempt(Player p, int ticks) {
        State s = state(p);
        s.exemptUntil = Math.max(s.exemptUntil, tick() + ticks);
        s.airTicks = 0;
        s.lastGroundY = p.getLocation().getY();
        s.moves.clear();
    }

    private boolean exempt(Player p, State s) {
        if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) return true;
        if (p.getAllowFlight() || p.isFlying() || p.isGliding() || p.isRiptiding() || p.isInsideVehicle() || p.isDead()) return true;
        if (p.hasPermission("abyssalgens.anticheat.bypass") && !p.isOp()) return true;
        if (p.hasPotionEffect(PotionEffectType.LEVITATION) || p.hasPotionEffect(PotionEffectType.SLOW_FALLING)) return true;
        return tick() < s.exemptUntil;
    }

    /** Solid block (or boat / shulker) under the player's feet. */
    private boolean onGround(Location l) {
        World w = l.getWorld();
        for (double dx : new double[]{-0.31, 0, 0.31}) {
            for (double dz : new double[]{-0.31, 0, 0.31}) {
                for (double dy : new double[]{-0.02, -0.52}) {
                    Block b = w.getBlockAt((int) Math.floor(l.getX() + dx), (int) Math.floor(l.getY() + dy), (int) Math.floor(l.getZ() + dz));
                    if (!b.isPassable()) return true;
                }
            }
        }
        for (Entity e : w.getNearbyEntities(l, 1.5, 2, 1.5)) {
            if (e instanceof Boat || e instanceof Minecart || e instanceof Shulker) return true;
        }
        return false;
    }

    private static boolean special(Material m) {
        return Tag.CLIMBABLE.isTagged(m) || m == Material.COBWEB || m == Material.POWDER_SNOW || m == Material.SCAFFOLDING
                || m == Material.BUBBLE_COLUMN || m == Material.SWEET_BERRY_BUSH || m == Material.WATER || m == Material.LAVA
                || m == Material.SEAGRASS || m == Material.TALL_SEAGRASS || m == Material.KELP || m == Material.KELP_PLANT;
    }

    /** In water / lava / a ladder / vines / cobweb ... (movement rules don't apply). */
    private boolean inSpecial(Location l) {
        World w = l.getWorld();
        for (double dy : new double[]{0.01, 0.9, 1.6}) {
            Block b = w.getBlockAt(l.getBlockX(), (int) Math.floor(l.getY() + dy), l.getBlockZ());
            if (special(b.getType())) return true;
            if (b.getBlockData() instanceof org.bukkit.block.data.Waterlogged wl && wl.isWaterlogged()) return true;
        }
        return false;
    }

    private static boolean bouncy(Location l) {
        Material below = l.clone().subtract(0, 0.6, 0).getBlock().getType();
        return below == Material.SLIME_BLOCK || below == Material.HONEY_BLOCK || Tag.BEDS.isTagged(below);
    }

    private static int amp(Player p, PotionEffectType type) {
        PotionEffect e = p.getPotionEffect(type);
        return e == null ? -1 : e.getAmplifier();
    }

    // ================================================================== movement

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!enabled()) return;
        Player p = event.getPlayer();
        State s = state(p);
        Location from = event.getFrom(), to = event.getTo();
        long now = System.currentTimeMillis();

        // ---- TIMER: more than ~20 movement packets a second, measured over 10 seconds ----
        if (enabled(Check.TIMER)) {
            s.packets.addLast(now);
            while (!s.packets.isEmpty() && now - s.packets.peekFirst() > 10_000) s.packets.pollFirst();
            if (s.packets.size() > cTimerMax && tick() >= s.exemptUntil) {
                flag(p, Check.TIMER, 1, Format.full(s.packets.size() / 10.0) + " packets/s");
                s.packets.clear();
            }
        }

        if (!to.getWorld().equals(from.getWorld())) return;
        if (exempt(p, s)) {
            s.airTicks = 0;
            s.lastGroundY = to.getY();
            s.lastSafe = to.clone();
            s.moves.clear();
            return;
        }
        double dy = to.getY() - from.getY();
        int nowTick = tick();
        Boolean specialFrom = s.at(from, nowTick) ? s.spotSpecial : null;
        boolean ground, specialTo;
        if (s.at(to, nowTick)) {
            ground = s.spotGround;
            specialTo = s.spotSpecial;
        } else {
            ground = onGround(to);
            specialTo = inSpecial(to);
            s.spotWorld = to.getWorld();
            s.spotX = to.getX();
            s.spotY = to.getY();
            s.spotZ = to.getZ();
            s.spotTick = nowTick;
            s.spotGround = ground;
            s.spotSpecial = specialTo;
        }
        boolean special = specialTo || (specialFrom != null ? specialFrom : inSpecial(from));

        // ---- FLY ----
        if (ground || special) {
            if (ground) s.groundBounce = bouncy(to);
            s.airTicks = 0;
            s.lastGroundY = to.getY();
            if (ground && !special) s.lastSafe = to.clone();
        } else {
            s.airTicks++;
            if (enabled(Check.FLY) && !s.groundBounce) {
                int jump = amp(p, PotionEffectType.JUMP_BOOST);
                double maxRise = 1.35 + (jump >= 0 ? (jump + 1) * 0.6 : 0);
                String why = null;
                if (dy > 0 && to.getY() - s.lastGroundY > maxRise) why = "rose " + Format.full(Math.round((to.getY() - s.lastGroundY) * 10) / 10.0) + " blocks";
                else if (s.airTicks > 30 && Math.abs(dy) < 0.03 && Math.abs(s.lastDy) < 0.03) why = "hovering";
                else if (s.airTicks > 50 && dy > -0.08) why = "falling too slowly";
                else if (s.airTicks > 14 && dy > 0.05 && s.lastDy > 0.05) why = "rising in mid-air";
                if (why != null) {
                    Block under = to.clone().subtract(0, 0.2, 0).getBlock();
                    if (under.isLiquid() && why.equals("hovering")) why = "walking on water";
                    if (flag(p, Check.FLY, 1, why) && setbacks() && s.lastSafe != null) {
                        setback(event, s);
                        return;
                    }
                }
            }
        }
        s.lastDy = dy;

        // ---- SPEED: horizontal distance over the last second ----
        if (enabled(Check.SPEED) && !special) {
            double dist = Math.hypot(to.getX() - from.getX(), to.getZ() - from.getZ());
            s.moves.addLast(new long[]{now, Math.round(dist * 1000)});
            while (!s.moves.isEmpty() && now - s.moves.peekFirst()[0] > 1000) s.moves.pollFirst();
            double total = 0;
            for (long[] m : s.moves) total += m[1] / 1000.0;
            double allowed = allowedSpeed(p, to);
            if (s.moves.size() >= 5 && total > allowed) {
                int b = s.buffer.merge(Check.SPEED, 1, Integer::sum);
                if (b >= 4) {
                    s.buffer.put(Check.SPEED, 0);
                    s.moves.clear();
                    if (flag(p, Check.SPEED, 1, Format.full(Math.round(total * 10) / 10.0) + " b/s (max " + Format.full(Math.round(allowed * 10) / 10.0) + ")")
                            && setbacks() && s.lastSafe != null) {
                        setback(event, s);
                    }
                }
            } else {
                s.buffer.merge(Check.SPEED, -1, (a, c) -> Math.max(0, a + c));
            }
        }
    }

    /** Blocks per second this player may move right now (sprint-jumping is about 7.1). */
    private double allowedSpeed(Player p, Location at) {
        double base = cSpeedMax;
        int speed = amp(p, PotionEffectType.SPEED);
        if (speed >= 0) base *= 1 + 0.2 * (speed + 1);
        base *= Math.max(1, p.getWalkSpeed() / 0.2);
        Material below = at.clone().subtract(0, 0.6, 0).getBlock().getType();
        Material below2 = at.clone().subtract(0, 1.2, 0).getBlock().getType();
        if (Tag.ICE.isTagged(below) || Tag.ICE.isTagged(below2)) base *= 2.6;
        if (below == Material.SOUL_SAND || below == Material.SOUL_SOIL) base *= 1.8;
        if (p.hasPotionEffect(PotionEffectType.DOLPHINS_GRACE)) base *= 1.5;
        return base;
    }

    private void setback(PlayerMoveEvent event, State s) {
        Location back = s.lastSafe.clone();
        back.setYaw(event.getTo().getYaw());
        back.setPitch(event.getTo().getPitch());
        event.setTo(back);
        s.airTicks = 0;
        s.lastGroundY = back.getY();
        s.moves.clear();
        s.exemptUntil = tick() + 3;
    }

    // ================================================================== blocks and clicks

    /**
     * Called by ActivityListener for every mine / farm break. Returns true when the break must be
     * refused (nuker / fast break / reach).
     */
    public boolean denyBreak(Player p, Block block) {
        if (!enabled() || p.getGameMode() == GameMode.CREATIVE) return false;
        State s = state(p);
        boolean deny = false;
        if (enabled(Check.REACH)) {
            double d = p.getEyeLocation().distance(block.getLocation().add(0.5, 0.5, 0.5));
            if (d > cfg().getDouble("max-reach", 6.2)) {
                flag(p, Check.REACH, 1, Format.full(Math.round(d * 10) / 10.0) + " blocks");
                deny = true;
            }
        }
        if (enabled(Check.NUKER)) {
            int t = tick();
            if (s.breakTick != t) {
                s.breakTick = t;
                s.breaksThisTick = 0;
            }
            s.breaksThisTick++;
            long now = System.currentTimeMillis();
            s.breaks.addLast(now);
            while (!s.breaks.isEmpty() && now - s.breaks.peekFirst() > 1000) s.breaks.pollFirst();
            int perTick = cfg().getInt("nuker-max-per-tick", 3), perSecond = cfg().getInt("nuker-max-per-second", 24);
            if (s.breaksThisTick > perTick) {
                if (s.breaksThisTick == perTick + 1) flag(p, Check.NUKER, 1, s.breaksThisTick + "+ blocks in one tick");
                deny = true;
            } else if (s.breaks.size() > perSecond) {
                if (s.breaks.size() == perSecond + 1) flag(p, Check.NUKER, 1, s.breaks.size() + "+ blocks a second");
                deny = true;
            }
        }
        return deny;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSwing(PlayerAnimationEvent event) {
        if (!enabled(Check.AUTOCLICKER) || event.getAnimationType() != PlayerAnimationType.ARM_SWING) return;
        Player p = event.getPlayer();
        State s = state(p);
        long now = System.currentTimeMillis();
        s.swings.addLast(now);
        while (!s.swings.isEmpty() && now - s.swings.peekFirst() > 1000) s.swings.pollFirst();
        int max = cfg().getInt("max-cps", 30);
        if (s.swings.size() > max) {
            flag(p, Check.AUTOCLICKER, 1, s.swings.size() + " CPS");
            s.swings.clear();
        }
    }

    // ================================================================== exemptions

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTeleport(PlayerTeleportEvent event) {
        exempt(event.getPlayer(), 40);
        state(event.getPlayer()).lastSafe = event.getTo().clone();
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) { exempt(event.getPlayer(), 100); }
    @EventHandler public void onRespawn(PlayerRespawnEvent event) { exempt(event.getPlayer(), 60); }
    @EventHandler public void onWorld(PlayerChangedWorldEvent event) { exempt(event.getPlayer(), 60); }
    @EventHandler public void onVelocity(PlayerVelocityEvent event) { exempt(event.getPlayer(), 50); }
    @EventHandler public void onRiptide(PlayerRiptideEvent event) { exempt(event.getPlayer(), 80); }
    @EventHandler public void onToggleFlight(PlayerToggleFlightEvent event) { exempt(event.getPlayer(), 60); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player p) exempt(p, 30);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        states.remove(event.getPlayer().getUniqueId());
    }

    // ================================================================== violations and alerts

    /** Adds a violation; returns true when the player is over the check's alert level (setbacks start then). */
    private boolean flag(Player p, Check check, double amount, String detail) {
        State s = state(p);
        decay(s);
        double vl = s.vl.merge(check, amount, Double::sum);
        log(p.getName() + " " + check.display + " VL " + Format.full(Math.round(vl * 10) / 10.0) + " (" + detail + ")");
        if (vl < check.alertVl) return false;
        if (plugin.acFlags() != null) plugin.acFlags().record(p, check.display, vl, detail); // 33C: kept for the staff profile
        alert(p, s, check, vl, detail);
        double kick = kickVl();
        if (kick > 0 && vl >= kick) {
            s.vl.put(check, 0.0);
            log(p.getName() + " was kicked for " + check.display);
            alertStaff("<red>⚠ <white>" + p.getName() + " <red>was kicked for <white>" + check.display + "<red>.");
            p.kick(Text.parse("<red>Kicked by the anti-cheat <gray>(" + check.display + ")<newline><gray>If this was a mistake, tell a staff member."));
        }
        return true;
    }

    /** VL goes down by `decay-per-second` (default 0.2) for every check. */
    private void decay(State s) {
        long now = System.currentTimeMillis();
        double gone = (now - s.lastDecay) / 1000.0 * cfg().getDouble("decay-per-second", 0.2);
        s.lastDecay = now;
        if (gone <= 0) return;
        s.vl.replaceAll((c, v) -> Math.max(0, v - gone));
    }

    private void alert(Player p, State s, Check check, double vl, String detail) {
        long now = System.currentTimeMillis();
        Long last = s.lastAlert.get(check);
        if (last != null && now - last < alertCooldownMs()) {
            s.suppressed.merge(check, 1, Integer::sum);
            return;
        }
        // server-wide cap so a wave of flags can't fill chat
        while (!recentAlerts.isEmpty() && now - recentAlerts.peekFirst() > 60_000) recentAlerts.pollFirst();
        if (recentAlerts.size() >= maxAlertsPerMinute()) {
            s.suppressed.merge(check, 1, Integer::sum);
            if (now - lastLimitNotice > 60_000) {
                lastLimitNotice = now;
                alertStaff("<gray>Anti-cheat alerts are being held back (too many this minute). <dark_gray>See anticheat.log");
            }
            return;
        }
        recentAlerts.addLast(now);
        s.lastAlert.put(check, now);
        int more = s.suppressed.getOrDefault(check, 0);
        s.suppressed.put(check, 0);
        String name = p.getName();
        alertStaff("<hover:show_text:'<gray>Click to open the staff profile of " + name + "'><click:run_command:'/staff " + name + "'>"
                + "<dark_red>⚠ <red>AC <dark_gray>» <white>" + name + " <gray>failed <#FF5C5C>" + check.display
                + " <dark_gray>(<gray>VL " + Format.full(Math.round(vl)) + (more > 0 ? ", +" + more + " more" : "") + "<dark_gray>) <dark_gray>· <gray>"
                + detail.replace("<", "").replace("'", "") + "</click></hover>");
    }

    /** Whether this player gets anti-cheat alerts and /ac: only the LuckPerms node abyssalgens.anticheat.alerts (ops by default). */
    public boolean isStaff(Player p) {
        return p.hasPermission("abyssalgens.anticheat.alerts");
    }

    private void alertStaff(String message) {
        var component = Text.parse(message);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!alertsOff.contains(p.getUniqueId()) && isStaff(p)) p.sendMessage(component);
        }
        Bukkit.getConsoleSender().sendMessage(component);
    }

    private void log(String line) {
        if (!cfg().getBoolean("log", true)) return;
        String text = "[" + LocalDateTime.now().format(TIME) + "] " + line + System.lineSeparator();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            synchronized (logFile) {
                try (FileWriter w = new FileWriter(logFile, true)) {
                    w.write(text);
                } catch (IOException ignored) { }
            }
        });
    }

    // ================================================================== for /anticheat

    /** Toggles alerts for this staff member; returns true if they're now on. */
    public boolean toggleAlerts(Player p) {
        if (alertsOff.remove(p.getUniqueId())) return true;
        alertsOff.add(p.getUniqueId());
        return false;
    }

    public Map<Check, Double> violations(Player p) {
        State s = state(p);
        decay(s);
        Map<Check, Double> out = new EnumMap<>(Check.class);
        out.putAll(s.vl);
        return out;
    }

    public void reset(Player p) {
        states.remove(p.getUniqueId());
    }
}
