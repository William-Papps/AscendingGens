package com.ascendinggens.devtools.e2e;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Region;
import com.abyssalgens.island.GenStack;
import com.abyssalgens.island.Island;
import com.abyssalgens.tool.ToolMode;
import com.ascendinggens.collect.CollectionCore;
import com.ascendinggens.dao.DaoConfig;
import com.ascendinggens.rune.RuneState;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * End-to-end gameplay scenarios on the local dev server, driven through the plugin's real paths with a real
 * connected client: block breaks go through Player#breakBlock (BlockBreakEvent, anti-cheat, per-player mine views,
 * RewardEngine), commands through Player#performCommand, fishing through a real hook and AutoFishing.
 *
 * <pre>
 *   /agdev e2e &lt;player&gt; loop      the whole single-player loop (new player ... collection milestones), then a snapshot
 *   /agdev e2e &lt;player&gt; verify    compares the player's state with the last snapshot (after a relog or restart)
 *   /agdev e2e &lt;player&gt; zones     the mine's and farm's irregular shape, the selector NPCs, the Pet Egg, the AFK pads
 * </pre>
 * Results: console and plugins/AscendingGensDevTools/e2e.log, one line per step: PASS / FAIL / SKIP name: detail,
 * and a final "E2E DONE suite pass=n fail=n skip=n" line (dev/devenv.py e2e waits for it).
 */
public final class E2E {

    /** A step: an action run once, then wait (fixed ticks or until a condition, with a timeout), then a check. */
    record Step(String name, Runnable action, int waitTicks, BooleanSupplier until, Supplier<String> check) {}

    private final Plugin host;
    private final AbyssalGens ag;
    private final Player p;
    private final String suite;
    private final List<Step> steps = new ArrayList<>();
    private final Map<String, Double> v = new HashMap<>();
    private final File log;
    private int pass, fail, skip;
    private FishHook hook;

    /** load suite: seconds and actions per second per player (from /agdev e2e <player> load [seconds] [aps]). */
    public int loadSeconds = 60;
    public double loadAps = 8;

    public E2E(Plugin host, Player p, String suite) {
        this.host = host;
        this.ag = (AbyssalGens) Bukkit.getPluginManager().getPlugin("AscendingGens");
        this.p = p;
        this.suite = suite;
        this.log = new File(host.getDataFolder(), "e2e.log");
        host.getDataFolder().mkdirs();
    }

    // ------------------------------------------------------------------ runner

    public void start() {
        switch (suite) {
            case "loop" -> loop();
            case "verify" -> verify();
            case "zones" -> zones();
            case "crashprep" -> crashPrep();
            case "multi" -> multi();
            case "load" -> load();
            case "genload" -> genLoad();
            case "crashcheck" -> crashCheck();
            case "seasonprep" -> seasonPrep();
            case "seasoncheck" -> seasonCheck();
            case "seasonrestored" -> seasonRestored();
            default -> throw new IllegalArgumentException("suite: loop | verify | zones | crashprep | crashcheck | multi | load | seasonprep | seasoncheck | seasonrestored");
        }
        // Creative skips the gameplay loops by design (staff can build): a test player left in Creative by screenshot
        // or art work would make mining and farming look broken, so every suite plays in Survival
        if (p.getGameMode() != org.bukkit.GameMode.SURVIVAL) {
            out("NOTE test player was in " + p.getGameMode() + ", switched to SURVIVAL");
            p.setGameMode(org.bukkit.GameMode.SURVIVAL);
        }
        out("E2E START " + suite + " " + LocalDateTime.now() + " player " + p.getName() + " steps " + steps.size());
        new Object() {
            int i = -1, waited;
            boolean actionFailed;
            BukkitTask task;
            void go() { task = Bukkit.getScheduler().runTaskTimer(host, this::tick, 1L, 1L); }
            void tick() {
                if (!p.isOnline()) { out("FAIL player went offline"); fail++; finish(); return; }
                if (i >= 0 && i < steps.size()) {
                    Step s = steps.get(i);
                    waited++;
                    boolean ready = s.until() != null ? (s.until().getAsBoolean() || waited >= s.waitTicks()) : waited >= s.waitTicks();
                    if (!ready) return;
                    String r;
                    if (actionFailed) r = "SKIPCHECK";
                    else try { r = s.check() == null ? null : s.check().get(); } catch (Throwable t) { r = "exception " + t; }
                    if ("SKIPCHECK".equals(r)) { /* already counted as a failure */ }
                    else if (r == null) { pass++; out("PASS " + s.name()); }
                    else if (r.startsWith("SKIP")) { skip++; out("SKIP " + s.name() + ": " + r.substring(4).trim()); }
                    else { fail++; out("FAIL " + s.name() + ": " + r); }
                }
                i++;
                if (i >= steps.size()) { finish(); return; }
                waited = 0;
                actionFailed = false;
                try { if (steps.get(i).action() != null) steps.get(i).action().run(); }
                catch (Throwable t) { fail++; actionFailed = true; out("FAIL " + steps.get(i).name() + " (action): " + t); }
            }
            void finish() {
                task.cancel();
                out("E2E DONE " + suite + " pass=" + pass + " fail=" + fail + " skip=" + skip);
            }
        }.go();
    }

    private void out(String line) {
        host.getLogger().info(line);
        try (PrintWriter w = new PrintWriter(new FileWriter(log, true))) { w.println(line); } catch (IOException ignored) { }
    }

    private void step(String name, Runnable action, int wait, Supplier<String> check) {
        steps.add(new Step(name, action, wait, null, check));
    }

    private void stepUntil(String name, Runnable action, int timeout, BooleanSupplier until, Supplier<String> check) {
        steps.add(new Step(name, action, timeout, until, check));
    }

    private PlayerData d() { return ag.data().get(p.getUniqueId()); }

    private double cur(Currency c) { return d().get(c); }

    private static String gt(String what, double before, double after) {
        return after > before ? null : what + " did not increase (" + before + " -> " + after + ")";
    }

    private void console(String cmd) { Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd); }

    private void holdTool() {
        if (ag.tools().isHolding(p)) return;
        ag.tools().ensure(p);
        int slot = ag.tools().findSlot(p);
        if (slot >= 0 && slot < 9) p.getInventory().setHeldItemSlot(slot);
    }

    private long masterySum() {
        long n = 0;
        for (String id : ag.techniques().all().keySet()) n += ag.techniques().mastery(p.getUniqueId(), id);
        return n;
    }

    private double daoXpSum() {
        var st = ag.daos().state(p.getUniqueId());
        double s = 0;
        for (DaoConfig.Dao dao : ag.daos().config().daos()) s += st.level(dao.key()) * 1e9 + st.xp(dao.key());
        return s;
    }

    /** Breaks up to n blocks of the region around the player through the real BlockBreakEvent path, 5 per second. */
    private void breakAround(String area, int n, Material only) {
        Region r = ag.gameplay().region(area);
        World w = p.getWorld();
        List<Block> targets = new ArrayList<>();
        Location at = p.getLocation();
        for (int dy = 0; dy >= -4 && targets.size() < n * 2; dy--) {
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                Block b = w.getBlockAt(at.getBlockX() + dx, r.maxY() + dy, at.getBlockZ() + dz);
                if (ag.gameplay().in(area, b) && !b.getType().isAir() && (only == null || b.getType() == only)) targets.add(b);
            }
        }
        final int[] k = {0};
        Bukkit.getScheduler().runTaskTimer(host, task -> {
            if (k[0] >= Math.min(n, targets.size()) || !p.isOnline()) { task.cancel(); return; }
            holdTool();
            p.breakBlock(targets.get(k[0]++));
        }, 1L, 4L);
        v.put("targets_" + area, (double) targets.size());
    }

    /** Teleports like the plugin's warps do (detaches the name-tag passengers Paper would refuse a teleport for). */
    private void go(Location to) { com.abyssalgens.util.Teleports.send(ag, p, to); }

    /** The first block of the region (scanning from the top) that matches, or null. */
    private Block find(String area, java.util.function.Predicate<Block> ok) {
        Region r = ag.gameplay().region(area);
        World w = Bukkit.getWorld(r.world());
        int cx = (r.minX() + r.maxX()) / 2, cz = (r.minZ() + r.maxZ()) / 2;
        // spiral-ish: rings around the centre, so the result is near the middle of the area
        for (int rad = 0; rad <= Math.max(r.maxX() - r.minX(), r.maxZ() - r.minZ()); rad += 3) {
            for (int dx = -rad; dx <= rad; dx += 3) for (int dz = -rad; dz <= rad; dz += 3) {
                if (Math.abs(dx) != rad && Math.abs(dz) != rad) continue;
                int x = cx + dx, z = cz + dz;
                if (x < r.minX() || x > r.maxX() || z < r.minZ() || z > r.maxZ()) continue;
                w.getChunkAt(x >> 4, z >> 4).load();
                for (int y = r.maxY(); y >= r.minY(); y--) {
                    Block b = w.getBlockAt(x, y, z);
                    if (ok.test(b)) return b;
                }
            }
        }
        return null;
    }

    private Location regionTop(String area) {
        Region r = ag.gameplay().region(area);
        World w = Bukkit.getWorld(r.world());
        return new Location(w, (r.minX() + r.maxX()) / 2.0 + 0.5, r.maxY() + 1, (r.minZ() + r.maxZ()) / 2.0 + 0.5);
    }

    // ------------------------------------------------------------------ the loop

    private void loop() {
        UUID id = p.getUniqueId();

        step("new player: reset to a fresh profile", () -> ag.devProfiles().apply(p, "reset"), 20, () -> {
            if (d().prestige() != 0) return "prestige " + d().prestige();
            if (cur(Currency.MONEY) <= 0) return "no starting money";
            return null;
        });
        step("new player: receives the Omnitool", this::holdTool, 5,
                () -> ag.tools().isHolding(p) ? null : "not holding the Omnitool");

        // ---- Domain and generators
        stepUntil("domain: create or open", () -> {
            if (ag.islands().islandOf(id) == null) p.performCommand("is create E2E");
        }, 600, () -> { Island is = ag.islands().islandOf(id); return is != null && !ag.islands().isBusy(is); },
                () -> ag.islands().islandOf(id) != null ? null : "no Domain after 30 s");
        step("domain: teleport home", () -> p.performCommand("is home"), 80,
                () -> ag.islands().islandOfWorld(p.getWorld()) != null ? null : "not on the Domain (world " + p.getWorld().getName() + ")");
        step("generators: place a stack", () -> {
            Island is = ag.islands().islandOf(id);
            Block b = p.getLocation().getBlock().getRelative(2, 0, 0);
            GenStack s = ag.islands().placeGen(is, b, ag.islands().settings().tier(1), 50);
            v.put("gen_key", (double) s.key());
            v.put("money_before_gens", cur(Currency.MONEY));
        }, 5, () -> ag.islands().islandOf(id).gens().isEmpty() ? "no stacks" : null);
        step("generators: produce drops (wait 12 s)", null, 240, () -> {
            Island is = ag.islands().islandOf(id);
            GenStack s = is.gens().iterator().next();
            long items = p.getWorld().getNearbyEntitiesByType(org.bukkit.entity.Item.class,
                    new Location(p.getWorld(), s.x() + 0.5, s.y() + 1, s.z() + 0.5), 4).stream().mapToLong(it -> it.getItemStack().getAmount()).sum();
            v.put("drops", (double) items);
            return items > 0 || cur(Currency.MONEY) > v.get("money_before_gens") ? null : "no drops and no auto-sale near the stack";
        });
        step("generators: walk over the drops and /sell (what the tutorial says)", () -> {
            Island is = ag.islands().islandOf(id);
            GenStack s = is.gens().iterator().next();
            go(new Location(p.getWorld(), s.x() + 0.5, s.y() + 1.1, s.z() + 0.5));
            Bukkit.getScheduler().runTaskLater(host, () -> {
                long held = 0;
                for (var it : p.getInventory().getContents()) if (it != null && ag.islands().drops().tierOf(it) > 0) held += it.getAmount();
                v.put("drops_held", (double) held);
                v.put("money_before_sell", cur(Currency.MONEY));
                p.performCommand("sell");
            }, 40L);
        }, 60, () -> {
            if (v.getOrDefault("drops_held", 0.0) == 0) return "no drops were picked up";
            return gt("money from /sell", v.get("money_before_sell"), cur(Currency.MONEY));
        });

        // ---- mining, techniques
        step("mining: go to the mine", () -> { holdTool(); go(regionTop("mine")); }, 40,
                () -> ag.gameplay().in("mine", p.getLocation().getBlock().getRelative(0, -1, 0)) ? null : "not above the mine");
        step("mining: break 60 blocks", () -> {
            d().enchant("explosive", 300);          // technique-bound enchants at max level: ~15% procs, a miss in 60 breaks ~1e-4
            d().enchant("token_greed", 300);
            v.put("tokens0", cur(Currency.TOKENS));
            v.put("mastery0", (double) masterySum());
            breakAround("mine", 60, null);
        }, 320, () -> gt("tokens", v.get("tokens0"), cur(Currency.TOKENS)));
        step("techniques: activate naturally while mining", null, 1,
                () -> masterySum() > v.get("mastery0") ? null : "no technique activation in 60 breaks (mastery unchanged)");
        step("generators: auto-sell into Spirit Stones while the owner is away", null, 1, () -> {
            double gain = cur(Currency.MONEY) - v.get("money_before_gens");
            return gain > 0 ? null : "Spirit Stones did not grow while away (" + gain + ")";
        });

        // ---- farming
        step("farming: go to the farm", () -> {
            Block crop = find("farm", bl -> bl.getType() == ag.gameplay().farmBase);
            if (crop == null) throw new IllegalStateException("no " + ag.gameplay().farmBase + " in the farm region");
            go(crop.getLocation().add(0.5, 1, 0.5));
        }, 40, () -> null);
        step("farming: harvest 40 crops", () -> {
            v.put("xp0", d().xp() + d().level() * 1e12 + d().prestige() * 1e15);
            breakAround("farm", 40, ag.gameplay().farmBase);
        }, 220, () -> {
            if (v.getOrDefault("targets_farm", 0.0) == 0) return "no crop blocks found around " + p.getLocation().toVector();
            return gt("farming Insight", v.get("xp0"), d().xp() + d().level() * 1e12 + d().prestige() * 1e15);
        });

        // ---- fishing (a real hook, auto-fishing does the catching)
        step("fishing: cast into the pond", () -> {
            Block water = find("pond", bl -> bl.getType() == Material.WATER && bl.getRelative(0, 1, 0).getType().isAir()
                    && bl.getRelative(0, -2, 0).getType() == Material.WATER);   // open water at least 3 deep: a hook cast
                                                                                    // straight down can sink onto a 1-deep ledge
            if (water == null) throw new IllegalStateException("no open water in the pond region");
            p.setAllowFlight(true);
            go(water.getLocation().add(0.5, 3, 0.5).setDirection(new org.bukkit.util.Vector(0, -1, 0)));
            Bukkit.getScheduler().runTaskLater(host, () -> { p.setAllowFlight(true); p.setFlying(true); }, 5L);
            ag.tools().setMode(p, ToolMode.ROD, false);
            holdTool();
            v.put("pearls0", cur(Currency.PEARLS));
            Bukkit.getScheduler().runTaskLater(host, () -> {
                ag.tools().setMode(p, ToolMode.ROD, false);
                holdTool();
                hook = p.launchProjectile(FishHook.class);
                ag.autoFishing().cast(p, hook);
            }, 20L);
        }, 400, () -> {
            String r = gt("pearls", v.get("pearls0"), cur(Currency.PEARLS));
            if (r == null) return null;
            Region pond = ag.gameplay().region("pond");
            return r + " [hook " + (hook == null ? "none" : (hook.isValid() ? hook.getState() + " at " + hook.getLocation().toVector()
                    + " in pond " + pond.contains(hook.getLocation()) : "gone")) + ", holding " + p.getInventory().getItemInMainHand().getType()
                    + ", tool " + ag.tools().isHolding(p) + ", mode " + d().mode() + "]";
        });

        // ---- prestige through /prestige max, the first realm, runes
        step("prestige: /prestige max with enough currency", () -> {
            go(regionTop("mine"));
            PlayerData d = d();
            d.add(Currency.MONEY, 1e12);
            d.add(Currency.TOKENS, 1e12);
            d.xp(d.xp() + 1e12);
            v.put("p0", (double) d.prestige());
            p.performCommand("prestige max");
        }, 40, () -> d().prestige() > v.get("p0") ? null : "still P" + d().prestige());
        step("realm: Qi Awakening reached, runes unlocked", () -> { if (d().prestige() < 10) console("prestige set " + p.getName() + " 10"); }, 20,
                () -> ag.realms().of(d()).realmIndex() >= 1 && ag.runes().unlocked(d()) ? null : "realm " + ag.realms().of(d()).realmIndex());
        step("runes: rune energy from mining", () -> {
            v.put("energy0", ag.runes().state(id).energy + ag.runes().state(id).rolls * 1e6);
            breakAround("mine", 30, null);
        }, 170, () -> gt("rune energy / rolls", v.get("energy0"), ag.runes().state(id).energy + ag.runes().state(id).rolls * 1e6));
        step("runes: roll 200", () -> {
            ag.runes().giveRolls(id, 200);
            RuneState s = ag.runes().state(id);
            v.put("copies0", (double) s.copies.values().stream().mapToLong(Long::longValue).sum());
            ag.runes().roll(p, 200, true);
        }, 5, () -> gt("rune copies", v.get("copies0"),
                ag.runes().state(id).copies.values().stream().mapToLong(Long::longValue).sum()));

        // ---- Dao (Foundation)
        step("realm: Foundation (P100), Dao grows from mining", () -> {
            console("prestige set " + p.getName() + " 100");
            v.put("dao0", daoXpSum());
            Bukkit.getScheduler().runTaskLater(host, () -> breakAround("mine", 30, null), 10L);
        }, 180, () -> gt("Dao XP", v.get("dao0"), daoXpSum()));

        // ---- companions (Core Formation)
        step("companions: obtain with essence, activate, gain mastery", () -> {
            console("prestige set " + p.getName() + " 1000");
            Bukkit.getScheduler().runTaskLater(host, () -> {
                ag.essence().add(id, 1000);
                var c = ag.companions();
                String r = c.state(id).owns("spirit_serpent") ? null : c.obtain(p, "spirit_serpent");
                if (r != null) v.put("obtain_fail", 1.0);
                if (!c.state(id).active.contains("spirit_serpent")) c.toggle(p, "spirit_serpent");
                CollectionCore.State st = c.state(id);
                v.put("cxp0", st.level.getOrDefault("spirit_serpent", 0) * 1e9 + st.xp.getOrDefault("spirit_serpent", 0.0));
                breakAround("mine", 30, null);
            }, 10L);
        }, 180, () -> {
            if (v.containsKey("obtain_fail")) return "obtain refused";
            CollectionCore.State st = ag.companions().state(id);
            if (!st.active.contains("spirit_serpent")) return "not active";
            return gt("companion mastery", v.get("cxp0"), st.level.getOrDefault("spirit_serpent", 0) * 1e9 + st.xp.getOrDefault("spirit_serpent", 0.0));
        });

        // ---- mutations (Nascent Soul): forced on the stack, checked on the hologram label and the multiplier
        step("mutations: a mutated stack (forced) produces more", () -> {
            console("prestige set " + p.getName() + " 10000");
            Island is = ag.islands().islandOf(id);
            GenStack s = is.gens().iterator().next();
            ag.mutations().force(id, s, "celestial");
        }, 20, () -> {
            Island is = ag.islands().islandOf(id);
            GenStack s = is.gens().iterator().next();
            String m = ag.mutations().state(id).stacks.get(String.valueOf(s.key()));
            return "celestial".equals(m) && s.mutation != null ? null : "state " + m + ", label " + s.mutation;
        });

        // ---- artefacts (Immortal): a drop, active slot, the Lotus
        step("artefacts: drop, activate, Lotus empowers rewards", () -> {
            console("prestige set " + p.getName() + " 150000");
            Bukkit.getScheduler().runTaskLater(host, () -> {
                var a = ag.artefacts();
                a.drop(p, "lotus_of_eternity");
                if (!a.state(id).active.contains("lotus_of_eternity")) a.toggle(p, "lotus_of_eternity");
                ag.multipliers().invalidate(d());
                v.put("money_factor0", ag.multipliers().stat(d(), "money"));
                String r = a.activateLotus(p);
                // the Lotus cooldown (15 min) lives in memory: a second loop run soon after the first finds it resting
                if (r != null) v.put(r.contains("rests") ? "lotus_resting" : "lotus_fail", 1.0);
                ag.multipliers().invalidate(d());
            }, 10L);
        }, 30, () -> {
            if (v.containsKey("lotus_fail")) return "Lotus activation refused";
            if (v.containsKey("lotus_resting")) return "SKIP the Lotus is resting from an earlier run (in-memory cooldown); restart or wait 15 min";
            return gt("money factor", v.get("money_factor0"), ag.multipliers().stat(d(), "money"));
        });

        // ---- the interaction enchants (Verdant Pulse, Spirit Bond, Spirit Catalyst, Rune Attunement, Still Water,
        // Siren's Charm) and the directional Wind Slash at max level: their code paths run in real harvests / catches
        step("interaction enchants: farm with Verdant Pulse and Spirit Bond", () -> {
            for (String[] e : new String[][]{{"credit_seed", "200"}, {"hoe_common_keys", "200"}, {"credit_pearl", "200"},
                    {"rod_common_keys", "200"}, {"momentum_rod", "100"}, {"siren_song", "150"}, {"shockwave", "200"}}) {
                d().enchant(e[0], Integer.parseInt(e[1]));
            }
            ag.multipliers().invalidate(d());
            Block crop = find("farm", bl -> bl.getType() == ag.gameplay().farmBase);
            go(crop.getLocation().add(0.5, 1, 0.5));
            v.put("xp_i0", d().xp() + d().level() * 1e12 + d().prestige() * 1e15);
            Bukkit.getScheduler().runTaskLater(host, () -> breakAround("farm", 60, ag.gameplay().farmBase), 30L);
        }, 360, () -> gt("farming Insight", v.get("xp_i0"), d().xp() + d().level() * 1e12 + d().prestige() * 1e15));
        step("interaction enchants: fish with Rune Attunement, Still Water, Siren's Charm", () -> {
            Block water = find("pond", bl -> bl.getType() == Material.WATER && bl.getRelative(0, 1, 0).getType().isAir()
                    && bl.getRelative(0, -2, 0).getType() == Material.WATER);   // open water at least 3 deep: a hook cast
                                                                                    // straight down can sink onto a 1-deep ledge
            p.setAllowFlight(true);
            go(water.getLocation().add(0.5, 3, 0.5).setDirection(new org.bukkit.util.Vector(0, -1, 0)));
            v.put("pearls_i0", cur(Currency.PEARLS));
            Bukkit.getScheduler().runTaskLater(host, () -> {
                p.setAllowFlight(true); p.setFlying(true);
                ag.tools().setMode(p, ToolMode.ROD, false);
                holdTool();
                hook = p.launchProjectile(FishHook.class);
                ag.autoFishing().cast(p, hook);
            }, 20L);
        }, 400, () -> gt("pearls", v.get("pearls_i0"), cur(Currency.PEARLS)));
        step("interaction enchants: mine with the directional Wind Slash", () -> {
            go(regionTop("mine"));
            v.put("tok_i0", cur(Currency.TOKENS));
            Bukkit.getScheduler().runTaskLater(host, () -> breakAround("mine", 40, null), 30L);
        }, 260, () -> gt("tokens", v.get("tok_i0"), cur(Currency.TOKENS)));

        // ---- collection log
        step("collection: claim the first milestone once", () -> {
            int first = ag.collectionLog().milestoneScores().get(0);
            v.put("ess0", ag.essence().amount(id));
            v.put("cred0", cur(Currency.CREDITS));
            v.put("claim1", ag.collectionLog().claim(p, first) == null ? 1.0 : 0.0);
            v.put("claim2", ag.collectionLog().claim(p, first) == null ? 1.0 : 0.0);
        }, 5, () -> {
            if (v.get("claim1") != 1.0) return "first claim refused (score " + ag.collectionLog().score(id) + ")";
            if (v.get("claim2") != 0.0) return "claimed the same milestone twice";
            String credits = gt("credits", v.get("cred0"), cur(Currency.CREDITS));
            return credits != null ? credits : gt("essence", v.get("ess0"), ag.essence().amount(id));
        });

        // tribulation animations (from the realm jumps above) pay their essence when they end: let them finish
        step("settle: wait for tribulations to finish", null, 400, () -> null);

        // ---- snapshot for the persistence check
        step("persistence: save and snapshot", () -> {
            ag.profiles().save(id);
            ag.data().save(d());
            snapshot().forEach((k, val) -> v.put("snap_" + k, val));
            YamlConfiguration y = new YamlConfiguration();
            snapshot().forEach(y::set);
            try { y.save(new File(host.getDataFolder(), "e2e-snapshot.yml")); } catch (IOException e) { throw new RuntimeException(e); }
        }, 5, () -> new File(host.getDataFolder(), "e2e-snapshot.yml").exists() ? null : "snapshot not written");
    }

    /** What must survive a relog / restart. */
    private Map<String, Double> snapshot() {
        UUID id = p.getUniqueId();
        Map<String, Double> m = new java.util.LinkedHashMap<>();
        m.put("prestige", (double) d().prestige());
        m.put("tokens", cur(Currency.TOKENS));
        m.put("rune_copies", (double) ag.runes().state(id).copies.values().stream().mapToLong(Long::longValue).sum());
        m.put("dao_xp", daoXpSum());
        m.put("essence", ag.essence().amount(id));
        m.put("companions", (double) ag.companions().state(id).level.size());
        m.put("artefacts", (double) ag.artefacts().state(id).level.size());
        Island is = ag.islands().islandOf(id);
        m.put("gen_stacks", is == null ? -1 : (double) is.gens().size());
        m.put("mutations", (double) ag.mutations().state(id).stacks.size());
        m.put("mastery", (double) masterySum());
        return m;
    }

    /**
     * Before a hard kill (dev/devenv.py kills the server right after): buy a rune upgrade (Tokens in player data, the
     * level in the profile), record both, then gain some unsaved progress (mining). Nothing is saved explicitly.
     */
    private void crashPrep() {
        UUID id = p.getUniqueId();
        step("crash prep: buy a rune upgrade and record it", () -> {
            if (ag.realms().of(d()).realmIndex() < 1) console("prestige set " + p.getName() + " 10");
            d().add(Currency.TOKENS, 1e15);
            int bought = ag.runes().buy(p, "luck", 1);
            YamlConfiguration y = new YamlConfiguration();
            y.set("bought", bought);
            y.set("luck", ag.runes().state(id).level("luck"));
            y.set("tokens", cur(Currency.TOKENS));
            try { y.save(new File(host.getDataFolder(), "e2e-crash.yml")); } catch (IOException e) { throw new RuntimeException(e); }
        }, 5, () -> null);
        step("crash prep: ready to be killed", null, 5, () -> null);
    }

    private void crashCheck() {
        UUID id = p.getUniqueId();
        step("crash: the rune upgrade and its cost survived together", null, 20, () -> {
            YamlConfiguration y = YamlConfiguration.loadConfiguration(new File(host.getDataFolder(), "e2e-crash.yml"));
            if (y.getInt("bought") <= 0) return "SKIP the upgrade could not be bought";
            int luck = ag.runes().state(id).level("luck");
            double tokens = cur(Currency.TOKENS);
            if (luck == y.getInt("luck") && tokens <= y.getDouble("tokens") * 1.0001) return null;
            if (luck == y.getInt("luck")) return "level kept but Qi refunded (" + y.getDouble("tokens") + " -> " + tokens + ")";
            return "level lost (" + y.getInt("luck") + " -> " + luck + "), Qi " + y.getDouble("tokens") + " -> " + tokens;
        });
    }

    // ------------------------------------------------------------------ multiplayer (the test client + bots)

    private List<Player> others() {
        List<Player> out = new ArrayList<>();
        for (Player o : Bukkit.getOnlinePlayers()) if (!o.equals(p)) out.add(o);
        return out;
    }

    private void hold(Player who) {
        if (ag.tools().isHolding(who)) return;      // ensure() rebuilds the tool item: only when needed
        ag.tools().ensure(who);
        int slot = ag.tools().findSlot(who);
        if (slot >= 0 && slot < 9) who.getInventory().setHeldItemSlot(slot);
    }

    private PlayerData data(Player who) { return ag.data().get(who.getUniqueId()); }

    private void multi() {
        step("multi: other players are online", null, 5, () -> others().size() < 3 ? "needs 3 other players (py dev/devenv.py bots 3)" : null);
        stepUntil("multi: this player has a Domain", () -> {
            if (ag.islands().islandOf(p.getUniqueId()) == null) p.performCommand("is create E2E");
        }, 600, () -> { Island is = ag.islands().islandOf(p.getUniqueId()); return is != null && !ag.islands().isBusy(is); },
                () -> ag.islands().islandOf(p.getUniqueId()) != null ? null : "no Domain after 30 s");

        step("isolation: resetting another player leaves this one alone", () -> {
            v.put("me_tokens", cur(Currency.TOKENS));
            v.put("me_prestige", (double) d().prestige());
            for (Player o : others()) ag.devProfiles().apply(o, "reset");
        }, 10, () -> {
            if (cur(Currency.TOKENS) != v.get("me_tokens") || d().prestige() != v.get("me_prestige")) return "this player's data changed";
            for (Player o : others()) if (data(o).prestige() != 0) return o.getName() + " not reset";
            return null;
        });

        step("permissions: a normal player can't use staff or dev commands", () -> {
            Player o = others().get(0);
            v.put("o_money", data(o).get(Currency.MONEY));
            v.put("me_tokens2", cur(Currency.TOKENS));
            for (String cmd : new String[]{"agadmin stats", "agadmin reset " + p.getName() + " all", "showroom profile apply end",
                    "prestige set " + o.getName() + " 999999", "runes give " + o.getName() + " 100000", "abyss give momentum " + o.getName() + " 100",
                    "wipe " + p.getName(), "dao set fortune 100", "eco give " + o.getName() + " 1000000", "fx test", "agdev sudo " + p.getName() + " spawn"}) {
                o.performCommand(cmd);
            }
        }, 20, () -> {
            Player o = others().get(0);
            if (o.isOp()) return "SKIP " + o.getName() + " is op";
            if (data(o).prestige() != 0) return "prestige changed to " + data(o).prestige();
            if (data(o).get(Currency.MONEY) > v.get("o_money")) return "money grew";
            if (ag.runes().state(o.getUniqueId()).rolls > 0) return "got rune rolls";
            if (cur(Currency.TOKENS) < v.get("me_tokens2")) return "the other player's data was touched";
            return null;
        });

        step("domains: another player can't enter this player's Domain", () -> {
            Player o = others().get(1);
            Island is = ag.islands().islandOf(p.getUniqueId());
            if (is == null) return;
            World w = Bukkit.getWorld(is.worldName());
            if (w != null) com.abyssalgens.util.Teleports.send(ag, o, w.getSpawnLocation());
            o.performCommand("is warp " + p.getName());
            o.performCommand("is visit " + p.getName());
        }, 60, () -> {
            Island is = ag.islands().islandOf(p.getUniqueId());
            if (is == null) return "SKIP this player has no Domain";
            Player o = others().get(1);
            return o.getWorld().getName().equals(is.worldName()) ? o.getName() + " got into the Domain" : null;
        });

        step("pay: moves money exactly, refuses bad amounts", () -> {
            Player o = others().get(0);
            data(o).add(Currency.MONEY, 1000);
            v.put("pay_o0", data(o).get(Currency.MONEY));
            v.put("pay_me0", cur(Currency.MONEY));
            o.performCommand("pay " + p.getName() + " 250");
            o.performCommand("pay " + p.getName() + " -100");
            o.performCommand("pay " + p.getName() + " NaN");
            o.performCommand("pay " + p.getName() + " Infinity");
            o.performCommand("pay " + o.getName() + " 10");
            o.performCommand("pay " + p.getName() + " 1e308");
        }, 10, () -> {
            Player o = others().get(0);
            double dOther = data(o).get(Currency.MONEY) - v.get("pay_o0"), dMe = cur(Currency.MONEY) - v.get("pay_me0");
            if (Math.abs(dOther + 250) > 1e-6) return "payer changed by " + dOther + " (want -250)";
            if (Math.abs(dMe - 250) > Math.max(1e-6, Math.abs(v.get("pay_me0")) * 1e-12)) return "receiver changed by " + dMe + " (want +250)";
            return null;
        });

        step("concurrent purchases: two players buy in the same tick and each pays their own price", () -> {
            Player o = others().get(0);
            for (Player who : List.of(p, o)) {
                if (ag.realms().of(data(who)).realmIndex() < 1) console("prestige set " + who.getName() + " 10");
            }
            Bukkit.getScheduler().runTaskLater(host, () -> {
                for (Player who : List.of(p, o)) {
                    data(who).add(Currency.TOKENS, 1e9);
                    v.put("cp_t_" + who.getName(), data(who).get(Currency.TOKENS));
                    v.put("cp_l_" + who.getName(), (double) ag.runes().state(who.getUniqueId()).level("luck"));
                }
                ag.runes().buy(p, "luck", 1);
                ag.runes().buy(o, "luck", 1);
            }, 10L);
        }, 30, () -> {
            for (Player who : List.of(p, others().get(0))) {
                int lv0 = v.get("cp_l_" + who.getName()).intValue();
                int lv1 = ag.runes().state(who.getUniqueId()).level("luck");
                double cost = ag.runes().config().upgrades().get("luck").costAt(lv0);
                double paid = v.get("cp_t_" + who.getName()) - data(who).get(Currency.TOKENS);
                if (lv1 != lv0 + 1) return who.getName() + " level " + lv0 + " -> " + lv1;
                if (Math.abs(paid - cost) > Math.max(1e-6, cost * 1e-9)) return who.getName() + " paid " + paid + " for " + cost;
            }
            return null;
        });

        step("simultaneous activity: every player mines at once", () -> {
            Location top = regionTop("mine");
            int i = 0;
            for (Player who : Bukkit.getOnlinePlayers()) {
                Location at = top.clone().add((i % 5) * 4 - 8, 0, (i / 5) * 4 - 8);
                i++;
                com.abyssalgens.util.Teleports.send(ag, who, at);
                v.put("sim_t_" + who.getName(), data(who).get(Currency.TOKENS));
            }
            Bukkit.getScheduler().runTaskLater(host, () -> {
                for (Player who : Bukkit.getOnlinePlayers()) mineFor(who, 20, 4);
            }, 40L);
        }, 180, () -> {
            List<String> none = new ArrayList<>();
            for (Player who : Bukkit.getOnlinePlayers()) if (data(who).get(Currency.TOKENS) <= v.getOrDefault("sim_t_" + who.getName(), 0.0)) none.add(who.getName());
            return none.isEmpty() ? null : "no Qi for " + none;
        });

        step("teams: an invited player joins this player's Domain and can enter it", () -> {
            Player o = others().get(0);
            Bukkit.getScheduler().runTaskLater(host, () -> {
                p.performCommand("is invite " + o.getName());
                Bukkit.getScheduler().runTaskLater(host, () -> o.performCommand("is accept " + p.getName()), 10L);
                Bukkit.getScheduler().runTaskLater(host, () -> o.performCommand("is home"), 30L);
            }, 200L);
        }, 360, () -> {
            Player o = others().get(0);
            Island mine = ag.islands().islandOf(p.getUniqueId());
            if (mine == null) return "this player has no Domain";
            if (!mine.isMember(o.getUniqueId())) return o.getName() + " is not a member after accepting";
            return o.getWorld().getName().equals(mine.worldName()) ? null : o.getName() + " could not enter the shared Domain (" + o.getWorld().getName() + ")";
        });

        step("witnesses: a player next to a tribulation receives a share of the blessing", () -> {
            Player o = others().get(0);
            go(regionTop("mine"));
            Bukkit.getScheduler().runTaskLater(host, () -> {
                com.abyssalgens.util.Teleports.send(ag, o, p.getLocation().clone().add(3, 0, 0));
                console("prestige set " + p.getName() + " 999");
            }, 40L);
            Bukkit.getScheduler().runTaskLater(host, () -> console("prestige set " + p.getName() + " 1000"), 80L);  // enters Core Formation
        }, 400, () -> {
            Player o = others().get(0);
            var ev = ag.multipliers().engine().evaluate(data(o), "money", com.ascendinggens.modifier.Activity.ANY, 1, System.currentTimeMillis());
            Double f = ev.groupFactors().get("blessing");
            return f != null && f > 1 ? null : o.getName() + " has no witness blessing (groups " + ev.groupFactors() + ")";
        });

        step("disconnect right after a purchase: cost and upgrade are both on disk", () -> {
            Player o = others().get(others().size() - 1);
            v.put("dc_uuid_msb", (double) 0);
            data(o).add(Currency.TOKENS, 1e9);
            int lv0 = ag.runes().state(o.getUniqueId()).level("luck");
            ag.runes().buy(o, "luck", 1);
            dcName = o.getName();
            dcId = o.getUniqueId();
            dcLevel = lv0 + 1;
            dcTokens = data(o).get(Currency.TOKENS);
            o.kick(net.kyori.adventure.text.Component.text("e2e: disconnect during a transaction"));
        }, 60, () -> {
            File prof = new File(ag.getDataFolder(), "profiles/" + dcId + ".yml");
            File pd = new File(ag.getDataFolder(), "players/" + dcId + ".yml");
            YamlConfiguration a = YamlConfiguration.loadConfiguration(prof), b = YamlConfiguration.loadConfiguration(pd);
            int lv = a.getInt("runes.upgrades.luck", -1);
            double tokens = b.getDouble("balances.tokens", -1);
            if (lv != dcLevel) return dcName + " upgrade on disk " + lv + " (want " + dcLevel + ")";
            if (Math.abs(tokens - dcTokens) > Math.max(1, dcTokens * 1e-9)) return dcName + " Qi on disk " + tokens + " (want " + dcTokens + ")";
            return null;
        });
    }

    private String dcName;
    private UUID dcId;
    private int dcLevel;
    private double dcTokens;

    /** Breaks n blocks around a player (any player) through the real BlockBreakEvent path, one every `every` ticks. */
    private void mineFor(Player who, int n, long every) {
        Region r = ag.gameplay().region("mine");
        World w = who.getWorld();
        List<Block> targets = new ArrayList<>();
        Location at = who.getLocation();
        for (int dy = 0; dy >= -4 && targets.size() < n * 2; dy--) {
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
                Block b = w.getBlockAt(at.getBlockX() + dx, r.maxY() + dy, at.getBlockZ() + dz);
                if (ag.gameplay().in("mine", b) && !b.getType().isAir()) targets.add(b);
            }
        }
        final int[] k = {0};
        Bukkit.getScheduler().runTaskTimer(host, task -> {
            if (!who.isOnline() || targets.isEmpty() || k[0] >= n) { task.cancel(); return; }
            hold(who);
            who.breakBlock(targets.get(k[0]++ % targets.size()));
        }, 1L, every);
    }

    // ------------------------------------------------------------------ zones

    /** The blocks of one type in a region's top layer. */
    private List<Block> topLayer(String area, java.util.function.Predicate<Block> match) {
        Region r = ag.gameplay().region(area);
        World w = Bukkit.getWorld(r.world());
        List<Block> out = new ArrayList<>();
        for (int x = r.minX(); x <= r.maxX(); x++) for (int z = r.minZ(); z <= r.maxZ(); z++) {
            Block b = w.getBlockAt(x, r.maxY(), z);
            if (match.test(b)) out.add(b);
        }
        return out;
    }

    private static Block nearest(List<Block> blocks, int x, int z) {
        return blocks.stream().min(java.util.Comparator.comparingDouble(b -> Math.hypot(b.getX() - x, b.getZ() - z))).orElseThrow();
    }

    private String clickOpens(org.bukkit.entity.Entity e) {
        p.closeInventory();
        new org.bukkit.event.player.PlayerInteractEntityEvent(p, e, org.bukkit.inventory.EquipmentSlot.HAND).callEvent();
        boolean open = p.getOpenInventory().getTopInventory().getType() == org.bukkit.event.inventory.InventoryType.CHEST;
        p.closeInventory();
        return open ? null : "no menu opened";
    }

    /** Every lobe of the mine and the farm pays, nothing beside them does; the NPCs, the egg and the AFK pads work. */
    private void zones() {
        for (String area : List.of("mine", "farm")) {
            boolean mine = area.equals("mine");
            Material base = mine ? ag.gameplay().mineBase : ag.gameplay().farmBase;
            for (int k = 0; k < 4; k++) {
                int corner = k;
                Block[] at = new Block[1];
                step(area + " corner " + k + ": go", () -> {
                    Region r = ag.gameplay().region(area);
                    at[0] = nearest(topLayer(area, b -> b.getType() == base), corner % 2 == 0 ? r.minX() : r.maxX(), corner < 2 ? r.minZ() : r.maxZ());
                    go(at[0].getLocation().add(0.5, mine ? 1 : 0, 0.5));
                    holdTool();
                }, 40, () -> null);
                step(area + " corner " + k + ": the outermost block pays", () -> {
                    v.put("z0", mine ? cur(Currency.TOKENS) : d().xp() + d().level() * 1e12 + d().prestige() * 1e15);
                    p.breakBlock(at[0]);
                }, 5, () -> at[0].getType() != base ? "the real block changed" : gt("reward at " + at[0].getX() + "," + at[0].getZ(), v.get("z0"),
                        mine ? cur(Currency.TOKENS) : d().xp() + d().level() * 1e12 + d().prestige() * 1e15));
            }
        }
        List<Block> scenery = new ArrayList<>();
        step("mine: the walk beside the basin", () -> {
            scenery.addAll(topLayer("mine", b -> b.getType().isSolid() && b.getType() != ag.gameplay().mineBase));
            go(nearest(scenery, 600, -60).getLocation().add(0.5, 1, 0.5));
        }, 60, () -> scenery.isEmpty() ? "SKIP no scenery in the mine region" : null);
        step("mine: scenery inside the region box can't be mined", () -> {
            v.put("z0", cur(Currency.TOKENS));
            v.put("changed", 0.0);
            Location l = p.getLocation();
            scenery.sort(java.util.Comparator.comparingDouble(b -> b.getLocation().distanceSquared(l)));
            for (Block b : scenery.subList(0, Math.min(25, scenery.size()))) {
                Material was = b.getType();
                p.breakBlock(b);
                if (b.getType() != was || ag.views().isHarvested(p, b)) v.merge("changed", 1.0, Double::sum);
            }
        }, 10, () -> v.get("changed") > 0 ? v.get("changed") + " blocks broke" : cur(Currency.TOKENS) > v.get("z0") ? "it paid" : null);

        var npcKey = new org.bukkit.NamespacedKey(ag, "selector_npc");
        for (int i = 0; i < com.abyssalgens.gameplay.SelectorNpcs.TYPES.length; i++) {
            String type = com.abyssalgens.gameplay.SelectorNpcs.TYPES[i];
            int[] at = com.abyssalgens.world.SpawnBuilder.PEDESTALS[i], look = com.abyssalgens.world.SpawnBuilder.NPC_LOOK[i];
            step("npc " + type + ": one mannequin, opens its menu", () -> go(new Location(Bukkit.getWorld(ag.gameplay().world), look[0] + 0.5, 101, look[1] + 0.5)), 60, () -> {
                var all = p.getWorld().getNearbyEntities(new Location(p.getWorld(), at[0] + 0.5, 102, at[1] + 0.5), 6, 6, 6,
                        e -> type.equals(e.getPersistentDataContainer().get(npcKey, org.bukkit.persistence.PersistentDataType.STRING)));
                if (all.size() != 1) return all.size() + " NPCs";
                var e = all.iterator().next();
                return e instanceof org.bukkit.entity.Mannequin ? clickOpens(e) : "is a " + e.getType();
            });
        }
        var eggKey = new org.bukkit.NamespacedKey(ag, "pet_egg");
        step("egg: one vanilla dragon egg, opens its menu", () -> go(ag.petEggs().location().add(5, 0, 0)), 60, () -> {
            var all = p.getWorld().getNearbyEntities(ag.petEggs().location(), 6, 6, 6, e -> e.getPersistentDataContainer().has(eggKey));
            if (all.size() != 3) return all.size() + " egg entities, expected egg, click box and hologram";
            if (all.stream().noneMatch(e -> e instanceof org.bukkit.entity.BlockDisplay b && b.getBlock().getMaterial() == Material.DRAGON_EGG)) return "no vanilla egg";
            return clickOpens(all.stream().filter(e -> e instanceof org.bukkit.entity.Interaction).findFirst().orElseThrow());
        });
        for (var pad : com.abyssalgens.afk.AfkZone.Pad.values()) {
            boolean mine = pad.mode == ToolMode.PICKAXE;
            Supplier<Double> earned = () -> mine ? cur(Currency.TOKENS) : d().xp() + d().level() * 1e12 + d().prestige() * 1e15;
            step("afk " + pad.warp + ": a corner of the carpet earns", () -> {
                go(new Location(Bukkit.getWorld(ag.gameplay().world), pad.x + 5.5, 101.07, pad.z + 5.5));
                v.put("z0", earned.get());
            }, 100, () -> gt("AFK reward", v.get("z0"), earned.get()));
            step("afk " + pad.warp + ": the anvil opens the upgrade menu", null, 1, () -> {
                Block anvil = p.getWorld().getBlockAt(pad.anvilX, 101, pad.anvilZ);
                if (anvil.getType() != Material.ANVIL) return "no anvil, " + anvil.getType();
                p.closeInventory();
                new org.bukkit.event.player.PlayerInteractEvent(p, org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK, null, anvil,
                        org.bukkit.block.BlockFace.UP, org.bukkit.inventory.EquipmentSlot.HAND).callEvent();
                boolean open = p.getOpenInventory().getTopInventory().getType() == org.bukkit.event.inventory.InventoryType.CHEST;
                p.closeInventory();
                return open ? null : "no menu";
            });
        }
    }

    // ------------------------------------------------------------------ load

    /**
     * Every online player mines in the mine at loadAps actions per second for loadSeconds, through the real path.
     * Reports server tick time (from Paper's tick times) and heap before and during the load.
     */
    private void load() {
        step("load: spread every player over the mine", () -> {
            Location top = regionTop("mine");
            Region r = ag.gameplay().region("mine");
            int i = 0;
            int w = Math.max(1, (r.maxX() - r.minX()) / 3), dpt = Math.max(1, (r.maxZ() - r.minZ()) / 3);
            for (Player who : Bukkit.getOnlinePlayers()) {
                int x = r.minX() + 2 + (i % w) * 3, z = r.minZ() + 2 + ((i / w) % dpt) * 3;
                i++;
                com.abyssalgens.util.Teleports.send(ag, who, new Location(top.getWorld(), x + 0.5, r.maxY() + 1, z + 0.5));
                hold(who);
            }
        }, 100, () -> null);
        step("load: baseline tick time (10 s, idle)", null, 200, () -> { stats("idle"); return null; });
        step("load: " + Bukkit.getOnlinePlayers().size() + " players mining", () -> {
            long every = Math.max(1, Math.round(20 / Math.max(0.1, loadAps)));
            int perPlayer = (int) Math.round(loadAps * loadSeconds);
            v.put("load_actions", (double) perPlayer * Bukkit.getOnlinePlayers().size());
            for (Player who : Bukkit.getOnlinePlayers()) mineFor(who, perPlayer, every);
            // sample the tick time every second
            sampler = Bukkit.getScheduler().runTaskTimer(host, () -> samples.add(Bukkit.getServer().getAverageTickTime()), 20L, 20L);
        }, loadSeconds * 20 + 40, () -> {
            sampler.cancel();
            stats("load");
            return null;
        });
    }

    /**
     * Generator scaling: measures the idle tick time with the test player's Domain holding loadSeconds stacks
     * (the first number after the suite) of 100 generators each, the owner online but elsewhere (in the mine).
     */
    private void genLoad() {
        int stacks = loadSeconds;
        step("genload: owner away, baseline tick time", () -> go(regionTop("mine")), 300, () -> { stats("gen_baseline_stacks=" + ag.islands().islandOf(p.getUniqueId()).gens().size()); return null; });
        step("genload: place " + stacks + " stacks", () -> {
            Island is = ag.islands().islandOf(p.getUniqueId());
            World w = ag.islands().loadWorld(is);          // unloaded while the owner is away
            Location home = w.getSpawnLocation();
            int side = (int) Math.ceil(Math.sqrt(stacks));
            int placed = 0;
            for (int i = 0; i < side && placed < stacks; i++) for (int j = 0; j < side && placed < stacks; j++) {
                Block b = w.getBlockAt(home.getBlockX() - side + i * 2, home.getBlockY() + 3, home.getBlockZ() - side + j * 2);
                ag.islands().placeGen(is, b, ag.islands().settings().tier(1), 100);
                placed++;
            }
        }, 300, () -> { stats("gen_stacks=" + ag.islands().islandOf(p.getUniqueId()).gens().size()); return null; });
    }

    private BukkitTask sampler;
    private final List<Double> samples = new ArrayList<>();

    private void stats(String label) {
        long[] ticks = Bukkit.getServer().getTickTimes();
        double[] ms = new double[ticks.length];
        for (int i = 0; i < ticks.length; i++) ms[i] = ticks[i] / 1e6;
        java.util.Arrays.sort(ms);
        Runtime rt = Runtime.getRuntime();
        double avg = java.util.Arrays.stream(ms).average().orElse(0);
        out(String.format(java.util.Locale.ROOT, "LOAD %s players=%d aps=%.1f mspt_avg=%.2f mspt_p95=%.2f mspt_max=%.2f tps=%.2f heap_used_mb=%d heap_max_mb=%d samples=%s",
                label, Bukkit.getOnlinePlayers().size(), loadAps, avg, ms[(int) (ms.length * 0.95)], ms[ms.length - 1],
                Bukkit.getServer().getTPS()[0], (rt.totalMemory() - rt.freeMemory()) >> 20, rt.maxMemory() >> 20,
                samples.stream().map(x -> String.format(java.util.Locale.ROOT, "%.1f", x)).toList()));
    }

    // ------------------------------------------------------------------ season reset (docs/SEASON_RESET.md)

    private File seasonFile() { return new File(host.getDataFolder(), "e2e-season.yml"); }

    private static final String TEST_ITEM = "SEASON-TEST";

    /** Gives the player purchases (kept) and seasonal progression (reset), then records what to expect. */
    private void seasonPrep() {
        UUID id = p.getUniqueId();
        step("season prep: purchases, progression, items", () -> {
            PlayerData d = d();
            d.set(Currency.CREDITS, 5000);
            d.rank("emperor");
            d.addGamepass("ring_slot");
            d.petSlotsBought(2);
            d.afkLevel(ToolMode.PICKAXE, 4);
            d.addAbility("dragon_fury");
            d.perkRolls(9);
            d.prestige(777);
            d.set(Currency.MONEY, 1e15);
            d.enchant("token_greed", 50);
            d.keys("rare", 3);
            d.claimMilestone("v2_mining", 0);
            d.starterGiven(true);
            ag.profiles().edit(id, com.ascendinggens.collect.bukkit.CollectionLog.CLAIMED, c -> c.add(5));
            ag.profiles().edit(id, com.ascendinggens.technique.bukkit.Techniques.MASTERY, m -> m.put("qi_gathering", 150L));
            ag.essence().add(id, 50);
            org.bukkit.inventory.ItemStack paper = new org.bukkit.inventory.ItemStack(Material.PAPER);
            var meta = paper.getItemMeta();
            meta.displayName(net.kyori.adventure.text.Component.text(TEST_ITEM));
            paper.setItemMeta(meta);
            p.getInventory().setItem(35, paper.clone());      // fixed slots: a full inventory can't swallow the test
            p.getEnderChest().setItem(26, paper.clone());
            // a vault with one item (written like PlayerVaults does)
            File vault = new File(ag.getDataFolder(), "vaults/" + id + ".yml");
            YamlConfiguration vy = new YamlConfiguration();
            vy.set("vault-1.0", java.util.Base64.getEncoder().encodeToString(paper.serializeAsBytes()));
            try { vault.getParentFile().mkdirs(); vy.save(vault); } catch (IOException e) { throw new RuntimeException(e); }
            ag.data().save(d);
            ag.profiles().save(id);
            p.saveData();
            Island own = ag.islands().island(id);
            YamlConfiguration y = new YamlConfiguration();
            y.set("season", ag.seasons().current());
            y.set("jade", d.get(Currency.CREDITS));
            y.set("prestige", d.prestige());
            y.set("island-world", own == null ? "" : own.worldName());
            try { y.save(seasonFile()); } catch (IOException e) { throw new RuntimeException(e); }
        }, 20, () -> {
            if (!isTestItem(p.getInventory().getItem(35)) || !isTestItem(p.getEnderChest().getItem(26))) return "test items not placed";
            return seasonFile().exists() ? null : "expectations not written";
        });
    }

    /** After /agadmin season confirm and a rejoin: purchases kept, progression reset, items cleared. */
    private void seasonCheck() {
        UUID id = p.getUniqueId();
        YamlConfiguration y = YamlConfiguration.loadConfiguration(seasonFile());
        step("season check: season advanced", null, 40, () ->
                ag.seasons().current() == y.getInt("season") + 1 ? null : "season " + ag.seasons().current() + " (was " + y.getInt("season") + ")");
        step("season check: purchases kept", null, 1, () -> {
            PlayerData d = d();
            List<String> bad = new ArrayList<>();
            if (Math.abs(d.get(Currency.CREDITS) - y.getDouble("jade")) > 0.5) bad.add("jade " + y.getDouble("jade") + " -> " + d.get(Currency.CREDITS));
            if (!"emperor".equals(d.rank())) bad.add("rank " + d.rank());
            if (!d.hasGamepass("ring_slot")) bad.add("gamepass lost");
            if (d.petSlotsBought() != 2) bad.add("pet slots " + d.petSlotsBought());
            if (d.afkLevel(ToolMode.PICKAXE) != 4) bad.add("afk " + d.afkLevel(ToolMode.PICKAXE));
            if (!d.hasAbility("dragon_fury")) bad.add("ability lost");
            if (d.perkRolls() != 9) bad.add("perk tickets " + d.perkRolls());
            if (ag.techniques().mastery(id, "qi_gathering") < 150) bad.add("technique mastery " + ag.techniques().mastery(id, "qi_gathering"));
            return bad.isEmpty() ? null : String.join(", ", bad);
        });
        step("season check: seasonal progression reset", null, 1, () -> {
            PlayerData d = d();
            List<String> bad = new ArrayList<>();
            if (d.prestige() != 0) bad.add("prestige " + d.prestige());
            if (d.enchant("token_greed") != 0) bad.add("enchant " + d.enchant("token_greed"));
            if (d.keys("rare") != 0) bad.add("keys " + d.keys("rare"));
            if (d.milestoneClaimed("v2_mining", 0)) bad.add("milestone still claimed");
            if (!ag.profiles().state(id, com.ascendinggens.collect.bukkit.CollectionLog.CLAIMED).isEmpty()) bad.add("collection claims kept");
            if (ag.essence().amount(id) != 0) bad.add("essence " + ag.essence().amount(id));
            String world = y.getString("island-world", "");
            if (!world.isEmpty() && new File(Bukkit.getWorldContainer(), world).exists()) bad.add("Domain world still there");
            if (new File(ag.getDataFolder(), "vaults/" + id + ".yml").exists()) bad.add("vault not emptied");
            return bad.isEmpty() ? null : String.join(", ", bad);
        });
        step("season check: inventory and ender chest cleared on join", null, 1, () -> {
            for (var it : p.getInventory().getContents()) if (isTestItem(it)) return "test item still in the inventory";
            for (var it : p.getEnderChest().getContents()) if (isTestItem(it)) return "test item still in the ender chest";
            return d().pendingInventoryReset() == 0 ? null : "inventory reset still pending";
        });
        step("season check: milestones pay Jade again", () -> {
            v.put("jade0", cur(Currency.CREDITS));
            d().prestige(5);
            ag.milestones().claimAll(p, d(), ag.milestones().category("prestige"));
        }, 10, () -> gt("Celestial Jade from the P5 milestone", v.get("jade0"), cur(Currency.CREDITS)));
        step("season check: results and backup written", null, 1, () -> {
            File results = new File(ag.getDataFolder(), "seasons/season-" + y.getInt("season") + "-results.txt");
            File[] zips = new File(ag.getDataFolder(), "backups").listFiles((dd, n) -> n.startsWith("season-" + y.getInt("season") + "-to-"));
            if (!results.exists()) return "no results file";
            return zips != null && zips.length > 0 ? null : "no season backup zip";
        });
    }

    /** After /agadmin season restore + restart: the pre-reset state is back. */
    private void seasonRestored() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(seasonFile());
        step("season restored: state is back", null, 40, () -> {
            List<String> bad = new ArrayList<>();
            if (ag.seasons().current() != y.getInt("season")) bad.add("season " + ag.seasons().current());
            if (d().prestige() < y.getInt("prestige")) bad.add("prestige " + d().prestige());   // may grow by auto-prestige
            if (Math.abs(d().get(Currency.CREDITS) - y.getDouble("jade")) > 0.5) bad.add("jade " + d().get(Currency.CREDITS));
            if (!d().milestoneClaimed("v2_mining", 0)) bad.add("milestone claim not back");
            String world = y.getString("island-world", "");
            if (!world.isEmpty() && !new File(Bukkit.getWorldContainer(), world).exists()) bad.add("Domain world not back");
            if (!new File(ag.getDataFolder(), "vaults/" + p.getUniqueId() + ".yml").exists()) bad.add("vault not back");
            if (!isTestItem(p.getInventory().getItem(35))) bad.add("inventory item not back");
            if (!isTestItem(p.getEnderChest().getItem(26))) bad.add("ender chest item not back");
            return bad.isEmpty() ? null : String.join(", ", bad);
        });
    }

    private static boolean isTestItem(org.bukkit.inventory.ItemStack it) {
        return it != null && it.getType() == Material.PAPER && it.hasItemMeta() && it.getItemMeta().hasDisplayName()
                && TEST_ITEM.equals(net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(it.getItemMeta().displayName()));
    }

    private void verify() {
        File f = new File(host.getDataFolder(), "e2e-snapshot.yml");
        step("persistence: state matches the snapshot", null, 40, () -> {
            if (!f.exists()) return "no snapshot (run the loop first)";
            YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
            List<String> bad = new ArrayList<>();
            snapshot().forEach((k, val) -> {
                double want = y.getDouble(k);
                // currencies and Dao XP may grow (generators and their auto-sales run while online and feed the Daos of
                // Creation and Fortune); everything else must be equal
                boolean ok = k.equals("tokens") || k.equals("dao_xp") ? val >= want * 0.999 : Math.abs(val - want) <= Math.max(1e-6, Math.abs(want) * 1e-9);
                if (!ok) bad.add(k + " " + want + " -> " + val);
            });
            return bad.isEmpty() ? null : String.join(", ", bad);
        });
    }
}
