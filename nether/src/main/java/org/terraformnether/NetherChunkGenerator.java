package org.terraformnether;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraformnether.decor.ColumnDecorator;
import org.terraformnether.decor.FeaturePlanner;
import org.terraformnether.decor.FungusBlender;
import org.terraformnether.decor.FusedBlend;
import org.terraformnether.decor.StructureClearer;

import java.util.List;
import java.util.Random;

/**
 * Custom 3D Nether chunk generator built solely on the public Bukkit ChunkGenerator API.
 * Vanilla structures, decorations (ores, glowstone, fungi), and mob spawning remain enabled.
 * The large features are part of the terrain, so vanilla decorates around them.
 */
public final class NetherChunkGenerator extends ChunkGenerator {

    private final TerraformNetherPlugin plugin;
    private final NetherBiomeProvider biomeProvider;
    private volatile @Nullable Layout layout;

    public NetherChunkGenerator(TerraformNetherPlugin plugin) {
        this.plugin = plugin;
        this.biomeProvider = new NetherBiomeProvider(plugin);
    }

    /**
     * Everything that's worked out once per world. Changing the settings makes a new one.
     */
    private record Layout(NetherConfig config, long seed, NetherTerrain terrain, FeaturePlanner features) {
    }

    private Layout layout(WorldInfo worldInfo, int maxHeight) {
        NetherConfig cfg = plugin.getNetherConfig();
        Layout current = layout;
        if (current == null || current.config() != cfg || current.seed() != worldInfo.getSeed()) {
            synchronized (this) {
                current = layout;
                if (current == null || current.config() != cfg || current.seed() != worldInfo.getSeed()) {
                    NetherTerrain terrain = new NetherTerrain(plugin.getNetherNoise().forSeed(worldInfo.getSeed()),
                            cfg, Math.min(cfg.topY(), maxHeight));
                    current = new Layout(cfg, worldInfo.getSeed(), terrain,
                            new FeaturePlanner(terrain, worldInfo.getName()));
                    layout = current;
                }
            }
        }
        return current;
    }

    @Override
    public @NotNull List<BlockPopulator> getDefaultPopulators(@NotNull World world) {
        return List.of(new FungusBlender(plugin, this), new StructureClearer(plugin, this));
    }

    /**
     * @return what was planned for this world
     */
    public @NotNull FeaturePlanner features(@NotNull WorldInfo worldInfo) {
        return layout(worldInfo, worldInfo.getMaxHeight()).features();
    }

    @Override
    public void generateNoise(
            @NotNull WorldInfo worldInfo,
            @NotNull Random random,
            int chunkX,
            int chunkZ,
            @NotNull ChunkData chunkData) {
        NetherTerrain terrain = layout(worldInfo, chunkData.getMaxHeight()).terrain();
        NetherTerrain.Shape shape = terrain.shape(chunkX, chunkZ);
        int lavaLevel = terrain.config().lavaLevel();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = 0; y < terrain.topY(); y++) {
                    if (shape.isSolid(x, y, z)) {
                        chunkData.setBlock(x, y, z, Material.NETHERRACK);
                    } else if (y < lavaLevel) {
                        chunkData.setBlock(x, y, z, Material.LAVA);
                    }
                }
            }
        }
    }

    /**
     * Paints all solid blocks from top to bottom based on the column's biome.
     * Reading existing solidity from ChunkData avoids recomputing 3D noise and ensures
     * Paper 26.4+ stone resets are completely replaced with Nether materials.
     */
    @Override
    public void generateSurface(
            @NotNull WorldInfo worldInfo,
            @NotNull Random random,
            int chunkX,
            int chunkZ,
            @NotNull ChunkData chunkData) {
        Layout layout = layout(worldInfo, chunkData.getMaxHeight());
        NetherTerrain terrain = layout.terrain();
        NetherConfig cfg = terrain.config();
        NetherNoise.SeedNoise noise = terrain.noise();
        NetherTerrain.Shape shape = terrain.shape(chunkX, chunkZ);

        int topY = terrain.topY();
        int lavaLevel = cfg.lavaLevel();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        for (int x = 0; x < 16; x++) {
            int wx = baseX + x;
            for (int z = 0; z < 16; z++) {
                int wz = baseZ + z;
                int biomeIdx = shape.biome(x, z);
                double column = switch (biomeIdx) {
                    case NetherBiomeProvider.IDX_BASALT -> terrain.basaltColumn(wx, wz);
                    case NetherBiomeProvider.IDX_MIXED -> FusedBlend.ground(noise, wx, wz,
                            NetherBiomeProvider.mixedForestEdge(noise, cfg, wx, wz));
                    default -> 0.0;
                };
                double patchNoise = noise.sampleSurface2D(wx, wz, 22.0);
                double shoreNoise = noise.sampleSurface2D(wx + 713, wz - 521, 14.0);

                boolean airAbove = false;
                boolean lavaAbove = false;
                int depthFromFloor = 99;

                for (int y = topY - 1; y >= 0; y--) {
                    Material current = chunkData.getType(x, y, z);
                    if (current == Material.BEDROCK) {
                        airAbove = false;
                        lavaAbove = false;
                        depthFromFloor = 99;
                        continue;
                    }

                    if (!current.isSolid()) {
                        airAbove = current.isAir();
                        lavaAbove = current == Material.LAVA;
                        depthFromFloor = 99;
                        continue;
                    }

                    if (airAbove) {
                        depthFromFloor = 0;
                    } else if (depthFromFloor < 99) {
                        depthFromFloor++;
                    }

                    boolean airBelow = y > 0 && chunkData.getType(x, y - 1, z).isAir();
                    boolean nearLavaShore = y >= lavaLevel - 3 && y <= lavaLevel + 2
                            && (airAbove || lavaAbove || y <= lavaLevel);

                    Material painted = chooseMaterial(
                            biomeIdx, y, lavaLevel, airAbove, lavaAbove, airBelow,
                            nearLavaShore, depthFromFloor, patchNoise, shoreNoise,
                            column);

                    chunkData.setBlock(x, y, z, painted);
                    airAbove = false;
                    lavaAbove = false;
                }
            }
        }

        if (cfg.decoration().enabled()) {
            layout.features().place(chunkData, chunkX, chunkZ);
            ColumnDecorator.decorate(terrain, chunkData, chunkX, chunkZ);
        }
    }

    private static Material chooseMaterial(
            int biomeIdx,
            int y,
            int lavaLevel,
            boolean airAbove,
            boolean lavaAbove,
            boolean airBelow,
            boolean nearLavaShore,
            int depthFromFloor,
            double patchNoise,
            double shoreNoise,
            double column) {
        return switch (biomeIdx) {
            case NetherBiomeProvider.IDX_CRIMSON -> {
                if (airAbove && y >= lavaLevel) {
                    yield Material.CRIMSON_NYLIUM;
                }
                if (nearLavaShore && y <= lavaLevel && (airAbove || lavaAbove) && shoreNoise > 0.28) {
                    yield Material.MAGMA_BLOCK;
                }
                yield Material.NETHERRACK;
            }
            case NetherBiomeProvider.IDX_WARPED -> {
                if (airAbove && y >= lavaLevel) {
                    yield Material.WARPED_NYLIUM;
                }
                if (nearLavaShore && y <= lavaLevel && (airAbove || lavaAbove) && shoreNoise > 0.28) {
                    yield Material.MAGMA_BLOCK;
                }
                yield Material.NETHERRACK;
            }
            case NetherBiomeProvider.IDX_MIXED -> {
                if (airAbove && y >= lavaLevel) {
                    yield FusedBlend.groundBlock(column, patchNoise);
                }
                if (nearLavaShore && y <= lavaLevel && (airAbove || lavaAbove) && shoreNoise > 0.28) {
                    yield Material.MAGMA_BLOCK;
                }
                yield Material.NETHERRACK;
            }
            case NetherBiomeProvider.IDX_SOUL_SAND -> {
                if (depthFromFloor <= 3 && y >= lavaLevel - 2) {
                    if (depthFromFloor == 0 && patchNoise > 0.05) {
                        yield Material.SOUL_SAND;
                    }
                    yield patchNoise > 0.25 ? Material.SOUL_SAND : Material.SOUL_SOIL;
                }
                if (airBelow) {
                    yield patchNoise > 0.15 ? Material.SOUL_SOIL : Material.NETHERRACK;
                }
                yield Material.NETHERRACK;
            }
            case NetherBiomeProvider.IDX_BASALT -> {
                if (nearLavaShore && y <= lavaLevel + 1 && (airAbove || lavaAbove) && shoreNoise > 0.22) {
                    yield Material.MAGMA_BLOCK;
                }
                if (depthFromFloor <= 6 || airBelow) {
                    // The same rock for all of a column, so they stand out from each other
                    double rock = column + patchNoise * 0.35;
                    if (rock > 0.86) {
                        yield Material.SMOOTH_BASALT;
                    }
                    yield rock > 0.34 ? Material.BASALT : Material.BLACKSTONE;
                }
                yield Material.NETHERRACK;
            }
            default -> { // NETHER_WASTES
                if (nearLavaShore && (airAbove || lavaAbove)) {
                    if (y >= lavaLevel - 2 && y <= lavaLevel && shoreNoise > 0.22) {
                        yield Material.MAGMA_BLOCK;
                    }
                    if (y >= lavaLevel && y <= lavaLevel + 2 && patchNoise > 0.30) {
                        yield Material.GRAVEL;
                    }
                    if (y >= lavaLevel - 1 && y <= lavaLevel + 1 && patchNoise < -0.34) {
                        yield Material.SOUL_SAND;
                    }
                }
                yield Material.NETHERRACK;
            }
        };
    }

    /**
     * Deterministic coordinate-hashed jagged bedrock bands at floor and roof.
     */
    @Override
    public void generateBedrock(
            @NotNull WorldInfo worldInfo,
            @NotNull Random random,
            int chunkX,
            int chunkZ,
            @NotNull ChunkData chunkData) {
        NetherConfig cfg = plugin.getNetherConfig();
        long seed = worldInfo.getSeed();
        int topY = Math.min(cfg.topY(), chunkData.getMaxHeight());
        int thickness = Math.min(cfg.bedrockThickness(), topY / 4);
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        for (int x = 0; x < 16; x++) {
            int wx = baseX + x;
            for (int z = 0; z < 16; z++) {
                int wz = baseZ + z;

                // Floor bedrock: solid at y=0, tapering up to y=thickness-1
                chunkData.setBlock(x, 0, z, Material.BEDROCK);
                for (int y = 1; y < thickness; y++) {
                    double chance = (double) (thickness - y) / thickness;
                    if (NetherNoise.SeedNoise.hash01(seed ^ 0x1122334455667788L, wx, y, wz) < chance) {
                        chunkData.setBlock(x, y, z, Material.BEDROCK);
                    }
                }

                // Roof bedrock: solid at y=topY-1, tapering down to y=topY-thickness
                chunkData.setBlock(x, topY - 1, z, Material.BEDROCK);
                for (int d = 1; d < thickness; d++) {
                    int y = topY - 1 - d;
                    double chance = (double) (thickness - d) / thickness;
                    if (NetherNoise.SeedNoise.hash01(seed ^ 0x8877665544332211L, wx, y, wz) < chance) {
                        chunkData.setBlock(x, y, z, Material.BEDROCK);
                    }
                }
            }
        }
    }

    @Override
    public @Nullable BiomeProvider getDefaultBiomeProvider(@NotNull WorldInfo worldInfo) {
        return biomeProvider;
    }

    @Override
    public boolean shouldGenerateNoise() {
        return false;
    }

    @Override
    public boolean shouldGenerateSurface() {
        return false;
    }

    @Override
    public boolean shouldGenerateBedrock() {
        return false;
    }

    @Override
    public boolean shouldGenerateCaves() {
        return false;
    }

    @Override
    public boolean shouldGenerateStructures() {
        return true;
    }

    @Override
    public boolean shouldGenerateDecorations() {
        return true;
    }

    @Override
    public boolean shouldGenerateMobs() {
        return true;
    }
}
