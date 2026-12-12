package com.ascendinggens.realm.bukkit;

import com.abyssalgens.AbyssalGens;
import com.ascendinggens.realm.Realm;
import com.ascendinggens.realm.RealmLadder;
import com.ascendinggens.showroom.Showroom;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Showroom previews for cultivation realms: every breakthrough and the Cultivation menu at any realm and stage. */
public final class RealmShowroom {
    private RealmShowroom() {}

    public static void register(AbyssalGens plugin, Showroom showroom) {
        RealmLadder ladder = plugin.realms().ladder();
        String keys = "<" + String.join("|", ladder.realms().stream().map(Realm::key).toList()) + "|all>";

        showroom.register("realm", "breakthrough", "Play the breakthrough into a realm (all = every realm, 6 s apart)",
                (p, a) -> {
                    RealmLadder l = plugin.realms().ladder();
                    String key = a.length > 0 ? a[0] : "qi_awakening";
                    if (key.equalsIgnoreCase("all")) {
                        for (int i = 0; i < l.size(); i++) {
                            Realm r = l.realm(i);
                            Bukkit.getScheduler().runTaskLater(plugin, () -> preview(plugin, p, r), i * 120L);
                        }
                        return;
                    }
                    int i = l.indexOf(key);
                    if (i < 0) throw new IllegalArgumentException("unknown realm " + key);
                    preview(plugin, p, l.realm(i));
                }, keys);

        showroom.register("interface", "cultivation", "Open the Cultivation menu as if you were in a realm and stage",
                (p, a) -> {
                    RealmLadder l = plugin.realms().ladder();
                    int i = a.length > 0 ? l.indexOf(a[0]) : 0;
                    if (i < 0) throw new IllegalArgumentException("unknown realm " + a[0]);
                    int stage = a.length > 1 ? Math.max(1, Integer.parseInt(a[1])) : 1;
                    long prestige = l.realm(i).endless() ? l.endlessStart(i, stage) : l.stageStarts(i)[Math.min(stage, l.realm(i).stages().size()) - 1];
                    new CultivationMenu(plugin, p, prestige).open();
                }, keys.replace("|all>", ">"), "[stage 1-4]");
    }

    private static void preview(AbyssalGens plugin, Player p, Realm r) {
        if (!p.isOnline()) return;
        RealmLadder l = plugin.realms().ladder();
        // staged 6 blocks in front of the viewer, on the ground, so the whole animation is in view
        org.bukkit.Location ahead = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(6));
        ahead.setY(p.getLocation().getY());
        plugin.realms().breakthrough(p, r, 1, l.at(r.prestige()), false, ahead);
    }
}
