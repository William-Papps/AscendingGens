package com.ascendinggens.store;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JadeLedgerTest {

    @Test
    void linesAreTabSeparatedAndRounded() {
        assertEquals("1000\t150\t2150\tStore\n", JadeLedger.line(1000, 149.6, 2150.2, "Store"));
        assertEquals("5\t-500\t0\tPet slot\n", JadeLedger.line(5, -500, 0, "Pet\tslot"));
    }

    @Test
    void knownSourcesGetPlayerLabels() {
        assertEquals("Milestone / Collection reward", JadeLedger.label("SeasonCredits"));
        assertEquals("Jade Finder enchant", JadeLedger.label("RewardEngine"));
        assertEquals("SomethingNew", JadeLedger.label("SomethingNew"));
    }

    @Test
    void sourceSkipsTheDataLayer() {
        assertEquals("JadeLedgerTest", JadeLedger.source());
    }
}
