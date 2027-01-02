package org.terraform.structure.village.chinese;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * The ground as it was before the village was built. Read from the world rather
 * than the height map, so that rock pillars and the like are seen.
 */
final class VillageTerrain {
    private final PopulatorDataAbstract data;
    private final Map<Long, Integer> heights = new HashMap<>();

    VillageTerrain(@NotNull PopulatorDataAbstract data) {
        this.data = data;
    }

    static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    int ground(int x, int z) {
        Integer cached = heights.get(key(x, z));
        if (cached != null) {
            return cached;
        }
        int y = GenUtils.getHighestGround(data, x, z);
        // Skip over bamboo, trunks and anything else growing there
        while (y > TerraformGenerator.seaLevel - 30 && !isTerrain(data.getType(x, y, z))) {
            y--;
        }
        heights.put(key(x, z), y);
        return y;
    }

    boolean isWet(int x, int z) {
        int y = ground(x, z);
        return y < TerraformGenerator.seaLevel && !data.getType(x, y + 1, z).isAir();
    }

    // The height a path would run at, which is the surface over water
    int walkHeight(int x, int z) {
        return isWet(x, z) ? TerraformGenerator.seaLevel : ground(x, z);
    }

    static boolean isTerrain(@NotNull Material mat) {
        if (BlockUtils.isStoneLike(mat)) {
            return true;
        }
        return switch (mat) {
            case SAND, RED_SAND, GRAVEL, CLAY, MOSS_BLOCK, MOSSY_COBBLESTONE, TUFF, SANDSTONE, SNOW_BLOCK -> true;
            default -> mat.name().endsWith("TERRACOTTA") || mat.name().equals("MUD");
        };
    }

    /**
     * @return the median ground height of the rectangle
     */
    int median(int x, int z, int halfX, int halfZ) {
        int[] all = new int[(halfX * 2 + 1) * (halfZ * 2 + 1)];
        int i = 0;
        for (int dx = -halfX; dx <= halfX; dx++) {
            for (int dz = -halfZ; dz <= halfZ; dz++) {
                all[i++] = ground(x + dx, z + dz);
            }
        }
        Arrays.sort(all);
        return all[all.length / 2];
    }
}
