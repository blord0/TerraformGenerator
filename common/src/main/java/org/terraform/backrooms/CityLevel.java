package org.terraform.backrooms;

import org.bukkit.Axis;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Orientable;
import org.jetbrains.annotations.NotNull;

import static org.terraform.backrooms.Blocks.*;

/**
 * The top level: an empty city under a real sky, going back to moss. Roads run
 * along x every 48 blocks and along z every 96, each with a line of utility
 * poles, and the ground between is split into lots for buildings and trees.
 * Everything is flat, so the doors and food halls need nothing special.
 */
final class CityLevel {
    private static final BlockData DIRT = of("DIRT");
    private static final BlockData GRASS = of("GRASS_BLOCK");
    private static final BlockData MOSS = of("MOSS_BLOCK", "GRASS_BLOCK");
    private static final BlockData CARPET = of("MOSS_CARPET", "AIR");
    private static final BlockData TUFT = of("SHORT_GRASS", "GRASS");
    private static final BlockData FERN = of("FERN");
    private static final BlockData ASPHALT = of("GRAY_CONCRETE");
    private static final BlockData CRACK = of("ANDESITE");
    private static final BlockData LINE = of("YELLOW_TERRACOTTA");
    private static final BlockData PAVING = of("STONE");
    private static final BlockData COBBLE = of("COBBLESTONE");
    private static final BlockData MOSSY_COBBLE = of("MOSSY_COBBLESTONE");
    private static final BlockData MOSSY_BRICKS = of("MOSSY_STONE_BRICKS");
    private static final BlockData[] WALLS = {
            of("LIGHT_GRAY_CONCRETE"), of("STONE_BRICKS"), of("BRICKS"), of("WHITE_TERRACOTTA"),
            of("LIGHT_GRAY_TERRACOTTA")
    };
    private static final BlockData[] CARS = {of("RED_TERRACOTTA"), of("CYAN_TERRACOTTA"), of("WHITE_TERRACOTTA")};
    private static final BlockData IVY = leaves("AZALEA_LEAVES", "OAK_LEAVES");
    private static final BlockData CROWN = leaves("OAK_LEAVES");
    private static final BlockData TRUNK = of("OAK_LOG");
    private static final BlockData POLE = of("SPRUCE_FENCE");
    private static final BlockData ARM_X = state("stripped_spruce_log[axis=x]");
    private static final BlockData ARM_Z = state("stripped_spruce_log[axis=z]");
    private static final BlockData WIRE_X = wire(Axis.X);
    private static final BlockData WIRE_Z = wire(Axis.Z);
    private static final int POLE_HEIGHT = 11;
    private static final int STOREY = 5;

    private CityLevel() {
    }

    private static BlockData wire(Axis axis) {
        BlockData data = of("IRON_CHAIN", "CHAIN");
        if (data instanceof Orientable orientable) {
            orientable.setAxis(axis);
        }
        return data;
    }

    static void city(@NotNull Column c) {
        c.fill(-BackroomsLevel.UNDERFLOOR, -1, DIRT);
        // Blocks from the middle of the nearest road each way
        int fromRoadX = Math.abs(Math.floorMod(c.z, 48) - 24);
        int fromRoadZ = Math.abs(Math.floorMod(c.x, 96) - 24);
        int fromRoad = Math.min(fromRoadX, fromRoadZ);
        boolean overgrown = c.noise(31, c.x, c.z, 11) + c.noise(32, c.x, c.z, 37) > 1.12;
        if (fromRoad <= 7) {
            street(c, fromRoadX, fromRoadZ, overgrown);
        }
        else {
            lot(c, overgrown);
        }
        if (!c.clear) {
            poles(c, fromRoadX, fromRoadZ);
        }
    }

    private static void street(Column c, int fromRoadX, int fromRoadZ, boolean overgrown) {
        int fromRoad = Math.min(fromRoadX, fromRoadZ);
        int roll = c.roll(33, c.x, c.z);
        if (fromRoad <= 4) {
            int along = fromRoadX <= 4 ? c.x : c.z;
            boolean crossing = fromRoadX <= 4 && fromRoadZ <= 4;
            c.set(0, overgrown ? MOSS
                    : fromRoad == 0 && !crossing && Math.floorMod(along, 6) < 3 && roll < 75 ? LINE
                    : c.noise(34, c.x, c.z, 5) > 0.72 ? CRACK : ASPHALT);
        }
        else {
            c.set(0, overgrown ? MOSS : roll < 30 ? MOSSY_COBBLE : roll < 55 ? COBBLE : PAVING);
        }
        if (c.clear) {
            return;
        }
        if (overgrown) {
            plant(c, roll);
        }
        // A car left in one lane now and then, on the roads along x
        int stretch = Math.floorDiv(c.x, 32);
        int road = Math.floorDiv(c.z, 48);
        int lx = Math.floorMod(c.x, 32) - 12;
        int lz = Math.floorMod(c.z, 48) - 22;
        if (fromRoadZ > 12 && lx >= 0 && lx <= 4 && Math.abs(lz) <= 1 && c.roll(35, stretch, road) < 12) {
            BlockData paint = CARS[(int) Math.floorMod(c.hash(36, stretch, road), (long) CARS.length)];
            c.set(1, (lx == 0 || lx == 4) && lz != 0 ? BLACK : roll < 25 ? MOSS : paint);
            if (lx >= 1 && lx <= 3) {
                c.set(2, roll < 30 ? CARPET : lx == 2 ? paint : GLASS);
            }
        }
    }

    // On the pavement beside each road, every 16 blocks, with wires between
    private static void poles(Column c, int fromRoadX, int fromRoadZ) {
        int sideX = Math.floorMod(c.z, 48) - 18;
        if (Math.abs(sideX) <= 2 && fromRoadZ > 7) {
            pole(c, c.x, Math.floorDiv(c.z, 48), sideX, ARM_Z, WIRE_X, 37);
        }
        int sideZ = Math.floorMod(c.x, 96) - 18;
        if (Math.abs(sideZ) <= 2 && fromRoadX > 7) {
            pole(c, c.z, Math.floorDiv(c.x, 96), sideZ, ARM_X, WIRE_Z, 38);
        }
    }

    private static void pole(Column c, int along, int line, int side, BlockData arm, BlockData wire, int salt) {
        int at = Math.floorMod(along, 16) - 8;
        int number = Math.floorDiv(along, 16);
        boolean snapped = c.roll(salt, number, line) < 10;
        if (at == 0) {
            if (side == 0) {
                c.fill(1, snapped ? 3 : POLE_HEIGHT, POLE);
            }
            if (!snapped) {
                c.set(POLE_HEIGHT, arm);
            }
        }
        else if (Math.abs(side) == 2) {
            // The span from one pole to the next, missing where a wire came down
            int span = at > 0 ? number : number - 1;
            if (c.roll(salt, span, line) >= 10 && c.roll(salt, span + 1, line) >= 10
                && c.roll(salt + 2, span, line * 2 + (side > 0 ? 1 : 0)) >= 20)
            {
                c.set(POLE_HEIGHT + 1, wire);
            }
        }
        // Wires rest on the arms
        if (at == 0 && Math.abs(side) == 2 && !snapped) {
            c.set(POLE_HEIGHT + 1, wire);
        }
    }

    /**
     * Blocks between the roads are 81 by 33, cut into lots of 16
     */
    private static void lot(Column c, boolean overgrown) {
        int roll = c.roll(40, c.x, c.z);
        c.set(0, overgrown ? MOSS : GRASS);
        if (c.clear) {
            return;
        }
        int lotX = Math.floorDiv(c.x - 32, 16);
        int lotZ = Math.floorDiv(c.z - 32, 16);
        int u = Math.floorMod(c.x - 32, 16);
        int v = Math.floorMod(c.z - 32, 16);
        // The grid isn't a multiple of the lots, so the last of a block is a verge
        boolean whole = Math.floorMod(c.x - 32, 96) < 80 && Math.floorMod(c.z - 32, 48) < 32;
        int type = c.roll(41, lotX, lotZ);
        if (whole && type < 62 && buildable(c, c.x - u + 8, c.z - v + 8)) {
            if (u >= 2 && u <= 13 && v >= 2 && v <= 13) {
                building(c, lotX, lotZ, u, v, roll);
                return;
            }
        }
        else if (whole && type < 85 && !c.isTaken()) {
            int du = u - 8;
            int dv = v - 8;
            int square = du * du + dv * dv;
            if (square == 0) {
                c.fill(1, 6, TRUNK);
            }
            for (int dy = 4; dy <= 10; dy++) {
                int up = dy - 7;
                if ((square > 0 || dy > 6) && square + up * up * 2 <= 18 + c.hash(42, c.x, c.z + dy) % 4) {
                    c.set(dy, CROWN);
                }
            }
            if (square == 0) {
                return;
            }
        }
        plant(c, roll);
    }

    private static void plant(Column c, int roll) {
        if (roll < 12) {
            c.set(1, CARPET);
        }
        else if (roll >= 75 && c.noise(43, c.x, c.z, 19) > 0.5) {
            // Tufts only take to soil
            c.set(0, MOSS);
            c.set(1, roll < 92 ? TUFT : FERN);
        }
    }

    // Not over a door, and not against a food hall
    private static boolean buildable(Column c, int x, int z) {
        return !c.isTaken() && c.distanceToDoor(x, z) > 12;
    }

    private static void building(Column c, int lotX, int lotZ, int u, int v, int roll) {
        long h = c.hash(44, lotX, lotZ);
        BlockData paint = WALLS[(int) Math.floorMod(h, (long) WALLS.length)];
        int storeys = 1 + (int) Math.floorMod(h >>> 8, 5L);
        int height = storeys * STOREY;
        // How high this part still stands
        double decay = Math.max(0, c.noise(45, c.x, c.z, 9) - 0.4) * 2;
        int standing = height - (int) (decay * height);
        boolean wall = u == 2 || u == 13 || v == 2 || v == 13;
        c.set(0, overgrown(c) ? MOSS : COBBLE);
        if (wall) {
            int across = u == 2 || u == 13 ? v : u;
            boolean doorway = (v == 2 || v == 13) && (u == 7 || u == 8);
            for (int dy = 1; dy <= standing; dy++) {
                int up = (dy - 1) % STOREY;
                boolean window = up >= 1 && up <= 2 && across % 3 != 2 && across > 3 && across < 12;
                if (window || doorway && dy <= 3) {
                    continue;
                }
                int worn = c.roll(46, c.x * 31 + dy, c.z);
                // Moss takes the foot of the walls first
                c.set(dy, worn < 34 - dy * 2 ? MOSS : worn > 90 ? MOSSY_BRICKS : paint);
            }
            if (standing > 0 && standing < height && roll < 40) {
                c.set(standing + 1, CARPET);
            }
        }
        else {
            for (int dy = STOREY; dy <= standing; dy += STOREY) {
                if (c.roll(47, c.x * 31 + dy, c.z) < 85) {
                    c.set(dy, paint);
                    if (roll < 35) {
                        c.set(dy + 1, CARPET);
                    }
                }
            }
            // What fell off lies inside
            if (standing < height && roll < (height - standing) * 4) {
                c.set(1, roll % 2 == 0 ? MOSSY_COBBLE : COBBLE);
            }
        }
    }

    private static boolean overgrown(Column c) {
        return c.noise(48, c.x, c.z, 6) > 0.55;
    }
}
