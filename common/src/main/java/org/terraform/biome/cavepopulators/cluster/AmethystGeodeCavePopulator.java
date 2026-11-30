package org.terraform.biome.cavepopulators.cluster;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;
import org.terraform.utils.blockdata.DirectionalBuilder;

import java.util.Random;

/**
 * A rare take on crystalline caves
 * (biome.cave.amethyst-cluster.crystalline-replace-chance): the cave is
 * lined like a geode, with amethyst and budding amethyst on the inside, then
 * calcite, then smooth basalt. Every size of amethyst bud grows out of it,
 * and tinted glass crystals stand on the floor.
 */
public class AmethystGeodeCavePopulator extends CrystallineClusterCavePopulator {

    private static final Material[] BUDS = {
            Material.SMALL_AMETHYST_BUD, Material.MEDIUM_AMETHYST_BUD, Material.LARGE_AMETHYST_BUD,
            Material.AMETHYST_CLUSTER, Material.AMETHYST_CLUSTER
    };

    public AmethystGeodeCavePopulator(float radius) {
        super(radius);
    }

    @Override
    protected void oneUnit(TerraformWorld tw,
                           @NotNull Random random,
                           @NotNull SimpleBlock ceil,
                           @NotNull SimpleBlock floor,
                           boolean boundary)
    {
        int caveHeight = ceil.getY() - floor.getY();

        // Don't touch slabbed floors or stalagmites
        if (Tag.SLABS.isTagged(floor.getType()) || Tag.WALLS.isTagged(floor.getType())) {
            return;
        }

        // Ceiling
        if (!BlockUtils.isOre(ceil.getType())) {
            line(random, ceil, BlockFace.UP);
            if (GenUtils.chance(random, 1, 3)) {
                bud(random, ceil.getDown(), BlockFace.DOWN);
            }
        }

        // Floor
        if (!BlockUtils.isOre(floor.getType())) {
            line(random, floor, BlockFace.DOWN);
            if (GenUtils.chance(random, 1, 25) && caveHeight > 3) {
                // Tinted glass crystal
                int h = GenUtils.randInt(random, 2, Math.min(6, caveHeight - 1));
                floor.getUp().LPillar(h, random, Material.TINTED_GLASS);
                bud(random, floor.getUp(h + 1), BlockFace.UP);
            }
            else if (GenUtils.chance(random, 1, 3)) {
                bud(random, floor.getUp(), BlockFace.UP);
            }
        }

        // Walls, lined the same way
        SimpleBlock target = floor.getUp();
        while (target.getY() < ceil.getY()) {
            for (BlockFace face : BlockUtils.directBlockFaces) {
                SimpleBlock rel = target.getRelative(face);
                if (BlockUtils.isStoneLike(rel.getType()) && !BlockUtils.isOre(rel.getType())) {
                    line(random, rel, face);
                    if (target.isAir() && GenUtils.chance(random, 1, 4)) {
                        bud(random, target, face.getOppositeFace());
                    }
                }
            }
            target = target.getUp();
        }
    }

    /**
     * Lines a block of the cave's edge: amethyst (sometimes budding) on the
     * inside, with calcite and smooth basalt behind it, away from the cave
     */
    private static void line(@NotNull Random random, @NotNull SimpleBlock edge, @NotNull BlockFace outward) {
        edge.setType(GenUtils.chance(random, 1, 6) ? Material.BUDDING_AMETHYST : Material.AMETHYST_BLOCK);
        SimpleBlock calcite = edge.getRelative(outward);
        if (BlockUtils.isStoneLike(calcite.getType()) && !BlockUtils.isOre(calcite.getType())) {
            calcite.setType(Material.CALCITE);
            SimpleBlock basalt = calcite.getRelative(outward);
            if (BlockUtils.isStoneLike(basalt.getType()) && !BlockUtils.isOre(basalt.getType())) {
                basalt.setType(Material.SMOOTH_BASALT);
            }
        }
    }

    private static void bud(@NotNull Random random, @NotNull SimpleBlock at, @NotNull BlockFace facing) {
        if (!at.isAir()) {
            return;
        }
        new DirectionalBuilder(BUDS[random.nextInt(BUDS.length)]).setFacing(facing).apply(at);
    }
}
