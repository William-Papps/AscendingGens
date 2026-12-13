package com.abyssalgens.sim;

/**
 * The permanent store perks a player owns (bought with Celestial Jade or real money). The multi-season model
 * ({@link Seasons}) carries these from one season to the next; a single-season run starts from the archetype's set.
 */
final class Owned {

    /** Index into {@code Cfg.ranks} (0 = lowest rank), -1 = no rank. */
    int rank = -1;
    /** Pet slots bought with Jade (pets.yml slot-prices; 4 in the list). */
    int petSlotsBought;
    /** Gamepasses: the Extra Pet Slot, the 5th ring slot and 9x egg hatching (convenience only). */
    boolean petSlotPass, ringSlotPass, hatch9x;
    /** AFK pad level (mining and farming are bought separately in the plugin; the sim uses one level for both). */
    int afkLevel;

    /** What a single-season archetype owns: premium = everything, ranked = the top rank, F2P = one milestone pet slot. */
    static Owned of(Archetype a, Cfg c) {
        Owned o = new Owned();
        if (a.premium()) {
            o.rank = c.ranks.size() - 1;
            o.petSlotsBought = 4;
            o.petSlotPass = o.ringSlotPass = o.hatch9x = true;
            o.afkLevel = c.afkMax;
        } else {
            if (a.rankOnly()) o.rank = c.ranks.size() - 1;
            o.petSlotsBought = 1; // one slot bought with milestone Jade (the original single-season assumption)
        }
        return o;
    }

    Owned copy() {
        Owned o = new Owned();
        o.rank = rank;
        o.petSlotsBought = petSlotsBought;
        o.petSlotPass = petSlotPass;
        o.ringSlotPass = ringSlotPass;
        o.hatch9x = hatch9x;
        o.afkLevel = afkLevel;
        return o;
    }

    String describe(Cfg c) {
        StringBuilder sb = new StringBuilder();
        sb.append(rank < 0 ? "no rank" : c.ranks.get(rank).id());
        sb.append(", pet slots +").append(petSlotsBought + (petSlotPass ? 1 : 0));
        if (ringSlotPass) sb.append(", ring slot");
        if (hatch9x) sb.append(", 9x hatch");
        sb.append(", AFK ").append(afkLevel).append("/").append(c.afkMax);
        return sb.toString();
    }
}
