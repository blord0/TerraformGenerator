package org.terraform.tools;

import org.avarion.yaml.YamlKey;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeSection;
import org.terraform.biome.BiomeType;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TLogger;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Renders a top-down biome map to a PNG without starting a server.
 * <p>
 * Run from the repo root:
 * <pre>
 *   ./gradlew :common:renderBiomeMap --args="--seed 1234 --size 8192 --scale 4 --grid"
 * </pre>
 * Options:
 * <ul>
 *   <li>--seed N           world seed (default 1234)</li>
 *   <li>--center X,Z       block coords at the image centre (default 0,0)</li>
 *   <li>--size N           width/height of the rendered area in blocks (default 8192)</li>
 *   <li>--scale N          blocks per pixel; 1 shows every block (default 4)</li>
 *   <li>--mode M           biome: the per-block biome after the dominance contest (default)<br>
 *                          section: each biome section's own biome, no blending</li>
 *   <li>--grid             draw biome section boundaries</li>
 *   <li>--no-legend        leave out the legend strip</li>
 *   <li>--config PATH      a config.yml to read settings from (read-only, never written)</li>
 *   <li>--set KEY=VALUE    override one config key, e.g. --set biome.dithering=0.04 (repeatable)</li>
 *   <li>--out PATH         output PNG (default build/biome-maps/&lt;seed&gt;-&lt;mode&gt;.png)</li>
 *   <li>--threads N        worker threads (default: all cores)</li>
 *   <li>--mc-version V     Minecraft version to pretend to be, e.g. 1.21.4; some biomes
 *                          only exist from certain versions (default 26.3)</li>
 * </ul>
 * Only the height-independent biome layer is drawn: rivers and beaches depend
 * on terrain height and are not shown.
 */
public final class BiomeMapRenderer {

    private static final int LEGEND_WIDTH = 230;

    private BiomeMapRenderer() {}

    public static void main(String[] args) throws Exception {
        Options o = Options.parse(args);

        installStubServer(o.mcVersion);
        loadConfig(o);
        // Otherwise TLogger tries to open plugins/TerraformGenerator/terraform.log.
        TConfig.c.DEVSTUFF_SUPPRESS_CONSOLE_LOGS = false;
        TerraformGeneratorPlugin.logger = new ConsoleLogger();
        BiomeBank.initSinglesConfig();

        TerraformWorld tw = createWorld("biome-map-render", o.seed);

        int width = Math.max(1, o.size / o.scale);
        int minX = o.centerX - o.size / 2;
        int minZ = o.centerZ - o.size / 2;

        long start = System.nanoTime();
        BiomeBank[][] map = render(tw, o, width, minX, minZ);
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        Map<BiomeBank, Long> counts = new EnumMap<>(BiomeBank.class);
        for (BiomeBank[] row : map) {
            for (BiomeBank b : row) {
                counts.merge(b, 1L, Long::sum);
            }
        }

        BufferedImage img = draw(map, counts, o, width, minX, minZ);
        File out = o.out != null
                   ? new File(o.out)
                   : new File("build/biome-maps/" + o.seed + "-" + o.mode.name().toLowerCase(Locale.ROOT) + ".png");
        File parent = out.getAbsoluteFile().getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        ImageIO.write(img, "png", out);

        printStats(counts, (long) width * width);
        System.out.printf(
                Locale.ROOT,
                "Rendered %dx%d px (%d blocks, %d blocks/px, section width %d) in %.1fs%n",
                width, width, o.size, o.scale, BiomeSection.sectionWidth, elapsedMs / 1000.0);
        System.out.println("Wrote " + out.getAbsolutePath());
        System.exit(0);
    }

    // -------------------------------------------------------------------- server

    /**
     * Some classes (Version, BiomeBank) ask Bukkit for the server version while
     * loading. Hand Bukkit a proxy that answers the few calls biome code makes
     * and returns empty defaults for everything else.
     */
    private static void installStubServer(String mcVersion) {
        Logger log = Logger.getLogger("BiomeMapRenderer");
        log.setLevel(Level.WARNING); // hides Bukkit's "This server is running ..." line
        Server server = (Server) Proxy.newProxyInstance(
                BiomeMapRenderer.class.getClassLoader(),
                new Class<?>[] {Server.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getBukkitVersion" -> mcVersion + "-R0.1-SNAPSHOT";
                    case "getVersion" -> "BiomeMapRenderer (MC: " + mcVersion + ")";
                    case "getName" -> "BiomeMapRenderer";
                    case "getLogger" -> log;
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "BiomeMapRenderer stub server";
                    default -> defaultValue(method.getReturnType());
                });
        Bukkit.setServer(server);
    }

    /** Empty stub for any interface, e.g. getPluginManager().registerEvents(...) becomes a no-op. */
    private static Object stub(Class<?> iface) {
        return Proxy.newProxyInstance(
                BiomeMapRenderer.class.getClassLoader(),
                new Class<?>[] {iface},
                (proxy, method, args) -> switch (method.getName()) {
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    case "toString" -> "stub " + iface.getSimpleName();
                    default -> defaultValue(method.getReturnType());
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (type.isInterface()) {
            return stub(type);
        }
        if (!type.isPrimitive() || type == void.class) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == char.class) {
            return '\0';
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == float.class) {
            return 0f;
        }
        if (type == double.class) {
            return 0d;
        }
        if (type == byte.class) {
            return (byte) 0;
        }
        if (type == short.class) {
            return (short) 0;
        }
        return 0;
    }

    /**
     * The TerraformWorld constructor also builds the block/structure/animal
     * populators, which load version-specific Bukkit enums that aren't on this
     * classpath. Biome code only needs the name and seed, so allocate the
     * object without running the constructor and fill in just those.
     */
    private static TerraformWorld createWorld(String name, long seed) throws Exception {
        Field unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe) unsafeField.get(null);
        TerraformWorld tw = (TerraformWorld) unsafe.allocateInstance(TerraformWorld.class);

        Field nameField = TerraformWorld.class.getDeclaredField("worldName");
        nameField.setAccessible(true);
        nameField.set(tw, name);
        Field seedField = TerraformWorld.class.getDeclaredField("seed");
        seedField.setAccessible(true);
        seedField.setLong(tw, seed);
        tw.minY = 0;
        tw.maxY = 256;
        return tw;
    }

    // -------------------------------------------------------------------- config

    private static void loadConfig(@NotNull Options o) throws Exception {
        if (o.config != null) {
            // Load from a temp copy so the user's file is never rewritten.
            Path copy = Files.createTempFile("tfg-render-config", ".yml");
            copy.toFile().deleteOnExit();
            Files.copy(Path.of(o.config), copy, StandardCopyOption.REPLACE_EXISTING);
            TConfig.c = new TConfig().load(copy.toFile());
        }
        else {
            TConfig.c = new TConfig();
        }

        for (Map.Entry<String, String> e : o.overrides.entrySet()) {
            applyOverride(e.getKey(), e.getValue());
        }
    }

    private static void applyOverride(String key, String value) throws IllegalAccessException {
        for (Field f : TConfig.class.getFields()) {
            YamlKey ann = f.getAnnotation(YamlKey.class);
            if (ann == null || !ann.value().equals(key)) {
                continue;
            }
            Class<?> t = f.getType();
            if (t == int.class) {
                f.setInt(TConfig.c, Integer.parseInt(value));
            }
            else if (t == long.class) {
                f.setLong(TConfig.c, Long.parseLong(value));
            }
            else if (t == float.class) {
                f.setFloat(TConfig.c, Float.parseFloat(value));
            }
            else if (t == double.class) {
                f.setDouble(TConfig.c, Double.parseDouble(value));
            }
            else if (t == boolean.class) {
                f.setBoolean(TConfig.c, Boolean.parseBoolean(value));
            }
            else if (t == String.class) {
                f.set(TConfig.c, value);
            }
            else {
                throw new IllegalArgumentException("Can't override " + key + " of type " + t.getSimpleName());
            }
            System.out.println("Override: " + key + " = " + value);
            return;
        }
        throw new IllegalArgumentException("Unknown config key: " + key);
    }

    // ----------------------------------------------------------------- rendering

    private static BiomeBank[][] render(TerraformWorld tw, Options o, int width, int minX, int minZ)
            throws Exception
    {
        BiomeBank[][] map = new BiomeBank[width][width];

        // Work in tiles of roughly one biome section so each thread mostly hits
        // the same few cached sections instead of thrashing the LRU caches.
        int tile = Math.max(8, BiomeSection.sectionWidth / o.scale);
        List<int[]> tiles = new ArrayList<>();
        for (int tx = 0; tx < width; tx += tile) {
            for (int tz = 0; tz < width; tz += tile) {
                tiles.add(new int[] {tx, tz});
            }
        }

        ExecutorService pool = Executors.newFixedThreadPool(o.threads);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int[] t : tiles) {
                futures.add(pool.submit(() -> {
                    for (int px = t[0]; px < Math.min(width, t[0] + tile); px++) {
                        for (int pz = t[1]; pz < Math.min(width, t[1] + tile); pz++) {
                            int x = minX + px * o.scale;
                            int z = minZ + pz * o.scale;
                            map[px][pz] = switch (o.mode) {
                                case BIOME -> BiomeBank.calculateHeightIndependentBiome(tw, x, z);
                                case SECTION -> BiomeBank.getBiomeSectionFromBlockCoords(tw, x, z).getBiomeBank();
                            };
                        }
                    }
                }));
            }
            int done = 0;
            int lastTenth = 0;
            for (Future<?> f : futures) {
                f.get();
                done++;
                int tenth = done * 10 / futures.size();
                if (tenth > lastTenth) {
                    lastTenth = tenth;
                    System.out.printf(Locale.ROOT, "  %d%%%n", tenth * 10);
                }
            }
        }
        finally {
            pool.shutdownNow();
        }
        return map;
    }

    private static BufferedImage draw(BiomeBank[][] map,
                                      Map<BiomeBank, Long> counts,
                                      Options o,
                                      int width,
                                      int minX,
                                      int minZ)
    {
        int legend = o.legend ? LEGEND_WIDTH : 0;
        int height = Math.max(width, o.legend ? 20 + 16 * counts.size() : 0);
        BufferedImage img = new BufferedImage(width + legend, height, BufferedImage.TYPE_INT_RGB);

        for (int px = 0; px < width; px++) {
            for (int pz = 0; pz < width; pz++) {
                img.setRGB(px, pz, colour(map[px][pz]));
            }
        }

        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (o.grid) {
            g.setColor(new Color(0, 0, 0, 90));
            int sw = BiomeSection.sectionWidth;
            int firstX = Math.floorDiv(minX, sw) * sw;
            for (int bx = firstX; bx < minX + o.size; bx += sw) {
                int px = Math.floorDiv(bx - minX, o.scale);
                if (px >= 0 && px < width) {
                    g.drawLine(px, 0, px, width - 1);
                }
            }
            int firstZ = Math.floorDiv(minZ, sw) * sw;
            for (int bz = firstZ; bz < minZ + o.size; bz += sw) {
                int pz = Math.floorDiv(bz - minZ, o.scale);
                if (pz >= 0 && pz < width) {
                    g.drawLine(0, pz, width - 1, pz);
                }
            }
        }

        if (o.legend) {
            g.setColor(new Color(30, 30, 30));
            g.fillRect(width, 0, legend, height);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            long total = (long) width * width;
            List<Map.Entry<BiomeBank, Long>> entries = new ArrayList<>(counts.entrySet());
            entries.sort(Map.Entry.<BiomeBank, Long>comparingByValue().reversed());
            int y = 14;
            for (Map.Entry<BiomeBank, Long> e : entries) {
                g.setColor(new Color(colour(e.getKey())));
                g.fillRect(width + 8, y - 10, 12, 12);
                g.setColor(Color.WHITE);
                g.drawString(String.format(Locale.ROOT, "%-22s %5.1f%%",
                        e.getKey().name(), 100.0 * e.getValue() / total), width + 26, y);
                y += 16;
            }
        }

        g.dispose();
        return img;
    }

    private static void printStats(Map<BiomeBank, Long> counts, long total) {
        Map<BiomeType, Long> byType = new EnumMap<>(BiomeType.class);
        counts.forEach((b, n) -> byType.merge(b.getType(), n, Long::sum));
        System.out.println("By type:");
        byType.entrySet().stream()
              .sorted(Map.Entry.<BiomeType, Long>comparingByValue().reversed())
              .forEach(e -> System.out.printf(Locale.ROOT, "  %-18s %5.1f%%%n",
                      e.getKey(), 100.0 * e.getValue() / total));
        System.out.println("Distinct biomes: " + counts.size());
    }

    // ------------------------------------------------------------------- palette

    // Holder class so BiomeBank isn't touched until main() has loaded the config.
    private static final class Palette {
        private static final Map<BiomeBank, Integer> PALETTE = new EnumMap<>(BiomeBank.class);

        static {
            // Oceans
            put("OCEAN", 0x3060C0);
            put("BLACK_OCEAN", 0x283C70);
            put("COLD_OCEAN", 0x3A5FA8);
            put("FROZEN_OCEAN", 0x8FB0E0);
            put("WARM_OCEAN", 0x2FA0C8);
            put("HUMID_OCEAN", 0x3A80B0);
            put("DRY_OCEAN", 0x4A78B8);
            put("CORAL_REEF_OCEAN", 0x30C0C0);
            put("DEEP_OCEAN", 0x1A3A80);
            put("DEEP_COLD_OCEAN", 0x203F78);
            put("DEEP_BLACK_OCEAN", 0x141E40);
            put("DEEP_FROZEN_OCEAN", 0x5070A0);
            put("DEEP_WARM_OCEAN", 0x1A6A90);
            put("DEEP_HUMID_OCEAN", 0x1F5080);
            put("DEEP_DRY_OCEAN", 0x2A4A88);
            put("DEEP_LUKEWARM_OCEAN", 0x1F5A90);
            put("MUSHROOM_ISLANDS", 0xB070B0);
            put("BLUESHROOM_ISLANDS", 0x3A6EE8);
            put("BLUESHROOM_ARCHED_CLIFFS", 0x00E5FF);
            put("DRIPSTONE_ARCHED_CLIFFS", 0x8B6B4A);
            put("FROZEN_ARCHED_CLIFFS", 0x9FD8F5);
            put("FROZEN_SCARLET_ARCHED_CLIFFS", 0xE08A92);
            put("WOKE_GROVE", 0xFF00FF);
            put("WOKE_ARCHED_CLIFFS", 0x800080);
            put("WOKE_SKY_ISLANDS", 0xFF69B4);
            put("YELLOW_RIVER", 0xFFD700);
            put("EMPTY_OCEAN", 0x00FFFF);
            put("SNOWY_CHERRY_GROVE", 0xFBD3E9);
            put("GLOW_REEF", 0xFFE873);
            put("EVIL_WOKE_GROVE", 0x4A0F3B);
            // Flat
            put("PLAINS", 0x8DBF5A);
            put("MEADOW", 0xA8D870);
            put("ELEVATED_PLAINS", 0x9AA860);
            put("GORGE", 0x8C7A5A);
            put("PETRIFIED_CLIFFS", 0xA89070);
            put("ARCHED_CLIFFS", 0xC09060);
            put("CHERRY_ARCHED_CLIFFS", 0xD8A0A8);
            put("FLOWER_ARCHED_CLIFFS", 0xA0B060);
            put("RED_ROCK_ARCHED_CLIFFS", 0xB8603A);
            put("LUSH_ARCHED_CLIFFS", 0x5FA048);
            put("SNOWY_ARCHED_CLIFFS", 0xD8E4EC);
            put("SCARLET_ARCHED_CLIFFS", 0xC8402A);
            put("SAVANNA", 0xBFB755);
            put("MUDDY_BOG", 0x6B6A3A);
            put("FOREST", 0x2F7A2F);
            put("FLOWER_FOREST", 0x5A9A3A);
            put("JUNGLE", 0x2A9A10);
            put("SPARSE_JUNGLE", 0x5AB030);
            put("BAMBOO_FOREST", 0x7AC040);
            put("DESERT", 0xE8D890);
            put("BADLANDS", 0xC8642A);
            put("ERODED_PLAINS", 0x7A9070);
            put("SCARLET_FOREST", 0xC03020);
            put("CHERRY_GROVE", 0xF0A0C8);
            put("TAIGA", 0x3A6A50);
            put("DAPPLED_FOREST", 0x6A8A30);
            put("SNOWY_TAIGA", 0x9AB8A8);
            put("SNOWY_WASTELAND", 0xF0F4F8);
            put("ICE_SPIKES", 0xB0E0F0);
            put("DARK_FOREST", 0x1F4A1A);
            put("PALE_FOREST", 0xA0A898);
            put("SWAMP", 0x4A6A40);
            put("MANGROVE", 0x3A7A50);
            // Mountains
            put("SNOWY_MOUNTAINS", 0xDDE4EA);
            put("BIRCH_MOUNTAINS", 0x8AA060);
            put("CHERRY_MOUNTAINS", 0xC07AA0);
            put("ROCKY_MOUNTAINS", 0x8A8A8A);
            put("FORESTED_MOUNTAINS", 0x4A7040);
            put("SHATTERED_SAVANNA", 0xA0985A);
            put("PAINTED_HILLS", 0xB87050);
            put("BADLANDS_CANYON", 0xA04A20);
            put("DESERT_MOUNTAINS", 0xC8B070);
            put("JAGGED_PEAKS", 0xFFFFFF);
            put("COLD_JAGGED_PEAKS", 0xC8D0D8);
            put("TRANSITION_JAGGED_PEAKS", 0xA0A0A0);
            put("FORESTED_PEAKS", 0x3A5A30);
            put("SHATTERED_SAVANNA_PEAK", 0x8A8040);
            put("BADLANDS_CANYON_PEAK", 0x803818);
        }

        private static void put(String name, int rgb) {
            try {
                PALETTE.put(BiomeBank.valueOf(name), rgb);
            }
            catch (IllegalArgumentException ignored) {
                // Biome removed or renamed; it falls back to a generated colour.
            }
        }
    }

    private static int colour(BiomeBank b) {
        Integer c = Palette.PALETTE.get(b);
        if (c != null) {
            return c;
        }
        return switch (b.getType()) {
            case RIVER -> 0x4070FF;
            case BEACH -> 0xF0E8B0;
            // Anything new without a palette entry gets a stable but loud colour.
            default -> Color.HSBtoRGB((b.name().hashCode() & 0xFFFF) / 65535f, 0.9f, 0.9f) & 0xFFFFFF;
        };
    }

    // ------------------------------------------------------------------- options

    private enum Mode { BIOME, SECTION }

    private static final class Options {
        long seed = 1234;
        int centerX = 0;
        int centerZ = 0;
        int size = 8192;
        int scale = 4;
        Mode mode = Mode.BIOME;
        boolean grid = false;
        boolean legend = true;
        String config = null;
        String out = null;
        int threads = Runtime.getRuntime().availableProcessors();
        // Some biomes only exist from certain versions, e.g. pale forest.
        String mcVersion = "26.3";
        final Map<String, String> overrides = new LinkedHashMap<>();

        static @NotNull Options parse(String[] args) {
            Options o = new Options();
            for (int i = 0; i < args.length; i++) {
                String a = args[i];
                switch (a) {
                    case "--seed" -> o.seed = Long.parseLong(value(args, ++i, a));
                    case "--center" -> {
                        String[] p = value(args, ++i, a).split(",");
                        if (p.length != 2) {
                            throw new IllegalArgumentException("--center expects X,Z");
                        }
                        o.centerX = Integer.parseInt(p[0].trim());
                        o.centerZ = Integer.parseInt(p[1].trim());
                    }
                    case "--size" -> {
                        o.size = Integer.parseInt(value(args, ++i, a));
                        if (o.size <= 0) {
                            throw new IllegalArgumentException("--size must be positive");
                        }
                    }
                    case "--scale" -> o.scale = Math.max(1, Integer.parseInt(value(args, ++i, a)));
                    case "--mode" -> o.mode = Mode.valueOf(value(args, ++i, a).toUpperCase(Locale.ROOT));
                    case "--grid" -> o.grid = true;
                    case "--no-legend" -> o.legend = false;
                    case "--config" -> o.config = value(args, ++i, a);
                    case "--out" -> o.out = value(args, ++i, a);
                    case "--threads" -> o.threads = Math.max(1, Integer.parseInt(value(args, ++i, a)));
                    case "--mc-version" -> o.mcVersion = value(args, ++i, a);
                    case "--set" -> {
                        String kv = value(args, ++i, a);
                        int eq = kv.indexOf('=');
                        if (eq <= 0) {
                            throw new IllegalArgumentException("--set expects KEY=VALUE, got " + kv);
                        }
                        o.overrides.put(kv.substring(0, eq).trim(), kv.substring(eq + 1).trim());
                    }
                    default -> throw new IllegalArgumentException("Unknown option: " + a);
                }
            }
            if (o.size / o.scale < 1) {
                throw new IllegalArgumentException("--size must be at least --scale");
            }
            return o;
        }

        private static String value(String[] args, int i, String option) {
            if (i >= args.length) {
                throw new IllegalArgumentException(option + " needs a value");
            }
            return args[i];
        }
    }

    // -------------------------------------------------------------------- logger

    /** TLogger writes through Bukkit, which doesn't exist here. */
    private static final class ConsoleLogger extends TLogger {
        @Override
        public void stdout(@NotNull String message) {
            System.out.println("[TFG] " + message);
        }

        @Override
        public void error(@NotNull String message) {
            System.err.println("[TFG][ERROR] " + message);
        }

        @Override
        public void info(@NotNull String message) {
            // Section/world creation logs are noise for a render.
        }

        @Override
        public void debug(@NotNull String message) {}

        @Override
        public void stackTrace(@NotNull Throwable e) {
            e.printStackTrace();
        }
    }
}
