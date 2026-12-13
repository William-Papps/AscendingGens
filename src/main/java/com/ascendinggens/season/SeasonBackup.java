package com.ascendinggens.season;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * The season backup: one zip with the plugin data, the Domain worlds and the main world's player files
 * (inventories, ender chests). Restoring moves everything it replaces aside first, so a restore can be undone too.
 * Pure Java (no Bukkit), so it is unit-tested.
 */
public final class SeasonBackup {

    private SeasonBackup() {}

    /** A folder to back up, stored under {@code prefix/} in the zip. */
    public record Source(String prefix, File dir) {}

    /** Zips every source (files skipped by {@code skip} aren't included). Returns the number of files written. */
    public static int zip(List<Source> sources, File out, Predicate<Path> skip) throws IOException {
        out.getParentFile().mkdirs();
        File tmp = new File(out.getPath() + ".part");
        int files = 0;
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(tmp.toPath()))) {
            for (Source s : sources) {
                if (!s.dir().isDirectory()) continue;
                Path root = s.dir().toPath();
                List<Path> paths;
                try (Stream<Path> walk = Files.walk(root)) { paths = walk.filter(Files::isRegularFile).toList(); }
                for (Path p : paths) {
                    if (skip.test(p) || p.toAbsolutePath().equals(tmp.toPath().toAbsolutePath())) continue;
                    String name = s.prefix() + "/" + root.relativize(p).toString().replace('\\', '/');
                    zip.putNextEntry(new ZipEntry(name));
                    try {
                        Files.copy(p, zip);
                    } catch (IOException e) {
                        // a file that vanished or is locked (e.g. session.lock) is skipped, everything else is fatal
                        if (!p.getFileName().toString().equals("session.lock")) throw e;
                    }
                    zip.closeEntry();
                    files++;
                }
            }
        }
        Files.move(tmp.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
        return files;
    }

    /** How many files the zip holds under each prefix (also proves the zip can be read). */
    public static Map<String, Integer> contents(File zipFile) throws IOException {
        Map<String, Integer> out = new LinkedHashMap<>();
        try (ZipFile z = new ZipFile(zipFile)) {
            z.stream().forEach(e -> {
                String prefix = e.getName().contains("/") ? e.getName().substring(0, e.getName().indexOf('/')) : "";
                out.merge(prefix, 1, Integer::sum);
            });
        }
        return out;
    }

    /**
     * Restores the zip: for each prefix, its top-level entries replace the same files / folders in the target
     * directory. Every entry is checked first (known prefix, no path leaving its target); only then is what gets
     * replaced moved to {@code aside/<prefix>/}. If extraction fails, everything is put back as it was. Returns the
     * files written.
     */
    public static int restore(File zipFile, Map<String, File> targets, File aside) throws IOException {
        Map<String, Path> bases = new LinkedHashMap<>();
        targets.forEach((k, v) -> bases.put(k, v.getAbsoluteFile().toPath().normalize()));
        record Item(ZipEntry entry, Path dest) {}
        List<Item> items = new ArrayList<>();
        Map<Path, Path> topLevel = new LinkedHashMap<>();     // item to replace -> where it is kept aside
        try (ZipFile z = new ZipFile(zipFile)) {
            // 1. check everything before touching anything
            for (ZipEntry e : z.stream().toList()) {
                if (e.isDirectory()) continue;
                String[] parts = e.getName().split("/", 3);
                Path base = parts.length < 2 ? null : bases.get(parts[0]);
                if (base == null) continue;
                Path dest = base.resolve(e.getName().substring(parts[0].length() + 1)).normalize();
                if (!dest.startsWith(base) || dest.equals(base)) throw new IOException("unsafe path in backup: " + e.getName());
                items.add(new Item(e, dest));
                Path top = base.resolve(parts[1]).normalize();
                topLevel.putIfAbsent(top, aside.getAbsoluteFile().toPath().resolve(parts[0]).resolve(parts[1]));
            }
            // 2. move aside what will be replaced
            List<Path[]> moved = new ArrayList<>();
            try {
                for (var e : topLevel.entrySet()) {
                    if (!Files.exists(e.getKey())) continue;
                    Files.createDirectories(e.getValue().getParent());
                    Files.move(e.getKey(), e.getValue(), StandardCopyOption.REPLACE_EXISTING);
                    moved.add(new Path[]{e.getKey(), e.getValue()});
                }
                // 3. extract
                int written = 0;
                for (Item it : items) {
                    Files.createDirectories(it.dest().getParent());
                    try (InputStream in = z.getInputStream(it.entry()); OutputStream out = Files.newOutputStream(it.dest())) {
                        in.transferTo(out);
                    }
                    written++;
                }
                return written;
            } catch (IOException | RuntimeException failure) {
                // roll back: remove what was extracted, put back what was moved aside
                for (Path top : topLevel.keySet()) deleteTree(top);
                for (Path[] m : moved) {
                    try { Files.move(m[1], m[0], StandardCopyOption.REPLACE_EXISTING); } catch (IOException ignored) { }
                }
                throw failure;
            }
        }
    }

    private static void deleteTree(Path p) {
        if (!Files.exists(p)) return;
        try (Stream<Path> walk = Files.walk(p)) {
            for (Path x : walk.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(x);
        } catch (IOException ignored) {
            // best effort
        }
    }
}
