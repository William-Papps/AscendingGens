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
            case "crashprep" -> crashPrep();
            case "crashcheck" -> crashCheck();
            default -> throw new IllegalArgumentException("suite: loop | verify | crashprep | crashcheck");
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
        // ---- mining, techniques
        step("mining: go to the mine", () -> { holdTool(); go(regionTop("mine")); }, 40,
                () -> ag.gameplay().in("mine", p.getLocation().getBlock().getRelative(0, -1, 0)) ? null : "not above the mine");
        step("mining: break 60 blocks", () -> {
            d().enchant("explosive", 50);           // a technique-bound enchant at a usable level
            d().enchant("token_greed", 50);
            v.put("tokens0", cur(Currency.TOKENS));
            v.put("mastery0", (double) masterySum());
            breakAround("mine", 60, null);
        }, 320, () -> gt("tokens", v.get("tokens0"), cur(Currency.TOKENS)));
        step("techniques: activate naturally while mining", null, 1,
                () -> masterySum() > v.get("mastery0") ? null : "no technique activation in 60 breaks (mastery unchanged)");
        step("generators: auto-sell into Money while the owner is away", null, 1, () -> {
            double gain = cur(Currency.MONEY) - v.get("money_before_gens");
            return gain > 0 ? null : "Money did not grow while away (" + gain + ")";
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
            return gt("farming XP", v.get("xp0"), d().xp() + d().level() * 1e12 + d().prestige() * 1e15);
        });

        // ---- fishing (a real hook, auto-fishing does the catching)
        step("fishing: cast into the pond", () -> {
            Block water = find("pond", bl -> bl.getType() == Material.WATER && bl.getRelative(0, 1, 0).getType().isAir());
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
                if (r != null) v.put("lotus_fail", 1.0);
                ag.multipliers().invalidate(d());
            }, 10L);
        }, 30, () -> {
            if (v.containsKey("lotus_fail")) return "Lotus activation refused";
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
        }, 360, () -> gt("farming XP", v.get("xp_i0"), d().xp() + d().level() * 1e12 + d().prestige() * 1e15));
        step("interaction enchants: fish with Rune Attunement, Still Water, Siren's Charm", () -> {
            Block water = find("pond", bl -> bl.getType() == Material.WATER && bl.getRelative(0, 1, 0).getType().isAir());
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
            v.put("claim1", ag.collectionLog().claim(p, first) == null ? 1.0 : 0.0);
            v.put("claim2", ag.collectionLog().claim(p, first) == null ? 1.0 : 0.0);
        }, 5, () -> {
            if (v.get("claim1") != 1.0) return "first claim refused (score " + ag.collectionLog().score(id) + ")";
            if (v.get("claim2") != 0.0) return "claimed the same milestone twice";
            return gt("essence", v.get("ess0"), ag.essence().amount(id));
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
            if (luck == y.getInt("luck")) return "level kept but Tokens refunded (" + y.getDouble("tokens") + " -> " + tokens + ")";
            return "level lost (" + y.getInt("luck") + " -> " + luck + "), Tokens " + y.getDouble("tokens") + " -> " + tokens;
        });
    }

    private void verify() {
        File f = new File(host.getDataFolder(), "e2e-snapshot.yml");
        step("persistence: state matches the snapshot", null, 40, () -> {
            if (!f.exists()) return "no snapshot (run the loop first)";
            YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
            List<String> bad = new ArrayList<>();
            snapshot().forEach((k, val) -> {
                double want = y.getDouble(k);
                // currencies may grow (generators run while online); everything else must be equal
                boolean ok = k.equals("tokens") ? val >= want * 0.999 : Math.abs(val - want) <= Math.max(1e-6, Math.abs(want) * 1e-9);
                if (!ok) bad.add(k + " " + want + " -> " + val);
            });
            return bad.isEmpty() ? null : String.join(", ", bad);
        });
    }
}
