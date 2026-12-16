package com.abyssalgens.data;

import org.bukkit.Material;

/** Personal on/off settings (/toggles). Most are on by default. */
public enum Toggle {
    SUMMARY(false, Material.CLOCK, "60s Earnings Summary", "A chat summary of the Spirit Stones, Qi and", "Spirit Pearls you earned every 60 seconds.", "Off by default."),
    LEVEL_UP(Material.EXPERIENCE_BOTTLE, "Level Up Messages", "A message and sound when you level up."),
    PROC_MESSAGES(false, Material.ENCHANTED_BOOK, "Enchant Proc Messages", "A chat line when your enchants proc,", "showing how much each one gave you.", "Also in the enchant menu (the bell), where", "you can turn single enchants off too.", "Off by default."),
    PROC_SOUNDS(Material.AMETHYST_SHARD, "Proc Sounds", "The chime when an enchant procs."),
    ACTION_BAR(Material.NAME_TAG, "Reward Action Bar", "What you have and earn per minute, above", "your hotbar while you mine, farm and fish."),
    PETS(Material.SNIFFER_EGG, "Show My Pets", "Your equipped pets follow you around.", "Off = hide your pets."),
    OTHER_PETS(Material.ENDER_EYE, "Show Other Players' Pets", "See the pets that follow other players.", "Off = hide everyone else's pets (less clutter", "and smoother in busy places)."),
    PRESTIGE_BROADCASTS(Material.NETHER_STAR, "Prestige Announcements", "See when other players prestige."),
    HATCH_BROADCASTS(Material.TURTLE_EGG, "Hatch Announcements", "See when someone hatches a Huge or", "Void+ pet."),
    EVENT_BROADCASTS(Material.FISHING_ROD, "Fishing Event Alerts", "Fishing frenzy and Spirit Pearl hotspot alerts."),
    MILESTONE_REMINDERS(Material.SUNFLOWER, "Milestone Reminders", "Reminders when a milestone is ready", "to claim."),
    AUTO_SELECT(Material.COMPARATOR, "Auto Best Selector", "When a prestige unlocks a better ore,", "crop or fish, switch to it by itself."),
    HATCH_ANIMATION(Material.SNIFFER_EGG, "Egg Hatch Animation", "The spinning reveal when you hatch eggs.", "Off = hatch instantly with one click."),
    AUTO_ABILITIES(Material.BLAZE_POWDER, "Auto Abilities", "Your equipped tool ability fires by itself", "as soon as it's ready. Off = use the", "Activate button in the Abilities menu."),
    SCOREBOARD(Material.OAK_SIGN, "Sidebar Scoreboard", "The scoreboard on the right of your screen."),
    BOOSTERS_TO_BACKPACK(Material.BUNDLE, "Crate Potions to Backpack", "Potions you win from crates go straight", "into your /boosterbackpack.", "Off = they go into your inventory."),
    GEN_SLOT_MESSAGES(false, Material.HOPPER, "Gen Slot Messages", "A chat line when a prestige gives", "you more Generator Slots. Off by default."),
    AUTO_FORGE(false, Material.ANVIL, "Auto Merge Pets", "After every hatch, 5 of the same pet are", "merged into 1 of the next level by themselves", "(Golden, Rainbow, Void ...). Off by default."),
    // economy overhaul
    JACKPOT_BROADCASTS(Material.GOLD_BLOCK, "Jackpot Announcements", "See when someone hits an enchant jackpot."),
    ENCHANT_EVENTS(Material.END_CRYSTAL, "Enchant Event Titles", "A title and sound when Overcharge, Blood Moon,", "an Ultimate or an enchant milestone starts.", "Off = only the action bar shows it.");

    public final Material icon;
    public final String title;
    public final String[] description;
    /** On for new players? (Everything except Gen Slot Messages.) */
    public final boolean defaultOn;

    Toggle(Material icon, String title, String... description) {
        this(true, icon, title, description);
    }

    Toggle(boolean defaultOn, Material icon, String title, String... description) {
        this.defaultOn = defaultOn;
        this.icon = icon;
        this.title = title;
        this.description = description;
    }
}
