package org.terraform.biome.flat;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.Snowable;
import org.bukkit.block.data.type.CaveVinesPlant;
import org.bukkit.block.data.type.Lantern;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeBlender;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.SimpleLocation;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.tree.FractalTreeBuilder;
import org.terraform.tree.FractalTypes;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A rare take on Scarlet Arched Cliffs (biome.frozenscarletarchedcliffs.chance):
 * snowy islands with big icy blue trees on spruce trunks, over a frozen
 * ocean with ice spikes. Glow berries and glow lichen hang under the islands,
 * and soul lanterns under the trees.
 */
public class FrozenScarletArchedCliffsHandler extends ArchedCliffsHandler {

    private static final int SEABED_DEPTH = 12;
    private static final Map<TerraformWorld, BiomeBlender> BLENDERS = new ConcurrentHashMap<>();

    @Override
    protected @NotNull BiomeBank getBiomeBank() {
        return BiomeBank.FROZEN_SCARLET_ARCHED_CLIFFS;
    }

    /**
     * Only shows when custom biomes are off
     */
    @Override
    public @NotNull Biome getBiome() {
        return Biome.SNOWY_TAIGA;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.ICY_FOREST;
    }

    // The ground is underwater, so without these it would all turn into river
    @Override
    public @NotNull BiomeBank getBeachType() {
        return getBiomeBank();
    }

    @Override
    public @NotNull BiomeBank getRiverType() {
        return getBiomeBank();
    }

    @Override
    public double calculateHeight(TerraformWorld tw, int x, int z) {
        return TerraformGenerator.seaLevel - SEABED_DEPTH;
    }

    /**
     * Ignores water, as it's all water. The other cliffs stop at water, so the
     * islands fade out towards those as well.
     */
    @Override
    protected double getEdgeFactor(@NotNull TerraformWorld tw, int x, int z) {
        return BLENDERS.computeIfAbsent(tw, w -> new BiomeBlender(w, true, false).setGridBlendingFactor(4))
                       .getEdgeFactor(getBiomeBank(), x, z);
    }

    // Caves would open up into the water
    @Override
    public int getMaxHeightForCaves(@NotNull TerraformWorld tw, int x, int z) {
        return TerraformGenerator.seaLevel - SEABED_DEPTH * 2;
    }

    // The ground and the pillars. Anything that rises out of the water is ice.
    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.PACKED_ICE,
                Material.PACKED_ICE,
                Material.PACKED_ICE,
                Material.PACKED_ICE,
                Material.PACKED_ICE
        };
    }

    // Everything down low is ice, and the islands are stone
    @Override
    protected @NotNull Material getArchMaterial(int y) {
        return y < TerraformGenerator.seaLevel + 28 ? Material.PACKED_ICE : super.getArchMaterial(y);
    }

    // The tops of the islands
    @Override
    protected Material @NotNull [] getPlatformCrust(@NotNull Random rand, Material @NotNull [] groundCrust) {
        return super.getSurfaceCrust(rand);
    }

    @Override
    public void populateSmallItems(TerraformWorld world,
                                   @NotNull Random random,
                                   int rawX,
                                   int surfaceY,
                                   int rawZ,
                                   @NotNull PopulatorDataAbstract data)
    {
        populateSurfaceItems(world, random, rawX, surfaceY, rawZ, data);

        // Full ice sheet, also under the islands. Nothing else goes down there.
        if (data.getType(rawX, TerraformGenerator.seaLevel, rawZ) == Material.WATER) {
            data.setType(rawX, TerraformGenerator.seaLevel, rawZ, Material.ICE);
        }

        if (surfaceY > TerraformGenerator.seaLevel + 20) {
            populateIslandUnderside(random, rawX, surfaceY, rawZ, data);
        }
    }

    /**
     * Glow lichen and glow berry vines under the islands, so they light up
     * the ice below at night
     */
    private void populateIslandUnderside(@NotNull Random random,
                                         int rawX,
                                         int surfaceY,
                                         int rawZ,
                                         @NotNull PopulatorDataAbstract data)
    {
        if (!TConfig.arePlantsEnabled()) {
            return;
        }
        int y = surfaceY;
        while (y > surfaceY - 60 && data.getType(rawX, y, rawZ).isSolid()) {
            y--;
        }
        // Has to be an open underside, not a gap in the island
        if (y <= TerraformGenerator.seaLevel + 4
            || data.getType(rawX, y, rawZ) != Material.AIR
            || data.getType(rawX, y - 1, rawZ) != Material.AIR)
        {
            return;
        }
        if (GenUtils.chance(random, 1, 30)) {
            int length = GenUtils.randInt(random, 2, 8);
            for (int i = 0; i < length; i++) {
                if (data.getType(rawX, y - i - 1, rawZ) != Material.AIR) {
                    length = i + 1;
                    break;
                }
            }
            for (int i = 0; i < length; i++) {
                CaveVinesPlant vine = (CaveVinesPlant) (i == length - 1
                                                        ? Material.CAVE_VINES
                                                        : Material.CAVE_VINES_PLANT).createBlockData();
                vine.setBerries(GenUtils.chance(random, 1, 2));
                data.setBlockData(rawX, y - i, rawZ, vine);
            }
        }
        else if (GenUtils.chance(random, 1, 8)) {
            MultipleFacing lichen = (MultipleFacing) Material.GLOW_LICHEN.createBlockData();
            lichen.setFace(BlockFace.UP, true);
            data.setBlockData(rawX, y, rawZ, lichen);
        }
    }

    @Override
    protected void populateSurfaceItems(TerraformWorld world,
                                        @NotNull Random random,
                                        int rawX,
                                        int surfaceY,
                                        int rawZ,
                                        @NotNull PopulatorDataAbstract data)
    {
        if (data.getType(rawX, surfaceY, rawZ) != Material.GRASS_BLOCK
            || data.getType(rawX, surfaceY + 1, rawZ) != Material.AIR)
        {
            return;
        }
        data.setType(rawX, surfaceY + 1, rawZ, Material.SNOW);
        if (data.getBlockData(rawX, surfaceY, rawZ) instanceof Snowable snowable) {
            snowable.setSnowy(true);
            data.setBlockData(rawX, surfaceY, rawZ, snowable);
        }
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        populateSpikes(tw, random, data);

        SimpleLocation[] trees = GenUtils.randomObjectPositions(tw, data.getChunkX(), data.getChunkZ(), 14);

        for (SimpleLocation sLoc : trees) {
            sLoc = sLoc.getAtY(GenUtils.getHighestGround(data, sLoc.getX(), sLoc.getZ()));
            if (tw.getBiomeBank(sLoc.getX(), sLoc.getZ()) == getBiomeBank()
                && BlockUtils.isTreeGround(data.getType(sLoc.getX(), sLoc.getY(), sLoc.getZ()))
                && hasRoomForTree(tw, sLoc))
            {
                populateTree(tw, random, data, sLoc.getX(), sLoc.getY(), sLoc.getZ());
            }
        }
    }

    /**
     * Rooted in the seabed. The tall ones go up to the islands, so there's a
     * way up.
     */
    private void populateSpikes(@NotNull TerraformWorld tw,
                                @NotNull Random random,
                                @NotNull PopulatorDataAbstract data)
    {
        for (SimpleLocation sLoc : GenUtils.randomObjectPositions(tw, data.getChunkX(), data.getChunkZ(), 24, 0.5f)) {
            int x = sLoc.getX();
            int z = sLoc.getZ();
            if (tw.getBiomeBank(x, z) != getBiomeBank() || getEdgeFactor(tw, x, z) < 0.2) {
                continue;
            }
            int ground = (int) HeightMap.getPreciseHeight(tw, x, z);
            boolean tall = GenUtils.chance(random, 1, 4);
            int radius = tall ? GenUtils.randInt(random, 7, 9) : GenUtils.randInt(random, 4, 7);
            int tip = tall
                      ? getLowestIslandTop(tw, x, z, radius * 2) - 3
                      : TerraformGenerator.seaLevel + GenUtils.randInt(random, 13, 24);
            int height = tip - ground;
            // genSpike starts a fifth of the height below the given y
            IceSpikesHandler.genSpike(tw, random, data, x, ground + height / 5, z, radius, height);
        }
    }

    /**
     * Spikes lean, so this looks around as well
     */
    private int getLowestIslandTop(@NotNull TerraformWorld tw, int x, int z, int reach) {
        int lowest = Integer.MAX_VALUE;
        for (int nx = -reach; nx <= reach; nx += 3) {
            for (int nz = -reach; nz <= reach; nz += 3) {
                lowest = Math.min(lowest, (int) (HeightMap.CORE.getHeight(tw, x + nx, z + nz)
                                                 - HeightMap.ATTRITION.getHeight(tw, x + nx, z + nz) + 55));
            }
        }
        return lowest;
    }

    /**
     * The trunks are thick, and would hang off the edge of an island
     */
    private boolean hasRoomForTree(@NotNull TerraformWorld tw, @NotNull SimpleLocation sLoc) {
        for (BlockFace face : BlockUtils.directBlockFaces) {
            int y = GenUtils.getTransformedHeight(tw,
                    sLoc.getX() + face.getModX() * 4,
                    sLoc.getZ() + face.getModZ() * 4
            );
            if (Math.abs(y - sLoc.getY()) > 4) {
                return false;
            }
        }
        return true;
    }

    /**
     * A few soul lanterns hanging under the leaves. Their light is too weak to
     * melt ice.
     */
    private void hangLanterns(@NotNull Random random, @NotNull PopulatorDataAbstract data, int x, int y, int z) {
        int placed = 0;
        int wanted = GenUtils.randInt(random, 1, 3);
        for (int attempt = 0; attempt < 16 && placed < wanted; attempt++) {
            int lx = x + GenUtils.randInt(random, -7, 7);
            int lz = z + GenUtils.randInt(random, -7, 7);
            for (int ly = y + 4; ly < y + 40; ly++) {
                if (data.getType(lx, ly, lz) == Material.DARK_OAK_LEAVES) {
                    if (data.getType(lx, ly - 1, lz) == Material.AIR && data.getType(lx, ly - 2, lz) == Material.AIR) {
                        Lantern lantern = (Lantern) Material.SOUL_LANTERN.createBlockData();
                        lantern.setHanging(true);
                        data.setBlockData(lx, ly - 1, lz, lantern);
                        placed++;
                    }
                    break;
                }
            }
        }
    }

    @Override
    protected void populateTree(@NotNull TerraformWorld tw,
                                @NotNull Random random,
                                @NotNull PopulatorDataAbstract data,
                                int x,
                                int y,
                                int z)
    {
        FractalTreeBuilder tree = TConfig.c.TREES_SCARLET_BIG_ENABLED
                                  ? new FractalTreeBuilder(FractalTypes.Tree.SCARLET_BIG).setTrunkType(Material.SPRUCE_WOOD)
                                  : new FractalTreeBuilder(FractalTypes.Tree.SCARLET_SMALL).setTrunkType(Material.SPRUCE_LOG);
        // Tinted icy blue by the custom biome
        tree.getFractalLeaves().setMaterial(Material.DARK_OAK_LEAVES);
        tree.build(tw, data, x, y, z);
        hangLanterns(random, data, x, y, z);

        BlockUtils.lambdaCircularPatch(random.nextInt(132798), 7f, new SimpleBlock(data, x, y, z), (b) -> {
            if (b.getType() == Material.GRASS_BLOCK) {
                Snowable podzol = (Snowable) Material.PODZOL.createBlockData();
                podzol.setSnowy(b.getUp().getType() == Material.SNOW);
                b.setBlockData(podzol);
            }
        });
    }
}
