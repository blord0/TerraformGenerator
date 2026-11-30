package org.terraform.biome.ocean;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.GlowLichen;
import org.bukkit.block.data.type.SeaPickle;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeType;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.data.SimpleLocation;
import org.terraform.small_items.PlantBuilder;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.CoralGenerator;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * A rare take on the Coral Reef Ocean (biome.glowreef.chance): the same
 * coral, lit from inside by sea lanterns, with glowing sea pickle beds and
 * glow lichen over the rocks, so the reef glows at night.
 */
public class GlowReefOceanHandler extends CoralReefOceanHandler {

    public GlowReefOceanHandler(BiomeType oceanType) {
        super(oceanType);
    }

    @Override
    public void populateSmallItems(TerraformWorld world,
                                   @NotNull Random random,
                                   int rawX,
                                   int surfaceY,
                                   int rawZ,
                                   @NotNull PopulatorDataAbstract data)
    {
        super.populateSmallItems(world, random, rawX, surfaceY, rawZ, data);
        if (surfaceY >= TerraformGenerator.seaLevel - 1
            || data.getType(rawX, surfaceY + 1, rawZ) != Material.WATER)
        {
            return;
        }
        Material ground = data.getType(rawX, surfaceY, rawZ);
        int roll = random.nextInt(100);
        if (roll < 6 && ground == Material.SAND) {
            // Sea pickles light up when they're underwater
            SeaPickle pickle = (SeaPickle) Material.SEA_PICKLE.createBlockData();
            pickle.setPickles(GenUtils.randInt(random, 1, pickle.getMaximumPickles()));
            pickle.setWaterlogged(true);
            data.setBlockData(rawX, surfaceY + 1, rawZ, pickle);
        }
        else if (roll < 8) {
            data.setType(rawX, surfaceY, rawZ, Material.SEA_LANTERN);
        }
        else if (roll < 40 && TConfig.arePlantsEnabled() && ground == Material.SAND) {
            // Seagrass over the open sand, which the coral reef leaves bare
            if (roll < 34 || data.getType(rawX, surfaceY + 2, rawZ) != Material.WATER) {
                PlantBuilder.SEAGRASS.build(data, rawX, surfaceY + 1, rawZ);
            }
            else {
                PlantBuilder.TALL_SEAGRASS.build(data, rawX, surfaceY + 1, rawZ);
            }
        }
        else if (roll < 46 && TConfig.arePlantsEnabled() && BlockUtils.isStoneLike(ground)) {
            GlowLichen lichen = (GlowLichen) Material.GLOW_LICHEN.createBlockData();
            lichen.setFace(BlockFace.DOWN, true);
            lichen.setWaterlogged(true);
            data.setBlockData(rawX, surfaceY + 1, rawZ, lichen);
        }
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        super.populateLargeItems(tw, random, data);

        // A second, offset layer of small coral, so the reef is denser and
        // the gaps of bare sand between the coral are smaller
        for (SimpleLocation sLoc : GenUtils.randomObjectPositions(tw, data.getChunkX(), data.getChunkZ(), 5, 0.5f)) {
            int coralY = GenUtils.getHighestGround(data, sLoc.getX(), sLoc.getZ());
            if (coralY >= TerraformGenerator.seaLevel - 1
                || tw.getBiomeBank(sLoc.getX(), sLoc.getZ()) != BiomeBank.GLOW_REEF
                || data.getType(sLoc.getX(), coralY + 1, sLoc.getZ()).isSolid()
                || !keepCoralNearEdge(tw, random, sLoc.getX(), sLoc.getZ()))
            {
                continue;
            }
            CoralGenerator.generateCoral(data, sLoc.getX(), coralY, sLoc.getZ());
        }

        // Sea lanterns set into the coral
        int baseX = data.getChunkX() * 16;
        int baseZ = data.getChunkZ() * 16;
        for (int x = baseX; x < baseX + 16; x++) {
            for (int z = baseZ; z < baseZ + 16; z++) {
                if (tw.getBiomeBank(x, z) != BiomeBank.GLOW_REEF) {
                    continue;
                }
                int top = GenUtils.getHighestGround(data, x, z);
                for (int y = top + 12; y >= top - 2; y--) {
                    Material m = data.getType(x, y, z);
                    if (Tag.CORAL_BLOCKS.isTagged(m)) {
                        if (GenUtils.chance(random, 1, 9)) {
                            data.setType(x, y, z, Material.SEA_LANTERN);
                        }
                        break;
                    }
                }
            }
        }
    }
}
