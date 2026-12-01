package org.terraform.coregen.bukkit;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.jetbrains.annotations.NotNull;
import org.terraform.data.SimpleChunkLocation;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Changes to chunks that aren't loaded, or don't exist yet. They are kept in a
 * file in the world's folder while the world isn't loaded.
 */
final class PendingChanges<E> {
    // Ends every line, so that a line that was cut off can be told apart
    private static final String LINE_END = ";";

    private final @NotNull String name;
    private final @NotNull String fileName;
    private final @NotNull Function<E, String> writer;
    private final @NotNull Function<String, E> reader;
    private final @NotNull BiConsumer<World, E> applier;

    private final Map<SimpleChunkLocation, List<E>> cache = new HashMap<>();
    // Goes up after a flush, as the changes stay in the cache until they're applied
    private long flushAt = TConfig.c.DEVSTUFF_FLUSH_PATCHER_CACHE_FREQUENCY;

    /**
     * @param writer has to start with the x, y and z of the block, with spaces between them
     */
    PendingChanges(@NotNull String name,
                   @NotNull String fileName,
                   @NotNull Function<E, String> writer,
                   @NotNull Function<String, E> reader,
                   @NotNull BiConsumer<World, E> applier)
    {
        this.name = name;
        this.fileName = fileName;
        this.writer = writer;
        this.reader = reader;
        this.applier = applier;
    }

    void push(@NotNull SimpleChunkLocation chunk, @NotNull E change) {
        boolean first;
        boolean full;
        synchronized (this) {
            first = !cache.containsKey(chunk);
            cache.computeIfAbsent(chunk, k -> new ArrayList<>()).add(change);
            full = cache.size() > flushAt;
        }
        // Once is enough, as everything is applied when the chunk loads later
        if (first) {
            applyIfLoaded(chunk);
        }
        if (full) {
            flush();
        }
    }

    /**
     * Applies the changes to this chunk on its next tick if it's loaded. Waiting any
     * longer could place them over something a player built.
     */
    void applyIfLoaded(@NotNull SimpleChunkLocation chunk) {
        World world = Bukkit.getWorld(chunk.getWorld());
        if (world == null || !has(chunk) || !TerraformGeneratorPlugin.get().isEnabled()) {
            return;
        }
        try {
            TerraformGeneratorPlugin.taskScheduler.execRegion(world, chunk.getX(), chunk.getZ(), () -> {
                if (Bukkit.getWorld(chunk.getWorld()) == world && world.isChunkLoaded(chunk.getX(), chunk.getZ())) {
                    apply(world, chunk);
                }
            });
        }
        catch (IllegalPluginAccessException e) {
            // The plugin is being disabled, which saves the changes
        }
    }

    void flush() {
        List<SimpleChunkLocation> chunks;
        synchronized (this) {
            chunks = new ArrayList<>(cache.keySet());
            flushAt = (long) cache.size() + TConfig.c.DEVSTUFF_FLUSH_PATCHER_CACHE_FREQUENCY;
        }
        if (chunks.isEmpty() || !TerraformGeneratorPlugin.get().isEnabled()) {
            return;
        }
        TerraformGeneratorPlugin.logger.info("[" + name + "] Flushing repairs (" + chunks.size() + " chunks)");
        // Not inside the lock, as this can load chunks, which needs the lock on other threads
        try {
            for (SimpleChunkLocation chunk : chunks) {
                World world = Bukkit.getWorld(chunk.getWorld());
                if (world != null && has(chunk)) {
                    TerraformGeneratorPlugin.taskScheduler.execAsyncRegion(world, chunk.getX(), chunk.getZ(), () -> {
                        if (Bukkit.getWorld(chunk.getWorld()) == world && has(chunk)) {
                            // Before taking the changes, as generating it can add more
                            world.getChunkAt(chunk.getX(), chunk.getZ());
                            apply(world, chunk);
                        }
                    });
                }
            }
        }
        catch (IllegalPluginAccessException e) {
            // The plugin is being disabled, which saves the changes
        }
    }

    private synchronized boolean has(@NotNull SimpleChunkLocation chunk) {
        return cache.containsKey(chunk);
    }

    void apply(@NotNull World world, @NotNull SimpleChunkLocation chunk) {
        List<E> changes;
        synchronized (this) {
            changes = cache.remove(chunk);
            flushAt = Math.min(flushAt, (long) cache.size() + TConfig.c.DEVSTUFF_FLUSH_PATCHER_CACHE_FREQUENCY);
        }
        if (changes != null) {
            changes.forEach(change -> applier.accept(world, change));
        }
    }

    /**
     * Moves this world's changes to its file. Every line has the seed, so that it
     * isn't used if the world is made again with another one.
     */
    synchronized void save(@NotNull World world) {
        List<String> lines = new ArrayList<>();
        cache.entrySet().removeIf(entry -> {
            if (!entry.getKey().getWorld().equals(world.getName())) {
                return false;
            }
            entry.getValue().forEach(change -> lines.add(world.getSeed() + " " + writer.apply(change) + LINE_END));
            return true;
        });
        if (lines.isEmpty()) {
            return;
        }
        // Don't continue a line that was cut off
        lines.add(0, "");
        Path file = getFile(world);
        try {
            Files.write(file, lines, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        catch (IOException e) {
            TerraformGeneratorPlugin.logger.error("Could not save pending changes to " + file + ": " + e);
        }
    }

    /**
     * The file is removed before anything in it is used, so that old changes can't
     * be applied again over something a player built.
     */
    synchronized void load(@NotNull World world) {
        // Left from a world with this name that was unloaded, maybe with another seed
        cache.keySet().removeIf(chunk -> chunk.getWorld().equals(world.getName()));
        Path file = getFile(world);
        if (!Files.exists(file)) {
            return;
        }
        String text;
        try {
            // Unlike readAllLines, this doesn't fail if part of the file is damaged
            text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            Files.delete(file);
        }
        catch (IOException e) {
            TerraformGeneratorPlugin.logger.error("Could not load pending changes from " + file + ": " + e);
            return;
        }
        String seed = world.getSeed() + " ";
        int skipped = 0;
        for (String line : text.lines().toList()) {
            if (line.isEmpty()) {
                continue;
            }
            try {
                if (!line.startsWith(seed) || !line.endsWith(LINE_END)) {
                    throw new IllegalArgumentException();
                }
                String entry = line.substring(seed.length(), line.length() - LINE_END.length());
                String[] coords = entry.split(" ");
                SimpleChunkLocation chunk = new SimpleChunkLocation(world.getName(),
                        Integer.parseInt(coords[0]), 0, Integer.parseInt(coords[2]));
                E change = reader.apply(entry);
                cache.computeIfAbsent(chunk, k -> new ArrayList<>()).add(change);
            }
            catch (IllegalArgumentException | IndexOutOfBoundsException e) {
                skipped++;
            }
        }
        if (skipped > 0) {
            TerraformGeneratorPlugin.logger.error("Skipped " + skipped + " pending changes in " + file
                                                  + ", they were damaged or of another seed.");
        }
    }

    private @NotNull Path getFile(@NotNull World world) {
        return world.getWorldFolder().toPath().resolve(fileName);
    }
}
