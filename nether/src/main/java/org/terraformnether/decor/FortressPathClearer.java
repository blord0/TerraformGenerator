package org.terraformnether.decor;

import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;
import org.terraformnether.NetherConfig;
import org.terraformnether.TerraformNetherPlugin;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;

/**
 * Fortresses are built after the giant fungi and don't remove everything above their bridges.
 * This clears enough room to walk there.
 */
public final class FortressPathClearer extends BlockPopulator {

    private static final int HEADROOM = 3;
    private static final Set<Material> FUNGUS = EnumSet.of(
            Material.NETHER_WART_BLOCK, Material.WARPED_WART_BLOCK, Material.SHROOMLIGHT,
            Material.CRIMSON_STEM, Material.CRIMSON_HYPHAE, Material.WARPED_STEM, Material.WARPED_HYPHAE,
            Material.WEEPING_VINES, Material.WEEPING_VINES_PLANT,
            Material.TWISTING_VINES, Material.TWISTING_VINES_PLANT);

    private final TerraformNetherPlugin plugin;

    public FortressPathClearer(@NotNull TerraformNetherPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void populate(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ,
                         @NotNull LimitedRegion region) {
        NetherConfig config = plugin.getNetherConfig();
        if (!config.clearFortressPaths()) {
            return;
        }
        int topY = Math.min(config.topY(), worldInfo.getMaxHeight());
        for (int x = chunkX << 4; x < (chunkX << 4) + 16; x++) {
            for (int z = chunkZ << 4; z < (chunkZ << 4) + 16; z++) {
                int above = HEADROOM;
                boolean cleared = false;
                for (int y = config.lavaLevel(); y < topY; y++) {
                    Material type = region.getType(x, y, z);
                    boolean clearedBelow = cleared;
                    cleared = false;
                    if (type == Material.NETHER_BRICKS) {
                        above = 0;
                    } else if (above < HEADROOM) {
                        above++;
                        if (FUNGUS.contains(type)) {
                            region.setType(x, y, z, Material.AIR);
                            cleared = true;
                        } else if (!type.isAir()) {
                            // Something else is on top, so nobody walks here
                            above = HEADROOM;
                        }
                    } else if (clearedBelow) {
                        cleared = finishVine(region, x, y, z, type);
                    }
                }
            }
        }
    }

    /**
     * Takes care of a vine that lost its lower part.
     *
     * @return whether the block was removed
     */
    private static boolean finishVine(LimitedRegion region, int x, int y, int z, Material type) {
        if (type == Material.TWISTING_VINES || type == Material.TWISTING_VINES_PLANT) {
            // These stand on the part that's gone
            region.setType(x, y, z, Material.AIR);
            return true;
        }
        if (type == Material.WEEPING_VINES_PLANT) {
            // Without a fully grown end it would grow back down
            region.setBlockData(x, y, z, Blocks.WEEPING_TIP);
        }
        return false;
    }
}
