package org.terraform.backrooms;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.block.data.type.Leaves;
import org.jetbrains.annotations.NotNull;

/**
 * The blocks the levels are built from
 */
final class Blocks {
    static final BlockData STONE = of("STONE");
    static final BlockData BEDROCK = of("BEDROCK");
    static final BlockData AIR = of("AIR");
    static final BlockData WATER = of("WATER");
    static final BlockData LIGHT = lightOf(15);
    static final BlockData SEA_LANTERN = of("SEA_LANTERN");
    static final BlockData WARM_LAMP = of("OCHRE_FROGLIGHT", "GLOWSTONE");
    static final BlockData SOFT_LAMP = of("PEARLESCENT_FROGLIGHT", "SEA_LANTERN");
    static final BlockData GREEN_LAMP = of("VERDANT_FROGLIGHT", "SEA_LANTERN");
    static final BlockData WHITE = of("WHITE_CONCRETE");
    static final BlockData BLACK = of("BLACK_CONCRETE");
    static final BlockData QUARTZ = of("SMOOTH_QUARTZ");
    static final BlockData GLASS = of("GLASS");
    static final BlockData DARK_PLANKS = of("DARK_OAK_PLANKS");
    static final BlockData LIGHT_GRAY = of("LIGHT_GRAY_CONCRETE");

    private static final Door EXIT = new Door(of("LIME_CONCRETE"), GREEN_LAMP, "warped_door");
    private static final Door UP = new Door(WHITE, SOFT_LAMP, "birch_door");
    private static final Door DOWN = new Door(BLACK, WARM_LAMP, "dark_oak_door");

    private static final Shell[] SHELLS = {
            new Shell(of("YELLOW_WOOL"), of("SANDSTONE"), of("SMOOTH_SANDSTONE")),
            new Shell(of("GRAY_CONCRETE"), STONE, LIGHT_GRAY),
            new Shell(of("LIGHT_GRAY_WOOL"), STONE, WHITE),
            new Shell(of("POLISHED_ANDESITE"), STONE, QUARTZ),
            new Shell(of("RED_WOOL"), DARK_PLANKS, DARK_PLANKS),
            new Shell(QUARTZ, of("QUARTZ_BRICKS"), of("QUARTZ_BRICKS")),
            new Shell(WATER, of("LIGHT_BLUE_CONCRETE"), of("PINK_WOOL")),
            new Shell(of("GREEN_WOOL"), of("BROWN_TERRACOTTA"), BLACK),
            new Shell(WHITE, QUARTZ, WHITE),
            new Shell(AIR, of("DIRT"), AIR),
            new Shell(of("SPRUCE_PLANKS"), DARK_PLANKS, of("SPRUCE_PLANKS")),
            new Shell(of("POLISHED_DEEPSLATE", "POLISHED_ANDESITE"), STONE, of("BRICKS")),
            new Shell(of("BLACKSTONE"), of("BLACKSTONE"), of("BLACKSTONE")),
            new Shell(AIR, of("SANDSTONE"), AIR),
    };

    private Blocks() {
    }

    record Shell(@NotNull BlockData floor, @NotNull BlockData under, @NotNull BlockData ceiling) {
    }

    record Door(@NotNull BlockData frame, @NotNull BlockData light, @NotNull BlockData lower, @NotNull BlockData upper) {
        Door(@NotNull BlockData frame, @NotNull BlockData light, @NotNull String type) {
            this(frame, light, half(type, "lower"), half(type, "upper"));
        }
    }

    static @NotNull Shell shell(@NotNull BackroomsLevel level) {
        return SHELLS[level.ordinal()];
    }

    static @NotNull Door door(@NotNull BackroomsDoors.Kind kind) {
        return switch (kind) {
            case EXIT -> EXIT;
            case UP -> UP;
            case DOWN -> DOWN;
        };
    }

    static @NotNull BlockData half(@NotNull String type, @NotNull String half) {
        return state(type + "[facing=south,half=" + half + "]");
    }

    static @NotNull BlockData state(@NotNull String state) {
        return Bukkit.createBlockData("minecraft:" + state);
    }

    /**
     * @param names the block to use, then what to use on versions without it
     */
    static @NotNull BlockData of(@NotNull String @NotNull ... names) {
        for (String name : names) {
            Material material = Material.matchMaterial(name);
            if (material != null) {
                return Bukkit.createBlockData(material);
            }
        }
        return Bukkit.createBlockData(Material.STONE);
    }

    static @NotNull BlockData leaves(@NotNull String @NotNull ... names) {
        BlockData data = of(names);
        if (data instanceof Leaves leaves) {
            leaves.setPersistent(true);
        }
        return data;
    }

    static @NotNull BlockData lightOf(int level) {
        BlockData data = of("LIGHT");
        if (data instanceof Levelled levelled) {
            levelled.setLevel(level);
        }
        if (data instanceof Waterlogged waterlogged) {
            waterlogged.setWaterlogged(false);
        }
        return data;
    }
}
