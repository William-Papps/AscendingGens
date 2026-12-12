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

    private final AbyssalGens plugin;

    public AdminCommand(AbyssalGens plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (!s.hasPermission("abyssalgens.admin")) { Text.send(plugin, s, "<red>No permission."); return true; }
        if (a.length == 0) {
            Text.send(plugin, s, "<gray>/agadmin inspect <player> | reset <player> <system|all> | restore <player> | stats");
            return true;
        }
        switch (a[0].toLowerCase()) {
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
        File dir = new File(plugin.getDataFolder(), "profiles");
        File f = new File(dir, id + ".yml");
        plugin.profiles().save(id);
        if (!f.exists()) return;
        try {
            File b = new File(dir, "backups/" + id + "-" + System.currentTimeMillis() + ".yml");
            Files.createDirectories(b.getParentFile().toPath());
            Files.copy(f.toPath(), b.toPath());
        } catch (Exception e) {
            plugin.getLogger().warning("Profile backup failed for " + id + ": " + e.getMessage());
        }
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

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        if (a.length == 1) return List.of("inspect", "reset", "restore", "stats");
        if (a.length == 2) return Bukkit.getOnlinePlayers().stream().map(p -> p.getName()).toList();
        if (a.length == 3 && a[0].equalsIgnoreCase("reset")) return SYSTEMS;
        return List.of();
    }
}
