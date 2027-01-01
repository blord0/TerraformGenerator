package org.terraformnether.decor;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;
import org.terraformnether.NetherNoise;

/**
 * How things in the mixed forest pass from warped to crimson. Levels go from 0, which is all warped,
 * to 1, which is all crimson. What's in between is uneven, but only depends on the position.
 */
public final class FusedBlend {

    private static final long SALT = 0x13198A2E03707344L;
    /** Hyphae are duller than wart, so between the two kinds of wart they look like a mix of both. */
    private static final double HYPHAE = 0.15;

    private FusedBlend() {
    }

    /**
     * @param edge 1 right next to a crimson forest, -1 next to a warped one, and 0 further away
     * @return how crimson the ground is here
     */
    public static double ground(@NotNull NetherNoise.SeedNoise noise, int x, int z, double edge) {
        double wide = noise.sampleSurface2D(x - 3331.0, z + 1777.0, 90.0);
        double border = noise.sampleSurface2D(x + 907.0, z + 4409.0, 14.0);
        // Only shows where the other two are close to even, which makes the change a gradual one
        double clumps = noise.sampleSurface2D(x + 517.0, z - 2203.0, 5.5);
        return 0.5 + wide * (1.0 - Math.abs(edge)) + edge * 0.35 + border * 0.12 + clumps * 0.38;
    }

    /**
     * @param patch about -1 to 1, for wart that grows in patches
     */
    public static @NotNull Material groundBlock(double level, double patch) {
        boolean crimson = level > 0.5;
        if (patch > 0.46) {
            return crimson ? Material.NETHER_WART_BLOCK : Material.WARPED_WART_BLOCK;
        }
        return crimson ? Material.CRIMSON_NYLIUM : Material.WARPED_NYLIUM;
    }

    /**
     * @param rough how uneven it is. 1 is right for something large, and less for where the whole
     *              change only takes a few blocks.
     * @return wart for a cap or the ceiling
     */
    static @NotNull BlockData flesh(@NotNull NetherNoise.SeedNoise noise, int x, int y, int z,
                                    double level, double rough) {
        double uneven = uneven(noise, x, y, z, level, rough);
        if (Math.abs(uneven - 0.5) < HYPHAE) {
            return uneven < 0.5 ? Blocks.WARPED_HYPHAE : Blocks.CRIMSON_HYPHAE;
        }
        return Blocks.wart(uneven > 0.5);
    }

    static @NotNull BlockData bark(@NotNull NetherNoise.SeedNoise noise, int x, int y, int z, double level) {
        return uneven(noise, x, y, z, level, 1.0) > 0.5 ? Blocks.CRIMSON_HYPHAE : Blocks.WARPED_HYPHAE;
    }

    private static double uneven(NetherNoise.SeedNoise noise, int x, int y, int z, double level, double rough) {
        double grain = NetherNoise.SeedNoise.hash01(noise.seed() ^ SALT, x, y, z) - 0.5;
        return level + (noise.sampleCavern3D(x, y, z, 6.0, 6.0) * 0.32 + grain * 0.12) * rough;
    }
}
