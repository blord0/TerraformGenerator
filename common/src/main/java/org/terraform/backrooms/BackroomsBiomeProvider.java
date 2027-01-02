package org.terraform.backrooms;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;
import org.terraform.main.TerraformGeneratorPlugin;

import java.util.List;

/**
 * One biome per level, so they change with height and never sideways.
 */
public class BackroomsBiomeProvider extends BiomeProvider {
    private final Biome[] biomes = new Biome[BackroomsLevel.VALUES.length];

    public BackroomsBiomeProvider() {
        for (BackroomsLevel level : BackroomsLevel.VALUES) {
            biomes[level.ordinal()] = find(level);
        }
    }

    private static @NotNull Biome find(@NotNull BackroomsLevel level) {
        Biome biome = null;
        try {
            biome = Registry.BIOME.get(NamespacedKey.fromString(level.biome().getKey()));
        }
        catch (RuntimeException e) {
            TerraformGeneratorPlugin.logger.stackTrace(e);
        }
        if (biome != null) {
            return biome;
        }
        // Versions where plugins can't refer to custom biomes. No hostile mobs here either.
        TerraformGeneratorPlugin.logger.info("No custom biome for " + level.title() + ", using mushroom fields");
        return Biome.MUSHROOM_FIELDS;
    }

    @Override
    public @NotNull Biome getBiome(@NotNull WorldInfo worldInfo, int x, int y, int z) {
        return biomes[BackroomsLevel.at(x, y).ordinal()];
    }

    @Override
    public @NotNull List<Biome> getBiomes(@NotNull WorldInfo worldInfo) {
        return List.of(biomes).stream().distinct().toList();
    }
}
