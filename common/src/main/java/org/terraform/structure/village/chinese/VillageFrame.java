package org.terraform.structure.village.chinese;

import org.bukkit.Bukkit;
import org.bukkit.Material;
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
import org.terraform.utils.BlockUtils;
import org.terraform.utils.blockdata.ChestBuilder;

import java.util.List;

/**
 * Builds in coordinates local to one structure. r runs to the right, h up from
 * the floor block and f towards the front. Directions given to these methods are
 * local too: SOUTH is the front, NORTH the back, EAST right and WEST left.
 */
final class VillageFrame {
    static final BlockFace FRONT = BlockFace.SOUTH;
    static final BlockFace BACK = BlockFace.NORTH;
    static final BlockFace RIGHT = BlockFace.EAST;
    static final BlockFace LEFT = BlockFace.WEST;

    final PopulatorDataAbstract data;
    final int x;
    final int y;
    final int z;
    private final BlockFace front;
    private final BlockFace right;
    // Fences, joined up once everything is standing
    private final List<SimpleBlock> joints;

    VillageFrame(@NotNull PopulatorDataAbstract data,
                 int x,
                 int y,
                 int z,
                 @NotNull BlockFace front,
                 @NotNull List<SimpleBlock> joints)
    {
        this.data = data;
        this.x = x;
        this.y = y;
        this.z = z;
        this.front = front;
        this.right = clockwise(front).getOppositeFace();
        this.joints = joints;
    }

    static @NotNull BlockFace clockwise(@NotNull BlockFace face) {
        return switch (face) {
            case NORTH -> BlockFace.EAST;
            case EAST -> BlockFace.SOUTH;
            case SOUTH -> BlockFace.WEST;
            default -> BlockFace.NORTH;
        };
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

    @NotNull SimpleBlock at(int r, int h, int f) {
        return new SimpleBlock(data,
                x + right.getModX() * r + front.getModX() * f,
                y + h,
                z + right.getModZ() * r + front.getModZ() * f);
    }

    void set(int r, int h, int f, Material type) {
        at(r, h, f).setType(type);
    }

    void fill(int r0, int r1, int h0, int h1, int f0, int f1, Material type) {
        for (int r = r0; r <= r1; r++) {
            for (int h = h0; h <= h1; h++) {
                for (int f = f0; f <= f1; f++) {
                    set(r, h, f, type);
                }
            }
        }
    }

    // A block that points some way, such as a lectern or a furnace
    void facing(int r, int h, int f, Material type, BlockFace local) {
        BlockData blockData = Bukkit.createBlockData(type);
        if (blockData instanceof Directional directional && directional.getFaces().contains(world(local))) {
            directional.setFacing(world(local));
        }
        at(r, h, f).setBlockData(blockData);
    }

    void data(int r, int h, int f, String blockData) {
        at(r, h, f).setBlockData(Bukkit.createBlockData(blockData));
    }

    // uphill is the side of the stair that is a full block high
    void stair(int r, int h, int f, Material type, BlockFace uphill) {
        Stairs stairs = (Stairs) Bukkit.createBlockData(type);
        stairs.setFacing(world(uphill));
        at(r, h, f).setBlockData(stairs);
    }

    void slab(int r, int h, int f, Material type, boolean top) {
        Slab slab = (Slab) Bukkit.createBlockData(type);
        slab.setType(top ? Slab.Type.TOP : Slab.Type.BOTTOM);
        at(r, h, f).setBlockData(slab);
    }

    void fence(int r, int h, int f, Material type) {
        set(r, h, f, type);
        joints.add(at(r, h, f));
    }

    void lantern(int r, int h, int f, boolean hanging) {
        Lantern lantern = (Lantern) Bukkit.createBlockData(Material.LANTERN);
        lantern.setHanging(hanging);
        at(r, h, f).setBlockData(lantern);
    }

    void door(int r, int h, int f, Material type, BlockFace local) {
        SimpleBlock b = at(r, h, f);
        BlockUtils.placeDoor(data, type, b.getX(), b.getY(), b.getZ(), world(local));
    }

    // Takes up the given block and the next one towards toFoot
    void bed(int r, int h, int f, BlockFace toFoot) {
        BlockUtils.placeBed(at(r, h, f), Material.RED_BED, world(toFoot));
    }

    void chest(int r, int h, int f, BlockFace local, TerraLootTable table) {
        new ChestBuilder(Material.CHEST).setFacing(world(local)).setLootTable(table).apply(at(r, h, f));
    }

    void spawn(int r, int h, int f, EntityType type) {
        SimpleBlock b = at(r, h, f);
        data.addEntity(b.getX(), b.getY(), b.getZ(), type);
    }
}
