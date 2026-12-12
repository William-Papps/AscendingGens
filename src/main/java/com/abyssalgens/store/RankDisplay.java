package com.abyssalgens.store;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.cosmetic.Cosmetic;
import com.abyssalgens.cosmetic.SetFx;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shows ranks everywhere: animated tag + rank-coloured messages in chat, rank and prestige in the tab
 * list, and a floating "rank / prestige / money" text above each player's head (hidden from that player).
 * 18J: every letter is animated on its own (10 frames a second). A worn set adds its own moving style, a halo of
 * symbols, twinkling sparks, a gently bobbing tag with a soft glow, a ring of particles, and an animated chat
 * bubble that pops up above the head for each message.
 */
public final class RankDisplay implements Listener {

    private static final long PERIOD = 2L;
    /** Height of one line of a text display (blocks). */
    private static final double LINE = 0.26;

    private final AbyssalGens plugin;
    private final Map<UUID, TextDisplay> tags = new HashMap<>();
    private final Map<UUID, Component> lastTag = new HashMap<>();
    private final Map<UUID, Integer> tagLines = new HashMap<>();
    /** Tags that currently bob and glow (their wearer has a set on). */
    private final Set<UUID> fancyTags = new HashSet<>();
    private final Map<UUID, Bubble> bubbles = new HashMap<>();
    private final Map<UUID, Component> lastListName = new HashMap<>();
    private final Map<UUID, Component[]> lastHeader = new HashMap<>();
    private BukkitTask task;
    private int tick;
    private int frame;
    /** The animation frame (one per update); chat reads it from its own thread. */
    private volatile int fx;
    private List<Component> headerFrames = List.of(Component.empty());

    /** A chat message floating above a set wearer's head. Ages in updates (2 ticks). */
    private static final class Bubble {
        final TextDisplay display;
        final String text;
        final Cosmetic set;
        final int life;
        int age;
        boolean closing;

        Bubble(TextDisplay display, String text, Cosmetic set, int life) {
            this.display = display;
            this.text = text;
            this.set = set;
            this.life = life;
        }
    }

    public RankDisplay(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        headerFrames = titleFrames();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::update, PERIOD, PERIOD);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        for (UUID id : new ArrayList<>(tags.keySet())) removeTag(id);
        for (UUID id : new ArrayList<>(bubbles.keySet())) removeBubble(id);
        lastListName.clear();
        lastHeader.clear();
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playerListName(null);
            p.sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
        }
    }

    /** Players see their own tag too (in F5), unless nametag.show-self is false. */
    private boolean showSelf() {
        return plugin.store().yaml().getBoolean("nametag.show-self", true);
    }

    private boolean on(String path) {
        return plugin.store().yaml().getBoolean(path, true);
    }

    private static boolean hidden(Player player) {
        return player.getGameMode() == GameMode.SPECTATOR || player.isInvisible()
                || player.hasPotionEffect(PotionEffectType.INVISIBILITY) || player.isDead();
    }

    private void update() {
        tick++;
        if (tick % 3 == 0) frame++;
        boolean slowTick = tick % 3 == 0;
        // 18K: the letters move one step every 6 ticks (18J's every-2-ticks was too fast)
        fx = frame;
        // read the settings once per update, not once per player
        boolean nametags = on("nametag.enabled"), tabs = slowTick && on("tab.enabled");
        boolean effects = on("nametag.set-effects");
        if (tick % 20 == 1) serverLoad(); // Phase 21: TPS / MSPT once a second
        sharedTab = tabs ? sharedTab() : null;
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerData data = plugin.data().get(player.getUniqueId());
            if (data == null) continue;
            TagResolver ph = slowTick ? placeholders(player, data, effects) : null;
            if (nametags) moveTag(player, data, slowTick, ph, effects);
            if (tabs) tab(player, ph);
            if (effects) particles(player, data);
        }
        updateBubbles(slowTick);
    }

    /** The name shown in chat, tab and above the head: the /nick if the player set one, else their real name. */
    public static String shownName(Player player, PlayerData data) {
        return data != null && data.nick() != null ? data.nick() : player.getName();
    }
    private TagResolver placeholders(Player player, PlayerData data, boolean effects) {
        Store store = plugin.store();
        int t = fx;
        String prestige = Format.full(data.prestige());
        Cosmetic set = store.set(data);
        boolean fancy = effects && set != null;
        SetFx.Theme theme = store.theme(data);
        List<String> colors = store.colors(data);
        return TagResolver.resolver(
                Placeholder.component("rank", rankTag(player, data, t, false)),
                Text.ph("name", shownName(player, data)),
                Text.ph("prestige", prestige),
                // 10B: prestige in the player's rank colours (animated), purple with no rank. 18J: its shine
                // sweeps a moment after the tag's, so the light runs down the tag line by line.
                Placeholder.component("prestige_tag", store.fx(data, t - 5, "✦ Prestige " + prestige, false, "#B388FF")),
                Placeholder.component("prestige_short", store.fx(data, t - 5, "P" + prestige, false, "#B388FF")),
                Placeholder.component("rank_name", store.fx(data, t - 2, shownName(player, data), false, "#FFFFFF")),
                Placeholder.component("halo", fancy ? SetFx.halo(theme, colors, t) : Component.empty()),
                Placeholder.component("spark_l", fancy ? SetFx.spark(theme, colors, t, false) : Component.empty()),
                Placeholder.component("spark_r", fancy ? SetFx.spark(theme, colors, t, true) : Component.empty()),
                Text.ph("level", Format.full(data.level())),
                Text.ph("money", Format.compact(data.get(Currency.MONEY))),
                Text.ph("online", Bukkit.getOnlinePlayers().size()),
                Placeholder.component("tps", tps),
                Placeholder.component("mspt", mspt),
                Placeholder.component("title", headerFrames.get(Math.floorMod(frame, headerFrames.size()))));
    }

    /**
     * 34: the rank tag in chat, tab and above the head is the LuckPerms prefix. With no prefix it's the plugin's own
     * tag (store or staff rank) when config rank-display.plugin-tag-fallback is on, else nothing.
     */
    private Component rankTag(Player player, PlayerData data, int t, boolean chat) {
        Store store = plugin.store();
        Component lp = store.luckPermsTag(player, data, t);
        if (lp != null) {
            // 35: a worn set repaints the prefix. 36: without one it shines in its own colours. In chat the letters
            // are marked so the pack's shader keeps them moving (set style, or 0 = shine on their own colour).
            if (!chat) return lp;
            var cfg = plugin.getConfig();
            Cosmetic set = cfg.getBoolean("rank-display.cosmetics-recolor", true) ? store.set(data) : null;
            if (set != null) return SetFx.recolor(lp, SetFx.chatId(set));
            return cfg.getBoolean("rank-display.animate", true) ? SetFx.recolor(lp, 0) : lp;
        }
        if (!store.pluginTagFallback()) return Component.empty();
        Component own = store.fxTag(data, t);
        return chat && store.hasDisplayRank(data) ? SetFx.recolor(own, SetFx.chatId(store.set(data))) : own;
    }

    // ------------------------------------------------------------------ %luckperms_prefix%

    private static final Pattern LP_PREFIX = Pattern.compile("%luckperms[_-]prefix%( ?)", Pattern.CASE_INSENSITIVE);
    private static final Pattern LP_SUFFIX = Pattern.compile("( ?)%luckperms[_-]suffix%", Pattern.CASE_INSENSITIVE);
    /** Parsed prefixes and suffixes by their raw text (chat asks from its own thread). */
    private final Map<String, Component> metaParsed = new java.util.concurrent.ConcurrentHashMap<>();

    /** The player's LuckPerms prefix or suffix exactly as set, spaces kept ("" when none). */
    private String meta(Player player, boolean suffix) {
        var ranks = plugin.ranks();
        String raw = ranks == null ? null : ranks.meta(player, suffix);
        return raw == null || raw.isBlank() ? "" : raw;
    }

    private Component metaComponent(String raw) {
        if (raw.isEmpty()) return Component.empty();
        if (metaParsed.size() > 256) metaParsed.clear();
        return metaParsed.computeIfAbsent(raw, com.abyssalgens.rank.RankProvider::parseMeta);
    }

    /** <lp_prefix> and <lp_suffix> for this player. */
    private TagResolver luckPermsResolver(String prefix, String suffix) {
        return TagResolver.resolver(Placeholder.component("lp_prefix", metaComponent(prefix)),
                Placeholder.component("lp_suffix", metaComponent(suffix)));
    }

    /**
     * %luckperms_prefix% and %luckperms_suffix% (written like PlaceholderAPI's, but PlaceholderAPI isn't needed): the
     * LuckPerms prefix or suffix exactly as set, with no animation and no plugin tag when there's none. They become
     * <lp_prefix> / <lp_suffix>. The one space next to them is dropped when they're empty or already end (start) with
     * a space, so "%luckperms_prefix% <name>" never shows a double or a leading space.
     */
    public static String luckPermsTags(String line, String prefix, String suffix) {
        if (line.indexOf('%') < 0) return line;
        line = LP_PREFIX.matcher(line).replaceAll(r -> Matcher.quoteReplacement(prefix.isEmpty() ? ""
                : "<lp_prefix>" + (Character.isWhitespace(prefix.charAt(prefix.length() - 1)) ? "" : r.group(1))));
        return LP_SUFFIX.matcher(line).replaceAll(r -> Matcher.quoteReplacement(suffix.isEmpty() ? ""
                : (Character.isWhitespace(suffix.charAt(0)) ? "" : r.group(1)) + "<lp_suffix>"));
    }

    // ------------------------------------------------------------------ tab

    private Component tps = Component.text("20.0"), mspt = Component.text("0");

    /** Phase 21: the server's TPS (last minute) and MSPT, coloured green / yellow / red. */
    private void serverLoad() {
        double t = Math.min(20, Bukkit.getTPS()[0]);
        double ms = Bukkit.getAverageTickTime();
        String tc = t >= 19.5 ? "#3DDC84" : t >= 17 ? "#FFD54F" : "#FF5252";
        String mc = ms < 40 ? "#3DDC84" : ms < 50 ? "#FFD54F" : "#FF5252";
        tps = Text.parseFresh("<" + tc + ">" + String.format(Locale.ROOT, "%.1f", t));
        mspt = Text.parseFresh("<" + mc + ">" + Math.round(ms));
    }

    /**
     * Phase 21: tab order. Staff are always on top (owner first), then store ranks (best first), then everyone
     * else. Higher number = higher in the list.
     */
    private int listOrder(PlayerData data) {
        Store store = plugin.store();
        Store.StaffRank staff = store.staffRank(data);
        if (staff != null) return 10_000 + staff.index();
        Store.Rank rank = store.rank(data);
        return rank != null ? 1_000 + rank.index() : 0;
    }

    private void tab(Player player, TagResolver ph) {
        var yaml = plugin.store().yaml();
        UUID id = player.getUniqueId();
        PlayerData pd = plugin.data().get(id);
        if (pd != null) {
            int order = listOrder(pd);
            if (player.getPlayerListOrder() != order) player.setPlayerListOrder(order);
        }
        // only send what changed (the tab list is a packet to every player each time)
        String prefix = meta(player, false), suffix = meta(player, true);
        TagResolver all = TagResolver.resolver(ph, luckPermsResolver(prefix, suffix));
        Component name = Text.parse(luckPermsTags(rankStyled(yaml.getString("tab.name", "%luckperms_prefix% <white><name>")), prefix, suffix), all);
        if (!name.equals(lastListName.get(id))) {
            player.playerListName(name);
            lastListName.put(id, name);
        }
        Component[] shared = sharedTab;
        Component header = shared != null ? shared[0] : Text.parse(luckPermsTags(yaml.getString("tab.header", "<title>"), prefix, suffix), all);
        Component footer = shared != null ? shared[1] : Text.parse(luckPermsTags(yaml.getString("tab.footer", ""), prefix, suffix), all);
        Component[] last = lastHeader.get(id);
        if (last == null || !header.equals(last[0]) || !footer.equals(last[1])) {
            player.sendPlayerListHeaderAndFooter(header, footer);
            lastHeader.put(id, new Component[]{header, footer});
        }
    }

    /** 28A: the tab header and footer of this update, when they're the same for everyone (else null). */
    private Component[] sharedTab;
    private static final Set<String> PLAYER_TAGS = Set.of("rank", "name", "prestige", "prestige_tag", "prestige_short",
            "rank_name", "halo", "spark_l", "spark_r", "level", "money");
    private static final Pattern TAG = Pattern.compile("<([a-z_]+)[>:]");

    /**
     * 28A: the default header and footer only show the title, the player count, TPS and MSPT, which are the same
     * for every player: parse them once per update instead of once per player.
     */
    private Component[] sharedTab() {
        var yaml = plugin.store().yaml();
        String header = yaml.getString("tab.header", "<title>"), footer = yaml.getString("tab.footer", "");
        if (perPlayer(header) || perPlayer(footer)) return null;
        TagResolver global = TagResolver.resolver(
                Text.ph("online", Bukkit.getOnlinePlayers().size()),
                Placeholder.component("tps", tps),
                Placeholder.component("mspt", mspt),
                Placeholder.component("title", headerFrames.get(Math.floorMod(frame, headerFrames.size()))));
        return new Component[]{Text.parse(header, global), Text.parse(footer, global)};
    }

    private static boolean perPlayer(String template) {
        if (template.toLowerCase(Locale.ROOT).contains("%luckperms")) return true;
        Matcher m = TAG.matcher(template);
        while (m.find()) if (PLAYER_TAGS.contains(m.group(1))) return true;
        return false;
    }

    private List<Component> titleFrames() {
        List<Component> out = new ArrayList<>();
        for (int i = 0; i < Store.FRAMES; i++) {
            double phase = -1.0 + 2.0 * i / Store.FRAMES;
            out.add(Text.parse("<gradient:#7DF0C4:#F2C14E:#A57BFF:#7DF0C4:" + String.format(Locale.ROOT, "%.3f", phase)
                    + "><bold>ASCENDING GENS</bold></gradient>"));
        }
        return out;
    }

    // ------------------------------------------------------------------ head tag

    private void moveTag(Player player, PlayerData data, boolean refreshText, TagResolver ph, boolean effects) {
        UUID id = player.getUniqueId();
        TextDisplay tag = tags.get(id);
        if (hidden(player)) {
            if (tag != null) removeTag(id);
            return;
        }
        // 30B: never put the tag back on while a teleport is waiting for its chunk (a passenger makes it fail)
        if (com.abyssalgens.util.Teleports.teleporting(player)) return;
        if (tag == null || !tag.isValid() || tag.getWorld() != player.getWorld()) {
            removeTag(id);
            tag = player.getWorld().spawn(anchor(player), TextDisplay.class, d -> {
                d.setPersistent(false);
                d.setBillboard(Display.Billboard.CENTER);
                d.setAlignment(TextDisplay.TextAlignment.CENTER);
                d.setShadowed(true);
                d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                d.setViewRange(0.4f); // about 25 blocks
                // ride = sits on the head (moves with the player, no lag); else follows (the client glides it)
                d.setTeleportDuration((int) PERIOD);
                d.setTransformation(transform(tagY(), 1f));
            });
            if (!showSelf()) player.hideEntity(plugin, tag);
            if (ride()) player.addPassenger(tag);
            tags.put(id, tag);
            lastTag.remove(id);
            refreshText = true;
        } else {
            place(tag, player);
        }
        Cosmetic set = effects ? plugin.store().set(data) : null;
        if (refreshText) {
            if (ph == null) ph = placeholders(player, data, effects);
            String prefix = meta(player, false), suffix = meta(player, true);
            ph = TagResolver.resolver(ph, luckPermsResolver(prefix, suffix));
            String format = luckPermsTags(rankStyled(plugin.store().yaml().getString("nametag.lines", "<rank>")), prefix, suffix);
            // riding hides the normal name (the game does that for anything with a passenger): show it as the bottom
            // line instead, in the rank's colours, unless the lines already have the name
            if (ride() && !format.contains("<name>") && !format.contains("<rank_name>")) format = format + "<newline><rank_name>";
            if (set != null) {
                // 18J: a set adds its halo of symbols on top and a twinkling spark either side of the tag
                format = "<halo><newline>" + format.replaceFirst(Pattern.quote("<rank>"), Matcher.quoteReplacement("<spark_l> <rank> <spark_r>"));
            }
            tagLines.put(id, format.split("<newline>|<br>|\n", -1).length);
            Component text = Text.parse(format, ph);
            if (!text.equals(lastTag.get(id))) {
                tag.text(text);
                lastTag.put(id, text);
            }
        }
        if (set != null) {
            // a slow, smooth bob with a slight swell (the client glides between the two), and a soft breathing
            // glow of the set's colours behind the text
            if (fancyTags.add(id) || tick % 20 == 0) {
                boolean up = (tick / 20) % 2 == 0;
                animate(tag, tagY() + (up ? 0.06 : 0), up ? 1.03f : 1f, 40);
            }
            double breathe = 0.5 + 0.5 * Math.sin(tick * 0.08);
            List<String> colors = set.colors();
            int c = SetFx.mix(SetFx.mix(SetFx.rgb(colors.get(Math.floorMod(tick / 40, colors.size()))),
                    SetFx.rgb(colors.get(Math.floorMod(tick / 40 + 1, colors.size()))), (tick % 40) / 40.0), 0x000000, 0.45);
            tag.setBackgroundColor(Color.fromARGB((int) (14 + 34 * breathe), (c >> 16) & 255, (c >> 8) & 255, c & 255));
        } else if (fancyTags.remove(id)) {
            animate(tag, tagY(), 1f, 6);
            tag.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
        }
    }

    /** A ring of the set's colours slowly circling the tag, with the set's own particle drifting off it now and then. */
    private void particles(Player player, PlayerData data) {
        Cosmetic set = plugin.store().set(data);
        if (set == null || hidden(player) || tick % 2 != 0) return;
        World world = player.getWorld();
        SetFx.Theme theme = SetFx.theme(set);
        Location mid = player.getLocation().add(0, player.getHeight() + tagY() + LINE * tagLines.getOrDefault(player.getUniqueId(), 2) / 2.0, 0);
        List<String> colors = set.colors();
        double turn = tick * 0.16;
        for (int k = 0; k < 2; k++) {
            double a = turn + Math.PI * k;
            Color c = Color.fromRGB(SetFx.rgb(colors.get(Math.floorMod(tick / 10 + k, colors.size()))));
            world.spawnParticle(Particle.DUST, mid.clone().add(Math.cos(a) * 0.6, Math.sin(tick * 0.08 + k * 2) * 0.12, Math.sin(a) * 0.6),
                    1, 0, 0, 0, 0, new Particle.DustOptions(c, 0.6f));
        }
        if (theme.particle() != null && theme.particleEvery() > 0 && tick % (theme.particleEvery() * 2) == 0) {
            ThreadLocalRandom r = ThreadLocalRandom.current();
            world.spawnParticle(theme.particle(), mid.clone().add(r.nextDouble(-0.5, 0.5), r.nextDouble(0.1, 0.45), r.nextDouble(-0.5, 0.5)),
                    1, 0, 0, 0, 0);
        }
    }

    /**
     * Older store.yml files colour the prestige a fixed purple: swap those bits for the rank-coloured
     * placeholders (so ranked players get their prestige in their rank's animated colours).
     */
    private static String rankStyled(String line) {
        return line.replace("<#B388FF>✦ Prestige <prestige>", "<prestige_tag>")
                .replace("<#B388FF>P<prestige></#B388FF>", "<prestige_short>")
                .replace("<white><name>", "<rank_name>");
    }

    /**
     * Where the head tag and chat bubble sit: the top of the player's head. They used to ride the player as passengers,
     * but the game hides the normal name of anything that has a passenger, so now they follow instead.
     */
    private static Location anchor(Player player) {
        Location l = player.getLocation().add(0, player.getHeight(), 0);
        l.setYaw(0);
        l.setPitch(0);
        return l;
    }

    /**
     * store.yml nametag.ride (default true): the tag and bubbles ride the player, so they never lag behind; the
     * normal name is then hidden by the game and shown in the tag instead. false = they follow the player.
     */
    private boolean ride() {
        return plugin.store().yaml().getBoolean("nametag.ride", true);
    }

    /** Keeps a display on the player: back on the head if a teleport took it off, or moved along in follow mode. */
    private void place(Display d, Player player) {
        if (ride()) {
            // teleports take passengers off: put it back (never while a teleport is waiting, 30B)
            if (d.getVehicle() != player && !com.abyssalgens.util.Teleports.teleporting(player)) {
                if (d.getVehicle() != null) d.getVehicle().removePassenger(d);
                d.teleport(anchor(player));
                player.addPassenger(d);
            }
            return;
        }
        if (d.getVehicle() != null) d.getVehicle().removePassenger(d);
        Location to = anchor(player);
        if (d.getLocation().distanceSquared(to) > 1.0E-4) d.teleport(to);
    }

    /** Height of the tag over the head: where the normal name was when riding (it shows the name), else above it. */
    private double tagY() {
        return ride() ? Math.max(0, offset() - 0.3) : offset();
    }

    /** Height above the head for the tag: just above the vanilla name. */
    private double offset() {
        return plugin.store().yaml().getDouble("nametag.offset", 0.55);
    }

    private static Transformation transform(double y, float scale) {
        return new Transformation(new Vector3f(0, (float) y, 0), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f());
    }

    /** Moves/scales a display smoothly over `ticks` (the client does the in-between). */
    private static void animate(TextDisplay d, double y, float scale, int ticks) {
        d.setInterpolationDelay(0);
        d.setInterpolationDuration(ticks);
        d.setTransformation(transform(y, scale));
    }

    private void removeTag(UUID id) {
        TextDisplay d = tags.remove(id);
        lastTag.remove(id);
        fancyTags.remove(id);
        if (d != null) d.remove();
    }

    // ------------------------------------------------------------------ chat bubbles

    /** Just above the head tag (the tag grows upwards, one LINE per line). */
    private double bubbleY(UUID id) {
        if (!on("nametag.enabled") || !tags.containsKey(id)) return tagY();
        return tagY() + LINE * tagLines.getOrDefault(id, 2) + 0.16;
    }

    private void showBubble(Player player, String message) {
        if (!player.isOnline() || hidden(player) || com.abyssalgens.util.Teleports.teleporting(player)) return; // 30B
        PlayerData data = plugin.data().get(player.getUniqueId());
        Cosmetic set = data == null ? null : plugin.store().set(data);
        if (set == null || message.isBlank()) return;
        UUID id = player.getUniqueId();
        removeBubble(id);
        int max = Math.max(10, plugin.store().yaml().getInt("chat-bubbles.max-length", 90));
        String text = message.strip();
        if (text.codePointCount(0, text.length()) > max) text = text.substring(0, text.offsetByCodePoints(0, max - 1)) + "…";
        // longer messages stay up longer: 3 to 8 seconds
        int life = Math.max(30, Math.min(80, 30 + text.length() / 2));
        int bg = SetFx.mix(SetFx.rgb(set.colors().get(0)), 0x000000, 0.72);
        double y = bubbleY(id);
        String shown = text;
        TextDisplay d = player.getWorld().spawn(anchor(player), TextDisplay.class, e -> {
            e.setPersistent(false);
            e.setTeleportDuration((int) PERIOD);
            e.setBillboard(Display.Billboard.CENTER);
            e.setAlignment(TextDisplay.TextAlignment.CENTER);
            e.setShadowed(true);
            e.setLineWidth(170);
            e.setViewRange(0.4f);
            e.setBackgroundColor(Color.fromARGB(150, (bg >> 16) & 255, (bg >> 8) & 255, bg & 255));
            e.setTransformation(transform(y - 0.1, 0.2f));
            e.text(bubbleText(set, shown, fx));
        });
        if (!showSelf()) player.hideEntity(plugin, d);
        if (ride()) player.addPassenger(d);
        bubbles.put(id, new Bubble(d, text, set, life));
    }

    private static Component bubbleText(Cosmetic set, String text, int t) {
        SetFx.Theme theme = SetFx.theme(set);
        return Component.text()
                .append(SetFx.spark(theme, set.colors(), t, false)).append(Component.text(" "))
                .append(SetFx.paint(theme, set.colors(), text, t, false))
                .append(Component.text(" ")).append(SetFx.spark(theme, set.colors(), t, true))
                .build();
    }

    /** Pops each bubble in with a little bounce, bobs it, keeps its letters moving, then floats it up and away. */
    private void updateBubbles(boolean newFrame) {
        for (UUID id : new ArrayList<>(bubbles.keySet())) {
            Bubble b = bubbles.get(id);
            Player p = Bukkit.getPlayer(id);
            TextDisplay d = b.display;
            if (p == null || !d.isValid() || hidden(p) || d.getWorld() != p.getWorld()) {
                removeBubble(id);
                continue;
            }
            place(d, p);
            b.age++;
            if (b.age >= b.life) {
                removeBubble(id);
                continue;
            }
            double y = bubbleY(id);
            if (b.age == 1) animate(d, y + 0.03, 1.12f, 3);
            else if (b.age == 3) animate(d, y, 1f, 3);
            else if (b.age >= b.life - 4 && !b.closing) {
                b.closing = true;
                animate(d, y + 0.4, 0.01f, 8);
            } else if (!b.closing && b.age > 3 && (b.age - 3) % 20 == 0) {
                animate(d, y + ((b.age - 3) / 20 % 2 == 1 ? 0.05 : 0), 1f, 40);
            }
            if (newFrame) d.text(bubbleText(b.set, b.text, fx));
        }
    }

    private void removeBubble(UUID id) {
        Bubble b = bubbles.remove(id);
        if (b != null) b.display.remove();
    }

    // ------------------------------------------------------------------ chat

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (!on("chat.enabled")) return;
        Player player = event.getPlayer();
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;
        // 18J: the line is drawn letter by letter at the moment it's sent (chat lines can't move once they're
        // in the chat box; the bubble above the head is the part that keeps moving)
        int t = fx;
        Store store = plugin.store();
        // 18K: the letters are marked so the resource pack's text shader keeps them moving in the chat box
        int live = SetFx.chatId(store.set(data));
        Component rank = rankTag(player, data, t, true);
        TextColor color = TextColor.fromHexString(store.chatColor(data));
        String format = store.yaml().getString("chat.format", "<rank> <prestige> <name><dark_gray> » </dark_gray><message>");
        // older store.yml files have no <prestige>: put it just left of the name
        if (!format.contains("<prestige>") && !format.contains("<realm>")) format = format.replace("<name>", "<realm> <name>");
        // the old seasonal rank tags are gone (crates give real ranks for a week now): <season> shows nothing
        Component season = Component.empty();
        String lpPrefix = meta(player, false), lpSuffix = meta(player, true);
        TagResolver lp = luckPermsResolver(lpPrefix, lpSuffix);
        String finalFormat = luckPermsTags(format, lpPrefix, lpSuffix);
        // 10B: name and prestige in the rank's animated colours (staff first, then store rank)
        boolean ranked = store.hasDisplayRank(data);
        Cosmetic set = store.set(data);
        SetFx.Theme theme = store.theme(data);
        String shown = shownName(player, data);
        Component name = !ranked ? Component.text(shown).color(TextColor.color(0xFFFFFF))
                : SetFx.recolor(store.fx(data, t - 2, shown, false, "#FFFFFF"), live);
        // a /nick shows the real name on hover
        String realName = data.nick() != null ? "<gray>Nickname of <white>" + player.getName() : null;
        if (set != null) {
            // hover the name to see which set it is
            name = name.hoverEvent(HoverEvent.showText(Text.parse((realName != null ? realName + "\n" : "") + set.styled(t)
                    + "\n<gray>Rank Style • Chat Color • Glow" + "\n<dark_gray>Won from the Christmas Case")));
        } else if (realName != null) {
            name = name.hoverEvent(HoverEvent.showText(Text.parse(realName)));
        }
        String prestigeFormat = store.yaml().getString("chat.prestige-format", "<bold>✦<p></bold>");
        Component prestige;
        if (ranked) {
            String plainPrestige = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                    .serialize(Text.parse(prestigeFormat, Text.ph("p", Format.compact(data.prestige()))));
            prestige = SetFx.recolor(store.fx(data, t - 4, plainPrestige, prestigeFormat.contains("<bold>"), store.chatColor(data)), live);
        } else {
            prestige = Text.parse(store.styled(data, frame, prestigeFormat, store.chatColor(data)),
                    Text.ph("p", Format.compact(data.prestige())));
        }
        // 18A: a set's Chat Color, else staff chat, colours the whole message. 18J: letter by letter in the set's
        // own style, with its spark in front.
        Store.StaffRank staffRank = store.staffRank(data);
        List<String> gradient = set != null ? set.colors() : staffRank != null && staffRank.chat() ? store.colors(data) : null;
        String plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(event.message());
        Component styledMessage = null;
        if (gradient != null) {
            Component painted = SetFx.paintLive(theme, gradient, plain, t - 6, false, live);
            styledMessage = set == null ? painted
                    : Component.text().append(SetFx.recolor(SetFx.chatSpark(theme, gradient, t), live))
                    .append(Component.text(" ")).append(painted).build();
        }
        // a GG during a GG wave: moving rainbow letters with a glow, whoever says it
        GgWave wave = plugin.ggWave();
        if (wave != null && wave.active() && GgWave.isGg(plain)) styledMessage = GgWave.paint(plain, t);
        Component staffMessage = styledMessage;
        Component finalName = name;
        event.renderer((source, displayName, message, viewer) -> Text.parse(finalFormat,
                Placeholder.component("rank", rank),
                Placeholder.component("prestige", prestige),
                Placeholder.component("realm", plugin.realms() == null ? Component.empty() : plugin.realms().chatTag(data)),
                Placeholder.component("season", season),
                Placeholder.component("name", finalName),
                lp,
                Placeholder.component("message", staffMessage != null ? staffMessage
                        : color == null ? message : message.colorIfAbsent(color))));
        if (set != null && on("chat-bubbles.enabled")) {
            Bukkit.getScheduler().runTask(plugin, () -> showBubble(player, plain));
        }
    }

    // ------------------------------------------------------------------ joins

    /** Commands from other plugins may teleport (/spawn, /warp, /tp): free the player from the head tag first. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommand(org.bukkit.event.player.PlayerCommandPreprocessEvent event) {
        com.abyssalgens.util.Teleports.detachTags(event.getPlayer());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player joined = event.getPlayer();
        // the new player must not see their own tag or bubble; everyone else's are visible by default
        if (showSelf()) return;
        TextDisplay own = tags.get(joined.getUniqueId());
        if (own != null) joined.hideEntity(plugin, own);
        Bubble bubble = bubbles.get(joined.getUniqueId());
        if (bubble != null) joined.hideEntity(plugin, bubble.display);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        removeTag(id);
        removeBubble(id);
        // 34: save their LuckPerms staff rank one last time (used while they're offline), then drop the cache
        plugin.store().forgetStaff(id);
        plugin.store().staffRank(plugin.data().get(id));
        plugin.store().forgetStaff(id);
        plugin.store().perks().forget(id);
        plugin.multipliers().forgetNodes(id);
        tagLines.remove(id);
        lastListName.remove(id);
        lastHeader.remove(id);
    }

    @EventHandler
    public void onWorld(PlayerChangedWorldEvent event) {
        removeTag(event.getPlayer().getUniqueId());
        removeBubble(event.getPlayer().getUniqueId());
    }
}
