package com.ascendinggens.fx.bukkit;

import com.ascendinggens.fx.Quality;
import com.ascendinggens.profile.ProfileComponent;
import org.bukkit.configuration.ConfigurationSection;

/**
 * One player's animation settings (profile section "fx_prefs", /fx). They only decide what that player is sent:
 * rewards, procs and other players' views never depend on them.
 * <ul>
 *   <li>{@link #own} / {@link #others}: quality for your own techniques and for everybody else's (null = the server
 *   default; {@link #ownOff} / {@link #othersOff} hide them completely);</li>
 *   <li>{@link #reduceFlash}: no full-screen flashes and no flash sprites;</li>
 *   <li>{@link #volume}: 0..1 on every technique sound (0 mutes them);</li>
 *   <li>{@link #ceremony}: your own realm breakthroughs in full, as a short flourish, or not at all;</li>
 *   <li>{@link #enchantsOff} / {@link #enchantOff}: enchant animations switched off in the enchant menu, all of them or
 *   single enchants (your own and other players'). Other effects (breakthroughs ...) are not affected.</li>
 * </ul>
 */
public final class FxPrefs {

    public Quality own, others;
    public boolean ownOff, othersOff, reduceFlash;
    public float volume = 1f;
    public boolean enchantsOff;
    public Ceremony ceremony = Ceremony.FULL;

    /** How much of their own realm breakthroughs a player wants to see. */
    public enum Ceremony { FULL, SHORT, OFF }

    /** Enchant ids whose animation is off. */
    public final java.util.Set<String> enchantOff = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Whether this player wants to see (and hear) this enchant's animation. */
    public boolean animates(String enchantId) {
        return !enchantsOff && !enchantOff.contains(enchantId);
    }

    public static final ProfileComponent<FxPrefs> COMPONENT = new ProfileComponent<>() {
        @Override public String key() { return "fx_prefs"; }

        @Override public FxPrefs fresh() { return new FxPrefs(); }

        @Override public FxPrefs read(ConfigurationSection in) {
            FxPrefs p = new FxPrefs();
            if (in == null) return p;
            p.own = Quality.parse(in.getString("own"), null);
            p.others = Quality.parse(in.getString("others"), null);
            p.ownOff = in.getBoolean("own-off", false);
            p.othersOff = in.getBoolean("others-off", false);
            p.reduceFlash = in.getBoolean("reduce-flash", false);
            p.volume = (float) Math.max(0, Math.min(1, in.getDouble("volume", 1)));
            p.enchantsOff = in.getBoolean("enchants-off", false);
            p.enchantOff.addAll(in.getStringList("enchant-off"));
            for (Ceremony c : Ceremony.values()) if (c.name().equalsIgnoreCase(in.getString("ceremony", ""))) p.ceremony = c;
            return p;
        }

        @Override public void write(FxPrefs s, ConfigurationSection out) {
            if (s.own != null) out.set("own", s.own.name());
            if (s.others != null) out.set("others", s.others.name());
            if (s.ownOff) out.set("own-off", true);
            if (s.othersOff) out.set("others-off", true);
            if (s.reduceFlash) out.set("reduce-flash", true);
            if (s.volume < 0.999f) out.set("volume", (double) s.volume);
            if (s.ceremony != Ceremony.FULL) out.set("ceremony", s.ceremony.name());
            if (s.enchantsOff) out.set("enchants-off", true);
            if (!s.enchantOff.isEmpty()) out.set("enchant-off", s.enchantOff.stream().sorted().toList());
        }
    };
}
