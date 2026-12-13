package com.ascendinggens.devtools;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import com.ascendinggens.constellation.ConstellationCore;
import com.ascendinggens.dao.DaoState;
import com.ascendinggens.rune.RuneState;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

/**
 * /agadmin (abyssalgens.admin): AscendingGens staff tools.
 * <ul>
 *   <li>inspect &lt;player&gt;: realm, runes, Daos, essence, collections, constellations, collection score;</li>
 *   <li>reset &lt;player&gt; &lt;runes|dao|bloodlines|companions|artefacts|constellations|mutations|essence|all&gt;:
 *   backs the profile up (profiles/backups/) then clears that system;</li>
 *   <li>restore &lt;player&gt;: restores the last good copy (.yml.bak) of an offline player's profile;</li>
 *   <li>stats: loaded profiles, FX runtime.</li>
 * </ul>
 */
public final class AdminCommand implements TabExecutor {

    private static final List<String> SYSTEMS = List.of("runes", "dao", "bloodlines", "companions", "artefacts", "constellations",
            "mutations", "essence", "technique_mastery", "collection", "all");
    private static final List<String> SUBS = List.of("inspect", "modifiers", "runes", "domain", "economy", "techniques", "perf",
            "validate", "backup", "season", "reset", "restore", "stats");

    private final AbyssalGens plugin;

    public AdminCommand(AbyssalGens plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (!s.hasPermission("abyssalgens.admin")) { Text.send(plugin, s, "<red>No permission."); return true; }
        if (a.length == 0) {
            Text.send(plugin, s, "<gray>/agadmin inspect|modifiers|runes|domain <player> · economy · techniques · perf · validate · backup · season dryrun · reset <player> <system|all> · restore <player>");
            return true;
        }
        audit(s, a);
        switch (a[0].toLowerCase()) {
            case "modifiers" -> modifiers(s, player(a), a.length > 2 ? a[2] : "money");
            case "runes" -> runes(s, player(a));
            case "domain" -> domain(s, player(a));
            case "economy" -> economy(s);
            case "techniques" -> techniques(s);
            case "perf" -> perf(s);
            case "validate" -> validate(s);
            case "backup" -> backupAll(s);
            case "season" -> season(s, a.length > 1 ? a[1] : "");
            case "stats" -> Text.send(plugin, s, "<gray>Online: <white>" + Bukkit.getOnlinePlayers().size() + "<gray> · FX: <white>"
                    + (plugin.fx() == null ? "off" : plugin.fx().stats()));
            case "inspect" -> inspect(s, player(a));
            case "reset" -> {
                if (a.length < 3) { Text.send(plugin, s, "<red>/agadmin reset <player> <system|all>"); return true; }
                OfflinePlayer t = player(a);
                backup(t.getUniqueId());
                var store = plugin.profiles();
                String sys = a[2].toLowerCase();
                if (sys.equals("all")) store.wipe(t.getUniqueId());
                else {
                    switch (sys) {
                        case "runes" -> store.edit(t.getUniqueId(), RuneState.COMPONENT, r -> { r.copies.clear(); r.upgrades.clear(); r.rolls = 0; r.energy = 0; r.totalRolls = 0; r.sincePity = 0; });
                        case "dao" -> store.edit(t.getUniqueId(), DaoState.COMPONENT, d -> { d.level.clear(); d.xp.clear(); });
                        case "constellations" -> store.edit(t.getUniqueId(), ConstellationCore.COMPONENT, x -> x.stars.clear());
                        case "mutations" -> store.edit(t.getUniqueId(), com.ascendinggens.mutation.MutationCore.COMPONENT, m -> { m.stacks.clear(); m.discovered.clear(); m.found.clear(); });
                        case "essence" -> store.edit(t.getUniqueId(), com.ascendinggens.collect.bukkit.Essence.COMPONENT, e -> e.amount = 0);
                        case "bloodlines", "companions", "artefacts" -> {
                            var sysObj = sys.equals("bloodlines") ? plugin.bloodlines() : sys.equals("companions") ? plugin.companions() : plugin.artefacts();
                            var st = sysObj.state(t.getUniqueId());
                            st.level.clear(); st.xp.clear(); st.active.clear();
                            store.markDirty(t.getUniqueId());
                        }
                        case "technique_mastery" -> store.edit(t.getUniqueId(), com.ascendinggens.technique.bukkit.Techniques.MASTERY, java.util.Map::clear);
                        case "collection" -> store.edit(t.getUniqueId(), com.ascendinggens.collect.bukkit.CollectionLog.CLAIMED, java.util.Set::clear);
                        default -> { Text.send(plugin, s, "<red>Unknown system. " + SYSTEMS); return true; }
                    }
                    store.save(t.getUniqueId());
                }
                PlayerData d = plugin.data().get(t.getUniqueId());
                if (d != null) plugin.multipliers().invalidate(d);
                Text.send(plugin, s, "<gray>Reset <white>" + sys + "<gray> for <white>" + a[1] + "<gray> (backup in profiles/backups).");
                if (sys.equals("collection")) Text.send(plugin, s, "<yellow>Note: their collection score is unchanged, so they can claim every reached milestone again (a refund of its essence and rune rolls).");
            }
            case "restore" -> {
                OfflinePlayer t = player(a);
                if (t.isOnline()) { Text.send(plugin, s, "<red>The player must be offline."); return true; }
                File dir = new File(plugin.getDataFolder(), "profiles");
                File bak = new File(dir, t.getUniqueId() + ".yml.bak");
                if (!bak.exists()) { Text.send(plugin, s, "<red>No backup for " + a[1] + "."); return true; }
                try {
                    backup(t.getUniqueId());
                    Files.copy(bak.toPath(), new File(dir, t.getUniqueId() + ".yml").toPath(), StandardCopyOption.REPLACE_EXISTING);
                    plugin.profiles().wipeMemory(t.getUniqueId());
                    Text.send(plugin, s, "<gray>Restored the last good profile of <white>" + a[1] + "<gray>.");
                } catch (Exception e) {
                    Text.send(plugin, s, "<red>Restore failed: " + e.getMessage());
                }
            }
            default -> Text.send(plugin, s, "<red>Unknown subcommand.");
        }
        return true;
    }

    @SuppressWarnings("deprecation")
    private static OfflinePlayer player(String[] a) {
        if (a.length < 2) throw new IllegalArgumentException("player?");
        return Bukkit.getOfflinePlayer(a[1]);
    }

    private void backup(UUID id) {
        plugin.profiles().backup(id);
    }

    private void inspect(CommandSender s, OfflinePlayer t) {
        UUID id = t.getUniqueId();
        PlayerData d = plugin.data().get(id);
        Text.send(plugin, s, "<gold><bold>" + t.getName() + "</bold>" + (d == null ? " <gray>(offline: realm unknown)" : " <gray>· <" + plugin.realms().of(d).realm().color() + ">" + plugin.realms().of(d).label() + " <gray>(P" + Format.full(d.prestige()) + ")"));
        RuneState r = plugin.runes().state(id);
        Text.send(plugin, s, "<gray>Runes: <white>" + r.copies.size() + "<gray> kinds, " + Format.full(r.totalRolls) + " rolls, " + r.rolls + " stored, upgrades " + r.upgrades);
        DaoState dao = plugin.daos().state(id);
        Text.send(plugin, s, "<gray>Dao: <white>" + dao.level);
        Text.send(plugin, s, "<gray>Essence: <white>" + Format.compact(plugin.essence().amount(id)));
        Text.send(plugin, s, "<gray>Bloodlines: <white>" + plugin.bloodlines().state(id).level + " <gray>active " + plugin.bloodlines().state(id).active);
        Text.send(plugin, s, "<gray>Companions: <white>" + plugin.companions().state(id).level + " <gray>active " + plugin.companions().state(id).active);
        Text.send(plugin, s, "<gray>Artefacts: <white>" + plugin.artefacts().state(id).level + " <gray>active " + plugin.artefacts().state(id).active);
        Text.send(plugin, s, "<gray>Constellations: <white>" + plugin.constellations().state(id).stars);
        Text.send(plugin, s, "<gray>Mutations: <white>" + plugin.mutations().state(id).discovered + " <gray>on " + plugin.mutations().state(id).stacks.size() + " stacks");
        Text.send(plugin, s, "<gray>Collection score: <white>" + plugin.collectionLog().score(id));
    }

    // ------------------------------------------------------------------ diagnostics

    /** Every /agadmin use goes to plugins/AscendingGens/logs/admin.log (who, when, what). */
    private void audit(CommandSender s, String[] a) {
        try {
            File dir = new File(plugin.getDataFolder(), "logs");
            Files.createDirectories(dir.toPath());
            Files.writeString(new File(dir, "admin.log").toPath(), java.time.LocalDateTime.now() + " " + s.getName() + " /agadmin "
                    + String.join(" ", a) + System.lineSeparator(), java.nio.charset.StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception e) {
            plugin.getLogger().warning("admin.log: " + e.getMessage());
        }
    }

    /** Every modifier on one stat of a player, by source and group, with caps applied (ModifierEngine). */
    private void modifiers(CommandSender s, OfflinePlayer t, String stat) {
        PlayerData d = plugin.data().get(t.getUniqueId());
        if (d == null) { Text.send(plugin, s, "<red>" + t.getName() + " is not loaded (must be online)."); return; }
        var ev = plugin.multipliers().engine().evaluate(d, stat, com.ascendinggens.modifier.Activity.ANY, 1, System.currentTimeMillis());
        Text.send(plugin, s, "<gold>" + t.getName() + " · " + stat + " = <white>x" + Format.compact(ev.value()));
        java.util.Map<String, Double> bySource = new java.util.TreeMap<>();
        for (var m : ev.applied()) bySource.merge(m.source() + " (" + m.op().name().toLowerCase() + (m.group() == null ? "" : ", " + m.group()) + ")", m.value(), Double::sum);
        bySource.forEach((k, v) -> Text.send(plugin, s, "<gray>  " + k + ": <white>" + Format.compact(v)));
        ev.groupFactors().forEach((g, f) -> Text.send(plugin, s, "<dark_gray>  group " + g + " -> x" + Format.compact(f) + " (after its cap)"));
        if (ev.multiplicative() != 1) Text.send(plugin, s, "<dark_gray>  multiplicative x" + Format.compact(ev.multiplicative()));
    }

    private void runes(CommandSender s, OfflinePlayer t) {
        UUID id = t.getUniqueId();
        RuneState r = plugin.runes().state(id);
        PlayerData d = plugin.data().get(id);
        long kinds = r.copies.values().stream().filter(c -> c > 0).count();
        Text.send(plugin, s, "<gold>" + t.getName() + " runes: <white>" + kinds + "<gray> kinds, lifetime rolls <white>" + Format.full(r.totalRolls)
                + "<gray>, stored <white>" + r.rolls + "<gray>, energy <white>" + Format.compact(r.energy) + "<gray>, auto <white>" + r.auto);
        Text.send(plugin, s, "<gray>  upgrades " + r.upgrades + (d == null ? "" : " · luck x" + Format.compact(plugin.runes().luck(d))
                + " · bonuses " + com.ascendinggens.rune.RuneMath.statBonuses(plugin.runes().config(), r).entrySet().stream()
                .map(e -> e.getKey() + " +" + Format.compact(e.getValue() * 100) + "%").toList()));
        var c = plugin.runes().config();
        for (int i = c.rarities().size() - 1; i >= 4; i--) {
            var rar = c.rarities().get(i);
            long n = 0;
            for (var f : c.families()) n += r.copies(f.key(), rar.key());
            if (n > 0) Text.send(plugin, s, "<gray>  " + rar.name() + ": <white>" + Format.full(n));
        }
    }

    private void domain(CommandSender s, OfflinePlayer t) {
        var island = plugin.islands().islandOf(t.getUniqueId());
        if (island == null) { Text.send(plugin, s, "<red>" + t.getName() + " has no Domain."); return; }
        long gens = 0;
        java.util.Map<Integer, Long> tiers = new java.util.TreeMap<>();
        for (var g : island.gens()) { gens += g.amount(); tiers.merge(g.tier(), (long) g.amount(), Long::sum); }
        var ms = plugin.mutations().state(island.owner());
        Text.send(plugin, s, "<gold>" + t.getName() + "'s Domain: <white>" + island.gens().size() + "<gray> stacks, <white>" + Format.full(gens)
                + "<gray> generators, world <white>" + island.worldName() + (plugin.islands().world(island) == null ? " <dark_gray>(unloaded)" : ""));
        Text.send(plugin, s, "<gray>  by tier " + tiers + " · mutated stacks " + ms.stacks + " · discovered " + ms.discovered
                + " · busy " + plugin.islands().isBusy(island));
    }

    /** Online players: prestige spread, realms, currency totals. */
    private void economy(CommandSender s) {
        List<PlayerData> on = new java.util.ArrayList<>();
        for (var p : Bukkit.getOnlinePlayers()) { PlayerData d = plugin.data().get(p.getUniqueId()); if (d != null) on.add(d); }
        if (on.isEmpty()) { Text.send(plugin, s, "<gray>Nobody online."); return; }
        long[] pr = on.stream().mapToLong(PlayerData::prestige).sorted().toArray();
        java.util.Map<String, Integer> realms = new java.util.TreeMap<>();
        double money = 0, tokens = 0;
        for (PlayerData d : on) {
            realms.merge(plugin.realms().of(d).realm().name(), 1, Integer::sum);
            money += d.get(com.abyssalgens.currency.Currency.MONEY);
            tokens += d.get(com.abyssalgens.currency.Currency.TOKENS);
        }
        Text.send(plugin, s, "<gold>Economy (" + on.size() + " online): <gray>prestige min <white>" + Format.full(pr[0]) + "<gray> · median <white>"
                + Format.full(pr[pr.length / 2]) + "<gray> · max <white>" + Format.full(pr[pr.length - 1]));
        Text.send(plugin, s, "<gray>  realms " + realms + " · Spirit Stones held " + Format.compact(money) + " · Qi held " + Format.compact(tokens));
        Text.send(plugin, s, "<dark_gray>  Season pace targets and the simulator: docs/ECONOMY_SIMULATION.md");
    }

    private void techniques(CommandSender s) {
        long mins = Math.max(1, (System.currentTimeMillis() - plugin.techniques().statsSince()) / 60000);
        Text.send(plugin, s, "<gold>Techniques since start (" + mins + " min): <gray>activations / animations played");
        plugin.techniques().stats().forEach((id, v) -> {
            if (v[0] > 0) Text.send(plugin, s, "<gray>  " + id + ": <white>" + Format.full(v[0]) + "<gray> / <white>" + Format.full(v[1])
                    + "<dark_gray> (" + Format.compact(v[0] / (double) mins) + "/min)");
        });
    }

    private void perf(CommandSender s) {
        long[] ticks = Bukkit.getServer().getTickTimes();
        double[] ms = new double[ticks.length];
        for (int i = 0; i < ticks.length; i++) ms[i] = ticks[i] / 1e6;
        java.util.Arrays.sort(ms);
        Runtime rt = Runtime.getRuntime();
        int[] pc = plugin.profiles().counts();
        int loadedDomains = 0;
        long stacks = 0;
        for (var is : plugin.islands().islands()) { if (plugin.islands().world(is) != null) loadedDomains++; stacks += is.gens().size(); }
        Text.send(plugin, s, String.format(java.util.Locale.ROOT, "<gold>Perf: <gray>tick avg <white>%.2f ms<gray> · p95 <white>%.2f<gray> · max <white>%.2f<gray> · TPS <white>%.2f",
                java.util.Arrays.stream(ms).average().orElse(0), ms[(int) (ms.length * 0.95)], ms[ms.length - 1], Bukkit.getServer().getTPS()[0]));
        Text.send(plugin, s, "<gray>  heap " + ((rt.totalMemory() - rt.freeMemory()) >> 20) + " / " + (rt.maxMemory() >> 20) + " MB · players "
                + Bukkit.getOnlinePlayers().size() + " · Domains " + plugin.islands().islands().size() + " (" + loadedDomains + " worlds loaded, "
                + Format.full(stacks) + " stacks) · profiles " + pc[0] + " (" + pc[1] + " unsaved)");
        Text.send(plugin, s, "<gray>  FX " + (plugin.fx() == null ? "off" : plugin.fx().stats()));
    }

    /** Re-parses every AscendingGens config with the plugin's own parsers and checks the numbers that matter. */
    private void validate(CommandSender s) {
        List<String> problems = new java.util.ArrayList<>();
        File dir = plugin.getDataFolder();
        java.util.function.Function<String, org.bukkit.configuration.file.YamlConfiguration> y =
                n -> org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(new File(dir, n));
        try {
            var ladder = com.ascendinggens.realm.RealmConfig.parse(y.apply("realms.yml"));
            var rc = com.ascendinggens.rune.RuneConfig.parse(y.apply("runes.yml"));
            for (var f : rc.families()) if (f.unlockRealm() != null && ladder.indexOf(f.unlockRealm()) < 0) problems.add("runes.yml: family " + f.key() + " unlock realm '" + f.unlockRealm() + "' doesn't exist");
            if (!(rc.groupCap() > 0) || !(rc.familyCap() > 0)) problems.add("runes.yml: caps must be > 0");
            com.ascendinggens.dao.DaoConfig.parse(y.apply("dao.yml"));
            var mc = com.ascendinggens.mutation.MutationCore.Config.parse(y.apply("mutations.yml"));
            if (!(mc.maxChance() > 0 && mc.maxChance() <= 1)) problems.add("mutations.yml: max-chance must be in (0, 1]");
            for (String sys : List.of("bloodlines", "companions", "artefacts")) {
                var cc = com.ascendinggens.collect.CollectionCore.Config.parse(sys, y.apply(sys + ".yml"));
                for (var st : cc.slots()) if (ladder.indexOf(st.realm()) < 0) problems.add(sys + ".yml: slot realm '" + st.realm() + "' doesn't exist");
                if (!(cc.groupCap() > 0)) problems.add(sys + ".yml: group-cap must be > 0");
            }
            com.ascendinggens.constellation.ConstellationCore.Config.parse(y.apply("constellations.yml"));
            for (var r : ladder.realms()) for (String f : r.features()) if (com.ascendinggens.ui.Hub.describe(f) == null && !f.equals("runes"))
                problems.add("realms.yml: feature '" + f + "' has no system");
            var g = y.apply("gameplay.yml");
            for (double pw : g.getDoubleList("prestige.curve.powers")) if (!Double.isFinite(pw) || pw <= 0) problems.add("gameplay.yml: curve power " + pw);
            for (String area : List.of("mine", "farm", "pond")) if (plugin.gameplay().region(area) == null) problems.add("gameplay.yml: region '" + area + "' is not set (build the world: /abyss buildspawn)");
        } catch (Exception e) {
            problems.add("parse error: " + e.getMessage());
        }
        if (problems.isEmpty()) Text.send(plugin, s, "<green>All AscendingGens configs parse and pass the checks.");
        else { Text.send(plugin, s, "<red>" + problems.size() + " problem(s):"); problems.forEach(p -> Text.send(plugin, s, "<gray>  " + p)); }
    }

    /** Zips players/, profiles/, islands/ and the configs to backups/data-<time>.zip (Domain worlds are not included). */
    private void backupAll(CommandSender s) {
        plugin.profiles().saveAll();
        File root = plugin.getDataFolder();
        File out = new File(root, "backups/data-" + java.time.LocalDateTime.now().toString().replace(':', '-') + ".zip");
        try {
            Files.createDirectories(out.getParentFile().toPath());
            int n = 0;
            try (var zip = new java.util.zip.ZipOutputStream(Files.newOutputStream(out.toPath()))) {
                for (String sub : List.of("players", "profiles", "islands")) {
                    File d = new File(root, sub);
                    if (!d.isDirectory()) continue;
                    try (var walk = Files.walk(d.toPath())) {
                        for (var path : (Iterable<java.nio.file.Path>) walk.filter(Files::isRegularFile)::iterator) {
                            if (path.toString().contains("backups")) continue;
                            zip.putNextEntry(new java.util.zip.ZipEntry(root.toPath().relativize(path).toString().replace('\\', '/')));
                            Files.copy(path, zip);
                            zip.closeEntry();
                            n++;
                        }
                    }
                }
                for (File f : root.listFiles((d, name) -> name.endsWith(".yml"))) {
                    zip.putNextEntry(new java.util.zip.ZipEntry(f.getName()));
                    Files.copy(f.toPath(), zip);
                    zip.closeEntry();
                    n++;
                }
            }
            Text.send(plugin, s, "<green>Backed up " + n + " files to <white>" + root.toPath().relativize(out.toPath()) + "<gray> (Domain worlds not included: back up the world folders with the server stopped).");
        } catch (Exception e) {
            Text.send(plugin, s, "<red>Backup failed: " + e.getMessage());
        }
    }

    /**
     * Season reset, DRY RUN ONLY: reports what a reset would touch. Nothing is changed and there is deliberately no
     * "execute": which progression carries over between seasons is an owner decision (docs/OPERATIONS.md).
     */
    private void season(CommandSender s, String mode) {
        if (!mode.equalsIgnoreCase("dryrun")) {
            Text.send(plugin, s, "<red>Only <white>/agadmin season dryrun</white> exists: a season reset needs the owner's decision on what carries over.");
            return;
        }
        File root = plugin.getDataFolder();
        int players = count(new File(root, "players")), profiles = count(new File(root, "profiles"));
        Text.send(plugin, s, "<gold>Season reset (dry run): <gray>nothing was changed.");
        Text.send(plugin, s, "<gray>  would reset " + players + " player data files (prestige, currencies, enchants, tools ...), "
                + profiles + " AscendingGens profiles (runes, Dao, essence, collections, stars, mutations, technique mastery, claims) and "
                + plugin.islands().islands().size() + " Domains (generators, Domain worlds).");
        Text.send(plugin, s, "<gray>  would keep: ranks and Celestial Jade (store purchases), cosmetics. Undecided (owner): carry-over of collections or titles.");
        Text.send(plugin, s, "<gray>  before a real reset: /agadmin backup, stop the server, copy the Domain world folders.");
    }

    private static int count(File dir) {
        File[] f = dir.listFiles((d, n) -> n.endsWith(".yml"));
        return f == null ? 0 : f.length;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        if (a.length == 1) return SUBS.stream().filter(x -> x.startsWith(a[0].toLowerCase())).toList();
        if (a.length == 3 && a[0].equalsIgnoreCase("modifiers")) return List.of("money", "tokens", "pearls", "xp", "shards", "generator_value",
                "proc_chance", "mining", "farming", "fishing", "afk_rewards", "rune_luck", "rune_energy", "mutation_chance", "mirror_chance", "essence_find");
        if (a.length == 2 && a[0].equalsIgnoreCase("season")) return List.of("dryrun");
        if (a.length == 2) return Bukkit.getOnlinePlayers().stream().map(p -> p.getName()).toList();
        if (a.length == 3 && a[0].equalsIgnoreCase("reset")) return SYSTEMS;
        return List.of();
    }
}
