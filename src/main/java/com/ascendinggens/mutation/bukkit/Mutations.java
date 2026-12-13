package com.ascendinggens.mutation.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.data.Toggle;
import com.abyssalgens.island.GenStack;
import com.abyssalgens.island.Island;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Notify;
import com.abyssalgens.util.Text;
import com.ascendinggens.modifier.Modifier;
import com.ascendinggens.mutation.MutationCore;
import com.ascendinggens.showroom.Showroom;
import com.ascendinggens.ui.AscendMenu;
import com.ascendinggens.ui.UiItems;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * Generator Mutations on the server: rolled while generators produce (IslandManager.generate), multiply the mutated
 * stack's drops, show as an aura and a hologram line, and add a collection bonus to generator drop value.
 */
public final class Mutations {

    public static final String FEATURE = "mutations";

    private final AbyssalGens plugin;
    private MutationCore.Config config;
    private final SplittableRandom random = new SplittableRandom();

    public Mutations(AbyssalGens plugin) { this.plugin = plugin; }

    public void load() {
        config = MutationCore.Config.parse(new ConfigFile(plugin, "mutations.yml").loadVersioned());
        plugin.multipliers().engine().capGroup("mutations", config.collectionCap());
        plugin.getLogger().info("mutations.yml: " + config.mutations().size() + " generator mutations.");
    }

    public void start() {
        plugin.profiles().register(MutationCore.COMPONENT);
        plugin.multipliers().engine().register((data, stat, activity, out) -> {
            if (data == null || !"generator_value".equals(stat) || !plugin.profiles().isLoaded(data.uuid())) return;
            double b = MutationCore.collectionBonus(config, state(data.uuid()));
            if (b > 0) out.accept(Modifier.additive("mutations", "mutations", stat, b));
        });
        // Spirit Catalyst: a temporary mutation_chance bonus (group "catalyst", at most +300%)
        plugin.multipliers().engine().capGroup("catalyst", 3.0);
        plugin.multipliers().engine().register((data, stat, activity, out) -> {
            if (data == null || !"mutation_chance".equals(stat)) return;
            double[] c = catalysts.get(data.uuid());
            if (c == null) return;
            if (c[1] < System.currentTimeMillis()) { catalysts.remove(data.uuid()); return; }
            out.accept(Modifier.additive("catalyst", "catalyst", stat, c[0]));
        });
    }

    public MutationCore.Config config() { return config; }

    public MutationCore.State state(UUID owner) { return plugin.profiles().state(owner, MutationCore.COMPONENT); }

    /**
     * One production step of a stack. Returns the drops to produce (mutation multiplier applied); may mutate the
     * stack (only while the owner is online and has reached the realm that unlocks mutations).
     */
    public long onProduce(Island island, GenStack s, long count, int cycles, World world, boolean loaded) {
        UUID owner = island.owner();
        MutationCore.State st = state(owner);
        String key = String.valueOf(s.key());
        PlayerData data = plugin.data().get(owner);
        if (data != null && plugin.realms().unlocked(data, FEATURE)) {
            String before = st.stacks.get(key);
            // engine stat mutation_chance (Primordial Core, constellations ...) scales the chance
            double boost = Math.max(1, plugin.multipliers().stat(data, "mutation_chance"));
            // one chance per Domain, shared out by stack size (splitting into small stacks gains nothing)
            long total = domainTotal(island);
            MutationCore.Mutation m = MutationCore.step(config, st, key, (long) Math.min(Long.MAX_VALUE / 4, s.amount() * boost),
                    (long) Math.min(Long.MAX_VALUE / 4, total * boost), cycles, random);
            String after = st.stacks.get(key);
            if (m != null && after != null && after.equals(m.key())) st.amounts.put(key, Math.max(1L, (long) s.amount()));
            if (m != null || !java.util.Objects.equals(before, after)) {
                plugin.profiles().markDirty(owner);
                plugin.multipliers().invalidate(data);
                if (m != null && after != null && after.equals(m.key())) announce(Bukkit.getPlayer(owner), m, s);
            }
        }
        MutationCore.Mutation cur = config.get(st.stacks.get(key));
        double mult = MutationCore.multiplier(config, st, key, s.amount());
        label(s, cur, mult);
        if (cur != null && loaded && world != null) {
            Color c = Color.fromRGB(Integer.parseInt(cur.color().replace("#", ""), 16));
            world.spawnParticle(Particle.DUST, s.x() + 0.5, s.y() + 0.6, s.z() + 0.5, 6 + cur.index() * 2, 0.4, 0.4, 0.4, 0,
                    new Particle.DustOptions(c, 1.1f));
        }
        if (cur == null) return count;
        return MutationCore.fairRound(count * mult, random);
    }

    private final Map<Island, long[]> totals = new java.util.WeakHashMap<>();

    /** Generators on the Domain (cached per tick: onProduce runs once per stack). */
    private long domainTotal(Island island) {
        int tick = Bukkit.getCurrentTick();
        long[] c = totals.get(island);
        if (c == null || c[1] != tick) {
            long n = 0;
            for (GenStack g : island.gens()) n += g.amount();
            c = new long[]{n, tick};
            totals.put(island, c);
        }
        return c[0];
    }

    private void announce(Player p, MutationCore.Mutation m, GenStack s) {
        if (p == null) return;
        p.sendMessage(Text.parse(plugin.getConfig().getString("prefix", "") + "<gray>A generator mutated: <" + m.color() + "><bold>"
                + m.name() + "</bold> <gray>(x" + Format.compact(m.multiplier()) + " drops)"));
        p.playSound(p.getLocation(), m.index() >= 4 ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.2f);
        if (m.index() >= 5) {
            Notify.broadcast(plugin, Toggle.JACKPOT_BROADCASTS, Text.parse(plugin.getConfig().getString("prefix", "")
                    + "<white>" + p.getName() + "<gray>'s generator became <" + m.color() + "><bold>" + m.name() + "</bold><gray>!"));
        }
    }

    /** Sets the stack's hologram label (with the effective multiplier when later generators diluted it). */
    private void label(GenStack s, MutationCore.Mutation cur, double mult) {
        String label = cur == null ? null : "<" + cur.color() + ">" + cur.name()
                + (mult < cur.multiplier() - 1e-9 ? " <gray>x" + Format.compact(mult) : "");
        s.mutationKey = cur == null ? null : cur.key();
        if (java.util.Objects.equals(label, s.mutation)) return;
        s.mutation = label;
        plugin.islands().refreshHologram(s);
    }

    private final Map<UUID, double[]> catalysts = new java.util.concurrent.ConcurrentHashMap<>();

    /** Spirit Catalyst: +bonus to mutation_chance until {@code untilMillis} (a new proc replaces a weaker one). */
    public void catalyze(UUID player, double bonus, long untilMillis) {
        double[] cur = catalysts.get(player);
        if (cur == null || cur[1] < System.currentTimeMillis() || cur[0] <= bonus) catalysts.put(player, new double[]{bonus, untilMillis});
    }

    /** The Domain was deleted: forget every stack's mutation (discoveries stay). */
    public void forgetAll(UUID owner) {
        MutationCore.State st = state(owner);
        if (!st.stacks.isEmpty()) {
            st.stacks.clear();
            st.amounts.clear();
            plugin.profiles().markDirty(owner);
        }
    }

    /** A stack was removed: forget its mutation. */
    public void forget(UUID owner, GenStack s) {
        state(owner).amounts.remove(String.valueOf(s.key()));
        if (state(owner).stacks.remove(String.valueOf(s.key())) != null) plugin.profiles().markDirty(owner);
    }

    /** Dev / admin: mutate a stack directly. */
    public void force(UUID owner, GenStack s, String mutation) {
        MutationCore.State st = state(owner);
        String key = String.valueOf(s.key());
        if (mutation == null) { st.stacks.remove(key); st.amounts.remove(key); }
        else {
            st.stacks.put(key, mutation);
            st.amounts.put(key, Math.max(1L, (long) s.amount()));
            st.discovered.add(mutation);
        }
        label(s, config.get(mutation), MutationCore.multiplier(config, st, key, s.amount()));
        plugin.profiles().markDirty(owner);
    }

    // ------------------------------------------------------------------ menu, showroom

    public void registerShowroom(Showroom showroom) {
        String keys = "<" + String.join("|", config.mutations().stream().map(MutationCore.Mutation::key).toList()) + "|none>";
        showroom.register("mutation", "force", "Mutate the generator you are looking at", (p, a) -> {
            Block b = p.getTargetBlockExact(8);
            Island island = b == null ? null : plugin.islands().islandOf(p.getUniqueId());
            GenStack stack = island == null ? null : island.gens().stream()
                    .filter(g -> g.x() == b.getX() && g.y() == b.getY() && g.z() == b.getZ()).findFirst().orElse(null);
            if (stack == null) throw new IllegalArgumentException("look at one of your generators");
            String key = a.length > 0 && !a[0].equals("none") ? a[0] : null;
            if (key != null && config.get(key) == null) throw new IllegalArgumentException("unknown mutation " + key);
            force(p.getUniqueId(), stack, key);
            p.sendActionBar(Text.parse("<green>Generator: " + (key == null ? "normal" : key)));
        }, keys);
        showroom.register("domain", "generator", "Place a generator stack on your Domain where you look", (p, a) -> {
            Island island = plugin.islands().islandOf(p.getUniqueId());
            if (island == null) throw new IllegalArgumentException("make a Domain first (/domain create <name>)");
            Block b = p.getTargetBlockExact(8);
            if (b == null || !b.getWorld().getName().equals(island.worldName())) throw new IllegalArgumentException("look at a block on your Domain");
            var settings = plugin.islands().settings();
            int level = a.length > 0 ? Integer.parseInt(a[0]) : 1;
            int amount = a.length > 1 ? Integer.parseInt(a[1]) : 1;
            var tier = settings.tier(level);
            if (tier == null) throw new IllegalArgumentException("unknown generator tier " + level);
            plugin.islands().placeGen(island, b.getRelative(org.bukkit.block.BlockFace.UP), tier, amount);
            p.sendActionBar(Text.parse("<green>Placed " + amount + "x tier " + level + " generator"));
        }, "[tier]", "[amount]");
        showroom.register("interface", "mutations", "Open the Generator Mutations menu", (p, a) -> new MutationMenu(plugin, p).open());
    }

    /** /mutations: the mutation index. Elements (layouts.yml "mutations"): info, mutations[], back, close. */
    public static final class MutationMenu extends AscendMenu {
        public MutationMenu(AbyssalGens plugin, Player viewer) { super(plugin, viewer, "mutations", 4, "Generator Mutations"); }

        @Override
        protected void draw() {
            Mutations mu = plugin.mutations();
            var c = mu.config();
            var st = mu.state(viewer.getUniqueId());
            var data = plugin.data().get(viewer.getUniqueId());
            fillBackground(36);
            boolean open = plugin.realms().unlocked(data, FEATURE);
            long mutated = st.stacks.size();
            set(slot("info", 4), UiItems.of(open ? "ui.mutations.info" : "ui.mutations.locked", "<white><bold>Generator Mutations", open ? List.of(
                    "<gray>While your generators run, they may mutate.",
                    "<gray>Mutated stacks: <white>" + mutated,
                    "<gray>Collection bonus: <green>+" + Format.compact(MutationCore.collectionBonus(c, st) * 100) + "% <gray>generator drop value",
                    "<dark_gray>A better mutation replaces a worse one.")
                    : List.of(plugin.realms().lockedMessage(FEATURE, "Generator Mutations"))));
            List<Integer> s = slots("mutations", List.of(19, 20, 21, 22, 23, 24, 25));
            for (int i = 0; i < c.mutations().size() && i < s.size(); i++) {
                MutationCore.Mutation m = c.mutations().get(i);
                boolean known = st.discovered.contains(m.key());
                long onStacks = st.stacks.values().stream().filter(m.key()::equals).count();
                List<String> lore = new ArrayList<>();
                if (known) {
                    lore.add("<gray>Drops: <white>x" + Format.compact(m.multiplier()));
                    lore.add("<gray>Collection bonus: <green>+" + Format.compact(m.collectionBonus() * 100) + "%");
                    if (m.instability() > 0) lore.add("<red>Unstable: may revert while it runs");
                    lore.add("<gray>Found: <white>" + st.found.getOrDefault(m.key(), 0L) + " <dark_gray>· on " + onStacks + " stacks");
                } else lore.add("<dark_gray>Not discovered yet");
                set(s.get(i), UiItems.of(known ? "mutation." + m.key() : "ui.mutations.undiscovered",
                        (known ? "<" + m.color() + ">" : "<dark_gray>") + "<bold>" + (known ? m.name() : "???"), lore, known && m.index() >= 4));
            }
            set(slot("back", 27), UiItems.of("ui.common.back", "<gray>Back", List.of()), e -> { click(); new com.abyssalgens.menu.MainMenu(plugin, viewer).open(); });
            set(slot("close", 31), UiItems.of("ui.common.close", "<red>Close", List.of()), e -> viewer.closeInventory());
        }
    }
}
