package com.ascendinggens.devtools.e2e;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;

/**
 * GUI regression crawl: opens every player menu by its command, writes its layout (title and each functional item:
 * slot, material, item model, name), then clicks every functional item once (re-opening the menu first) and writes
 * where the click led (the menu title it opened, or CLOSED). Server warnings and exceptions raised while a menu is open
 * or clicked are recorded against it. Decorative fillers (glass or items without a name) are left out, so a run with
 * glass fillers and one without compare equal.
 *
 * <pre>/agdev menucrawl &lt;player&gt; &lt;name&gt;   -> plugins/AscendingGensDevTools/menucrawl-&lt;name&gt;.txt</pre>
 *
 * Clicks are real InventoryClickEvents on the real open view: purchases and actions happen (dev data only). The player's
 * /toggles are put back at the end (the crawl clicks "mute every notification", which would hide enchant procs).
 */
public final class MenuCrawl {

    static final List<String> ROOTS = List.of("menu", "omnitool", "enchants", "selector", "prestige", "crates",
            "prestigeshop", "level", "multi", "island", "gens", "collector", "pets", "store", "buy", "ranks", "gamepasses",
            "warps", "milestones", "leaderboards", "shop", "toggles", "abilities", "rings", "ringzones", "forge",
            "cosmetics", "case", "ah", "genmenu", "boosterbackpack", "sellwands", "pwarps", "armor", "realm", "runes",
            "dao", "mutations", "ascend", "bloodlines", "companions", "artefacts", "constellations", "techniques",
            "collection", "kit", "pv");

    private final Plugin host;
    private final Player p;
    private final File out;
    private final List<String> lines = new ArrayList<>();
    private final List<String> problems = new ArrayList<>();
    private final Deque<Runnable> queue = new ArrayDeque<>();
    private String context = "";
    private final java.util.Map<com.abyssalgens.data.Toggle, Boolean> toggles = new java.util.EnumMap<>(com.abyssalgens.data.Toggle.class);
    private final Handler catcher = new Handler() {
        @Override public void publish(LogRecord r) {
            if (r.getLevel().intValue() < java.util.logging.Level.WARNING.intValue()) return;
            String msg = r.getMessage() + (r.getThrown() != null ? " " + r.getThrown() : "");
            if (msg.contains("DEV-ONLY")) return;
            synchronized (problems) { problems.add(context + " :: " + msg); }
        }
        @Override public void flush() { }
        @Override public void close() { }
    };

    public MenuCrawl(Plugin host, Player p, String name) {
        this.host = host;
        this.p = p;
        this.out = new File(host.getDataFolder(), "menucrawl-" + name + ".txt");
    }

    private static com.abyssalgens.AbyssalGens plugin() {
        return (com.abyssalgens.AbyssalGens) Bukkit.getPluginManager().getPlugin("AscendingGens");
    }

    public void start() {
        var data = plugin().data().get(p.getUniqueId());
        if (data != null) for (var t : com.abyssalgens.data.Toggle.values()) toggles.put(t, data.on(t));
        Bukkit.getLogger().getParent().addHandler(catcher);
        Bukkit.getLogger().addHandler(catcher);
        for (String root : ROOTS) {
            queue.add(() -> { p.closeInventory(); context = "/" + root; p.performCommand(root); });
            queue.add(() -> {
                Snapshot s = snapshot();
                lines.add("MENU /" + root + " | " + s.title);
                for (String item : s.items) lines.add("  " + item);
                if (s.slots.isEmpty()) return;
                // click each functional slot once, re-opening the root menu before each click
                List<Runnable> clicks = new ArrayList<>();
                for (int slot : s.slots) {
                    clicks.add(() -> { p.closeInventory(); context = "/" + root + " click " + slot; p.performCommand(root); });
                    clicks.add(() -> click(slot));
                    clicks.add(() -> {
                        Snapshot after = snapshot();
                        lines.add("  click " + slot + " -> " + after.title);
                    });
                }
                for (int i = clicks.size() - 1; i >= 0; i--) queue.addFirst(clicks.get(i));
            });
        }
        queue.add(this::finish);
        Bukkit.getScheduler().runTaskTimer(host, task -> {
            if (!p.isOnline()) { lines.add("ABORT player offline"); finish(); task.cancel(); return; }
            Runnable r = queue.poll();
            if (r == null) { task.cancel(); return; }
            try { r.run(); } catch (Throwable t) { problems.add(context + " :: crawler " + t); }
        }, 2L, 3L);
    }

    private record Snapshot(String title, List<String> items, List<Integer> slots) {}

    private Snapshot snapshot() {
        InventoryView view = p.getOpenInventory();
        Inventory top = view.getTopInventory();
        if (top.getType() == InventoryType.CRAFTING) return new Snapshot("CLOSED", List.of(), List.of());
        List<String> items = new ArrayList<>();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < top.getSize(); i++) {
            ItemStack it = top.getItem(i);
            if (it == null || it.getType().isAir()) continue;
            String name = it.hasItemMeta() && it.getItemMeta().hasDisplayName()
                    ? PlainTextComponentSerializer.plainText().serialize(it.getItemMeta().displayName()).strip() : "";
            boolean filler = name.isEmpty() && (it.getType().name().endsWith("GLASS_PANE") || !it.hasItemMeta()
                    || !it.getItemMeta().hasLore());
            if (filler) continue;
            items.add(i + " " + it.getType() + " \"" + name + "\"");
            slots.add(i);
        }
        String title = PlainTextComponentSerializer.plainText().serialize(view.title()).replaceAll("[\\uE000-\\uF8FF]", "").strip();
        return new Snapshot(top.getType() + " " + top.getSize() + " " + title, items, slots);
    }

    private void click(int slot) {
        InventoryView view = p.getOpenInventory();
        if (view.getTopInventory().getType() == InventoryType.CRAFTING) return;
        InventoryClickEvent e = new InventoryClickEvent(view, InventoryType.SlotType.CONTAINER, slot, ClickType.LEFT,
                InventoryAction.PICKUP_ALL);
        Bukkit.getPluginManager().callEvent(e);
        if (!e.isCancelled()) problems.add(context + " :: click was NOT cancelled (item could be taken)");
    }

    private void finish() {
        p.closeInventory();
        var data = plugin().data().get(p.getUniqueId());
        toggles.forEach((t, on) -> {
            if (data != null && data.on(t) != on) com.abyssalgens.menu.ToggleMenu.set(plugin(), p, t, on);
        });
        Bukkit.getLogger().getParent().removeHandler(catcher);
        Bukkit.getLogger().removeHandler(catcher);
        try (PrintWriter w = new PrintWriter(new FileWriter(out, false))) {
            for (String l : lines) w.println(l);
            w.println("PROBLEMS " + problems.size());
            for (String l : problems) w.println("  " + l);
        } catch (IOException ex) { host.getLogger().warning("menucrawl: " + ex); }
        host.getLogger().info("MENUCRAWL DONE " + out.getName() + " menus=" + ROOTS.size() + " problems=" + problems.size());
    }
}
