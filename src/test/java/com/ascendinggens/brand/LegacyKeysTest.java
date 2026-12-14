package com.ascendinggens.brand;

import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tags written before the AbyssalGens -> AscendingGens rename move to the new namespace with their values. */
class LegacyKeysTest {

    private static final String NS = "ascendinggens";

    /** A minimal in-memory container: values with their primitive type, enough for the migration's calls. */
    private static PersistentDataContainer container() {
        Map<NamespacedKey, Object[]> data = new LinkedHashMap<>();
        return (PersistentDataContainer) Proxy.newProxyInstance(LegacyKeysTest.class.getClassLoader(),
                new Class<?>[]{PersistentDataContainer.class}, (proxy, m, a) -> switch (m.getName()) {
                    case "getKeys" -> new LinkedHashSet<>(data.keySet());
                    case "has" -> a.length == 1 ? data.containsKey(a[0])
                            : data.containsKey(a[0]) && data.get(a[0])[1] == ((PersistentDataType<?, ?>) a[1]).getPrimitiveType();
                    case "get" -> data.containsKey(a[0]) ? data.get(a[0])[0] : null;
                    case "set" -> { data.put((NamespacedKey) a[0], new Object[]{a[2], ((PersistentDataType<?, ?>) a[1]).getPrimitiveType()}); yield null; }
                    case "remove" -> { data.remove(a[0]); yield null; }
                    case "isEmpty" -> data.isEmpty();
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == a[0];
                    default -> throw new UnsupportedOperationException(m.getName());
                });
    }

    private static NamespacedKey old(String k) { return new NamespacedKey(LegacyKeys.LEGACY_NAMESPACE, k); }

    private static NamespacedKey now(String k) { return new NamespacedKey(NS, k); }

    @Test
    void movesEveryTypeThePluginWrites() {
        PersistentDataContainer pdc = container();
        pdc.set(old("omnitool"), PersistentDataType.BYTE, (byte) 1);
        pdc.set(old("gen_tier"), PersistentDataType.INTEGER, 17);
        pdc.set(old("selector_npc"), PersistentDataType.STRING, "rings");
        pdc.set(old("expires"), PersistentDataType.LONG, 123456789012L);

        assertTrue(LegacyKeys.migrate(pdc, NS));

        assertEquals((byte) 1, pdc.get(now("omnitool"), PersistentDataType.BYTE));
        assertEquals(17, pdc.get(now("gen_tier"), PersistentDataType.INTEGER));
        assertEquals("rings", pdc.get(now("selector_npc"), PersistentDataType.STRING));
        assertEquals(123456789012L, pdc.get(now("expires"), PersistentDataType.LONG));
        assertFalse(LegacyKeys.hasLegacy(pdc));
    }

    @Test
    void aCurrentKeyWinsAndOtherNamespacesStay() {
        PersistentDataContainer pdc = container();
        pdc.set(old("gen_tier"), PersistentDataType.INTEGER, 3);
        pdc.set(now("gen_tier"), PersistentDataType.INTEGER, 9);
        pdc.set(new NamespacedKey("otherplugin", "x"), PersistentDataType.STRING, "keep");

        LegacyKeys.migrate(pdc, NS);

        assertEquals(9, pdc.get(now("gen_tier"), PersistentDataType.INTEGER));
        assertNull(pdc.get(old("gen_tier"), PersistentDataType.INTEGER));
        assertEquals("keep", pdc.get(new NamespacedKey("otherplugin", "x"), PersistentDataType.STRING));
    }

    @Test
    void nothingToDoIsNoChange() {
        PersistentDataContainer pdc = container();
        pdc.set(now("omnitool"), PersistentDataType.BYTE, (byte) 1);
        assertFalse(LegacyKeys.migrate(pdc, NS));
        assertEquals((byte) 1, pdc.get(now("omnitool"), PersistentDataType.BYTE));
    }
}
