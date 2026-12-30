package org.terraformnether;

import org.bukkit.Material;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Random;

/**
 * Custom 3D Nether chunk generator built solely on the public Bukkit ChunkGenerator API.
 * Vanilla structures, decorations (ores, glowstone, fungi), and mob spawning remain enabled.
 */
public final class NetherChunkGenerator extends ChunkGenerator {

    // Per-biome shaping profiles indexed by NetherBiomeProvider.IDX_*
    // [WASTES, CRIMSON, WARPED, SOUL_SAND, BASALT]
    private static final double[] THRESHOLD_OFFSET = {0.00, -0.02, -0.02, 0.065, -0.035};
    private static final double[] VERTICAL_STRETCH = {1.00, 0.90, 0.90, 1.25, 0.95};
    private static final double[] SHELF_MULT = {1.00, 1.45, 1.45, 0.85, 1.15};
    private static final double[] DETAIL_MULT = {0.60, 0.45, 0.45, 0.40, 1.65};
    private static final double[] VAULT_OPENING = {0.00, 0.00, 0.00, 0.08, 0.00};
    private static final double[] TERRACE_STRENGTH = {0.00, 0.00, 0.00, 0.00, 0.065};

    private final TerraformNetherPlugin plugin;
    private final NetherBiomeProvider biomeProvider;

    public NetherChunkGenerator(TerraformNetherPlugin plugin) {
        this.plugin = plugin;
        this.biomeProvider = new NetherBiomeProvider(plugin);
    }

    @Override
    public void generateNoise(
            @NotNull WorldInfo worldInfo,
            @NotNull Random random,
            int chunkX,
            int chunkZ,
            @NotNull ChunkData chunkData) {
        NetherConfig cfg = plugin.getNetherConfig();
        NetherNoise.SeedNoise noise = plugin.getNetherNoise().forSeed(worldInfo.getSeed());

        int topY = Math.min(cfg.topY(), chunkData.getMaxHeight());
        int lavaLevel = cfg.lavaLevel();
        int yCells = (topY + 3) / 4; // 32 cells -> 33 vertical grid samples for topY = 128

        double[][][] grid = new double[5][yCells + 1][5];
        double[] climateScratch = new double[2];
        double[] weights = new double[5];

        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        for (int ix = 0; ix < 5; ix++) {
            int wx = baseX + (ix << 2);
            for (int iz = 0; iz < 5; iz++) {
                int wz = baseZ + (iz << 2);

                NetherBiomeProvider.computeBlendWeights(noise, cfg, wx, wz, climateScratch, weights);
                double thresholdOff = blend(weights, THRESHOLD_OFFSET);
                double vStretch = blend(weights, VERTICAL_STRETCH);
                double shelfMult = blend(weights, SHELF_MULT);
                double detailMult = blend(weights, DETAIL_MULT);
                double vaultOpen = blend(weights, VAULT_OPENING);
                double terraceAmt = blend(weights, TERRACE_STRENGTH);

                double shelfNoise = noise.sampleShelf2D(wx, wz, cfg.shelfScale());
                double lowerShelfY = lavaLevel + 5.0 + shelfNoise * 12.0;

                for (int iy = 0; iy <= yCells; iy++) {
                    int wy = iy << 2;
                    grid[ix][iy][iz] = evaluateDensity(
                            noise, cfg, wx, wy, wz,
                            thresholdOff, vStretch, shelfMult, detailMult, vaultOpen, terraceAmt,
                            shelfNoise, lowerShelfY, topY);
                }
            }
        }

        for (int x = 0; x < 16; x++) {
            int gx = x >> 2;
            double fx = (x & 3) * 0.25;
            for (int z = 0; z < 16; z++) {
                int gz = z >> 2;
                double fz = (z & 3) * 0.25;

                for (int y = 0; y < topY; y++) {
                    int gy = y >> 2;
                    double fy = (y & 3) * 0.25;

                    double d00 = lerp(fz, grid[gx][gy][gz], grid[gx][gy][gz + 1]);
                    double d01 = lerp(fz, grid[gx][gy + 1][gz], grid[gx][gy + 1][gz + 1]);
                    double d10 = lerp(fz, grid[gx + 1][gy][gz], grid[gx + 1][gy][gz + 1]);
                    double d11 = lerp(fz, grid[gx + 1][gy + 1][gz], grid[gx + 1][gy + 1][gz + 1]);
                    double d0 = lerp(fy, d00, d01);
                    double d1 = lerp(fy, d10, d11);
                    double density = lerp(fx, d0, d1);

                    if (density > 0.0) {
                        chunkData.setBlock(x, y, z, Material.NETHERRACK);
                    } else if (y < lavaLevel) {
                        chunkData.setBlock(x, y, z, Material.LAVA);
                    }
                }
            }
        }
    }

    private static double evaluateDensity(
            NetherNoise.SeedNoise noise,
            NetherConfig cfg,
            int x,
            int y,
            int z,
            double thresholdOff,
            double vStretch,
            double shelfMult,
            double detailMult,
            double vaultOpen,
            double terraceAmt,
            double shelfNoise,
            double lowerShelfY,
            int topY) {
        double d = noise.sampleCavern3D(x, y, z, cfg.horizontalScale(), cfg.verticalScale() * vStretch);

        if (cfg.detailStrength() > 0.0 && detailMult > 0.0) {
            d += noise.sampleDetail3D(x, y, z, cfg.detailScale()) * cfg.detailStrength() * detailMult;
        }

        // Walkable shelf modulation above lava level
        if (cfg.shelfBias() != 0.0) {
            double dy = (y - lowerShelfY) / 11.0;
            double lowerBand = Math.exp(-(dy * dy));
            d += cfg.shelfBias() * shelfMult * (lowerBand * (0.45 + 0.55 * shelfNoise) - 0.12);
        }

        // Extra mid-cavern openness for Soul Sand Valley vaults
        if (vaultOpen > 0.0 && y > cfg.lavaLevel() + 6 && y < cfg.roofBarrierY()) {
            double midY = (cfg.lavaLevel() + cfg.roofBarrierY()) * 0.5;
            double span = (cfg.roofBarrierY() - cfg.lavaLevel()) * 0.45;
            double norm = (y - midY) / Math.max(1.0, span);
            double bell = Math.max(0.0, 1.0 - norm * norm);
            d -= vaultOpen * bell;
        }

        // Stepped craggy ledges for Basalt Deltas
        if (terraceAmt > 0.0) {
            double stepWave = Math.sin(y * (Math.PI / 5.0));
            d += terraceAmt * stepWave;
        }

        d -= (cfg.densityThreshold() + thresholdOff);

        // Smooth closed floor barrier
        int floorY = cfg.floorBarrierY();
        if (y < floorY) {
            double t = (floorY - y) / (double) floorY;
            d += t * t * cfg.floorBarrierStrength();
        }

        // Smooth closed roof barrier
        int roofY = cfg.roofBarrierY();
        if (y > roofY) {
            double t = (y - roofY) / (double) Math.max(1, topY - roofY);
            d += t * t * cfg.roofBarrierStrength();
        }

        return d;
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
        NetherConfig cfg = plugin.getNetherConfig();
        long seed = worldInfo.getSeed();
        NetherNoise.SeedNoise noise = plugin.getNetherNoise().forSeed(seed);

        int topY = Math.min(cfg.topY(), chunkData.getMaxHeight());
        int lavaLevel = cfg.lavaLevel();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        double[] climateScratch = new double[2];

        for (int x = 0; x < 16; x++) {
            int wx = baseX + x;
            for (int z = 0; z < 16; z++) {
                int wz = baseZ + z;
                int biomeIdx = NetherBiomeProvider.selectBiomeIndex(noise, cfg, wx, wz, climateScratch);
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
                            seed, wx, wz);

                    chunkData.setBlock(x, y, z, painted);
                    airAbove = false;
                    lavaAbove = false;
                }
            }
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
            long seed,
            int wx,
            int wz) {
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
                if (depthFromFloor == 0 && y >= lavaLevel - 1) {
                    yield patchNoise > -0.10 ? Material.BASALT : Material.BLACKSTONE;
                }
                if (depthFromFloor <= 4) {
                    yield patchNoise > 0.10 ? Material.BLACKSTONE : Material.BASALT;
                }
                if (airBelow) {
                    yield patchNoise > 0.0 ? Material.BASALT : Material.BLACKSTONE;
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

    private static double blend(double[] weights, double[] values) {
        return weights[0] * values[0]
                + weights[1] * values[1]
                + weights[2] * values[2]
                + weights[3] * values[3]
                + weights[4] * values[4];
    }

    private static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }
}
