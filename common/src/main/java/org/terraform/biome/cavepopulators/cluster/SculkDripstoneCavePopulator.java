package org.terraform.biome.cavepopulators.cluster;

import org.bukkit.Bukkit;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.MultipleFacing;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataICABiomeWriterAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;
import org.terraform.utils.version.V_1_19;

import java.util.Random;

/**
 * A rare take on dripstone caves
 * (biome.cave.sculk-dripstone-cluster.dripstone-replace-chance): the same
 * dripstone, with sculk spreading over the floor and ceiling, sculk veins on
 * the walls and the odd sensor and catalyst. There are no shriekers, so it
 * can never summon a warden.
 */
public class SculkDripstoneCavePopulator extends DripstoneClusterCavePopulator {

    public SculkDripstoneCavePopulator(float radius) {
        super(radius);
    }

    @Override
    protected void oneUnit(TerraformWorld tw,
                           @NotNull Random random,
                           @NotNull SimpleBlock ceil,
                           @NotNull SimpleBlock floor,
                           boolean boundary)
    {
        super.oneUnit(tw, random, ceil, floor, boundary);

        // Sculk spreads thinner towards the edge of the cave
        int spread = boundary ? 4 : 2;

        if (ceil.isSolid() && GenUtils.chance(random, 1, spread)) {
            ceil.setType(V_1_19.SCULK);
        }
        if (floor.isSolid() && GenUtils.chance(random, 1, spread)) {
            floor.setType(V_1_19.SCULK);
            SimpleBlock up = floor.getUp();
            if (up.isAir()) {
                if (GenUtils.chance(random, 1, 80)) {
                    up.setType(V_1_19.SCULK_CATALYST);
                }
                else if (GenUtils.chance(random, 1, 25)) {
                    up.setType(V_1_19.SCULK_SENSOR);
                }
            }
        }

        // Veins creeping up the walls
        SimpleBlock target = floor.getUp();
        while (target.getY() < ceil.getY()) {
            if (target.isAir()) {
                for (BlockFace face : BlockUtils.directBlockFaces) {
                    // Only on full blocks. Pointed dripstone, other veins and
                    // sensors count as solid too, but a vein on them floats
                    if (target.getRelative(face).getType().isOccluding() && GenUtils.chance(random, 1, 6)) {
                        MultipleFacing vein = target.getType() == V_1_19.SCULK_VEIN
                                              ? (MultipleFacing) target.getBlockData()
                                              : (MultipleFacing) Bukkit.createBlockData(V_1_19.SCULK_VEIN);
                        vein.setFace(face, true);
                        target.setBlockData(vein);
                    }
                }
            }
            target = target.getUp();
        }
    }

    @Override
    public void applyBiome(@NotNull PopulatorDataICABiomeWriterAbstract data, int x, int floorY, int ceilY, int z) {
        for (int y = floorY; y < ceilY; y++) {
            data.setBiome(x, y, z, V_1_19.DEEP_DARK);
        }
    }
}
