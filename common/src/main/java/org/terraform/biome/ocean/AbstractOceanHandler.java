package org.terraform.biome.ocean;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeHandler;
import org.terraform.biome.BiomeType;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleLocation;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.GenUtils;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.noise.FastNoise.NoiseType;

import java.util.Random;

public abstract class AbstractOceanHandler extends BiomeHandler {

    /** Average height difference around a rock. Any steeper, and it would stick out of the slope. */
    private static final double MAX_ROCK_SLOPE = 1.3;
    private static final int ROCK_REACH = 8;

    protected final BiomeType oceanType;

    public AbstractOceanHandler(BiomeType oceanType) {
        this.oceanType = oceanType;
    }

    @Override
    public double calculateHeight(TerraformWorld tw, int x, int z) {

        double height = HeightMap.CORE.getHeight(tw, x, z) - 25;

        if (oceanType == BiomeType.DEEP_OCEANIC) {
            height -= 20;
        }

        // If the height is too low, force it back to 3.
        if (height <= 0) {
            height = 3;
        }

        return height;
    }

    /**
     * Whether this column belongs to this ocean, for decorations.
     */
    protected boolean isOwnColumn(@NotNull TerraformWorld tw, @NotNull PopulatorDataAbstract data, int x, int z) {
        return data.getBiome(x, z) == getBiome();
    }

    /**
     * Scatters rocks over the gravel on the sea floor.
     */
    protected void spawnRocks(@NotNull TerraformWorld tw,
                              @NotNull Random random,
                              @NotNull PopulatorDataAbstract data,
                              int distance)
    {
        SimpleLocation[] rocks = GenUtils.randomObjectPositions(tw,
                data.getChunkX(),
                data.getChunkZ(),
                distance,
                0.4f
        );

        for (SimpleLocation rock : rocks) {
            int x = rock.getX();
            int z = rock.getZ();
            if (!isOwnColumn(tw, data, x, z)) {
                continue;
            }
            int y = GenUtils.getHighestGround(data, x, z);
            if (y < TerraformGenerator.seaLevel
                && data.getType(x, y, z) == Material.GRAVEL
                && HeightMap.getTrueHeightGradient(data, x, z, 3) <= MAX_ROCK_SLOPE)
            {
                buildRock(random, data, x, y, z);
            }
        }
    }

    /**
     * An uneven boulder that's partly sunk into the ground.
     */
    private static void buildRock(@NotNull Random random, @NotNull PopulatorDataAbstract data, int x, int y, int z) {
        Material stone;
        Material patches = Material.ANDESITE;
        switch (random.nextInt(10)) {
            case 0 -> stone = Material.GRANITE;
            case 1 -> stone = Material.DIORITE;
            case 2, 3, 4 -> {
                stone = Material.ANDESITE;
                patches = Material.STONE;
            }
            case 5, 6 -> {
                stone = Material.STONE;
                patches = Material.COBBLESTONE;
            }
            default -> stone = Material.STONE;
        }

        double length = GenUtils.randDouble(random, 2.5, 6);
        double width = length * GenUtils.randDouble(random, 0.6, 1);
        double height = Math.min(length, GenUtils.randDouble(random, 2, 4.5));
        double angle = GenUtils.randDouble(random, 0, Math.PI);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        FastNoise noise = new FastNoise(random.nextInt());
        noise.SetNoiseType(NoiseType.Simplex);
        noise.SetFrequency(0.15f);

        for (int nx = -ROCK_REACH; nx <= ROCK_REACH; nx++) {
            for (int nz = -ROCK_REACH; nz <= ROCK_REACH; nz++) {
                double out = Math.hypot((nx * cos + nz * sin) / length, (nz * cos - nx * sin) / width);
                out = Math.max(0, out + 0.3 * noise.GetNoise(nx, nz));
                if (out >= 1) {
                    continue;
                }
                double rise = height * Math.sqrt(1 - out * out) + noise.GetNoise(nx + 50, nz);
                int top = y - 1 + (int) Math.round(rise);
                Material above = data.getType(x + nx, top + 1, z + nz);
                if (above.isSolid()) {
                    continue;
                }
                if (above == Material.TALL_SEAGRASS) {
                    data.setType(x + nx, top + 1, z + nz, Material.WATER);
                }
                // Down to the ground, also where that's lower than in the middle
                for (int ny = top; ny >= y - ROCK_REACH; ny--) {
                    if (ny < y && data.getType(x + nx, ny, z + nz).isSolid()) {
                        break;
                    }
                    boolean patch = noise.GetNoise(nx, ny + 100, nz) > 0.3;
                    data.setType(x + nx, ny, z + nz, patch ? patches : stone);
                }
            }
        }
    }
}
