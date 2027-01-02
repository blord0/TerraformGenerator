package org.terraform.event;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.jetbrains.annotations.NotNull;

/**
 * The magma that drives an elevator down does no harm to whoever lands on it.
 * It is told apart from other magma by the crying obsidian under it.
 */
public class ElevatorListener implements Listener {
    @EventHandler(ignoreCancelled = true)
    public void onMagmaDamage(@NotNull EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.HOT_FLOOR) {
            return;
        }
        Block feet = event.getEntity().getLocation().getBlock();
        // Someone half in the opening stands on the magma from the next block over
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                Block base = feet.getRelative(x, -1, z);
                if (base.getType() == Material.MAGMA_BLOCK
                    && base.getRelative(BlockFace.DOWN).getType() == Material.CRYING_OBSIDIAN
                    && base.getRelative(BlockFace.UP).getType() == Material.BUBBLE_COLUMN)
                {
                    event.setCancelled(true);
                    return;
                }
            }
        }
    }
}
