package com.abyssalgens.data;

import com.abyssalgens.currency.Currency;
import com.abyssalgens.tool.ToolMode;
import com.ascendinggens.season.SeasonPolicy;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** The season reset with the shipped season-reset.yml: purchases stay, seasonal progression goes. */
class PlayerDataSeasonResetTest {

    @Test
    void purchasesStayAndSeasonalProgressionResets() {
        SeasonPolicy policy = SeasonPolicy.load(YamlConfiguration.loadConfiguration(new File("src/main/resources/season-reset.yml")), m -> fail(m));
        PlayerData d = new PlayerData(UUID.randomUUID(), "Tester");
        d.set(Currency.CREDITS, 4321);
        d.set(Currency.MONEY, 1e12);
        d.set(Currency.TOKENS, 5e9);
        d.rank("emperor");
        d.addGamepass("ring_slot");
        d.petSlotsBought(3);
        d.afkLevel(ToolMode.PICKAXE, 7);
        d.addAbility("dragon_fury");
        d.perkRolls(12);
        d.prestige(5000);
        d.enchant("token_greed", 300);
        d.addPet("jade_frog", 2);
        d.keys("rare", 4);
        d.claimMilestone("v2_mining", 3);
        d.starterGiven(true);

        d.seasonReset(policy.resetSystems(), Map.of(Currency.MONEY, 25000.0), 20, 2);

        // kept: purchased entitlements and the kept-by-default systems
        assertEquals(4321, d.get(Currency.CREDITS));
        assertEquals("emperor", d.rank());
        assertTrue(d.hasGamepass("ring_slot"));
        assertEquals(3, d.petSlotsBought());
        assertEquals(7, d.afkLevel(ToolMode.PICKAXE));
        assertTrue(d.hasAbility("dragon_fury"));
        assertEquals(12, d.perkRolls());
        // reset: seasonal progression
        assertEquals(25000, d.get(Currency.MONEY));
        assertEquals(0, d.get(Currency.TOKENS));
        assertEquals(0, d.prestige());
        assertEquals(0, d.enchant("token_greed"));
        assertEquals(0, d.keys("rare"));
        assertFalse(d.milestoneClaimed("v2_mining", 3), "milestones can be earned again");
        assertFalse(d.starterGiven(), "starter generators are given again");
        assertEquals(20, d.genSlotsMax());
        assertEquals(2, d.pendingInventoryReset(), "inventory cleared on the next join");
    }

    @Test
    void nothingResetsWhenThePolicyKeepsEverything() {
        PlayerData d = new PlayerData(UUID.randomUUID(), "Keeper");
        d.prestige(10);
        d.set(Currency.MONEY, 7);
        d.seasonReset(java.util.Set.of(), Map.of(Currency.MONEY, 25000.0), 20, 2);
        assertEquals(10, d.prestige());
        assertEquals(7, d.get(Currency.MONEY));
        assertEquals(0, d.pendingInventoryReset());
    }
}
