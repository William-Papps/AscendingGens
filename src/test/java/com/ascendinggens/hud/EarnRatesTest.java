package com.ascendinggens.hud;

import com.abyssalgens.currency.Reward;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EarnRatesTest {

    @Test
    void addsUpTheLastMinuteOnly() {
        EarnRates r = new EarnRates();
        r.add(1000, Map.of(Reward.TOKENS, 10.0, Reward.XP, 2.0));
        r.add(1000, Map.of(Reward.TOKENS, 5.0));
        r.add(1030, Map.of(Reward.TOKENS, 1.0));
        assertEquals(16, r.perMinute(Reward.TOKENS, 1030));
        assertEquals(2, r.perMinute(Reward.XP, 1059));
        assertEquals(1, r.perMinute(Reward.TOKENS, 1060));
        assertEquals(0, r.perMinute(Reward.TOKENS, 1090));
        assertEquals(0, r.perMinute(Reward.MONEY, 1030));
    }

    @Test
    void reusedBucketStartsEmpty() {
        EarnRates r = new EarnRates();
        r.add(5, Map.of(Reward.SHARDS, 100.0));
        r.add(65, Map.of(Reward.SHARDS, 1.0));
        assertEquals(1, r.perMinute(Reward.SHARDS, 65));
    }
}
