package org.terraformnether.decor;

import org.bukkit.Axis;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Orientable;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Map;

/**
 * Block states the decorations share. Making a new one for every block is slow.
 */
final class Blocks {

    // Fully grown vines stay the length they were generated with
    static final BlockData WEEPING_TIP = Material.WEEPING_VINES.createBlockData("[age=25]");
    static final BlockData WEEPING_BODY = Material.WEEPING_VINES_PLANT.createBlockData();
    static final BlockData TWISTING_TIP = Material.TWISTING_VINES.createBlockData("[age=25]");
    static final BlockData TWISTING_BODY = Material.TWISTING_VINES_PLANT.createBlockData();
    static final BlockData LAVA = Material.LAVA.createBlockData();
    static final BlockData FALLING_LAVA = Material.LAVA.createBlockData("[level=8]");
    static final BlockData AIR = Material.AIR.createBlockData();
    static final BlockData MAGMA = Material.MAGMA_BLOCK.createBlockData();
    static final BlockData NETHERRACK = Material.NETHERRACK.createBlockData();
    static final BlockData BASALT = Material.BASALT.createBlockData();
    static final BlockData SMOOTH_BASALT = Material.SMOOTH_BASALT.createBlockData();
    static final BlockData BLACKSTONE = Material.BLACKSTONE.createBlockData();
    static final BlockData SHROOMLIGHT = Material.SHROOMLIGHT.createBlockData();
    static final BlockData CRIMSON_WART = Material.NETHER_WART_BLOCK.createBlockData();
    static final BlockData WARPED_WART = Material.WARPED_WART_BLOCK.createBlockData();
    static final BlockData CRIMSON_HYPHAE = Material.CRIMSON_HYPHAE.createBlockData();
    static final BlockData WARPED_HYPHAE = Material.WARPED_HYPHAE.createBlockData();
    static final BlockData CRIMSON_ROOTS = Material.CRIMSON_ROOTS.createBlockData();
    static final BlockData WARPED_ROOTS = Material.WARPED_ROOTS.createBlockData();
    static final BlockData NETHER_SPROUTS = Material.NETHER_SPROUTS.createBlockData();
    static final BlockData CRIMSON_FUNGUS = Material.CRIMSON_FUNGUS.createBlockData();
    static final BlockData WARPED_FUNGUS = Material.WARPED_FUNGUS.createBlockData();
    static final BlockData SOUL_FIRE = Material.SOUL_FIRE.createBlockData();
    static final Map<Axis, BlockData> BONE = new EnumMap<>(Axis.class);

    static {
        for (Axis axis : Axis.values()) {
            Orientable bone = (Orientable) Material.BONE_BLOCK.createBlockData();
            bone.setAxis(axis);
            BONE.put(axis, bone);
        }
    }

    private Blocks() {
    }

    static @NotNull BlockData wart(boolean crimson) {
        return crimson ? CRIMSON_WART : WARPED_WART;
    }
}
