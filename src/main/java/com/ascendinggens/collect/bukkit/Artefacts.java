package com.ascendinggens.collect.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import com.ascendinggens.collect.CollectionCore;
import com.ascendinggens.modifier.Modifier;
import com.ascendinggens.ui.UiItems;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Divine Artefacts: rare drops with limited active slots (CollectionSystem in drop mode: duplicates refine) plus the
 * Lotus of Eternity's active ability: +bonus to every reward for some seconds, on a cooldown; it never stacks.
 */
public final class Artefacts extends CollectionSystem {

    private static final Set<String> REWARD_STATS = Set.of("money", "tokens", "pearls", "shards", "xp");
    /** player -> {until, cooldown-until} epoch ms */
    private final Map<UUID, long[]> lotus = new ConcurrentHashMap<>();

    public Artefacts(AbyssalGens plugin) {
        super(plugin, "artefacts", "artefacts", "Divine Artefacts", "artefact");
    }

    @Override
    public void start() {
        super.start();
        plugin.multipliers().engine().capGroup("lotus", 5);
        plugin.multipliers().engine().register((data, stat, activity, out) -> {
            if (data == null || !REWARD_STATS.contains(stat)) return;
            long[] l = lotus.get(data.uuid());
            if (l == null || System.currentTimeMillis() > l[0]) return;
            if (!state(data.uuid()).active.contains("lotus_of_eternity")) return;   // unequipped: the bonus ends
            out.accept(Modifier.additive("lotus", "lotus", stat, yaml.getDouble("lotus.bonus", 1.0)));
        });
    }

    /** Activates the Lotus of Eternity. Returns null on success, else the reason. */
    public String activateLotus(Player p) {
        CollectionCore.State st = state(p.getUniqueId());
        if (!st.active.contains("lotus_of_eternity")) return "the Lotus of Eternity must be active";
        long now = System.currentTimeMillis();
        long[] l = lotus.get(p.getUniqueId());
        if (l != null && now < l[1]) return "the Lotus rests for " + ((l[1] - now) / 1000 + 1) + "s";
        int lv = st.level.getOrDefault("lotus_of_eternity", 1);
        long seconds = (long) (yaml.getDouble("lotus.seconds", 60) + yaml.getDouble("lotus.per-level-seconds", 6) * (lv - 1));
        lotus.put(p.getUniqueId(), new long[]{now + seconds * 1000, now + yaml.getLong("lotus.cooldown-seconds", 900) * 1000});
        PlayerData d = plugin.data().get(p.getUniqueId());
        if (d != null) plugin.multipliers().invalidate(d);
        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.4f);
        p.getWorld().spawnParticle(Particle.CHERRY_LEAVES, p.getLocation().add(0, 1.5, 0), 60, 1.5, 1, 1.5, 0);
        p.showTitle(net.kyori.adventure.title.Title.title(Text.parse("<#F6B6CF><bold>Lotus of Eternity"),
                Text.parse("<gray>+" + Format.compact(yaml.getDouble("lotus.bonus", 1.0) * 100) + "% every reward for " + seconds + "s")));
        return null;
    }

    @Override
    protected void extraButtons(Menu m) {
        Player p = m.who();
        CollectionCore.State st = state(p.getUniqueId());
        if (!st.owns("lotus_of_eternity")) return;
        long[] l = lotus.get(p.getUniqueId());
        long now = System.currentTimeMillis();
        String state = l != null && now < l[0] ? "<green>Blooming: " + ((l[0] - now) / 1000) + "s left"
                : l != null && now < l[1] ? "<gray>Resting: " + ((l[1] - now) / 1000) + "s" : "<yellow>Ready: click to bloom";
        m.put(m.at("lotus", 31), UiItems.of("ui.artefacts.lotus", "<#F6B6CF><bold>Activate the Lotus", List.of(state)), e -> {
            String r = activateLotus(p);
            if (r != null) Text.send(plugin, p, "<red>" + capital(r) + ".");
            m.refresh();
        });
    }
}
