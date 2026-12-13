package com.abyssalgens.cosmetic;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Phase 18B: the cosmetic Auction House (in /cosmetics). Players list cosmetics they won for Credits; the
 * cosmetic leaves them while it's listed (taking the listing down gives it back). Buying pays the seller
 * straight away, even if they're offline. Listings are kept in cosmetic-ah.yml.
 */
public final class CosmeticAuction {

    public record Listing(String id, UUID seller, String sellerName, String cosmetic, long price, long listed) {}

    private final AbyssalGens plugin;
    private final File file;
    private final Map<String, Listing> listings = new LinkedHashMap<>();

    public CosmeticAuction(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "cosmetic-ah.yml");
        load();
    }

    // ------------------------------------------------------------------ settings

    public long minPrice() { return Math.max(1, plugin.getConfig().getLong("cosmetics.ah.min-price", 10)); }
    public long maxPrice() { return Math.max(minPrice(), plugin.getConfig().getLong("cosmetics.ah.max-price", 1_000_000)); }
    public int maxListings() { return Math.max(1, plugin.getConfig().getInt("cosmetics.ah.max-listings", 10)); }
    /** % of the price the server keeps (0 = the seller gets it all). */
    public double taxPercent() { return Math.max(0, Math.min(100, plugin.getConfig().getDouble("cosmetics.ah.tax-percent", 0))); }

    // ------------------------------------------------------------------ storage

    private void load() {
        listings.clear();
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection s = y.getConfigurationSection("listings");
        if (s == null) return;
        for (String id : s.getKeys(false)) {
            ConfigurationSection l = s.getConfigurationSection(id);
            if (l == null) continue;
            try {
                listings.put(id, new Listing(id, UUID.fromString(l.getString("seller", "")), l.getString("seller-name", "?"),
                        l.getString("cosmetic", ""), l.getLong("price"), l.getLong("listed")));
            } catch (IllegalArgumentException ignored) { }
        }
        // 39: chat / tab sets (and old 18A pieces) were deleted with no refund: their listings go too. Skins stay.
        boolean changed = false;
        for (Listing l : new ArrayList<>(listings.values())) {
            if (l.cosmetic().startsWith("skin:")) continue;
            listings.remove(l.id());
            changed = true;
        }
        if (changed) {
            save();
            plugin.getLogger().info("Removed cosmetic /ah listings of deleted chat/tab sets.");
        }
    }

    private void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Listing l : listings.values()) {
            String base = "listings." + l.id() + ".";
            y.set(base + "seller", l.seller().toString());
            y.set(base + "seller-name", l.sellerName());
            y.set(base + "cosmetic", l.cosmetic());
            y.set(base + "price", l.price());
            y.set(base + "listed", l.listed());
        }
        try {
            y.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save cosmetic-ah.yml: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ queries

    /** Every listing, newest first. */
    public List<Listing> browse() {
        List<Listing> out = new ArrayList<>();
        for (Listing l : listings.values()) {
            if (plugin.cosmetics().get(l.cosmetic()) != null) out.add(l);
        }
        out.sort(Comparator.comparingLong(Listing::listed).reversed());
        return out;
    }

    public List<Listing> of(UUID seller) {
        List<Listing> out = new ArrayList<>();
        for (Listing l : listings.values()) if (l.seller().equals(seller)) out.add(l);
        out.sort(Comparator.comparingLong(Listing::listed).reversed());
        return out;
    }

    public Listing get(String id) { return listings.get(id); }

    /** Cheapest listing of this cosmetic, or null. */
    public Listing cheapest(String cosmetic) {
        Listing best = null;
        for (Listing l : listings.values()) {
            if (l.cosmetic().equals(cosmetic) && (best == null || l.price() < best.price())) best = l;
        }
        return best;
    }

    // ------------------------------------------------------------------ actions

    /** Puts a cosmetic the player won on the AH. Returns a reason it couldn't, or null. */
    public String list(Player player, PlayerData data, Cosmetic c, long price) {
        if (!data.hasCosmetic(c.id())) return "You can only sell sets you won.";
        if (price < minPrice() || price > maxPrice()) {
            return "The price has to be ⛃ " + Format.full(minPrice()) + " - " + Format.full(maxPrice()) + " Celestial Jade.";
        }
        if (of(player.getUniqueId()).size() >= maxListings()) return "You can only have " + maxListings() + " listings at once.";
        data.removeCosmetic(c.id());
        if (c.isSkin()) plugin.cosmetics().refreshTool(player); // the last copy comes off the Omnitool
        String id = UUID.randomUUID().toString().substring(0, 8);
        listings.put(id, new Listing(id, player.getUniqueId(), player.getName(), c.id(), price, System.currentTimeMillis()));
        save();
        return null;
    }

    /** Takes your own listing down (you get the cosmetic back). Admins can take any down. */
    public String cancel(Player player, Listing l) {
        if (listings.get(l.id()) == null) return "That listing is gone.";
        boolean own = l.seller().equals(player.getUniqueId());
        if (!own && !plugin.store().isAdmin(player)) return "That isn't your listing.";
        listings.remove(l.id());
        save();
        plugin.data().edit(l.seller(), l.sellerName(), d -> d.addCosmetic(l.cosmetic()));
        return null;
    }

    /** Buys a listing. Returns a reason it couldn't, or null. */
    public String buy(Player buyer, PlayerData data, Listing l) {
        if (listings.get(l.id()) == null) return "Someone else bought it first.";
        if (l.seller().equals(buyer.getUniqueId())) return "That's your own listing.";
        if (data.get(Currency.CREDITS) < l.price()) return "You need ⛃ " + Format.full(l.price()) + " Celestial Jade.";
        if (!data.take(Currency.CREDITS, l.price())) return "You can't afford that.";
        listings.remove(l.id());
        save();
        data.addCosmetic(l.cosmetic());
        long paid = Math.round(l.price() * (1 - taxPercent() / 100.0));
        plugin.data().edit(l.seller(), l.sellerName(), d -> d.add(Currency.CREDITS, paid));
        Cosmetic c = plugin.cosmetics().get(l.cosmetic());
        String name = c == null ? l.cosmetic() : c.styled(0);
        Player seller = Bukkit.getPlayer(l.seller());
        if (seller != null) {
            Text.send(plugin, seller, "<#3DDC84>Sold! <white>" + buyer.getName() + " <gray>bought your " + name
                    + " <gray>for <#FFD54F>⛃ " + Format.full(paid) + " Celestial Jade<gray>.");
            seller.playSound(seller.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
        }
        return null;
    }
}
