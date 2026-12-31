package org.terraformnether.decor;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.blockdata.DefaultBlockData;

/**
 * Lets TerraformGenerator's builders build into a {@link Stamp} instead of a world. They only see
 * what they built themselves, as the ground is left alone when the stamp is placed.
 */
final class StampWorld extends PopulatorDataAbstract {

    private final TerraformWorld tw;
    private final Stamp stamp;
    private final int chunkX;
    private final int chunkZ;

    StampWorld(@NotNull TerraformWorld tw, @NotNull Stamp stamp, int x, int z) {
        this.tw = tw;
        this.stamp = stamp;
        this.chunkX = x >> 4;
        this.chunkZ = z >> 4;
    }

    @Override
    public @NotNull Material getType(int x, int y, int z) {
        return stamp.type(x, y, z);
    }

    @Override
    public @NotNull BlockData getBlockData(int x, int y, int z) {
        return DefaultBlockData.of(getType(x, y, z)).clone();
    }

    @Override
    public void setType(int x, int y, int z, Material type) {
        setBlockData(x, y, z, DefaultBlockData.of(type));
    }

    @Override
    public void setBlockData(int x, int y, int z, @NotNull BlockData data) {
        if (y > 0 && y < 256) {
            stamp.set(x, y, z, data, Stamp.Mode.AIR);
        }
    }

    @Override
    public @Nullable Biome getBiome(int rawX, int rawZ) {
        return null;
    }

    @Override
    public int getChunkX() {
        return chunkX;
    }

    @Override
    public int getChunkZ() {
        return chunkZ;
    }

    @Override
    public @NotNull TerraformWorld getTerraformWorld() {
        return tw;
    }

    @Override
    public boolean isInBound(int x, int y, int z) {
        return y > 0 && y < 256;
    }

    @Override
    public void addEntity(float rawX, float rawY, float rawZ, EntityType type) {
        throw new UnsupportedOperationException("Stamps only hold blocks");
    }

    @Override
    public void setSpawner(int rawX, int rawY, int rawZ, EntityType type) {
        throw new UnsupportedOperationException("Stamps only hold blocks");
    }

    @Override
    public void lootTableChest(int x, int y, int z, TerraLootTable table) {
        throw new UnsupportedOperationException("Stamps only hold blocks");
    }
}
