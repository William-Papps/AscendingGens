package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.pet.PetDefs.Egg;
import com.abyssalgens.pet.PetDefs.Pet;
import com.abyssalgens.pet.PetManager;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The hatching animation: the egg wobbles and cracks, pet icons spin past faster then slower, and it lands
 * on the best pet you hatched. Everything you got is shown underneath. The pets are already yours when this opens.
 */
public final class HatchRevealMenu extends Menu {

    private static final int CENTER = 13;
    private static final int[] RESULT_SLOTS = {28, 29, 30, 31, 32, 33, 34};
    private static final Material[] RAINBOW = {Material.RED_STAINED_GLASS_PANE, Material.ORANGE_STAINED_GLASS_PANE,
            Material.YELLOW_STAINED_GLASS_PANE, Material.LIME_STAINED_GLASS_PANE, Material.LIGHT_BLUE_STAINED_GLASS_PANE,
            Material.BLUE_STAINED_GLASS_PANE, Material.PURPLE_STAINED_GLASS_PANE, Material.MAGENTA_STAINED_GLASS_PANE};
    private static final int[] RING = {3, 4, 5, 14, 23, 22, 21, 12};
    /** Ticks between spins: fast at first, slower at the end. */
    private static final int[] DELAYS = {1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 4, 5, 6, 8};

    private final Egg egg;
    private final Map<String, Integer> got;
    private final String best;
    private final Random random = new Random();
    private BukkitTask task;
    private int step, wait, frame;
    private boolean done;

    public HatchRevealMenu(AbyssalGens plugin, Player viewer, Egg egg, Map<String, Integer> got, String best) {
        super(plugin, viewer, 5, Text.parse(egg.tag() + "<bold>Hatching..."));
        this.egg = egg;
        this.got = got;
        this.best = best;
    }

    @Override
    public void open() {
        super.open();
        com.ascendinggens.assets.Assets.get().play(viewer, "pet.hatch", 1f, 1f);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 4L, 1L);
    }

    @Override
    protected void draw() {
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private boolean stillOpen() {
        return viewer.isOnline() && viewer.getOpenInventory().getTopInventory().getHolder() == this;
    }

    private void tick() {
        if (!stillOpen()) {
            stopTask();
            return;
        }
        frame++;
        // spinning rainbow ring around the middle
        for (int i = 0; i < RING.length; i++) {
            set(RING[i], Items.filler(RAINBOW[(i + frame) % RAINBOW.length]));
        }
        if (done) return;
        if (wait-- > 0) return;
        if (step < DELAYS.length) {
            wait = DELAYS[step++];
            Pet pet = egg.pets().get(random.nextInt(egg.pets().size()));
            set(CENTER, plugin.models().apply(Items.icon(pet.icon(), "<white><bold>?", List.of("<gray>Hatching..."), false),
                    plugin.models().petIcon(pet.id())));
            float pitch = 0.6f + step * 0.08f;
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.6f, pitch);
            return;
        }
        reveal();
    }

    private void reveal() {
        done = true;
        PetManager pets = plugin.pets();
        Pet bestPet = pets.pet(PetManager.petId(best));
        ItemStack top = Items.icon(bestPet == null ? Material.SNIFFER_EGG : bestPet.icon(), pets.display(best), List.of(
                "<gray>Rarity: " + pets.rarity(best).styled(),
                "<gray>Multi: " + pets.multiText(pets.value(best)),
                "",
                "<gray>Your best pet from this hatch!"), true);
        if (bestPet != null) plugin.models().apply(top, plugin.models().petIcon(bestPet.id()));
        set(CENTER, top);
        int i = 0;
        for (Map.Entry<String, Integer> e : got.entrySet()) {
            if (i >= RESULT_SLOTS.length) break;
            Pet pet = pets.pet(PetManager.petId(e.getKey()));
            ItemStack icon = Items.icon(pet == null ? Material.SNIFFER_EGG : pet.icon(), pets.display(e.getKey()), List.of(
                    "<gray>Rarity: " + pets.rarity(e.getKey()).styled(),
                    "<gray>Hatched: <white>x" + e.getValue(),
                    "<gray>Multi: " + pets.multiText(pets.value(e.getKey()))), pet != null && pet.huge());
            if (pet != null) plugin.models().apply(icon, plugin.models().petIcon(pet.id()));
            icon.setAmount(Math.max(1, Math.min(64, e.getValue())));
            set(RESULT_SLOTS[i++], icon);
        }
        List<String> back = new ArrayList<>();
        back.add("<gray>Hatch more or swap eggs.");
        back.add("");
        back.add("<yellow>➜ Click to go back");
        set(40, plugin.models().apply(Items.icon(egg.icon(), egg.tag() + "<bold>Back to the " + egg.name(), back, true),
                plugin.models().egg(egg.id())), e -> {
            click();
            stopTask();
            new EggMenu(plugin, viewer, egg).open();
        });
        set(36, plugin.models().ui(Items.icon(Material.BONE, "<#5EE6B0><bold>Your Pets", List.of("<gray>Open <white>/pets")), "pets"), e -> {
            click();
            stopTask();
            new PetMenu(plugin, viewer).open();
        });
        int level = PetManager.levelOf(best);
        boolean big = (bestPet != null && bestPet.huge()) || level >= 2;
        if (big) com.ascendinggens.assets.Assets.get().play(viewer, "reward.jackpot", 1f, 1f);
        else viewer.playSound(viewer.getLocation(), level == 1 ? Sound.ENTITY_PLAYER_LEVELUP : Sound.BLOCK_SNIFFER_EGG_HATCH, 1f, 1.2f);
    }

    private void stopTask() {
        if (task != null) task.cancel();
        task = null;
    }
}
