package org.terraform.backrooms;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.biome.custombiomes.CustomBiomeType;

import java.util.Arrays;

/**
 * The levels, bottom to top. Each one is endless, has its own biome and fills
 * its own slice of the world's height. The first ten fill all of it, so the rest
 * are a second stack, far away in the same world. There, everything is worked
 * out as if it were {@link #FAR} blocks further west, and so a door has the same
 * x and z in both stacks.
 */
public enum BackroomsLevel {
    LOBBY("The Lobby", "Yellow walls, damp carpet, humming lights", CustomBiomeType.BACKROOMS_LOBBY, 16, 6),
    GARAGE("The Parking Garage", "Nobody is coming back for their car", CustomBiomeType.BACKROOMS_GARAGE, 16, 6),
    OFFICES("The Offices", "Everyone left at five", CustomBiomeType.BACKROOMS_OFFICES, 16, 6),
    MALL("The Dead Mall", "Closing time was years ago", CustomBiomeType.BACKROOMS_MALL, 36, 28),
    HOTEL("The Hotel", "Your room is further down", CustomBiomeType.BACKROOMS_HOTEL, 20, 10),
    POOLROOMS("The Poolrooms", "Warm water, no swimmers", CustomBiomeType.BACKROOMS_POOLROOMS, 32, 24),
    STILL_WATER("Still Water", "You have been here before", CustomBiomeType.BACKROOMS_STILL_WATER, 48, 40),
    PLAYGROUND("The Playground", "You were supposed to be picked up", CustomBiomeType.BACKROOMS_PLAYGROUND, 44, 36),
    SKY_ROOMS("The Sky Rooms", "The sky is painted on", CustomBiomeType.BACKROOMS_SKY_ROOMS, 80, 72),
    MEADOW("The Overgrown City", "The last bus left a long time ago", CustomBiomeType.BACKROOMS_MEADOW, 76, 60),
    LIBRARY("The Library", "Every book is the same book", CustomBiomeType.BACKROOMS_LIBRARY, 72, 60),
    STATION("The Station", "All trains are delayed", CustomBiomeType.BACKROOMS_STATION, 60, 44),
    PIPEWORKS("The Pipeworks", "Something is still keeping it warm", CustomBiomeType.BACKROOMS_PIPEWORKS, 68, 52),
    DRY_SEA("The Dry Sea", "The tide went out and never came back", CustomBiomeType.BACKROOMS_DRY_SEA, 184, 160);

    static final BackroomsLevel[] VALUES = values();
    private static final int NEAR_COUNT = 10;
    private static final BackroomsLevel[] NEAR = Arrays.copyOf(VALUES, NEAR_COUNT);
    private static final BackroomsLevel[] DISTANT = Arrays.copyOfRange(VALUES, NEAR_COUNT, VALUES.length);
    /**
     * How far east the second stack is, a multiple of 16. It begins halfway there.
     */
    static final int FAR = 1_000_000;
    /**
     * Lowest block of the bottom level
     */
    public static final int BOTTOM = -64;
    /**
     * Solid blocks under each floor, which pools and pits can be cut into
     */
    static final int UNDERFLOOR = 5;

    private final @NotNull String title;
    private final @NotNull String subtitle;
    private final @NotNull CustomBiomeType biome;
    private final int size;
    private final int headroom;
    private int bottom;

    static {
        int y = BOTTOM;
        for (BackroomsLevel level : VALUES) {
            if (level.ordinal() == NEAR_COUNT) {
                y = BOTTOM;
            }
            level.bottom = y;
            y += level.size;
        }
    }

    /**
     * @param size height of the slice, a multiple of 4 as biomes are stored in
     *             cubes of 4 blocks
     * @param headroom blocks between floor and ceiling, at most size - 7
     */
    BackroomsLevel(@NotNull String title, @NotNull String subtitle, @NotNull CustomBiomeType biome, int size, int headroom) {
        this.title = title;
        this.subtitle = subtitle;
        this.biome = biome;
        this.size = size;
        this.headroom = headroom;
    }

    /**
     * The levels above each other at an x in the world
     */
    static @NotNull BackroomsLevel @NotNull [] stack(int x) {
        return x >= FAR / 2 ? DISTANT : NEAR;
    }

    public static @NotNull BackroomsLevel at(int x, int y) {
        BackroomsLevel[] stack = stack(x);
        for (BackroomsLevel level : stack) {
            if (y < level.top()) {
                return level;
            }
        }
        return stack[stack.length - 1];
    }

    boolean isFar() {
        return ordinal() >= NEAR_COUNT;
    }

    /**
     * What to add to x to get from where things are worked out to the world
     */
    int shift() {
        return isFar() ? FAR : 0;
    }

    /**
     * Whether it is open to the sky
     */
    boolean isOpen() {
        return this == MEADOW || this == DRY_SEA;
    }

    public static @Nullable BackroomsLevel byNumber(int number) {
        return number < 0 || number >= VALUES.length ? null : VALUES[number];
    }

    /**
     * Lowest block of this level's slice
     */
    public int bottom() {
        return bottom;
    }

    /**
     * First block above this level's slice
     */
    public int top() {
        return bottom + size;
    }

    /**
     * The floor block. In the open levels, the ground.
     */
    public int floor() {
        return bottom + UNDERFLOOR + (isOpen() ? 5 : 0);
    }

    public int headroom() {
        return headroom;
    }

    public @NotNull String title() {
        return title;
    }

    public @NotNull String subtitle() {
        return subtitle;
    }

    public @NotNull CustomBiomeType biome() {
        return biome;
    }
}
