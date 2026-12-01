package org.terraform.biome.flat;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Snowable;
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
 * ocean with nothing but ice spikes.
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

        BlockUtils.lambdaCircularPatch(random.nextInt(132798), 7f, new SimpleBlock(data, x, y, z), (b) -> {
            if (b.getType() == Material.GRASS_BLOCK) {
                Snowable podzol = (Snowable) Material.PODZOL.createBlockData();
                podzol.setSnowy(b.getUp().getType() == Material.SNOW);
                b.setBlockData(podzol);
            }
        });
    }
}
