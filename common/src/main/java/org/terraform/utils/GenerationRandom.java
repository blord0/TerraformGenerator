package org.terraform.utils;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.data.TerraformWorld;

import java.util.Random;

/**
 * A Random that hands out numbers from whatever generation step is running on
 * the current thread. Each step (a chunk's terrain, a chunk's decorations, a
 * structure plan...) opens a scope seeded from the world seed and its own
 * coordinates, so code that doesn't have a seeded Random passed to it still
 * produces the same blocks every time a seed is generated.
 * <br><br>
 * Outside a scope (commands, sapling growth, etc.) it falls back to an
 * ordinary unseeded Random.
 * <br><br>
 * Usage:
 * <pre>
 * Random previous = GenerationRandom.enter(tw, salt, chunkX, chunkZ);
 * try { ... } finally { GenerationRandom.exit(previous); }
 * </pre>
 * Scopes nest, so a chunk that forces another chunk to generate mid-way gets
 * its own sequence back untouched afterwards.
 */
public final class GenerationRandom extends Random {

    public static final GenerationRandom INSTANCE = new GenerationRandom();

    // Salts so different steps on the same chunk don't share a sequence
    public static final int TERRAIN = 0x5EED_0001;
    public static final int TERRAIN_CACHE = 0x5EED_0007;
    public static final int DECORATION = 0x5EED_0002;
    public static final int STRUCTURE = 0x5EED_0003;
    public static final int STRUCTURE_SMALL = 0x5EED_0004;
    public static final int STRUCTURE_PLAN = 0x5EED_0005;
    public static final int ROOM = 0x5EED_0006;
    public static final int OBJECT = 0x5EED_0008;
    public static final int PATH_NODE = 0x5EED_0009;
    public static final int CAVE_COLUMN = 0x5EED_000A;
    public static final int CAVE_CLUSTER = 0x5EED_000B;
    public static final int BLOCK_PICK = 0x5EED_000C;
    public static final int CLUSTER_UNIT = 0x5EED_000D;
    public static final int SULFUR_SPRING = 0x5EED_000E;

    // Mixed into the salt of a Random handed out next to a scope with the same
    // arguments, so the two don't produce the same numbers in step
    private static final int EXPLICIT = 0x2545_F491;

    private static final ThreadLocal<Random> CURRENT = new ThreadLocal<>();
    private static final Random FALLBACK = new Random();

    private GenerationRandom() {
        super(0);
    }

    /**
     * Starts a seeded scope on this thread.
     *
     * @return the scope that was active before, to hand back to {@link #exit(Random)}
     */
    public static @Nullable Random enter(@NotNull TerraformWorld tw, int salt, int a, int b) {
        return enter(tw, salt, a, 0, b);
    }

    public static @Nullable Random enter(@NotNull TerraformWorld tw, int salt, int a, int b, int c) {
        Random previous = CURRENT.get();
        CURRENT.set(new Random(mix(tw.getSeed(), salt, a, b, c)));
        return previous;
    }

    /**
     * @return true while a generation step is running on this thread
     */
    public static boolean isActive() {
        return CURRENT.get() != null;
    }

    /**
     * The seed a scope with these arguments would use, for reseeding a Random
     * that some code keeps hold of instead of using {@link GenUtils#RANDOMIZER}
     */
    public static long seedFor(@NotNull TerraformWorld tw, int salt, int a, int b, int c) {
        return mix(tw.getSeed(), salt, a, b, c);
    }

    /**
     * A Random for code that takes one as a parameter, seeded like the scope
     * with the same arguments but giving different numbers from it
     */
    public static @NotNull Random explicitRandom(@NotNull TerraformWorld tw, int salt, int a, int b, int c) {
        return new Random(explicitSeed(tw, salt, a, b, c));
    }

    public static long explicitSeed(@NotNull TerraformWorld tw, int salt, int a, int b, int c) {
        return mix(tw.getSeed(), salt ^ EXPLICIT, a, b, c);
    }

    public static void exit(@Nullable Random previous) {
        if (previous == null) {
            CURRENT.remove();
        }
        else {
            CURRENT.set(previous);
        }
    }

    private static long mix(long seed, int salt, int a, int b, int c) {
        long h = seed ^ (salt * 0x9E3779B97F4A7C15L);
        h = splitMix(h + a * 0xC2B2AE3D27D4EB4FL);
        h = splitMix(h + b * 0x165667B19E3779F9L);
        h = splitMix(h + c * 0x27D4EB2F165667C5L);
        return h;
    }

    /**
     * Mixes another value into a seed from {@link #seedFor}
     */
    public static long mixIn(long seed, int value) {
        return splitMix(seed + value * 0x9E3779B97F4A7C15L);
    }

    private static long splitMix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static @NotNull Random current() {
        Random r = CURRENT.get();
        return r != null ? r : FALLBACK;
    }

    // Seeding the shared instance would reseed someone else's sequence
    @Override
    public void setSeed(long seed) {
    }

    @Override
    protected int next(int bits) {
        return current().nextInt() >>> (32 - bits);
    }

    @Override
    public int nextInt() {
        return current().nextInt();
    }

    @Override
    public int nextInt(int bound) {
        return current().nextInt(bound);
    }

    @Override
    public long nextLong() {
        return current().nextLong();
    }

    @Override
    public boolean nextBoolean() {
        return current().nextBoolean();
    }

    @Override
    public float nextFloat() {
        return current().nextFloat();
    }

    @Override
    public double nextDouble() {
        return current().nextDouble();
    }

    @Override
    public double nextGaussian() {
        return current().nextGaussian();
    }

    @Override
    public void nextBytes(byte @NotNull [] bytes) {
        current().nextBytes(bytes);
    }
}
