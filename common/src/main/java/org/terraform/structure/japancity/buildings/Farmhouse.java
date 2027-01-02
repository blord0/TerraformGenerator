package org.terraform.structure.japancity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

import static org.terraform.structure.japancity.buildings.JapanFrame.*;

/**
 * Rural Japanese minka farmsteads: steep thatched gassho-style houses,
 * L-shaped magariya farmhouses with attached barns, and orchard cottages.
 */
public final class Farmhouse {
    private Farmhouse() {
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
        fr.ground(Material.GRASS_BLOCK, 18);
        if (fr.width < 9 || fr.depth < 10) {
            fr.set(fr.width / 2, 1, fr.depth / 2, Material.HAY_BLOCK);
            fr.finish();
            return;
        }

        // Earthy yard near the front
        for (int r = 1; r < fr.width - 1; r++) {
            for (int d = 0; d < 4; d++) {
                if (rand.nextInt(3) != 0) {
                    fr.set(r, 0, d, rand.nextBoolean() ? Material.COARSE_DIRT : Material.DIRT_PATH);
                }
            }
        }

        int style = rand.nextInt(3);
        WallPalette p = switch (style) {
            case 0 -> EARTH_PLASTER;
            case 1 -> WARM_PLASTER;
            default -> BAMBOO_CREAM;
        };
        Tiles roofTiles = switch (style) {
            case 0 -> THATCH;
            case 1 -> rand.nextBoolean() ? THATCH : BARK;
            default -> BARK;
        };

        int houseWidth = Math.min(fr.width - 4, style == 1 && fr.width >= 13 ? 9 : 11);
        int r0 = style == 1 && fr.width >= 13 ? 1 : (fr.width - houseWidth) / 2;
        int r1 = r0 + houseWidth - 1;
        int d0 = 3;
        int d1 = Math.min(fr.depth - 3, d0 + 7);
        int mid = (r0 + r1) / 2;

        // Stone footing & timber-framed walls
        fr.fill(r0, r1, 0, 0, d0, d1, p.floor());
        fr.walls(r0, r1, d0, d1, 1, 4, p, true);

        // Front engawa porch with wooden posts and stepping stone
        for (int r = r0; r <= r1; r++) {
            if (r == mid) {
                fr.set(r, 0, d0 - 1, Material.COBBLESTONE);
            }
            else {
                fr.slab(r, 1, d0 - 1, Material.SPRUCE_SLAB, false);
            }
        }
        fr.fill(r0, r0, 1, 4, d0 - 1, d0 - 1, p.timber());
        fr.fill(r1, r1, 1, 4, d0 - 1, d0 - 1, p.timber());
        fr.door(mid, 1, d0, p.door(), BACK);
        fr.lanternBracket(mid + 1, 4, d0 - 1, p.timber());
        if (mid - 1 > r0) {
            fr.joined(mid - 1, 2, d0, p.lattice());
            fr.set(mid - 1, 1, d0 - 1, POTTED_PLANTS[rand.nextInt(POTTED_PLANTS.length)]);
        }

        // Distinctive roof silhouette per minka style
        if (style == 0) {
            // Steep thatched irimoya roof with prominent gable vents
            fr.irimoyaRoof(r0 - 2, r1 + 2, d0 - 2, d1 + 2, 5, roofTiles, p);
        }
        else if (style == 1) {
            fr.gableRoof(r0 - 1, r1 + 1, d0 - 2, d1 + 1, 5, roofTiles, p);
            // Attached side barn/storage wing if plot is wide enough
            if (fr.width - r1 >= 5) {
                int b0 = r1;
                int b1 = Math.min(fr.width - 2, r1 + 4);
                int bd0 = d0 + 1;
                int bd1 = Math.min(d1, bd0 + 4);
                fr.fill(b0, b1, 0, 0, bd0, bd1, Material.COARSE_DIRT);
                fr.walls(b0, b1, bd0, bd1, 1, 3, RUSTIC_MUD, false);
                fr.fill(b0 + 1, b1 - 1, 1, 2, bd0, bd0, Material.AIR);
                fr.gableRoof(b0, b1 + 1, bd0 - 1, bd1 + 1, 4, CEDAR, RUSTIC_MUD);
                fr.set(b1 - 1, 1, bd1 - 1, Material.HAY_BLOCK);
                fr.set(b1 - 1, 2, bd1 - 1, Material.HAY_BLOCK);
                fr.facing(b0 + 1, 1, bd1 - 1, Material.BARREL, BlockFace.UP);
            }
        }
        else {
            fr.irimoyaRoof(r0 - 2, r1 + 2, d0 - 2, d1 + 2, 5, roofTiles, p);
            fr.frontDormer(mid, d0 - 2, 5, roofTiles, p);
        }

        // Sunken irori hearth, sleeping area and rural stores
        int hearthD = (d0 + d1) / 2;
        fr.data(mid, 0, hearthD, "minecraft:campfire[signal_fire=false]");
        fr.slab(mid - 1, 1, hearthD, Material.DARK_OAK_SLAB, false);
        fr.slab(mid + 1, 1, hearthD, Material.DARK_OAK_SLAB, false);
        fr.bed(r0 + 1, 1, d1 - 1);
        fr.chest(r1 - 1, 1, d1 - 1, FRONT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
        fr.facing(r1 - 1, 1, d0 + 1, Material.BARREL, BlockFace.UP);
        fr.set(r0 + 1, 1, d0 + 1, rand.nextBoolean() ? Material.COMPOSTER : Material.LOOM);
        fr.lantern(r1 - 2, 1, d1 - 1, false);
        fr.villager(mid, 1, d0 + 1);

        // Front yard hay stack, water tub, and rustic bamboo/spruce fencing
        fr.set(0, 1, 0, Material.HAY_BLOCK);
        fr.set(1, 1, 0, Material.HAY_BLOCK);
        fr.set(0, 2, 0, Material.HAY_BLOCK);
        fr.data(fr.width - 1, 1, 0, "minecraft:water_cauldron[level=3]");
        fr.facing(fr.width - 2, 1, 0, Material.BARREL, BlockFace.UP);
        if (rand.nextBoolean()) {
            fr.tree(fr.width - 2, 1, rand.nextInt(3));
        }

        // Back vegetable plot or tea bushes framed by a low bamboo fence
        Material crop = switch (rand.nextInt(3)) {
            case 0 -> Material.CARROTS;
            case 1 -> Material.BEETROOTS;
            default -> Material.WHEAT;
        };
        for (int r = 1; r < fr.width - 1; r++) {
            fr.joined(r, 1, fr.depth - 1, Material.BAMBOO_FENCE);
            for (int d = d1 + 2; d < fr.depth - 1; d++) {
                if (style == 2 && (d - d1) % 2 == 0) {
                    fr.set(r, 1, d, rand.nextInt(3) == 0 ? Material.FLOWERING_AZALEA : Material.AZALEA);
                }
                else {
                    fr.data(r, 0, d, "minecraft:farmland[moisture=7]");
                    fr.set(r, 1, d, crop);
                }
            }
        }
        fr.finish();
    }
}
