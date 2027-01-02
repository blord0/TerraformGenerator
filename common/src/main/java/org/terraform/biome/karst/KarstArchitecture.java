package org.terraform.biome.karst;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.block.data.type.Slab;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.utils.BlockUtils;

/**
 * The moon bridges
 */
final class KarstArchitecture {
    private static final Material RED = Material.STRIPPED_MANGROVE_LOG;

    private KarstArchitecture() {
    }

    /**
     * A steep single arch with a stone deck, red railing posts and lanterns
     */
    static void bridge(@NotNull PopulatorDataAbstract data, @NotNull KarstSites.Bridge b) {
        int sea = TerraformGenerator.seaLevel;
        int ax = b.alongX() ? 1 : 0;
        int az = 1 - ax;
        int span = b.before() + b.after();
        double rise = Math.max(3, Math.min(8, span * 0.3));
        int startY = Math.max(sea, b.startY());
        int endY = Math.max(sea, b.endY());

        for (int i = 0; i <= span; i++) {
            double s = (double) i / span;
            // Deck height in half blocks, so it can be walked over
            int halves = (int) Math.round(2 * (startY + (endY - startY) * s + rise * Math.sin(Math.PI * s)));
            int deck = Math.floorDiv(halves, 2);
            int along = i - b.before();
            // Underside of the round opening
            double open = (s - 0.5) / 0.4;
            int soffit = Math.abs(open) < 1
                         ? (int) Math.round(sea - 1 + (rise + Math.min(startY, endY) - sea) * Math.sqrt(1 - open * open))
                         : sea - 6;
            for (int w = -2; w <= 2; w++) {
                int x = b.x() + ax * along + az * w;
                int z = b.z() + az * along + ax * w;
                for (int y = deck + 1; y <= deck + 3; y++) {
                    data.setType(x, y, z, Material.AIR);
                }
                for (int y = deck; y >= Math.min(deck - 1, soffit); y--) {
                    if (y < deck - 1 && BlockUtils.isStoneLike(data.getType(x, y, z))) {
                        break;
                    }
                    data.setType(x, y, z, Math.abs(w) == 2 ? Material.STONE_BRICKS : Material.SMOOTH_STONE);
                }
                if ((halves & 1) == 1) {
                    slab(data, x, deck + 1, z, Material.STONE_BRICK_SLAB, Slab.Type.BOTTOM);
                }
                if (Math.abs(w) == 2) {
                    int rail = deck + 1;
                    if ((halves & 1) == 1) {
                        data.setType(x, rail, z, Material.STONE_BRICKS);
                        rail++;
                    }
                    if (i % 4 == 0 || i == span) {
                        data.setType(x, rail, z, RED);
                        data.setType(x, rail + 1, z, RED);
                        lantern(data, x, rail + 2, z);
                    }
                    else {
                        fence(data, x, rail, z, b.alongX(), !b.alongX());
                    }
                }
            }
        }
    }

    private static void slab(PopulatorDataAbstract data, int x, int y, int z, Material type, Slab.Type half) {
        Slab slab = (Slab) Bukkit.createBlockData(type);
        slab.setType(half);
        data.setBlockData(x, y, z, slab);
    }

    private static void fence(PopulatorDataAbstract data, int x, int y, int z, boolean alongX, boolean alongZ) {
        MultipleFacing fence = (MultipleFacing) Bukkit.createBlockData(Material.MANGROVE_FENCE);
        fence.setFace(BlockFace.EAST, alongX);
        fence.setFace(BlockFace.WEST, alongX);
        fence.setFace(BlockFace.NORTH, alongZ);
        fence.setFace(BlockFace.SOUTH, alongZ);
        data.setBlockData(x, y, z, fence);
    }

    private static void lantern(PopulatorDataAbstract data, int x, int y, int z) {
        Lantern lantern = (Lantern) Bukkit.createBlockData(Material.LANTERN);
        lantern.setHanging(false);
        data.setBlockData(x, y, z, lantern);
    }
}
