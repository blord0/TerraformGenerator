package org.terraform.structure.japancity;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stands in for the world while a plot is built, and plays the result back one
 * chunk at a time. Reads only ever see the flat ground and the plot's own
 * blocks, so a plot comes out the same whichever chunk asks for it first.
 */
final class PlotRecorder extends PopulatorDataAbstract {
    private final TerraformWorld tw;
    private final int minX, minZ, maxX, maxZ, ground;
    private final boolean loot;
    private int villagersLeft;

    // Values are a Material or a BlockData
    private final Map<Position, Object> blocks = new LinkedHashMap<>();
    private final Map<Long, List<Map.Entry<Position, Object>>> byChunk = new HashMap<>();
    private final Map<Long, List<Extra>> extras = new HashMap<>();

    private record Position(int x, int y, int z) {
    }

    private record Extra(float x, float y, float z, @Nullable EntityType entity, @Nullable TerraLootTable table,
                         boolean spawner)
    {
    }

    PlotRecorder(TerraformWorld tw, int minX, int minZ, int sizeX, int sizeZ, int ground,
                 int villagers, boolean loot)
    {
        this.tw = tw;
        this.minX = minX;
        this.minZ = minZ;
        this.maxX = minX + sizeX - 1;
        this.maxZ = minZ + sizeZ - 1;
        this.ground = ground;
        this.villagersLeft = villagers;
        this.loot = loot;
    }

    private static long chunkKey(int x, int z) {
        return ((long) (x >> 4) << 32) | ((z >> 4) & 0xffffffffL);
    }

    // Sorts what was recorded by chunk, once building is over
    void finish() {
        for (Map.Entry<Position, Object> e : blocks.entrySet()) {
            byChunk.computeIfAbsent(chunkKey(e.getKey().x(), e.getKey().z()), k -> new ArrayList<>()).add(e);
        }
    }

    void replay(@NotNull PopulatorDataAbstract data, int chunkX, int chunkZ) {
        long key = chunkKey(chunkX << 4, chunkZ << 4);
        for (Map.Entry<Position, Object> e : byChunk.getOrDefault(key, List.of())) {
            Position p = e.getKey();
            if (e.getValue() instanceof BlockData bd) {
                data.setBlockData(p.x(), p.y(), p.z(), bd.clone());
            }
            else {
                data.setType(p.x(), p.y(), p.z(), (Material) e.getValue());
            }
        }
        for (Extra extra : extras.getOrDefault(key, List.of())) {
            int x = (int) Math.floor(extra.x());
            int y = (int) Math.floor(extra.y());
            int z = (int) Math.floor(extra.z());
            if (extra.table() != null) {
                // A later block may have replaced the container
                Material type = getType(x, y, z);
                if (type == Material.CHEST || type == Material.TRAPPED_CHEST || type == Material.BARREL) {
                    data.lootTableChest(x, y, z, extra.table());
                }
            }
            else if (extra.spawner()) {
                if (TConfig.c.FEATURE_SPAWNERS_ENABLED) {
                    data.setSpawner(x, y, z, extra.entity());
                }
            }
            else {
                data.addEntity(extra.x(), extra.y(), extra.z(), extra.entity());
            }
        }
    }

    private boolean inside(int x, int z) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    private void put(int x, int y, int z, Object block) {
        if (inside(x, z)) {
            // Every block a builder places comes through here
            blocks.put(new Position(x, y, z), block);
        }
    }

    private void extra(float x, float y, float z, EntityType entity, TerraLootTable table, boolean spawner) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        if (inside(bx, bz)) {
            extras.computeIfAbsent(chunkKey(bx, bz), k -> new ArrayList<>())
                  .add(new Extra(x, y, z, entity, table, spawner));
        }
    }

    @Override
    public @NotNull Material getType(int x, int y, int z) {
        Object block = blocks.get(new Position(x, y, z));
        if (block instanceof BlockData bd) {
            return bd.getMaterial();
        }
        if (block != null) {
            return (Material) block;
        }
        return y > ground ? Material.AIR : y == ground ? Material.GRASS_BLOCK : Material.DIRT;
    }

    @Override
    public @NotNull BlockData getBlockData(int x, int y, int z) {
        Object block = blocks.get(new Position(x, y, z));
        if (block instanceof BlockData bd) {
            return bd.clone();
        }
        return Bukkit.createBlockData(getType(x, y, z));
    }

    @Override
    public void setType(int x, int y, int z, Material type) {
        put(x, y, z, type);
    }

    @Override
    public void setBlockData(int x, int y, int z, @NotNull BlockData data) {
        put(x, y, z, data.clone());
    }

    @Override
    public @Nullable Biome getBiome(int rawX, int rawZ) {
        return Biome.PLAINS;
    }

    @Override
    public void addEntity(float rawX, float rawY, float rawZ, EntityType type) {
        if (type == EntityType.VILLAGER) {
            if (villagersLeft <= 0) {
                return;
            }
            villagersLeft--;
        }
        extra(rawX, rawY, rawZ, type, null, false);
    }

    @Override
    public int getChunkX() {
        return minX >> 4;
    }

    @Override
    public int getChunkZ() {
        return minZ >> 4;
    }

    @Override
    public void setSpawner(int rawX, int rawY, int rawZ, EntityType type) {
        if (!TConfig.c.FEATURE_SPAWNERS_ENABLED) {
            return;
        }
        extra(rawX, rawY, rawZ, type, null, true);
    }

    @Override
    public void lootTableChest(int x, int y, int z, TerraLootTable table) {
        if (loot) {
            extra(x, y, z, null, table, false);
        }
    }

    @Override
    public @NotNull TerraformWorld getTerraformWorld() {
        return tw;
    }

    @Override
    public boolean isInBound(int x, int y, int z) {
        return inside(x, z);
    }
}
