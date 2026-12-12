package com.ascendinggens.mutation;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class MutationCoreTest {

    static MutationCore.Config config() {
        return MutationCore.Config.parse(YamlConfiguration.loadConfiguration(new File("src/main/resources/mutations.yml")));
    }

    @Test
    void sevenMutationsInRarityOrder() {
        var c = config();
        assertEquals(7, c.mutations().size());
        assertEquals("primordial", c.mutations().get(6).key());
    }

    @Test
    void chanceScalesWithStackAndIsCapped() {
        var c = config();
        assertEquals(c.baseChance() * 100, MutationCore.chance(c, 100, 1), 1e-15);
        assertEquals(c.maxChance(), MutationCore.chance(c, Long.MAX_VALUE / 4, 10));
    }

    @Test
    void betterMutationsReplaceWorseOnes() {
        var c = new MutationCore.Config(1, 1, 1, config().mutations());   // always mutate
        var s = new MutationCore.State();
        SplittableRandom r = new SplittableRandom(3);
        int best = -1;
        for (int i = 0; i < 2000; i++) {
            var m = MutationCore.step(c, s, "k", 1, 1, r);
            if (m != null) best = Math.max(best, m.index());
            var cur = c.get(s.stacks.get("k"));
            if (cur != null && cur.instability() == 0) assertTrue(cur.index() >= 0);
        }
        assertTrue(s.discovered.size() >= 4);
        assertTrue(MutationCore.multiplier(c, s, "k") >= 1.5);
    }

    @Test
    void collectionBonusIsCapped() {
        var c = config();
        var s = new MutationCore.State();
        for (var m : c.mutations()) s.discovered.add(m.key());
        assertEquals(Math.min(c.collectionCap(), 0.82), MutationCore.collectionBonus(c, s), 1e-9);
        var tight = new MutationCore.Config(1, 1, 0.1, c.mutations());
        assertEquals(0.1, MutationCore.collectionBonus(tight, s), 1e-9);
    }

    @Test
    void fairRoundKeepsTheAverage() {
        SplittableRandom r = new SplittableRandom(9);
        long sum = 0;
        for (int i = 0; i < 100_000; i++) sum += MutationCore.fairRound(1.25, r);
        assertEquals(125_000, sum, 1500);
    }

    /** Regression (exploit audit): splitting a Domain into many small stacks never raises its mutation chance. */
    @Test
    void splittingStacksDoesNotRaiseTheDomainChance() {
        var c = config();
        long total = 50_000;
        double one = MutationCore.stackChance(c, total, total, 1);
        double split = 0;
        for (int i = 0; i < 50_000; i++) split += MutationCore.stackChance(c, 1, total, 1);
        assertEquals(one, split, one * 1e-6, "50,000 stacks of 1 = one stack of 50,000");
        assertTrue(one <= c.maxChance() + 1e-15);
    }

    /** Regression (exploit audit): generators stacked onto a mutated stack later don't get the full multiplier. */
    @Test
    void generatorsAddedLaterDiluteTheMutation() {
        var c = config();
        var s = new MutationCore.State();
        var top = c.mutations().get(c.mutations().size() - 1);
        s.stacks.put("1", top.key());
        s.amounts.put("1", 1L);
        assertEquals(top.multiplier(), MutationCore.multiplier(c, s, "1", 1), 1e-9);
        double diluted = MutationCore.multiplier(c, s, "1", 10_000);
        assertTrue(diluted < 1.01, "1 mutated + 9,999 added: x" + diluted);
        s.amounts.put("2", 500L);
        s.stacks.put("2", top.key());
        assertEquals(top.multiplier(), MutationCore.multiplier(c, s, "2", 400), 1e-9, "a stack that shrank keeps the full multiplier");
    }
}
