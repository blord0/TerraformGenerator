package org.terraform.cave;

import org.terraform.structure.japancity.JapanCity;
import org.jetbrains.annotations.NotNull;
import org.terraform.structure.chinacity.ChinaCaveCity;
import org.terraform.structure.chinacity.ChinaCity;
import org.terraform.coregen.ChunkCache;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.noise.NoiseCacheHandler;

public class NoiseCaveRegistry {
    private final TerraformWorld tw;
    private final NoiseCaveAbstract @NotNull [] noiseCaveCarvers;
    private final NoiseCaveAbstract @NotNull [] generateCaveCarvers;

    public NoiseCaveRegistry(TerraformWorld tw) {
        this.tw = tw;

        this.noiseCaveCarvers = new NoiseCaveAbstract[] {
                new ChinaCaveCityCarver(),
                new CheeseCave(),
                new SpaghettiCave(),
                // Last, as it only carves in blueshroom caves
                new BlueshroomCave()
        };

        this.generateCaveCarvers = new NoiseCaveAbstract[] {
                new NoiseRavine()
        };
    }

    /**
     * Highest Y at which caves may open in this column. Depends only on (x, z),
     * so callers iterating vertically should compute it once per column.
     */
    public int getCaveCeiling(int x, int z) {
        return Math.min(ChinaCity.caveCeiling(tw, x, Integer.MAX_VALUE, z),
                JapanCity.caveCeiling(tw, x, Integer.MAX_VALUE, z));
    }

    public boolean canNoiseCarve(int x, int y, int z, double height, ChunkCache cache) {
        if (!TConfig.areCavesEnabled() || y > Math.min(ChinaCity.caveCeiling(tw, x, y, z), JapanCity.caveCeiling(tw, x, y, z))) {
            return false;
        }
        return canNoiseCarve(x, y, z, height, cache, Integer.MAX_VALUE);
    }

    public boolean canNoiseCarve(int x, int y, int z, double height, ChunkCache cache, int caveCeiling) {
        if (!TConfig.areCavesEnabled() || y > caveCeiling || ChinaCaveCity.isInRoofBuffer(tw, x, y, z)) {
            return false;
        }

        float filterHeight = yBarrier(tw, x, y, z, (float) height, 10, 5, cache);
        float filterGround = yBarrier(tw, x, y, z, (float) TerraformGeneratorPlugin.injector.getMinY(), 20, 5, cache);
        float filter = filterHeight * filterGround;
        for (NoiseCaveAbstract carver : noiseCaveCarvers) {
            if (carver.canCarve(tw, x, y, z, height, filter)) {
                return true;
            }
        }
        return false;
    }

    public boolean canGenerateCarve(int x, int y, int z, double height, ChunkCache cache) {
        if (!TConfig.areCavesEnabled()) {
            return false;
        }
        return canGenerateCarve(x, y, z, height, getSeaFilter(x, z, height, cache));
    }

    /**
     * The filter {@link #canGenerateCarve} uses. It only depends on the column,
     * so callers walking down a column can work it out once and reuse it.
     */
    public float getSeaFilter(int x, int z, double height, ChunkCache cache) {
        // The sea filter is special, pass in HEIGHT as it's about scaling towards the sea
        return yBarrier(tw, x, (int) height, z, TerraformGenerator.seaLevel, 5, 1, cache);
    }

    /**
     * Same as {@link #canGenerateCarve(int, int, int, double, ChunkCache)} with the
     * column's sea filter from {@link #getSeaFilter} passed in.
     */
    public boolean canGenerateCarve(int x, int y, int z, double height, float filterSea) {
        if (!TConfig.areCavesEnabled() || y > Math.min(ChinaCity.caveCeiling(tw, x, y, z), JapanCity.caveCeiling(tw, x, y, z))) {
            return false;
        }
        return canGenerateCarve(x, y, z, height, filterSea, Integer.MAX_VALUE);
    }

    public boolean canGenerateCarve(int x, int y, int z, double height, float filterSea, int caveCeiling) {
        if (!TConfig.areCavesEnabled() || y > caveCeiling || ChinaCaveCity.isInRoofBuffer(tw, x, y, z)) {
            return false;
        }
        for (NoiseCaveAbstract carver : generateCaveCarvers) {
            if (carver.canCarve(tw, x, y, z, height, filterSea)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Used to prevent functions from passing certain thresholds.
     * Useful for stuff like preventing caves from breaking out
     * the surface or under minimum Y
     *
     * @return a value between 0 and 1 inclusive. 1 for all clear,
     * less than 1 to smooth an approach towards a barrier.
     */
    public float yBarrier(@NotNull TerraformWorld tw, int x, int y, int z, float v, float barrier, float limit, ChunkCache cache) {

        float boundaryNoiseVal = cache.getYBarrierNoise(x & 0xF, z & 0xF);
        if(boundaryNoiseVal == ChunkCache.CHUNKCACHE_INVAL) {
            // Only look the noise up when the column isn't cached yet.
            FastNoise boundaryNoise = NoiseCacheHandler.getNoise(
                    tw,
                    NoiseCacheHandler.NoiseCacheEntry.CAVE_YBARRIER_NOISE,
                    world -> {
                        FastNoise n = new FastNoise((int) tw.getSeed() * 5);
                        n.SetNoiseType(FastNoise.NoiseType.Simplex);
                        n.SetFrequency(0.01f);
                        return n;
                    }
            );
            boundaryNoiseVal = 3 * boundaryNoise.GetNoise(x, z);
            cache.cacheYBarrierNoise(x & 0xF, z & 0xF, boundaryNoiseVal);
        }
        barrier += boundaryNoiseVal; // fuzz the boundary

        if (Math.abs(y - v) <= limit) {
            return 0;
        }
        else {
            float abs = Math.abs(y - v);
            if (abs < barrier + limit) {
                return (abs - limit) / barrier;
            }
            else {
                return 1;
            }
        }
    }
}
