package org.terraform.structure.japancity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

/**
 * A banked paddy: rows of rice between channels of still water
 */
public final class RicePaddy {
    private RicePaddy() {
    }

    public static void build(@NotNull PopulatorDataAbstract data,
                             @NotNull Random rand,
                             int minX,
                             int minZ,
                             int sizeX,
                             int sizeZ,
                             int groundY,
                             @NotNull BlockFace front)
    {
        JapanFrame fr = new JapanFrame(data, minX, minZ, sizeX, sizeZ, groundY, front);
        fr.ground(Material.DIRT_PATH, 6);
        int age = 4 + rand.nextInt(3);
        for (int r = 1; r < fr.width - 1; r++) {
            for (int d = 1; d < fr.depth - 1; d++) {
                fr.set(r, -1, d, Material.MUD);
                // A cross bank every so often to walk along
                if (d % 8 == 0) {
                    continue;
                }
                if (r % 3 == 2) {
                    fr.set(r, 0, d, Material.WATER);
                }
                else {
                    fr.data(r, 0, d, "minecraft:farmland[moisture=7]");
                    fr.data(r, 1, d, "minecraft:wheat[age=" + Math.min(7, age + rand.nextInt(2)) + "]");
                }
            }
        }
        if (rand.nextInt(3) == 0) {
            fr.stoneLantern(0, 0);
        }
        fr.finish();
    }
}
