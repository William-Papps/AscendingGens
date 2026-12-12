package com.abyssalgens.world;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Text;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sends the AscendingGens resource pack (Omnitool skin textures) on join, from config.yml -> resource-pack.
 * If the url is empty the pack can still come from Minehut's server.properties; then only "enabled" matters.
 *
 * 24B: on start (and with /abyss pack) the server downloads the pack from the url and works out its real SHA-1.
 * If config.yml's sha1 doesn't match the file (a new pack uploaded but only the url or only the sha1 changed), the
 * client would refuse the whole pack and every custom texture would be missing. Now the real hash is sent instead,
 * and admins are told what to fix.
 */
public final class ResourcePack implements Listener {

    private static final UUID PACK_ID = UUID.nameUUIDFromBytes("abyssalgens:pack".getBytes());
    /** mc-packs.net download links have the pack's SHA-1 in them: .../pack/<sha1>.zip */
    private static final Pattern URL_HASH = Pattern.compile("/([0-9a-fA-F]{40})\\.zip");

    private final AbyssalGens plugin;
    /** The SHA-1 of the file the url really serves (null until checked or if the check failed). */
    private volatile String realSha;
    private volatile String checkedUrl;
    /** What admins are told when they join, or null if everything matches. */
    private volatile String problem;
    /**
     * 45: whether the pack at checkedUrl has the textured sidebar (font abyssal:board): null until a check could read
     * the pack. An older pack at the link would show boxes where the sidebar art should be.
     */
    private volatile Boolean boardInPack;
    static final String BOARD_FONT = "assets/abyssal/font/board.json";

    public ResourcePack(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    private String url() {
        return plugin.getConfig().getString("resource-pack.url", "").trim();
    }

    private String configSha() {
        return plugin.getConfig().getString("resource-pack.sha1", "").trim().toLowerCase();
    }

    public boolean sends() {
        return plugin.getConfig().getBoolean("resource-pack.enabled", false) && !url().isEmpty();
    }

    /**
     * 45: false only when the last check read the pack at the current url and it has no sidebar art (an older pack).
     * Unknown (no url, not checked yet, the server couldn't download it) counts as yes.
     */
    public boolean hasSidebarArt() {
        Boolean has = boardInPack;
        return has == null || !url().equals(checkedUrl) || has;
    }

    /** The hash sent to players: the real one if we know it, else config.yml's. */
    private String sha() {
        String real = realSha;
        if (real != null && url().equals(checkedUrl)) return real;
        return configSha();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (problem != null && plugin.store().isAdmin(player)) {
            String msg = problem;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) Text.send(plugin, player, "<red><bold>Resource pack:</bold> <gray>" + msg);
            }, 60L);
        }
        if (!sends()) return;
        // a moment after joining, so the client is ready for it
        Bukkit.getScheduler().runTaskLater(plugin, () -> { if (player.isOnline()) send(player); }, 20L);
    }

    public void send(Player player) {
        String sha1 = sha();
        try {
            if (sha1.length() != 40) {
                // without the hash the client re-downloads the pack every join
                plugin.getLogger().warning("resource-pack.sha1 is missing or wrong in config.yml (see resourcepack/AscendingGens-Pack.sha1.txt).");
                sha1 = "";
            }
            ResourcePackInfo info = ResourcePackInfo.resourcePackInfo(PACK_ID, URI.create(url()), sha1);
            player.sendResourcePacks(ResourcePackRequest.resourcePackRequest()
                    .packs(info)
                    .required(plugin.getConfig().getBoolean("resource-pack.required", false))
                    .replace(true)
                    .prompt(Text.parse(plugin.getConfig().getString("resource-pack.prompt",
                            "<gradient:#7DF0C4:#F2C14E><bold>AscendingGens</bold></gradient> <gray>uses a small pack for its art and menus.")))
                    .build());
        } catch (Exception e) {
            plugin.getLogger().warning("Could not send the resource pack (" + url() + "): " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ 24B: check the pack at the url

    /**
     * Downloads the pack from the url (off the main thread), works out its SHA-1 and compares it with config.yml.
     * Reports to `to` (or only the console when null). With resend, sends the pack to everyone online afterwards.
     */
    public void check(CommandSender to, boolean resend) {
        String url = url();
        if (!plugin.getConfig().getBoolean("resource-pack.enabled", false)) {
            problem = null;
            report(to, "<yellow>resource-pack.enabled is false in config.yml, so no pack is sent and custom textures are off. Set it to true.");
            return;
        }
        if (url.isEmpty()) {
            problem = null;
            report(to, "<yellow>resource-pack.url is empty in config.yml. Upload resourcepack/AscendingGens-Pack.zip (mc-packs.net) and put its download link there.");
            return;
        }
        String config = configSha();
        report(to, "<gray>Checking the pack at <white>" + url + "<gray>...");
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String real = null, error = null;
            long size = 0;
            boolean zip = false, board = false;
            try {
                HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
                        .connectTimeout(Duration.ofSeconds(15)).build();
                HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(90))
                        .header("User-Agent", "AscendingGens-PackCheck").GET().build();
                HttpResponse<InputStream> res = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
                if (res.statusCode() != 200) {
                    error = "the link gave HTTP " + res.statusCode() + " (the file is missing or the link is wrong)";
                    res.body().close();
                } else {
                    byte[] body;
                    try (InputStream in = res.body()) {
                        body = in.readAllBytes();
                    }
                    size = body.length;
                    zip = size >= 2 && body[0] == 'P' && body[1] == 'K';
                    real = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(body));
                    // 45: does this pack have the textured sidebar?
                    if (zip) {
                        try (java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(body))) {
                            java.util.zip.ZipEntry e;
                            while ((e = z.getNextEntry()) != null) {
                                if (e.getName().equals(BOARD_FONT)) { board = true; break; }
                            }
                        } catch (Exception ignored) {
                            board = true; // can't tell: don't hold the sidebar back
                        }
                    }
                }
            } catch (Exception e) {
                error = "couldn't download it (" + e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()) + ")";
            }
            String fReal = real, fError = error;
            long fSize = size;
            boolean fZip = zip, fBoard = board;
            Bukkit.getScheduler().runTask(plugin, () -> finishCheck(to, url, config, fReal, fSize, fZip, fBoard, fError, resend));
        });
    }

    private void finishCheck(CommandSender to, String url, String config, String real, long size, boolean zip,
                             boolean board, String error, boolean resend) {
        // 45: what this pack holds decides whether players can get the textured sidebar
        boardInPack = error == null && zip ? board : null;
        if (error == null && zip) checkedUrl = url;
        plugin.boards().refreshSkins();
        if (error != null) {
            problem = "The pack link doesn't work: " + error + ". Players get no custom textures. Check resource-pack.url, then /abyss pack.";
            report(to, "<red>" + problem);
            return;
        }
        if (!zip) {
            problem = "The pack link doesn't give a zip file (it may be a web page, not the direct download link). "
                    + "Use the direct download link in resource-pack.url, then /abyss pack.";
            report(to, "<red>" + problem);
            return;
        }
        realSha = real;
        checkedUrl = url;
        String mb = String.format("%.2f MB", size / 1048576.0);
        if (real.equals(config)) {
            problem = null;
            report(to, "<green>The pack is OK <dark_gray>(" + mb + ", SHA-1 " + real + ")<green>. Players get it on join.");
            if (!board) {
                problem = "The pack at the link is older than this plugin: it has no textured sidebar, so players keep the "
                        + "plain sidebar. Upload the new resourcepack/AscendingGens-Pack.zip and put its link and sha1 in config.yml, "
                        + "then /abyss reload and /abyss pack.";
                report(to, "<yellow>" + problem);
            }
        } else {
            StringBuilder sb = new StringBuilder("config.yml's sha1 (" + (config.isEmpty() ? "empty" : config)
                    + ") doesn't match the pack at the link (" + real + "). ");
            Matcher m = URL_HASH.matcher(url);
            if (m.find() && !m.group(1).equalsIgnoreCase(config)) {
                sb.append("The link is for an older or different upload than the sha1. ");
            }
            sb.append("Players would have had no textures. The server now sends the right hash, but put sha1: ")
                    .append(real).append(" in config.yml (or, if you uploaded a newer pack, update BOTH url and sha1).");
            problem = sb.toString();
            report(to, "<yellow>" + problem);
        }
        if (resend && sends()) {
            for (Player p : Bukkit.getOnlinePlayers()) send(p);
            report(to, "<gray>Sent the pack again to everyone online.");
        }
    }

    private void report(CommandSender to, String mini) {
        plugin.getLogger().info("[pack] " + net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(Text.parse(mini)));
        if (to != null && !(to instanceof org.bukkit.command.ConsoleCommandSender)) Text.send(plugin, to, mini);
    }

    @EventHandler
    public void onStatus(PlayerResourcePackStatusEvent event) {
        // 45: the textured sidebar waits for this (also for a pack sent by server.properties)
        plugin.boards().packStatus(event.getPlayer(), event.getStatus());
        if (!sends()) return;
        switch (event.getStatus()) {
            case DECLINED -> Text.send(plugin, event.getPlayer(),
                    "<gray>You declined the pack, so Omnitool skins will look odd. Turn it on in <white>Multiplayer → Edit → Server Resource Packs<gray>.");
            case FAILED_DOWNLOAD, INVALID_URL, FAILED_RELOAD, DISCARDED -> {
                plugin.getLogger().warning(event.getPlayer().getName() + " could not load the resource pack: " + event.getStatus()
                        + " (run /abyss pack to check it)");
                Text.send(plugin, event.getPlayer(), "<red>The resource pack didn't load (" + event.getStatus().name().toLowerCase().replace('_', ' ')
                        + "). <gray>Rejoin to try again. If it keeps happening, tell an admin.");
                for (Player p : Bukkit.getOnlinePlayers()) {
                    if (p != event.getPlayer() && plugin.store().isAdmin(p)) {
                        Text.send(plugin, p, "<red>" + event.getPlayer().getName() + "'s resource pack failed (" + event.getStatus() + "). <gray>Run <white>/abyss pack<gray>.");
                    }
                }
            }
            default -> { }
        }
    }
}
