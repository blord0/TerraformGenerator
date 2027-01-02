package org.terraform.structure.chinacity;

import org.bukkit.Axis;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Biome;
import org.bukkit.block.BlockState;
import org.bukkit.block.EndGateway;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.EntityType;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.coregen.populatordata.PopulatorDataPostGen;
import org.terraform.coregen.populatordata.PopulatorDataSpigotAPI;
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
public final class PlotRecorder extends PopulatorDataAbstract {
    private final TerraformWorld tw;
    private final int minX, minZ, maxX, maxZ, ground, maxY;
    private final boolean loot;
    // Whether gold is painted on here, if it is there at all
    private final boolean goldless;
    private int villagersLeft;

    // Values are a Material or a BlockData
    private final Map<Position, Object> blocks = new LinkedHashMap<>();
    private final Map<Long, List<Map.Entry<Position, Object>>> byChunk = new HashMap<>();
    private final Map<Long, List<Extra>> extras = new HashMap<>();

    private record Position(int x, int y, int z) {
    }

    private record Extra(float x, float y, float z, @Nullable EntityType entity, @Nullable TerraLootTable table,
                         boolean spawner, @Nullable Axis portalAxis, @Nullable String portalKind)
    {
    }

    PlotRecorder(TerraformWorld tw, int minX, int minZ, int sizeX, int sizeZ, int ground,
                 int villagers, boolean loot, boolean goldless)
    {
        this(tw, minX, minZ, sizeX, sizeZ, ground, villagers, loot, goldless, Integer.MAX_VALUE);
    }

    // Nothing is recorded above maxY
    PlotRecorder(TerraformWorld tw, int minX, int minZ, int sizeX, int sizeZ, int ground,
                 int villagers, boolean loot, boolean goldless, int maxY)
    {
        this.tw = tw;
        this.minX = minX;
        this.minZ = minZ;
        this.maxX = minX + sizeX - 1;
        this.maxZ = minZ + sizeZ - 1;
        this.ground = ground;
        this.maxY = maxY;
        this.villagersLeft = villagers;
        this.loot = loot;
        this.goldless = goldless;
    }

    private static long chunkKey(int x, int z) {
        return ((long) (x >> 4) << 32) | ((z >> 4) & 0xffffffffL);
    }

    // Brings the roof and upper walls down and chars what is left. Campfires
    // give the flames and smoke, as they can't spread.
    void burn(long seed) {
        int campfires = 0;
        List<Position> tops = new ArrayList<>();
        for (Map.Entry<Position, Object> e : blocks.entrySet()) {
            Position p = e.getKey();
            if (p.y() <= ground) {
                continue;
            }
            Material type = e.getValue() instanceof BlockData bd ? bd.getMaterial() : (Material) e.getValue();
            if (type == Material.AIR) {
                continue;
            }
            // Ragged, and never so low that a doorway fills or a floor goes
            int stands = ground + 2 + (int) Math.floorMod(ChinaCity.mix(seed, p.x(), p.z()), 6L);
            if (p.y() > stands || type.name().endsWith("_LEAVES") || type.name().endsWith("_WOOL")
                || type.name().endsWith("_CARPET"))
            {
                e.setValue(Material.AIR);
                continue;
            }
            int roll = (int) Math.floorMod(ChinaCity.mix(seed + p.y(), p.x(), p.z()), 10L);
            if (type.isOccluding() && type != Material.BARREL && roll < 6) {
                e.setValue(roll < 2 ? Material.COAL_BLOCK : roll < 4 ? Material.BLACKSTONE : Material.BASALT);
                tops.add(p);
            }
            else if ((type.name().endsWith("_STAIRS") || type.name().endsWith("_SLAB")) && roll < 7) {
                e.setValue(Material.BLACKSTONE_SLAB);
            }
        }
        for (Position p : tops) {
            if (campfires >= 2 || getType(p.x(), p.y() + 1, p.z()) != Material.AIR
                || Math.floorMod(ChinaCity.mix(seed ^ 0x534D4F4BL, p.x() + p.y(), p.z()), 9L) != 0)
            {
                continue;
            }
            org.bukkit.block.data.type.Campfire fire =
                    (org.bukkit.block.data.type.Campfire) Bukkit.createBlockData(Material.CAMPFIRE);
            // Every other one sends its smoke up high
            fire.setSignalFire(campfires == 0);
            setBlockData(p.x(), p.y() + 1, p.z(), fire);
            campfires++;
        }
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
            else if (extra.portalAxis() != null) {
                if (getType(x, y, z) == Material.END_GATEWAY) {
                    applyPortalGateway(data, x, y, z, extra.portalAxis(), extra.portalKind());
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

    private static void applyPortalGateway(PopulatorDataAbstract data, int x, int y, int z,
                                           Axis axis, @Nullable String kind)
    {
        try {
            data.setType(x, y, z, Material.END_GATEWAY);
            if (data instanceof PopulatorDataSpigotAPI api) {
                if (!api.lr.isInRegion(x, y, z)) {
                    return;
                }
                BlockState state = api.lr.getBlockState(x, y, z);
                if (state instanceof EndGateway gateway) {
                    gateway.setAge(200L);
                    gateway.getPersistentDataContainer().set(
                            new NamespacedKey("chineseportal", "axis"),
                            PersistentDataType.STRING,
                            axis.name());
                    if (kind != null) {
                        gateway.getPersistentDataContainer().set(
                                new NamespacedKey("chineseportal", "kind"),
                                PersistentDataType.STRING,
                                kind);
                    }
                    try {
                        api.lr.setBlockState(x, y, z, gateway);
                    }
                    catch (NoSuchMethodError e) {
                        gateway.update(true, false);
                    }
                }
            }
            else if (data instanceof PopulatorDataPostGen post) {
                BlockState state = post.getBlockState(x, y, z);
                if (state instanceof EndGateway gateway) {
                    gateway.setAge(200L);
                    gateway.getPersistentDataContainer().set(
                            new NamespacedKey("chineseportal", "axis"),
                            PersistentDataType.STRING,
                            axis.name());
                    if (kind != null) {
                        gateway.getPersistentDataContainer().set(
                                new NamespacedKey("chineseportal", "kind"),
                                PersistentDataType.STRING,
                                kind);
                    }
                    gateway.update(true, false);
                }
            }
        }
        catch (Throwable ignored) {
        }
    }

    private boolean inside(int x, int z) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    private void put(int x, int y, int z, Object block) {
        if (y <= maxY && inside(x, z)) {
            // Every block a builder places comes through here
            if (goldless && (block == Material.GOLD_BLOCK
                             || block instanceof BlockData bd && bd.getMaterial() == Material.GOLD_BLOCK))
            {
                block = Material.YELLOW_CONCRETE;
            }
            blocks.put(new Position(x, y, z), block);
        }
    }

    private void extra(float x, float y, float z, EntityType entity, TerraLootTable table, boolean spawner,
                       @Nullable Axis portalAxis, @Nullable String portalKind)
    {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        if (Math.floor(y) <= maxY && inside(bx, bz)) {
            extras.computeIfAbsent(chunkKey(bx, bz), k -> new ArrayList<>())
                  .add(new Extra(x, y, z, entity, table, spawner, portalAxis, portalKind));
        }
    }

    public void setGoldPortalGateway(int x, int y, int z, @NotNull Axis axis) {
        put(x, y, z, Material.END_GATEWAY);
        extra(x, y, z, null, null, false, axis, null);
    }

    public void setHeavenPortalGateway(int x, int y, int z, @NotNull Axis axis) {
        put(x, y, z, Material.END_GATEWAY);
        extra(x, y, z, null, null, false, axis, "heaven");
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
        extra(rawX, rawY, rawZ, type, null, false, null, null);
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
        extra(rawX, rawY, rawZ, type, null, true, null, null);
    }

    @Override
    public void lootTableChest(int x, int y, int z, TerraLootTable table) {
        if (loot) {
            extra(x, y, z, null, table, false, null, null);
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
