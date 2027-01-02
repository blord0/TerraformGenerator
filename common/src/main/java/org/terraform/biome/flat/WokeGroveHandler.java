package org.terraform.biome.flat;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeHandler;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.SimpleLocation;
import org.terraform.data.TerraformWorld;
import org.terraform.small_items.PlantBuilder;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;

import java.util.Random;

public class WokeGroveHandler extends BiomeHandler {

    // Red to purple: canopies read top down, arches outside in
    static final Material[] CANOPY = {
            Material.RED_WOOL,
            Material.ORANGE_WOOL,
            Material.YELLOW_WOOL,
            Material.LIME_WOOL,
            Material.LIGHT_BLUE_WOOL,
            Material.PURPLE_WOOL
    };
    static final Material[] ARCH = {
            Material.RED_CONCRETE,
            Material.ORANGE_CONCRETE,
            Material.YELLOW_CONCRETE,
            Material.LIME_CONCRETE,
            Material.LIGHT_BLUE_CONCRETE,
            Material.PURPLE_CONCRETE
    };
    @Override
    public boolean isOcean() {
        return false;
    }

    @Override
    public @NotNull Biome getBiome() {
        return Biome.PLAINS;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.WOKE_GROVE;
    }

    @Override
    public @NotNull BiomeBank getRiverType() {
        return BiomeBank.WOKE_GROVE_RIVER;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.GRASS_BLOCK,
                Material.DIRT,
                Material.DIRT,
                GenUtils.randChoice(rand, Material.DIRT, Material.STONE),
                GenUtils.randChoice(rand, Material.DIRT, Material.STONE)
        };
    }

    @Override
    public void populateSmallItems(TerraformWorld world,
                                   @NotNull Random random,
                                   int rawX,
                                   int surfaceY,
                                   int rawZ,
                                   @NotNull PopulatorDataAbstract data)
    {
        if (data.getType(rawX, surfaceY, rawZ) == Material.GRASS_BLOCK && GenUtils.chance(random, 4, 10)) {
            buildStripeFlower(random, data, rawX, surfaceY, rawZ);
        }
    }

    /**
     * Plants from the wavy diagonal stripe this column is in
     */
    static void buildStripeFlower(@NotNull Random random,
                                  @NotNull PopulatorDataAbstract data,
                                  int x,
                                  int surfaceY,
                                  int z)
    {
        int wave = (int) Math.round(3 * Math.sin((x - z) / 9.0));
        PlantBuilder[] stripe = getFlowers(Math.floorMod(Math.floorDiv(x + z + wave, 4), CANOPY.length));
        stripe[random.nextInt(stripe.length)].build(data, x, surfaceY + 1, z);
    }

    // One stripe of the flower fields per colour. Not a constant, as PlantBuilder
    // can't load without a server and this handler is created with BiomeBank
    static PlantBuilder @NotNull [] getFlowers(int band) {
        return switch (band) {
            case 0 -> new PlantBuilder[] {PlantBuilder.POPPY, PlantBuilder.RED_TULIP};
            case 1 -> new PlantBuilder[] {PlantBuilder.ORANGE_TULIP};
            case 2 -> new PlantBuilder[] {PlantBuilder.DANDELION};
            case 3 -> new PlantBuilder[] {PlantBuilder.GRASS, PlantBuilder.FERN};
            case 4 -> new PlantBuilder[] {PlantBuilder.CORNFLOWER, PlantBuilder.BLUE_ORCHID};
            default -> new PlantBuilder[] {PlantBuilder.ALLIUM};
        };
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        if (GenUtils.chance(random, 1, 8)) {
            buildRainbow(tw, random, data);
        }

        SimpleLocation[] trees = GenUtils.randomObjectPositions(tw, data.getChunkX(), data.getChunkZ(), 13);

        for (SimpleLocation sLoc : trees) {
            // The terrain height, so nothing built above changes what grows
            int y = GenUtils.getTransformedHeight(tw, sLoc.getX(), sLoc.getZ());
            if (isOwnBiome(tw, sLoc.getX(), sLoc.getZ())
                && BlockUtils.isTreeGround(data.getType(sLoc.getX(), y, sLoc.getZ())))
            {
                buildTree(random, new SimpleBlock(data, sLoc.getX(), y + 1, sLoc.getZ()));
            }
        }
    }

    /**
     * @return the biome whose columns this handler decorates
     */
    protected @NotNull BiomeBank getOwnBank() {
        return BiomeBank.WOKE_GROVE;
    }

    private boolean isOwnBiome(@NotNull TerraformWorld tw, int x, int z) {
        return tw.getBiomeBank(x, z) == getOwnBank();
    }

    /**
     * A white trunk under a rounded canopy with one band per colour
     */
    static void buildTree(@NotNull Random random, @NotNull SimpleBlock base) {
        boolean big = GenUtils.chance(random, 1, 5);
        int trunk = big ? GenUtils.randInt(random, 7, 9) : GenUtils.randInt(random, 4, 6);
        double radius = big ? 5.4 : 3.6;
        int layers = big ? CANOPY.length * 2 : CANOPY.length;

        for (int i = 0; i < trunk + layers / 2; i++) {
            base.getUp(i).lsetType(Material.STRIPPED_BIRCH_LOG);
        }
        // Hidden glow in the middle of the canopy
        base.getUp(trunk + layers / 2).lsetType(Material.SHROOMLIGHT);

        for (int layer = 0; layer < layers; layer++) {
            // -1 at the top of the canopy, 1 at the bottom
            double u = (layer + 0.5) * 2 / layers - 1;
            double r = radius * Math.sqrt(1 - 0.85 * u * u);
            int reach = (int) r;
            Material colour = CANOPY[layer * CANOPY.length / layers];
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    if (x * x + z * z <= r * r) {
                        base.getRelative(x, trunk + layers - 1 - layer, z).lsetType(colour);
                    }
                }
            }
        }
    }

    /**
     * A six band arch across the chunk, with a cloud at each foot. Stays
     * within one chunk of this one.
     */
    private void buildRainbow(@NotNull TerraformWorld tw,
                              @NotNull Random random,
                              @NotNull PopulatorDataAbstract data)
    {
        int radius = GenUtils.randInt(random, 9, 12);
        boolean alongX = random.nextBoolean();
        int cX = data.getChunkX() * 16 + 8;
        int cZ = data.getChunkZ() * 16 + 8;
        // Middle of each foot
        int foot = radius - 2;
        int[] ground = new int[2];
        for (int i = 0; i < 2; i++) {
            int offset = i == 0 ? -foot : foot;
            int x = cX + (alongX ? offset : 0);
            int z = cZ + (alongX ? 0 : offset);
            ground[i] = GenUtils.getTransformedHeight(tw, x, z);
            if (!isOwnBiome(tw, x, z) || !BlockUtils.isTreeGround(data.getType(x, ground[i], z))) {
                return;
            }
        }
        if (Math.abs(ground[0] - ground[1]) > 5) {
            return;
        }
        int baseY = Math.min(ground[0], ground[1]) + 1;

        for (int along = -radius; along <= radius; along++) {
            for (int height = 0; height <= radius; height++) {
                int band = (int) Math.floor(radius + 0.5 - Math.sqrt(along * along + height * height));
                if (band < 0 || band >= ARCH.length) {
                    continue;
                }
                for (int depth = 0; depth < 2; depth++) {
                    SimpleBlock block = new SimpleBlock(data,
                            cX + (alongX ? along : depth),
                            baseY + height,
                            cZ + (alongX ? depth : along));
                    setArch(block, ARCH[band]);
                    if (height == 0) { // Reach the ground on uneven land
                        for (int down = 1; down <= 6 && !block.getRelative(0, -down, 0).isSolid(); down++) {
                            setArch(block.getRelative(0, -down, 0), ARCH[band]);
                        }
                    }
                }
            }
        }

        for (int i = 0; i < 2; i++) {
            int offset = i == 0 ? -foot : foot;
            buildCloud(random,
                    new SimpleBlock(data, cX + (alongX ? offset : 0), ground[i] + 1, cZ + (alongX ? 0 : offset)));
        }
    }

    // Arches win over canopies, whichever was placed first
    private void setArch(@NotNull SimpleBlock block, @NotNull Material type) {
        if (!block.isSolid() || Tag.WOOL.isTagged(block.getType())) {
            block.setType(type);
        }
    }

    private void buildCloud(@NotNull Random random, @NotNull SimpleBlock centre) {
        for (int x = -3; x <= 3; x++) {
            for (int y = 0; y <= 2; y++) {
                for (int z = -3; z <= 3; z++) {
                    double d = (x * x + z * z) / 9.0 + y * y / 4.0;
                    if (d < 0.7 || (d <= 1.1 && random.nextBoolean())) {
                        centre.getRelative(x, y, z).lsetType(Material.WHITE_WOOL);
                    }
                }
            }
        }
    }
}
