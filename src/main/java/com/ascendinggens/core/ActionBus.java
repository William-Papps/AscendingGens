package com.ascendinggens.core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Logger;

/**
 * Where gameplay events are published to AscendingGens systems. One listener throwing never stops the others or the
 * action itself. Also carries other cross-system events (sales, generator upgrades, rune rolls ...).
 */
public final class ActionBus {

    /** A sale of drops / collector (Dao of Fortune). */
    public record Sale(org.bukkit.entity.Player player, double money) {}

    /** Runes were rolled (Dao of Fate). */
    public record RuneRolls(org.bukkit.entity.Player player, long runes) {}

    /** A generator was bought, upgraded or placed (Dao of Creation, mutations). */
    public record GeneratorEvent(org.bukkit.entity.Player player, String kind, int tier, long count, org.bukkit.Location where) {}

    private final Logger log;
    private final List<Consumer<GameAction>> actions = new CopyOnWriteArrayList<>();
    private final List<Consumer<Sale>> sales = new CopyOnWriteArrayList<>();
    private final List<Consumer<GeneratorEvent>> generators = new CopyOnWriteArrayList<>();
    private final List<Consumer<RuneRolls>> runeRolls = new CopyOnWriteArrayList<>();

    public ActionBus(Logger log) { this.log = log; }

    public void onAction(Consumer<GameAction> l) { actions.add(l); }
    public void onSale(Consumer<Sale> l) { sales.add(l); }
    public void onGenerator(Consumer<GeneratorEvent> l) { generators.add(l); }
    public void onRuneRolls(Consumer<RuneRolls> l) { runeRolls.add(l); }

    public void publish(GameAction a) { fire(actions, a); }
    public void publish(Sale s) { fire(sales, s); }
    public void publish(GeneratorEvent g) { fire(generators, g); }
    public void publishRunes(org.bukkit.entity.Player p, long runes) { fire(runeRolls, new RuneRolls(p, runes)); }

    private <T> void fire(List<Consumer<T>> ls, T event) {
        for (Consumer<T> l : ls) {
            try {
                l.accept(event);
            } catch (RuntimeException e) {
                log.warning("ActionBus listener failed on " + event.getClass().getSimpleName() + ": " + e);
            }
        }
    }
}
