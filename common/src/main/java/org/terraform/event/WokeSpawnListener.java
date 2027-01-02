package org.terraform.event;

import org.bukkit.Location;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Sheep;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.data.TerraformWorld;
import org.terraform.populators.WokeSheepPopulator;

import java.util.Random;

/**
 * Keeps natural spawns in the Woke Grove and its variants to brightly
 * coloured sheep. Done here, as the biome itself spawns what a forest does.
 */
public class WokeSpawnListener implements Listener {

    private final Random random = new Random();

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(@NotNull CreatureSpawnEvent event) {
        CreatureSpawnEvent.SpawnReason reason = event.getSpawnReason();
        if (reason != CreatureSpawnEvent.SpawnReason.NATURAL && reason != CreatureSpawnEvent.SpawnReason.CHUNK_GEN) {
            return;
        }
        Location at = event.getLocation();
        if (!(event.getEntity() instanceof Animals animal)
            || at.getWorld() == null
            || !(at.getWorld().getGenerator() instanceof TerraformGenerator))
        {
            return;
        }
        TerraformWorld tw = TerraformWorld.get(at.getWorld());
        if (!BiomeBank.hasNewBiomes(tw)) {
            return;
        }
        BiomeBank bank = tw.getBiomeBank(at.getBlockX(), at.getBlockZ());
        if (!BiomeBank.isWoke(bank)) {
            return;
        }

        if (animal instanceof Sheep sheep) {
            WokeSheepPopulator.colour(sheep, random);
        }
        else {
            event.setCancelled(true);
        }
    }
}
