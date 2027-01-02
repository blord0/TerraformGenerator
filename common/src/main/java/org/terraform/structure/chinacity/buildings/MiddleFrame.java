package org.terraform.structure.chinacity.buildings;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.blockdata.ChestBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Coordinates local to one city plot. r runs across the plot, h up from the
 * surface block and d back from the street. Directions are local too: SOUTH is
 * the street, NORTH the back, EAST towards higher r and WEST towards lower r.
 * Anything outside the plot is silently dropped.
 */
final class MiddleFrame {
    static final BlockFace FRONT = BlockFace.SOUTH;
    static final BlockFace BACK = BlockFace.NORTH;
    static final BlockFace RIGHT = BlockFace.EAST;
    static final BlockFace LEFT = BlockFace.WEST;

    record Tiles(Material block, Material stairs, Material slab) {
    }

    // Size across and front to back
    final int width;
    final int depth;

    private final PopulatorDataAbstract data;
    private final int originX;
    private final int originY;
    private final int originZ;
    private final BlockFace front;
    private final BlockFace right;
    // Fences, joined up once everything is standing
    private final List<int[]> joints = new ArrayList<>();

    MiddleFrame(@NotNull PopulatorDataAbstract data,
                int minX,
                int minZ,
                int sizeX,
                int sizeZ,
                int groundY,
                @NotNull BlockFace front)
    {
        this.data = data;
        this.originY = groundY;
        this.front = front;
        int maxX = minX + sizeX - 1;
        int maxZ = minZ + sizeZ - 1;
        switch (front) {
            case NORTH -> {
                right = BlockFace.WEST;
                originX = maxX;
                originZ = minZ;
            }
            case EAST -> {
                right = BlockFace.NORTH;
                originX = maxX;
                originZ = maxZ;
            }
            case WEST -> {
                right = BlockFace.SOUTH;
                originX = minX;
                originZ = minZ;
            }
            default -> {
                right = BlockFace.EAST;
                originX = minX;
                originZ = maxZ;
            }
        }
        boolean acrossX = right.getModX() != 0;
        this.width = acrossX ? sizeX : sizeZ;
        this.depth = acrossX ? sizeZ : sizeX;
    }

    private boolean inside(int r, int d) {
        return r >= 0 && r < width && d >= 0 && d < depth;
    }

    private BlockFace world(BlockFace local) {
        return switch (local) {
            case SOUTH -> front;
            case NORTH -> front.getOppositeFace();
            case EAST -> right;
            case WEST -> right.getOppositeFace();
            default -> local;
        };
    }

    private SimpleBlock at(int r, int h, int d) {
        return new SimpleBlock(data,
                originX + right.getModX() * r - front.getModX() * d,
                originY + h,
                originZ + right.getModZ() * r - front.getModZ() * d);
    }

    private void put(int r, int h, int d, BlockData blockData) {
        if (inside(r, d)) {
            at(r, h, d).setBlockData(blockData);
        }
    }

    void set(int r, int h, int d, Material type) {
        if (inside(r, d)) {
            at(r, h, d).setType(type);
        }
    }

    void fill(int r0, int r1, int h0, int h1, int d0, int d1, Material type) {
        for (int r = r0; r <= r1; r++) {
            for (int h = h0; h <= h1; h++) {
                for (int d = d0; d <= d1; d++) {
                    set(r, h, d, type);
                }
            }
        }
    }

    // A block that points some way, such as a barrel or a smoker
    void facing(int r, int h, int d, Material type, BlockFace local) {
        BlockData blockData = Bukkit.createBlockData(type);
        if (blockData instanceof Directional directional && directional.getFaces().contains(world(local))) {
            directional.setFacing(world(local));
        }
        put(r, h, d, blockData);
    }

    void data(int r, int h, int d, String blockData) {
        put(r, h, d, Bukkit.createBlockData(blockData));
    }

    // uphill is the side of the stair that is a full block high
    void stair(int r, int h, int d, Material type, BlockFace uphill) {
        Stairs stairs = (Stairs) Bukkit.createBlockData(type);
        stairs.setFacing(world(uphill));
        put(r, h, d, stairs);
    }

    void slab(int r, int h, int d, Material type, boolean top) {
        Slab slab = (Slab) Bukkit.createBlockData(type);
        slab.setType(top ? Slab.Type.TOP : Slab.Type.BOTTOM);
        put(r, h, d, slab);
    }

    void fence(int r, int h, int d, Material type) {
        if (inside(r, d)) {
            set(r, h, d, type);
            joints.add(new int[] {r, h, d});
        }
    }

    void lantern(int r, int h, int d, boolean hanging) {
        Lantern lantern = (Lantern) Bukkit.createBlockData(Material.LANTERN);
        lantern.setHanging(hanging);
        put(r, h, d, lantern);
    }

    void door(int r, int h, int d, Material type, BlockFace local) {
        if (inside(r, d)) {
            SimpleBlock b = at(r, h, d);
            BlockUtils.placeDoor(data, type, b.getX(), b.getY(), b.getZ(), world(local));
        }
    }

    // The head goes at the given block and the foot one step towards toFoot
    void bed(int r, int h, int d, Material type, BlockFace toFoot) {
        int footR = r + (toFoot == RIGHT ? 1 : toFoot == LEFT ? -1 : 0);
        int footD = d + (toFoot == BACK ? 1 : toFoot == FRONT ? -1 : 0);
        if (inside(r, d) && inside(footR, footD)) {
            BlockUtils.placeBed(at(r, h, d), type, world(toFoot));
        }
    }

    void chest(int r, int h, int d, BlockFace local, TerraLootTable table) {
        if (inside(r, d)) {
            new ChestBuilder(Material.CHEST).setFacing(world(local)).setLootTable(table).apply(at(r, h, d));
        }
    }

    void villager(int r, int h, int d) {
        if (inside(r, d)) {
            SimpleBlock b = at(r, h, d);
            data.addEntity(b.getX(), b.getY(), b.getZ(), EntityType.VILLAGER);
        }
    }

    /**
     * A gabled roof with shallow eaves and upturned ends, overhang included in the
     * bounds.
     *
     * @param alongR true if the ridge runs across the plot rather than front to back
     * @param a0 start of the ridge, a1 its end
     * @param b0 one eave, b1 the other
     * @param y height of the eaves, just above the walls
     */
    void roof(boolean alongR, int a0, int a1, int b0, int b1, int y, Supplier<Tiles> tiles, Material gableWall) {
        int span = b1 - b0;
        for (int a = a0; a <= a1; a++) {
            boolean end = a == a0 || a == a1;
            boolean gable = a == a0 + 1 || a == a1 - 1;
            for (int b = b0; b <= b1; b++) {
                int rise = Math.min(b - b0, b1 - b);
                int r = alongR ? a : b;
                int d = alongR ? b : a;
                Tiles tile = tiles.get();
                if (rise == 0) {
                    if (end) {
                        set(r, y, d, tile.block());
                        slab(r, y + 1, d, tile.slab(), false);
                    }
                    else {
                        slab(r, y, d, tile.slab(), false);
                    }
                    continue;
                }
                if (gable) {
                    for (int h = y; h <= y + rise - 2; h++) {
                        set(r, h, d, gableWall);
                    }
                }
                int top = y + rise - 1;
                boolean ridge = rise == span / 2;
                if (ridge && span % 2 == 0) {
                    set(r, top, d, tile.block());
                }
                else {
                    boolean low = b - b0 < b1 - b;
                    stair(r, top, d, tile.stairs(), alongR ? (low ? BACK : FRONT) : (low ? RIGHT : LEFT));
                }
                if (ridge) {
                    if (end) {
                        set(r, top + 1, d, tile.block());
                        slab(r, top + 2, d, tile.slab(), false);
                    }
                    else {
                        slab(r, top + 1, d, tile.slab(), false);
                    }
                }
            }
        }
    }

    // Joins the fences to their neighbours without looking past the plot
    void finish() {
        for (int[] joint : joints) {
            SimpleBlock block = at(joint[0], joint[1], joint[2]);
            if (!(Bukkit.createBlockData(block.getType()) instanceof MultipleFacing fence)) {
                continue;
            }
            for (BlockFace local : new BlockFace[] {FRONT, BACK, RIGHT, LEFT}) {
                int r = joint[0] + (local == RIGHT ? 1 : local == LEFT ? -1 : 0);
                int d = joint[2] + (local == BACK ? 1 : local == FRONT ? -1 : 0);
                if (!inside(r, d) || !fence.getAllowedFaces().contains(world(local))) {
                    continue;
                }
                Material next = at(r, joint[1], d).getType();
                if (next == block.getType() || next.isOccluding()) {
                    fence.setFace(world(local), true);
                }
            }
            block.setBlockData(fence);
        }
    }
}
