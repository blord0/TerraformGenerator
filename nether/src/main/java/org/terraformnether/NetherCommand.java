package org.terraformnether;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.generator.structure.GeneratedStructure;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

/**
 * Administrative and diagnostic command handler for /terranether (alias /tn).
 */
public final class NetherCommand implements CommandExecutor, TabCompleter {

    private static final int MAX_SLICE_IMAGE_WIDTH = 1024;
    private static final int MAX_STATS_CHUNKS = 10_000;
    // Chunks per side of the world border, from 0
    private static final int MAX_CHUNK_COORD = 1_875_000;
    // Of the 50 ms a tick has, how much stats may use
    private static final long STATS_NANOS_PER_TICK = 25_000_000L;
    private static final int STATS_CHUNKS_AHEAD = 32;
    private static final List<String> SUBCOMMANDS = List.of("info", "reload", "locate", "stats", "slice");
    private static final int LOCATE_REACH = 10_000;

    private final TerraformNetherPlugin plugin;
    private boolean statsRunning;

    public NetherCommand(TerraformNetherPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String[] args) {
        if (args.length == 0) {
            sendUsage(sender, label);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        return switch (sub) {
            case "info" -> handleInfo(sender);
            case "reload" -> handleReload(sender);
            case "locate" -> handleLocate(sender, args);
            case "stats" -> handleStats(sender, args);
            case "slice" -> handleSlice(sender, args);
            default -> {
                sendUsage(sender, label);
                yield true;
            }
        };
    }

    private void sendUsage(CommandSender sender, String label) {
        sender.sendMessage("Usage:");
        sender.sendMessage("  /" + label + " info");
        sender.sendMessage("  /" + label + " reload");
        sender.sendMessage("  /" + label + " locate <biome> [<world> <x> <z>]");
        sender.sendMessage("  /" + label + " stats <world> <minC> <maxC> [minCZ maxCZ]");
        sender.sendMessage("  /" + label + " slice <world> <z> <minX> <maxX> [file]");
    }

    private boolean handleInfo(CommandSender sender) {
        NetherConfig cfg = plugin.getNetherConfig();
        List<String> netherWorlds = new ArrayList<>();
        for (World w : Bukkit.getWorlds()) {
            if (w.getGenerator() instanceof NetherChunkGenerator) {
                netherWorlds.add(w.getName() + " (seed=" + w.getSeed() + ")");
            }
        }
        sender.sendMessage("TerraformNether v" + plugin.getDescription().getVersion());
        sender.sendMessage("Active worlds: " + (netherWorlds.isEmpty() ? "(none)" : String.join(", ", netherWorlds)));
        sender.sendMessage(String.format(Locale.ROOT,
                "Height: topY=%d, lavaLevel=%d, bedrock=%d | Terrain: hScale=%.1f, vScale=%.1f, threshold=%.3f, terraces=%.2f",
                cfg.topY(), cfg.lavaLevel(), cfg.bedrockThickness(),
                cfg.horizontalScale(), cfg.verticalScale(), cfg.densityThreshold(), cfg.terraceStrength()));
        sender.sendMessage(String.format(Locale.ROOT,
                "Biomes: region=%.1f, warp=%.1f/%.1f | Filters: cancelFossils=%s, cancelRuinedPortals=%s, fileLog=%s",
                cfg.biomeRegionScale(), cfg.biomeWarpScale(), cfg.biomeWarpAmplitude(),
                cfg.cancelNetherFossils(), cfg.cancelRuinedPortals(), cfg.fileLogging()));
        NetherConfig.Decoration amounts = cfg.decoration();
        sender.sendMessage(amounts.enabled() ? "Decoration: " + amounts : "Decoration: off");
        return true;
    }

    private boolean handleReload(CommandSender sender) {
        if (!plugin.reloadNetherConfig()) {
            sender.sendMessage("config.yml has a mistake in it, so nothing was changed. See the console for where it is.");
            return true;
        }
        plugin.logInfo("Configuration reloaded by " + sender.getName() + ".");
        sender.sendMessage("TerraformNether configuration reloaded.");
        return true;
    }

    /**
     * Finds the nearest place with a biome. Minecraft's own command can't tell a mixed forest from a
     * warped one.
     */
    private boolean handleLocate(CommandSender sender, String[] args) {
        int biome = args.length < 2 ? -1 : NetherBiomeProvider.NAMES.indexOf(args[1].toLowerCase(Locale.ROOT));
        if (biome < 0 || args.length != 2 && args.length != 5) {
            sender.sendMessage("Usage: /terranether locate <biome> [<world> <x> <z>]");
            sender.sendMessage("Biomes: " + String.join(", ", NetherBiomeProvider.NAMES));
            return true;
        }
        World world;
        int x;
        int z;
        if (args.length == 5) {
            world = Bukkit.getWorld(args[2]);
            try {
                x = Integer.parseInt(args[3]);
                z = Integer.parseInt(args[4]);
            } catch (NumberFormatException e) {
                sender.sendMessage("x and z have to be whole numbers.");
                return true;
            }
        } else if (sender instanceof Player player) {
            world = player.getWorld();
            x = player.getLocation().getBlockX();
            z = player.getLocation().getBlockZ();
        } else {
            sender.sendMessage("From the console it needs a world, x and z.");
            return true;
        }
        if (world == null || !(world.getGenerator() instanceof NetherChunkGenerator)) {
            sender.sendMessage("That only works in a nether made by TerraformNether.");
            return true;
        }
        NetherNoise.SeedNoise noise = plugin.getNetherNoise().forSeed(world.getSeed());
        NetherConfig config = plugin.getNetherConfig();
        Runnable search = () -> {
            int[] at = NetherBiomeProvider.findNearest(noise, config, biome, x, z, LOCATE_REACH);
            String name = NetherBiomeProvider.NAMES.get(biome);
            sender.sendMessage(at == null ? "No " + name + " within " + LOCATE_REACH + " blocks."
                    : String.format(Locale.ROOT, "Nearest %s: x %d, z %d (%d blocks away)", name, at[0], at[1],
                            Math.round(Math.hypot(at[0] - x, at[1] - z))));
        };
        if (sender instanceof Player) {
            // A rare biome can take a moment
            CompletableFuture.runAsync(search);
        } else {
            // A remote console only gets what's answered right away
            search.run();
        }
        return true;
    }

    private boolean handleStats(CommandSender sender, String[] args) {
        if (args.length != 4 && args.length != 6) {
            sender.sendMessage("Usage: /terranether stats <world> <minC> <maxC> [minCZ maxCZ]");
            return true;
        }
        World world = Bukkit.getWorld(args[1]);
        if (world == null) {
            sender.sendMessage("Unknown world '" + args[1] + "'. Loaded worlds: " + worldNames());
            return true;
        }

        int minCX;
        int maxCX;
        int minCZ;
        int maxCZ;
        try {
            minCX = Integer.parseInt(args[2]);
            maxCX = Integer.parseInt(args[3]);
            if (args.length == 6) {
                minCZ = Integer.parseInt(args[4]);
                maxCZ = Integer.parseInt(args[5]);
            } else {
                minCZ = minCX;
                maxCZ = maxCX;
            }
        } catch (NumberFormatException ex) {
            sender.sendMessage("Chunk coordinates must be integers.");
            return true;
        }

        if (minCX > maxCX || minCZ > maxCZ) {
            sender.sendMessage("minC must be <= maxC.");
            return true;
        }
        if (minCX < -MAX_CHUNK_COORD || minCZ < -MAX_CHUNK_COORD || maxCX > MAX_CHUNK_COORD || maxCZ > MAX_CHUNK_COORD) {
            sender.sendMessage("Those chunks are outside the world.");
            return true;
        }
        long total = (maxCX - minCX + 1L) * (maxCZ - minCZ + 1L);
        if (total > MAX_STATS_CHUNKS) {
            sender.sendMessage("That's " + total + " chunks. The most stats can do at once is " + MAX_STATS_CHUNKS + ".");
            return true;
        }
        if (statsRunning) {
            sender.sendMessage("Stats is already running. Wait for it to finish.");
            return true;
        }

        StatsScan scan = new StatsScan(sender, world, minCX, maxCX, minCZ, maxCZ, (int) total);
        statsRunning = true;
        scan.runTaskTimer(plugin, 0L, 1L);
        if (total > 100) {
            sender.sendMessage("Checking " + total + " chunks. This can take a while.");
        }
        return true;
    }

    /**
     * Counts what's in an area. Chunks load in the background and a few are counted per tick,
     * so the server doesn't freeze.
     */
    private final class StatsScan extends BukkitRunnable {

        private final CommandSender sender;
        private final World world;
        private final int minCX;
        private final int maxCX;
        private final int minCZ;
        private final int maxCZ;
        private final int total;
        private final int scanMaxY;
        private final int minY;
        private final int lavaLevel;
        private final int topBedrockY;
        private final Map<Material, Long> matCounts = new EnumMap<>(Material.class);
        private final Map<Biome, Long> biomeCounts = new HashMap<>();
        private final Map<String, Integer> structures = new TreeMap<>();
        private final Map<String, Integer> entities = new TreeMap<>();
        private final Queue<CompletableFuture<Chunk>> loading = new ArrayDeque<>();
        private int requested;
        private int chunks;
        private long totalColumns;
        private long floorBedrockOk;
        private long roofBedrockOk;
        private long midTotal;
        private long midAir;
        private long walkableColumns;
        private long lavaBelowSea;
        private long stoneBlocks;
        private int chests;

        private StatsScan(CommandSender sender, World world, int minCX, int maxCX, int minCZ, int maxCZ, int total) {
            this.sender = sender;
            this.world = world;
            this.minCX = minCX;
            this.maxCX = maxCX;
            this.minCZ = minCZ;
            this.maxCZ = maxCZ;
            this.total = total;

            NetherConfig cfg = plugin.getNetherConfig();
            this.scanMaxY = Math.min(world.getMaxHeight(), Math.max(cfg.topY(), 128));
            this.minY = world.getMinHeight();
            this.lavaLevel = cfg.lavaLevel();
            this.topBedrockY = Math.min(cfg.topY() - 1, world.getMaxHeight() - 1);
        }

        @Override
        public void run() {
            long start = System.nanoTime();
            int width = maxCX - minCX + 1;
            try {
                while (requested < total && loading.size() < STATS_CHUNKS_AHEAD) {
                    loading.add(world.getChunkAtAsync(minCX + requested % width, minCZ + requested / width));
                    requested++;
                }
                while (!loading.isEmpty() && loading.peek().isDone() && System.nanoTime() - start < STATS_NANOS_PER_TICK) {
                    scanChunk(loading.remove().join());
                    chunks++;
                }
                if (chunks == total) {
                    stop();
                    report();
                }
            } catch (RuntimeException ex) {
                stop();
                sender.sendMessage("Stats failed: " + ex);
                throw ex;
            }
        }

        private void stop() {
            cancel();
            statsRunning = false;
        }

        private void scanChunk(Chunk ch) {
            int cx = ch.getX();
            int cz = ch.getZ();
            ChunkSnapshot snap = ch.getChunkSnapshot(false, true, false);

            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    totalColumns++;
                    if (snap.getBlockType(x, minY, z) == Material.BEDROCK) {
                        floorBedrockOk++;
                    }
                    if (snap.getBlockType(x, topBedrockY, z) == Material.BEDROCK) {
                        roofBedrockOk++;
                    }

                    boolean columnWalkable = false;
                    int consecutiveAir = 0;
                    for (int y = scanMaxY - 1; y >= minY; y--) {
                        Material m = snap.getBlockType(x, y, z);
                        matCounts.merge(m, 1L, Long::sum);
                        if (m == Material.STONE) {
                            stoneBlocks++;
                        }
                        if (y < lavaLevel && m == Material.LAVA) {
                            lavaBelowSea++;
                        }
                        if (y >= lavaLevel && y <= 118) {
                            midTotal++;
                            if (m.isAir()) {
                                midAir++;
                                consecutiveAir++;
                            } else {
                                if (m.isSolid() && m != Material.BEDROCK && consecutiveAir >= 3) {
                                    columnWalkable = true;
                                }
                                consecutiveAir = 0;
                            }
                        }
                        if ((x & 3) == 0 && (z & 3) == 0 && (y & 3) == 0) {
                            biomeCounts.merge(snap.getBiome(x, y, z), 1L, Long::sum);
                        }
                    }
                    if (columnWalkable) {
                        walkableColumns++;
                    }
                }
            }

            for (GeneratedStructure gs : ch.getStructures()) {
                NamespacedKey key = Registry.STRUCTURE.getKey(gs.getStructure());
                String name = key != null ? key.toString() : String.valueOf(gs.getStructure());
                boolean isStart = (gs.getBoundingBox().getMin().getBlockX() >> 4) == cx
                        && (gs.getBoundingBox().getMin().getBlockZ() >> 4) == cz;
                structures.merge(name + (isStart ? " START" : " chunks"), 1, Integer::sum);
            }

            for (Entity e : ch.getEntities()) {
                entities.merge(e.getType().name(), 1, Integer::sum);
            }

            for (BlockState tile : ch.getTileEntities()) {
                if (tile instanceof CreatureSpawner cs) {
                    entities.merge("SPAWNER:" + cs.getSpawnedType(), 1, Integer::sum);
                } else if (tile instanceof Chest) {
                    chests++;
                }
            }
        }

        private void report() {
            Map<String, Long> mats = new TreeMap<>();
            for (Map.Entry<Material, Long> e : matCounts.entrySet()) {
                mats.put(e.getKey().name(), e.getValue());
            }
            Map<String, Long> biomes = new TreeMap<>();
            for (Map.Entry<Biome, Long> e : biomeCounts.entrySet()) {
                NamespacedKey bKey = e.getKey().getKey();
                String bName = bKey != null ? bKey.getKey() : e.getKey().toString();
                biomes.merge(bName, e.getValue(), Long::sum);
            }

            double midAirPct = midTotal > 0 ? (midAir * 100.0 / midTotal) : 0.0;
            double walkablePct = totalColumns > 0 ? (walkableColumns * 100.0 / totalColumns) : 0.0;
            double floorPct = totalColumns > 0 ? (floorBedrockOk * 100.0 / totalColumns) : 0.0;
            double roofPct = totalColumns > 0 ? (roofBedrockOk * 100.0 / totalColumns) : 0.0;

            long totalBiomeSamples = biomes.values().stream().mapToLong(Long::longValue).sum();
            StringBuilder biomeSummary = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<String, Long> entry : biomes.entrySet()) {
                if (!first) {
                    biomeSummary.append(", ");
                }
                first = false;
                double pct = totalBiomeSamples > 0 ? (entry.getValue() * 100.0 / totalBiomeSamples) : 0.0;
                biomeSummary.append(entry.getKey())
                        .append('=')
                        .append(entry.getValue())
                        .append(String.format(Locale.ROOT, " (%.1f%%)", pct));
            }
            biomeSummary.append('}');

            String header = String.format(Locale.ROOT,
                    "STATS %s env=%s gen=%s range=[%d..%d]x[%d..%d] chunks=%d stone=%d lavaBelow%d=%d "
                            + "bedrockFloor=%.1f%% bedrockRoof=%.1f%% midAir(32..118)=%.1f%% walkableCols=%.1f%% chests=%d",
                    world.getName(),
                    world.getEnvironment(),
                    world.getGenerator() != null ? world.getGenerator().getClass().getSimpleName() : "vanilla",
                    minCX, maxCX, minCZ, maxCZ,
                    chunks,
                    stoneBlocks,
                    lavaLevel,
                    lavaBelowSea,
                    floorPct,
                    roofPct,
                    midAirPct,
                    walkablePct,
                    chests);

            String blocksLine = "STATS blocks " + mats;
            String biomesLine = "STATS biomes " + biomeSummary;
            String structuresLine = "STATS structures " + structures;
            String entitiesLine = "STATS entities " + entities;

            plugin.logInfo(header);
            plugin.logInfo(blocksLine);
            plugin.logInfo(biomesLine);
            plugin.logInfo(structuresLine);
            plugin.logInfo(entitiesLine);

            sender.sendMessage(header);
            sender.sendMessage(biomesLine);
            sender.sendMessage(structuresLine);
            sender.sendMessage(entitiesLine);
            sender.sendMessage("STATS keyBlocks: NETHERRACK=" + mats.getOrDefault("NETHERRACK", 0L)
                    + " STONE=" + stoneBlocks
                    + " NETHER_BRICKS=" + mats.getOrDefault("NETHER_BRICKS", 0L)
                    + " POLISHED_BLACKSTONE_BRICKS=" + mats.getOrDefault("POLISHED_BLACKSTONE_BRICKS", 0L)
                    + " NETHER_QUARTZ_ORE=" + mats.getOrDefault("NETHER_QUARTZ_ORE", 0L)
                    + " NETHER_GOLD_ORE=" + mats.getOrDefault("NETHER_GOLD_ORE", 0L)
                    + " ANCIENT_DEBRIS=" + mats.getOrDefault("ANCIENT_DEBRIS", 0L)
                    + " GLOWSTONE=" + mats.getOrDefault("GLOWSTONE", 0L)
                    + " CRIMSON_NYLIUM=" + mats.getOrDefault("CRIMSON_NYLIUM", 0L)
                    + " WARPED_NYLIUM=" + mats.getOrDefault("WARPED_NYLIUM", 0L)
                    + " SOUL_SAND=" + mats.getOrDefault("SOUL_SAND", 0L)
                    + " BASALT=" + mats.getOrDefault("BASALT", 0L));
        }
    }

    private boolean handleSlice(CommandSender sender, String[] args) {
        if (args.length < 5 || args.length > 6) {
            sender.sendMessage("Usage: /terranether slice <world> <z> <minX> <maxX> [file]");
            return true;
        }
        World world = Bukkit.getWorld(args[1]);
        if (world == null) {
            sender.sendMessage("Unknown world '" + args[1] + "'. Loaded worlds: " + worldNames());
            return true;
        }

        int z;
        int minX;
        int maxX;
        try {
            z = Integer.parseInt(args[2]);
            minX = Integer.parseInt(args[3]);
            maxX = Integer.parseInt(args[4]);
        } catch (NumberFormatException ex) {
            sender.sendMessage("z, minX, and maxX must be integers.");
            return true;
        }

        int spanX = maxX - minX;
        if (spanX <= 0 || spanX > MAX_SLICE_IMAGE_WIDTH) {
            sender.sendMessage("maxX - minX must be between 1 and " + MAX_SLICE_IMAGE_WIDTH + ".");
            return true;
        }

        int minY = world.getMinHeight();
        int topY = Math.min(plugin.getNetherConfig().topY(), world.getMaxHeight());
        int height = topY - minY;
        int px = spanX <= (MAX_SLICE_IMAGE_WIDTH / 2) ? 2 : 1;

        BufferedImage image = new BufferedImage(spanX * px, height * px, BufferedImage.TYPE_INT_RGB);
        for (int x = minX; x < maxX; x++) {
            for (int y = minY; y < topY; y++) {
                Material m = world.getBlockAt(x, y, z).getType();
                int rgb = colorFor(m);
                int ix = (x - minX) * px;
                int iy = (height - 1 - (y - minY)) * px;
                for (int dx = 0; dx < px; dx++) {
                    for (int dy = 0; dy < px; dy++) {
                        image.setRGB(ix + dx, iy + dy, rgb);
                    }
                }
            }
        }

        File slicesDir = new File(plugin.getDataFolder(), "slices");
        if (!slicesDir.exists() && !slicesDir.mkdirs()) {
            sender.sendMessage("Failed to create slices directory: " + slicesDir.getAbsolutePath());
            return true;
        }

        String rawName = args.length == 6
                ? new File(args[5]).getName()
                : String.format(Locale.ROOT, "slice_%s_z%d_%d_%d.png", world.getName(), z, minX, maxX);
        if (!rawName.toLowerCase(Locale.ROOT).endsWith(".png")) {
            rawName = rawName + ".png";
        }
        File outFile = new File(slicesDir, rawName);

        try {
            ImageIO.write(image, "png", outFile);
            String msg = String.format(Locale.ROOT,
                    "Saved slice (%dx%d, scale=%dpx) to %s",
                    image.getWidth(), image.getHeight(), px, outFile.getAbsolutePath());
            plugin.logInfo(msg);
            sender.sendMessage(msg);
        } catch (Exception ex) {
            sender.sendMessage("Failed to save slice: " + ex.getMessage());
        }
        return true;
    }

    private static int colorFor(Material m) {
        if (m.isAir()) {
            return 0x140A0C;
        }
        if (m == Material.BEDROCK) {
            return 0x2E2E34;
        }
        String name = m.name();
        if (name.contains("LAVA")) {
            return 0xFF7A00;
        }
        if (name.contains("WATER")) {
            return 0x3355FF;
        }
        if (name.contains("MAGMA")) {
            return 0xD84810;
        }
        if (name.contains("WARPED")) {
            return 0x18A898;
        }
        if (name.contains("CRIMSON") || name.contains("NETHER_WART")) {
            return 0xC82038;
        }
        if (name.contains("SHROOM") || name.contains("GLOW")) {
            return 0xFFE27A;
        }
        if (name.contains("SOUL_SAND")) {
            return 0x624A3A;
        }
        if (name.contains("SOUL")) {
            return 0x4E3A2F;
        }
        if (name.contains("BLACKSTONE")) {
            return 0x2D2A33;
        }
        if (name.contains("BASALT")) {
            return 0x555764;
        }
        if (name.contains("NETHER_BRICK")) {
            return 0x4B1422;
        }
        if (name.contains("GRAVEL")) {
            return 0x867E7B;
        }
        if (name.contains("ORE") || name.contains("DEBRIS")) {
            return 0xE8D8A0;
        }
        if (name.contains("NETHERRACK")) {
            return 0x8A3232;
        }
        if (name.contains("STONE")) {
            return 0x888888;
        }
        return 0xC0C0C0;
    }

    private static List<String> worldNames() {
        List<String> names = new ArrayList<>();
        for (World w : Bukkit.getWorlds()) {
            names.add(w.getName());
        }
        return names;
    }

    @Override
    public @Nullable List<String> onTabComplete(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String alias,
            @NotNull String[] args) {
        if (args.length == 1) {
            return filterPrefix(SUBCOMMANDS, args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("locate")) {
            return filterPrefix(NetherBiomeProvider.NAMES, args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("locate")) {
            return filterPrefix(worldNames(), args[2]);
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("stats") || args[0].equalsIgnoreCase("slice"))) {
            return filterPrefix(worldNames(), args[1]);
        }
        return List.of();
    }

    private static List<String> filterPrefix(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String opt : options) {
            if (opt.toLowerCase(Locale.ROOT).startsWith(lower)) {
                matches.add(opt);
            }
        }
        return matches;
    }
}
