package org.terraform.biome.flat;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeHandler;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.SimpleLocation;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * A corrupted, withered take on the Rainbow Grove: dark terracotta canopies
 * over stripped dark oak trunks, cracked obsidian-touched arches anchored in
 * storm clouds, and diagonal stripes of blighted flora.
 */
public class EvilWokeGroveHandler extends BiomeHandler {

    // Red to purple, muted and darkened: canopies read top down, arches outside in
    static final Material[] CANOPY = {
            Material.RED_TERRACOTTA,
            Material.ORANGE_TERRACOTTA,
            Material.YELLOW_TERRACOTTA,
            Material.GREEN_TERRACOTTA,
            Material.BLUE_TERRACOTTA,
            Material.PURPLE_TERRACOTTA
    };
    static final Material[] ARCH = {
            Material.RED_NETHER_BRICKS,
            Material.ORANGE_TERRACOTTA,
            Material.YELLOW_TERRACOTTA,
            Material.GREEN_CONCRETE,
            Material.CYAN_CONCRETE,
            Material.PURPLE_CONCRETE
    };

    @Override
    public boolean isOcean() {
        return false;
    }

    @Override
    public @NotNull Biome getBiome() {
        return Biome.DARK_FOREST;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.EVIL_WOKE_GROVE;
    }

    @Override
    public @NotNull BiomeBank getRiverType() {
        return BiomeBank.EVIL_WOKE_GROVE_RIVER;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.GRASS_BLOCK,
                Material.DIRT,
                Material.COARSE_DIRT,
                GenUtils.randChoice(rand, Material.COARSE_DIRT, Material.DEEPSLATE),
                GenUtils.randChoice(rand, Material.BLACKSTONE, Material.DEEPSLATE)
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
        if (data.getType(rawX, surfaceY, rawZ) != Material.GRASS_BLOCK) {
            return;
        }
        if (GenUtils.chance(random, 1, 14)) {
            Material ground = random.nextBoolean() ? Material.COARSE_DIRT : Material.SOUL_SOIL;
            data.setType(rawX, surfaceY, rawZ, ground);
            if (GenUtils.chance(random, 1, 3)) {
                // Dead bushes can't stay on soul soil
                data.setType(rawX, surfaceY + 1, rawZ,
                        ground == Material.SOUL_SOIL || random.nextBoolean()
                        ? Material.WITHER_ROSE : Material.DEAD_BUSH);
            }
            return;
        }
        if (GenUtils.chance(random, 4, 10)) {
            buildStripePlant(random, data, rawX, surfaceY, rawZ);
        }
    }

    /**
     * Plants from the wavy diagonal stripe this column falls in.
     */
    static void buildStripePlant(@NotNull Random random,
                                 @NotNull PopulatorDataAbstract data,
                                 int x,
                                 int surfaceY,
                                 int z)
    {
        int wave = (int) Math.round(3 * Math.sin((x - z) / 9.0));
        Material[] stripe = getStripePlants(Math.floorMod(Math.floorDiv(x + z + wave, 4), CANOPY.length));
        data.setType(x, surfaceY + 1, z, stripe[random.nextInt(stripe.length)]);
    }

    // No mushrooms, they pop off grass in daylight
    static Material @NotNull [] getStripePlants(int band) {
        return switch (band) {
            case 0 -> new Material[] {Material.WITHER_ROSE, Material.CRIMSON_FUNGUS};
            case 1 -> new Material[] {Material.DEAD_BUSH};
            case 2 -> new Material[] {Material.DEAD_BUSH};
            case 3 -> new Material[] {Material.FERN, Material.DEAD_BUSH};
            case 4 -> new Material[] {Material.WARPED_FUNGUS, Material.WITHER_ROSE};
            default -> new Material[] {Material.WITHER_ROSE, Material.CRIMSON_ROOTS};
        };
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        if (GenUtils.chance(random, 1, 8)) {
            buildArch(tw, random, data);
        }

        SimpleLocation[] trees = GenUtils.randomObjectPositions(tw, data.getChunkX(), data.getChunkZ(), 13);

        for (SimpleLocation sLoc : trees) {
            int y = getGround(data, sLoc.getX(), sLoc.getZ());
            if (isOwnBiome(tw, sLoc.getX(), sLoc.getZ())
                && BlockUtils.isTreeGround(data.getType(sLoc.getX(), y, sLoc.getZ())))
            {
                buildTree(random, new SimpleBlock(data, sLoc.getX(), y + 1, sLoc.getZ()));
            }
        }
    }

    private boolean isOwnBiome(@NotNull TerraformWorld tw, int x, int z) {
        return tw.getBiomeBank(x, z) == BiomeBank.EVIL_WOKE_GROVE;
    }

    /**
     * Ground under any canopy, arch, or cloud already placed here.
     */
    private int getGround(@NotNull PopulatorDataAbstract data, int x, int z) {
        int y = GenUtils.getHighestGround(data, x, z);
        while (y > TerraformGenerator.seaLevel) {
            Material type = data.getType(x, y, z);
            if (!type.isAir()
                && !Tag.WOOL.isTagged(type)
                && !type.name().endsWith("_CONCRETE")
                && !type.name().endsWith("_TERRACOTTA")
                && type != Material.RED_NETHER_BRICKS
                && type != Material.CRYING_OBSIDIAN
                && type != Material.BLACKSTONE
                && type != Material.COBWEB
                && type != Material.SOUL_LANTERN)
            {
                break;
            }
            y--;
        }
        return y;
    }

    /**
     * A dark oak trunk under a weathered six-band terracotta canopy with a
     * hidden crying obsidian core and ragged edges.
     */
    static void buildTree(@NotNull Random random, @NotNull SimpleBlock base) {
        boolean big = GenUtils.chance(random, 1, 5);
        int trunk = big ? GenUtils.randInt(random, 7, 9) : GenUtils.randInt(random, 4, 6);
        double radius = big ? 5.4 : 3.6;
        int layers = big ? CANOPY.length * 2 : CANOPY.length;

        for (int i = 0; i < trunk + layers / 2; i++) {
            base.getUp(i).lsetType(Material.STRIPPED_DARK_OAK_LOG);
        }
        // Dim eerie glow inside the canopy
        base.getUp(trunk + layers / 2).lsetType(Material.CRYING_OBSIDIAN);

        for (int layer = 0; layer < layers; layer++) {
            // -1 at the top of the canopy, 1 at the bottom
            double u = (layer + 0.5) * 2 / layers - 1;
            double r = radius * Math.sqrt(1 - 0.85 * u * u);
            int reach = (int) r;
            Material colour = CANOPY[layer * CANOPY.length / layers];
            int y = trunk + layers - 1 - layer;
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    double distSq = x * x + z * z;
                    if (distSq > r * r) {
                        continue;
                    }
                    // Ragged decay along the outer rim
                    if (distSq > (r - 0.8) * (r - 0.8) && GenUtils.chance(random, 1, 6)) {
                        continue;
                    }
                    SimpleBlock block = base.getRelative(x, y, z);
                    block.lsetType(colour);
                    if (layer == layers - 1 && distSq > (r - 1.2) * (r - 1.2) && GenUtils.chance(random, 1, 10)) {
                        block.getDown().lsetType(Material.COBWEB);
                    }
                }
            }
        }
    }

    /**
     * A cracked six-band arch across the chunk, anchored by dark storm clouds.
     * Stays within one chunk of this one.
     */
    private void buildArch(@NotNull TerraformWorld tw,
                           @NotNull Random random,
                           @NotNull PopulatorDataAbstract data)
    {
        int radius = GenUtils.randInt(random, 9, 12);
        boolean alongX = random.nextBoolean();
        int cX = data.getChunkX() * 16 + 8;
        int cZ = data.getChunkZ() * 16 + 8;
        int foot = radius - 2;
        int[] ground = new int[2];
        for (int i = 0; i < 2; i++) {
            int offset = i == 0 ? -foot : foot;
            int x = cX + (alongX ? offset : 0);
            int z = cZ + (alongX ? 0 : offset);
            ground[i] = getGround(data, x, z);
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
                    // Occasional missing or corrupted blocks give a weathered look
                    if (height > 2 && GenUtils.chance(random, 1, 20)) {
                        continue;
                    }
                    Material type = ARCH[band];
                    if (GenUtils.chance(random, 1, 14)) {
                        type = random.nextBoolean() ? Material.CRYING_OBSIDIAN : Material.BLACKSTONE;
                    }
                    SimpleBlock block = new SimpleBlock(data,
                            cX + (alongX ? along : depth),
                            baseY + height,
                            cZ + (alongX ? depth : along));
                    setArch(block, type);
                    if (height == 0) {
                        for (int down = 1; down <= 6 && !block.getRelative(0, -down, 0).isSolid(); down++) {
                            setArch(block.getRelative(0, -down, 0), type);
                        }
                    }
                }
            }
        }

        for (int i = 0; i < 2; i++) {
            int offset = i == 0 ? -foot : foot;
            buildStormCloud(random,
                    new SimpleBlock(data, cX + (alongX ? offset : 0), ground[i] + 1, cZ + (alongX ? 0 : offset)));
        }
    }

    // Arches win over canopies, whichever was placed first
    private void setArch(@NotNull SimpleBlock block, @NotNull Material type) {
        Material existing = block.getType();
        if (!block.isSolid() || existing.name().endsWith("_TERRACOTTA")) {
            block.setType(type);
        }
    }

    private void buildStormCloud(@NotNull Random random, @NotNull SimpleBlock centre) {
        for (int x = -3; x <= 3; x++) {
            for (int y = 0; y <= 2; y++) {
                for (int z = -3; z <= 3; z++) {
                    double d = (x * x + z * z) / 9.0 + y * y / 4.0;
                    if (d < 0.7 || (d <= 1.1 && random.nextBoolean())) {
                        Material cloud = GenUtils.chance(random, 2, 3) ? Material.BLACK_WOOL : Material.GRAY_WOOL;
                        centre.getRelative(x, y, z).lsetType(cloud);
                    }
                }
            }
        }
        centre.getUp(3).lsetType(Material.SOUL_LANTERN);
    }
}
