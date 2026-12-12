package com.abyssalgens.pet;

import org.bukkit.Color;
import org.bukkit.Material;

import java.util.List;

/** Plain data loaded from pets.yml. */
public final class PetDefs {

    private PetDefs() {}

    /** One pet. multi is its multiplier at Normal forge level. */
    public record Pet(String id, String eggId, String name, Material icon, double chance, double multi, boolean huge,
                      PetRarity rarity) {}

    /** One egg. index = its place in the Egg Selector (0 = first); icon = its item without the resource pack. */
    public record Egg(String id, int index, String name, String color, int prestige, double price, List<Pet> pets,
                      Material icon) {
        public double totalChance() {
            double t = 0;
            for (Pet p : pets) t += p.chance();
            return t;
        }

        /** MiniMessage colour tag for this egg. */
        public String tag() {
            return "<" + color + ">";
        }

        public Color bukkitColor() {
            try {
                return Color.fromRGB(Integer.parseInt(color.replace("#", ""), 16));
            } catch (NumberFormatException e) {
                return Color.AQUA;
            }
        }
    }

    /**
     * A pet upgrade bought with Pearls. id is power, golden, rainbow or void.
     * perLevel is a % (pet bonus for power, hatch chance for the others).
     */
    public record Upgrade(String id, String name, Material icon, String color, int maxLevel, double perLevel,
                          double baseCost, double costGrowth) {
        public String styled(String text) {
            return "rainbow".equalsIgnoreCase(color) ? "<rainbow>" + text + "</rainbow>" : "<" + color + ">" + text + "</" + color + ">";
        }

        public double cost(int level) {
            return baseCost * Math.pow(costGrowth, level);
        }
    }

    /** Normal, Golden, Rainbow, Void, Celestial. glow is a hex colour or "rainbow". */
    public record ForgeLevel(int level, String name, String color, double multiplier, String glow) {
        /** Closes the colour tag (gradients and rainbow need their own closing tag). */
        public String styled(String text) {
            String open = color;
            String tagName = open.replaceAll("^<([a-z_#0-9]+).*", "$1");
            return open + text + "</" + tagName + ">";
        }
    }
}
