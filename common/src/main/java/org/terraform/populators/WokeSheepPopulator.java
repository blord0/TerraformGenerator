package org.terraform.populators;

import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Sheep;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.coregen.populatordata.PopulatorDataPostGen;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * Brightly dyed sheep for the Woke Grove and its variants
 */
public class WokeSheepPopulator extends AnimalPopulator {

    private static final DyeColor[] COLOURS = {
            DyeColor.PINK,
            DyeColor.MAGENTA,
            DyeColor.PURPLE,
            DyeColor.LIGHT_BLUE,
            DyeColor.CYAN,
            DyeColor.LIME,
            DyeColor.YELLOW,
            DyeColor.ORANGE,
            DyeColor.RED,
            DyeColor.BLUE
    };

    public WokeSheepPopulator() {
        super(EntityType.SHEEP,
                1,
                TConfig.c.ANIMALS_WOKE_SHEEP_MAXPERCHUNK,
                TConfig.c.ANIMALS_WOKE_SHEEP_CHANCE,
                true,
                BiomeBank.WOKE_GROVE,
                BiomeBank.WOKE_ARCHED_CLIFFS,
                BiomeBank.WOKE_SKY_ISLANDS);
    }

    public static void colour(@NotNull Sheep sheep, @NotNull Random random) {
        sheep.setColor(COLOURS[random.nextInt(COLOURS.length)]);
        // The name makes a sheep cycle through the colours
        if (GenUtils.chance(random, 1, 10)) {
            sheep.setCustomName("jeb_");
        }
    }

    @Override
    public void populate(@NotNull TerraformWorld world, @NotNull Random random, @NotNull PopulatorDataAbstract data) {
        int max = TConfig.c.ANIMALS_WOKE_SHEEP_MAXPERCHUNK;
        if (!TConfig.areAnimalsEnabled() || max <= 0 || !(data instanceof PopulatorDataPostGen postGen)) {
            return;
        }

        int count = GenUtils.randInt(random, 1, max);
        for (int i = 0; i < count; i++) {
            int x = (data.getChunkX() << 4) + GenUtils.randInt(random, 2, 13);
            int z = (data.getChunkZ() << 4) + GenUtils.randInt(random, 2, 13);
            BiomeBank bank = world.getBiomeBank(x, z);
            if (!BiomeBank.isWoke(bank)) {
                continue;
            }

            int y = GenUtils.getTransformedHeight(world, x, z) + 1;
            // Some of them live up on the floating islands
            int top = GenUtils.getHighestGround(data, x, z);
            if (bank == BiomeBank.WOKE_SKY_ISLANDS && data.getType(x, top, z) == Material.GRASS_BLOCK) {
                y = top + 1;
            }
            if (y <= TerraformGenerator.seaLevel
                || data.getType(x, y, z).isSolid()
                || data.getType(x, y + 1, z).isSolid())
            {
                continue;
            }

            Location at = new Location(postGen.getWorld(), x + 0.5, y + 0.3, z + 0.5);
            Sheep sheep = (Sheep) postGen.getWorld().spawnEntity(at, EntityType.SHEEP);
            sheep.setPersistent(true);
            sheep.setRemoveWhenFarAway(false);
            colour(sheep, random);
        }
    }
}
