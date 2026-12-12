package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.kit.Kits;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.store.Store;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;

/**
 * /kit: every rank kit with its rewards and where it stands for you (ready, cooldown left, a lower rank, locked).
 * Every kit up to your highest rank can be claimed. The cooldowns tick down while the menu is open.
 */
public final class KitMenu extends Menu {

    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";
    private final int[] slots;
    private BukkitTask ticker;

    public KitMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, rows(plugin.kits().all().size()), Text.parse("<gradient:#00E5FF:#7C4DFF><bold>Rank Kits</bold></gradient>"));
        this.slots = layout(plugin.kits().all().size());
    }

    private static int rows(int kits) {
        return Math.min(6, 3 + Math.max(1, (kits + 6) / 7));
    }

    /** Kits in rows of up to 7 (slots 10-16, 19-25 ...), centred; an even row leaves the middle free. */
    static int[] layout(int n) {
        int[] out = new int[n];
        int done = 0, row = 0;
        while (done < n) {
            int inRow = Math.min(7, n - done);
            int base = 9 * (row + 1) + 1;
            List<Integer> cols = new ArrayList<>();
            if (inRow % 2 == 1) {
                for (int c = 3 - inRow / 2; c <= 3 + inRow / 2; c++) cols.add(c);
            } else {
                for (int c = 3 - inRow / 2; c < 3; c++) cols.add(c);
                for (int c = 4; c <= 3 + inRow / 2; c++) cols.add(c);
            }
            for (int c : cols) out[done++] = base + c;
            row++;
        }
        return out;
    }

    @Override
    public void open() {
        super.open();
        if (ticker != null) ticker.cancel();
        ticker = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!viewer.isOnline() || viewer.getOpenInventory().getTopInventory().getHolder() != this) {
                ticker.cancel();
                return;
            }
            redraw();
        }, 20L, 20L);
    }

    @Override
    protected void draw() {
        Kits kits = plugin.kits();
        Store.Rank best = kits.eligible(viewer);
        List<Kits.Kit> all = kits.all();
        int size = getInventory().getSize();

        set(4, Items.icon(Material.CHEST, "<gradient:#00E5FF:#7C4DFF><bold>Rank Kits</bold></gradient>", List.of(
                LINE,
                "<gray>Your rank: " + (best == null ? "<red>none" : best.styled()),
                "",
                "<gray>Every rank has a kit, and you can",
                "<gray>claim <white>every kit <gray>up to your rank!",
                "<gray>Each kit has its own cooldown.",
                LINE)));

        for (int i = 0; i < all.size() && i < slots.length; i++) {
            Kits.Kit kit = all.get(i);
            Kits.Status s = kits.status(viewer, kit, best);
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            lore.add("<gray>Rewards:");
            for (String r : kits.rewardLines(kit)) lore.add("<dark_gray> ▪ " + r);
            lore.add("");
            lore.add("<gray>Cooldown: <white>" + (kit.once() ? "once only" : com.abyssalgens.kit.Kits.time(kit.cooldown())));
            lore.add(LINE);
            switch (s.state()) {
                case READY -> {
                    lore.add("<#3DDC84><bold>✔ Ready to claim!");
                    lore.add("<yellow>➜ Click to claim");
                }
                case COOLDOWN -> {
                    lore.add("<#FFB74D>⌛ Claim again in <white>" + com.abyssalgens.kit.Kits.time(s.left()));
                    lore.add("<dark_gray>(" + StaffTools.date(System.currentTimeMillis() + s.left()) + ")");
                }
                case USED -> lore.add("<gray>✔ Claimed <dark_gray>(once only)");
                case LOWER_RANK -> {
                    lore.add("<gray>You have a higher rank: claim");
                    lore.add("<gray>your " + best.styled() + " <gray>kit instead.");
                    if (s.left() > 0) lore.add("<dark_gray>Cooldown left: " + com.abyssalgens.kit.Kits.time(s.left()));
                }
                case LOCKED -> {
                    lore.add("<red>🔒 Needs the " + kit.rank().styled() + " <red>rank");
                    lore.add("<dark_gray>Get it in /ranks");
                }
            }
            Material icon = s.state() == Kits.State.LOCKED ? Material.GRAY_DYE : kit.rank().icon();
            set(slots[i], Items.icon(icon, kit.rank().styled() + " <white><bold>Kit", lore, s.state() == Kits.State.READY),
                    e -> claim(kit));
        }
        if (all.isEmpty()) set(22, Items.icon(Material.BARRIER, "<red>No kits", List.of("<gray>There are no ranks in store.yml.")));

        set(size - 6, Items.icon(Material.NETHER_STAR, "<gradient:#FFD54F:#FF6D00><bold>Ranks", List.of(
                LINE, "<gray>A higher rank unlocks a", "<gray>bigger kit.", LINE, "<yellow>➜ Click to open /ranks")), e -> {
            click();
            viewer.closeInventory();
            viewer.performCommand("ranks");
        });
        int ready = 0;
        for (Kits.Kit kit : all) if (kits.status(viewer, kit, best).state() == Kits.State.READY) ready++;
        int readyCount = ready;
        set(size - 5, Items.icon(ready > 0 ? Material.HOPPER : Material.GRAY_DYE, ready > 0 ? "<#3DDC84><bold>Claim All" : "<gray><bold>Claim All",
                List.of(LINE, "<gray>Kits ready: <white>" + ready, LINE, ready > 0 ? "<yellow>➜ Click to claim them all" : "<dark_gray>Nothing to claim right now"),
                ready > 0), e -> {
            if (readyCount == 0) { deny(); return; }
            for (Kits.Kit kit : plugin.kits().all()) {
                if (plugin.kits().status(viewer, kit, plugin.kits().eligible(viewer)).state() != Kits.State.READY) continue;
                Kits.Claim c = plugin.kits().claim(viewer, kit.id());
                if (c.ok()) announce(plugin, viewer, c);
            }
            viewer.playSound(viewer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.2f);
            redraw();
        });
        set(size - 4, Items.icon(Material.BARRIER, "<red><bold>Close", List.of()), e -> viewer.closeInventory());
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private void claim(Kits.Kit kit) {
        Kits.Claim c = plugin.kits().claim(viewer, kit.id());
        if (!c.ok()) {
            deny();
            Text.send(plugin, viewer, "<red>" + c.message());
            return;
        }
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.2f);
        announce(plugin, viewer, c);
        redraw();
    }

    /** The chat lines after a claim (the menu and /kit claim). */
    public static void announce(AbyssalGens plugin, Player p, Kits.Claim c) {
        Text.send(plugin, p, "<#3DDC84><bold>✔</bold> You claimed the " + c.kit().rank().styled() + " <#3DDC84>kit:");
        for (String line : c.given()) p.sendMessage(Text.parse("<dark_gray>  ▪ " + line));
        p.sendMessage(Text.parse("<dark_gray>  " + (c.kit().once() ? "This kit can only be claimed once."
                : "Next claim in " + com.abyssalgens.kit.Kits.time(c.kit().cooldown()) + ".")
                + (c.given().stream().anyMatch(l -> l.contains("Key") || l.contains("Crate")) ? " Open your keys in /crates." : "")));
    }
}
