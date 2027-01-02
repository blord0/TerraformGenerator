package org.terraform.structure.chinacity.buildings;

import org.bukkit.Axis;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.type.Door;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.structure.chinacity.PlotRecorder;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.blockdata.ChestBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates local to one plot. u runs to the right as seen from the street,
 * v goes from the street into the plot and h is the height above the floor
 * block. Directions are local too: SOUTH faces the street, NORTH the back,
 * EAST towards larger u and WEST towards smaller u. Anything outside the plot
 * is never written.
 */
final class RichFrame {
    static final BlockFace FRONT = BlockFace.SOUTH;
    static final BlockFace BACK = BlockFace.NORTH;
    static final BlockFace RIGHT = BlockFace.EAST;
    static final BlockFace LEFT = BlockFace.WEST;

    final int width;
    final int depth;

    private final PopulatorDataAbstract data;
    private final int minX;
    private final int minZ;
    private final int sizeX;
    private final int sizeZ;
    private final int groundY;
    private final BlockFace front;
    private final BlockFace right;
    private final boolean mirrored;
    // Fences and walls, joined up once everything is standing
    private final List<SimpleBlock> joints;

    RichFrame(@NotNull PopulatorDataAbstract data,
              int minX,
              int minZ,
              int sizeX,
              int sizeZ,
              int groundY,
              @NotNull BlockFace front,
              boolean mirrored)
    {
        this(data, minX, minZ, sizeX, sizeZ, groundY, front, mirrored, new ArrayList<>());
    }

    private RichFrame(PopulatorDataAbstract data,
                      int minX,
                      int minZ,
                      int sizeX,
                      int sizeZ,
                      int groundY,
                      BlockFace front,
                      boolean mirrored,
                      List<SimpleBlock> joints)
    {
        this.joints = joints;
        this.data = data;
        this.minX = minX;
        this.minZ = minZ;
        this.sizeX = sizeX;
        this.sizeZ = sizeZ;
        this.groundY = groundY;
        this.front = front;
        this.mirrored = mirrored;
        this.right = switch (front) {
            case NORTH -> BlockFace.WEST;
            case EAST -> BlockFace.NORTH;
            case WEST -> BlockFace.SOUTH;
            default -> BlockFace.EAST;
        };
        boolean alongX = front == BlockFace.NORTH || front == BlockFace.SOUTH;
        this.width = alongX ? sizeX : sizeZ;
        this.depth = alongX ? sizeZ : sizeX;
    }

    // The part u0..u1 by v0..v1 of this plot, turned so that its front faces the given way
    @NotNull RichFrame turned(int u0, int u1, int v0, int v1, @NotNull BlockFace local) {
        SimpleBlock a = at(Math.max(u0, 0), 0, Math.max(v0, 0));
        SimpleBlock b = at(Math.min(u1, width - 1), 0, Math.min(v1, depth - 1));
        return new RichFrame(data,
                Math.min(a.getX(), b.getX()),
                Math.min(a.getZ(), b.getZ()),
                Math.abs(a.getX() - b.getX()) + 1,
                Math.abs(a.getZ() - b.getZ()) + 1,
                groundY,
                world(local),
                false,
                joints);
    }

    private boolean inside(int u, int v) {
        return u >= 0 && v >= 0 && u < width && v < depth;
    }

    private SimpleBlock at(int u, int h, int v) {
        int a = mirrored ? width - 1 - u : u;
        int x;
        int z;
        switch (front) {
            case NORTH -> {
                x = minX + sizeX - 1 - a;
                z = minZ + v;
            }
            case EAST -> {
                x = minX + sizeX - 1 - v;
                z = minZ + sizeZ - 1 - a;
            }
            case WEST -> {
                x = minX + v;
                z = minZ + a;
            }
            default -> {
                x = minX + a;
                z = minZ + sizeZ - 1 - v;
            }
        }
        return new SimpleBlock(data, x, groundY + h, z);
    }

    private BlockFace world(BlockFace local) {
        BlockFace side = mirrored ? right.getOppositeFace() : right;
        return switch (local) {
            case SOUTH -> front;
            case NORTH -> front.getOppositeFace();
            case EAST -> side;
            case WEST -> side.getOppositeFace();
            default -> local;
        };
    }

    void set(int u, int h, int v, Material type) {
        if (inside(u, v)) {
            at(u, h, v).setType(type);
        }
    }

    void fill(int u0, int u1, int h0, int h1, int v0, int v1, Material type) {
        for (int u = u0; u <= u1; u++) {
            for (int h = h0; h <= h1; h++) {
                for (int v = v0; v <= v1; v++) {
                    set(u, h, v, type);
                }
            }
        }
    }

    // Whether nothing stands here yet
    boolean empty(int u, int h, int v) {
        return inside(u, v) && at(u, h, v).getType() == Material.AIR;
    }

    // A block given as a block data string, which must not depend on direction
    void data(int u, int h, int v, String blockData) {
        if (inside(u, v)) {
            at(u, h, v).setBlockData(Bukkit.createBlockData(blockData));
        }
    }

    // Turned to face the given way, if the block can be turned at all
    void facing(int u, int h, int v, Material type, BlockFace local) {
        if (inside(u, v)) {
            BlockData blockData = Bukkit.createBlockData(type);
            if (blockData instanceof Directional directional) {
                directional.setFacing(world(local));
            }
            at(u, h, v).setBlockData(blockData);
        }
    }

    // uphill is the side of the stair that is a full block high
    void stair(int u, int h, int v, Material type, BlockFace uphill) {
        if (inside(u, v)) {
            Stairs stairs = (Stairs) Bukkit.createBlockData(type);
            stairs.setFacing(world(uphill));
            at(u, h, v).setBlockData(stairs);
        }
    }

    void slab(int u, int h, int v, Material type, boolean top) {
        if (inside(u, v)) {
            Slab slab = (Slab) Bukkit.createBlockData(type);
            slab.setType(top ? Slab.Type.TOP : Slab.Type.BOTTOM);
            at(u, h, v).setBlockData(slab);
        }
    }

    // A fence, wall or pane
    void fence(int u, int h, int v, Material type) {
        if (inside(u, v)) {
            set(u, h, v, type);
            joints.add(at(u, h, v));
        }
    }

    void lantern(int u, int h, int v, boolean hanging) {
        if (inside(u, v)) {
            Lantern lantern = (Lantern) Bukkit.createBlockData(Material.LANTERN);
            lantern.setHanging(hanging);
            at(u, h, v).setBlockData(lantern);
        }
    }

    void door(int u, int h, int v, Material type, BlockFace local) {
        if (inside(u, v)) {
            SimpleBlock b = at(u, h, v);
            BlockUtils.placeDoor(data, type, b.getX(), b.getY(), b.getZ(), world(local));
        }
    }

    // A door hinged on the side of the post at jambU, so that it swings from the wall
    void door(int u, int h, int v, Material type, BlockFace local, int jambU) {
        if (!inside(u, v)) {
            return;
        }
        door(u, h, v, type, local);
        SimpleBlock b = at(u, h, v);
        SimpleBlock jamb = at(jambU, h, v);
        BlockFace facing = world(local);
        boolean right = (jamb.getX() - b.getX()) * -facing.getModZ() + (jamb.getZ() - b.getZ()) * facing.getModX() > 0;
        for (Bisected.Half half : Bisected.Half.values()) {
            Door door = (Door) Bukkit.createBlockData(type);
            door.setFacing(facing);
            door.setHalf(half);
            door.setHinge(right ? Door.Hinge.RIGHT : Door.Hinge.LEFT);
            at(u, h + (half == Bisected.Half.TOP ? 1 : 0), v).setBlockData(door);
        }
    }

    // The head goes at the given block, the foot one over towards toFoot
    void bed(int u, int h, int v, Material type, BlockFace toFoot) {
        if (inside(u, v)) {
            BlockUtils.placeBed(at(u, h, v), type, world(toFoot));
        }
    }

    void chest(int u, int h, int v, BlockFace local, TerraLootTable table) {
        if (inside(u, v)) {
            new ChestBuilder(Material.CHEST).setFacing(world(local)).setLootTable(table).apply(at(u, h, v));
        }
    }

    void spawn(int u, int h, int v, EntityType type) {
        if (inside(u, v)) {
            SimpleBlock b = at(u, h, v);
            data.addEntity(b.getX(), b.getY(), b.getZ(), type);
        }
    }

    void goldPortalGateway(int u, int h, int v) {
        if (inside(u, v)) {
            SimpleBlock b = at(u, h, v);
            Axis axis = (front == BlockFace.NORTH || front == BlockFace.SOUTH) ? Axis.X : Axis.Z;
            if (data instanceof PlotRecorder recorder) {
                recorder.setGoldPortalGateway(b.getX(), b.getY(), b.getZ(), axis);
            }
            else {
                b.setType(Material.END_GATEWAY);
            }
        }
    }

    void heavenPortalGateway(int u, int h, int v) {
        if (inside(u, v)) {
            SimpleBlock b = at(u, h, v);
            Axis axis = (front == BlockFace.NORTH || front == BlockFace.SOUTH) ? Axis.X : Axis.Z;
            if (data instanceof PlotRecorder recorder) {
                recorder.setHeavenPortalGateway(b.getX(), b.getY(), b.getZ(), axis);
            }
            else {
                b.setType(Material.END_GATEWAY);
            }
        }
    }

    // Call once everything has been placed
    void finish() {
        for (SimpleBlock joint : joints) {
            BlockUtils.correctMultifacingData(joint);
        }
    }
}
