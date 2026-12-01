package org.terraform.biome.cavepopulators.noisecluster;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Biome;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.CaveVinesPlant;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.populatordata.PopulatorDataICABiomeWriterAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;
import org.terraform.small_items.PlantBuilder;
import org.terraform.tree.FractalTypes;
import org.terraform.tree.MushroomBuilder;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;
import org.terraform.utils.blockdata.MultipleFacingBuilder;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.noise.NoiseCacheHandler;
import org.terraform.utils.noise.NoiseCacheHandler.NoiseCacheEntry;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Blueshroom Caves: some lush caves are replaced by tall caverns of blue
 * grass and giant glowing warped mushrooms, lit well enough that hostile
 * mobs can't spawn. See {@link BlueshroomSelector} for which lush caves
 * are picked, and {@link org.terraform.cave.BlueshroomCave} for how they
 * are made taller.
 */
public class BlueshroomNoiseClusterPopulator extends AbstractNoiseClusterPopulator {

    /**
     * Columns lower than this are left as lush caves: smaller caves that
     * only clip a picked region, and the odd low spot where the cavern was
     * cut off by its height limits. The cavern itself is stretched tall
     * enough that its edges stay above this, so it blends into the caves
     * around it through a lush rim.
     */
    public static final int MIN_CAVE_HEIGHT = 8;

    private static final FractalTypes.Mushroom[] GIANT_MUSHROOMS = {
            FractalTypes.Mushroom.GIANT_BROWN_MUSHROOM,
            FractalTypes.Mushroom.GIANT_BROWN_FUNNEL_MUSHROOM,
            FractalTypes.Mushroom.GIANT_RED_MUSHROOM
    };
    private static final FractalTypes.Mushroom[] MEDIUM_MUSHROOMS = {
            FractalTypes.Mushroom.MEDIUM_BROWN_MUSHROOM,
            FractalTypes.Mushroom.MEDIUM_BROWN_FUNNEL_MUSHROOM,
            FractalTypes.Mushroom.MEDIUM_RED_MUSHROOM
    };
    private static final FractalTypes.Mushroom[] SMALL_MUSHROOMS = {
            FractalTypes.Mushroom.SMALL_BROWN_MUSHROOM,
            FractalTypes.Mushroom.SMALL_RED_MUSHROOM,
            FractalTypes.Mushroom.SMALL_POINTY_RED_MUSHROOM
    };

    @Override
    public boolean canSpawnCluster(TerraformWorld tw, int x, int y, int z) {
        return BlueshroomSelector.isBlueshroom(tw, x, y, z);
    }

    @Override
    public void populate(@NotNull TerraformWorld tw,
                         @NotNull Random random,
                         @NotNull SimpleBlock ceil,
                         @NotNull SimpleBlock floor)
    {
        oneUnit(tw, random, ceil, floor, false);
    }

    /**
     * Decorates one column of a blueshroom cave.
     *
     * @param ceil           the highest non-solid block of the cave. Large
     *                       caves pass the solid ceiling block instead.
     * @param floor          the solid block under the cave
     * @param isForLargeCave large caves have their own floors, water and walls,
     *                       so this only does the ceiling and the biome, and
     *                       {@link #decorateLargeCaveFloor} does the floors
     */
    public static void oneUnit(@NotNull TerraformWorld tw,
                               @NotNull Random random,
                               @NotNull SimpleBlock ceil,
                               @NotNull SimpleBlock floor,
                               boolean isForLargeCave)
    {
        if (isForLargeCave) {
            ceil = ceil.getDown();
        }
        int caveHeight = ceil.getY() - floor.getY();

        if (!isForLargeCave && caveHeight < MIN_CAVE_HEIGHT) {
            LushNoiseClusterPopulator.oneUnit(tw, random, ceil, floor, false);
            return;
        }

        FastNoise patches = getPatchNoise(tw);

        // =========================
        // Upper decorations
        // =========================

        if (!BlockUtils.isWet(ceil.getDown())) {
            // Don't touch slabbed floors or stalagmites
            if (Tag.SLABS.isTagged(floor.getType()) || Tag.WALLS.isTagged(floor.getType())) {
                return;
            }
            decorateCeiling(random, patches, ceil, caveHeight);
        }

        if (isForLargeCave) {
            applyBiome(ceil, floor);
            return;
        }

        // =========================
        // Lower decorations
        // =========================

        // Same water checks as lush caves
        if (floor.isAir()
            || floor.doAdjacentsMatchType(new BlockFace[] {
                BlockFace.SELF, BlockFace.EAST,
                BlockFace.NORTH, BlockFace.SOUTH,
                BlockFace.WEST, BlockFace.DOWN
        }, Material.WATER))
        {
            return;
        }

        if (BlockUtils.isWet(floor.getUp())) {
            floor.setType(Material.CLAY);
            return;
        }

        // Blue grass. The colour comes from the custom biome set below.
        floor.setType(Material.GRASS_BLOCK);
        decorateFloor(tw, random, floor, caveHeight);

        // =========================
        // Wall decorations
        // =========================
        decorateWalls(random, patches, ceil, floor);
    }

    /**
     * Decorates a dry floor of a large blueshroom cave. Large caves hand
     * over every floor, including ones without a ceiling pair, so floors
     * are done here instead of in {@link #oneUnit}.
     */
    public static void decorateLargeCaveFloor(@NotNull TerraformWorld tw,
                                              @NotNull Random random,
                                              @NotNull SimpleBlock floor)
    {
        if (!floor.isSolid()
            || !floor.getUp().isAir()
            || Tag.SLABS.isTagged(floor.getType())
            || Tag.WALLS.isTagged(floor.getType())
            || floor.doAdjacentsMatchType(BlockUtils.sixBlockFaces, Material.WATER, Material.LAVA))
        {
            return;
        }
        int caveHeight = 0;
        SimpleBlock top = floor;
        while (caveHeight < 96 && !top.getUp().isSolid()) {
            top = top.getUp();
            caveHeight++;
        }
        floor.setType(Material.GRASS_BLOCK);
        decorateFloor(tw, random, floor, caveHeight);
        applyBiome(top, floor);
    }

    private static void decorateCeiling(@NotNull Random random,
                                        @NotNull FastNoise patches,
                                        @NotNull SimpleBlock ceil,
                                        int caveHeight)
    {
        SimpleBlock roof = ceil.getUp();
        if (BlockUtils.isStoneLike(roof.getType())) {
            if (GenUtils.chance(random, 1, 9)) {
                roof.setType(Material.SHROOMLIGHT);
            }
            else if (patches.GetNoise(roof.getX(), roof.getY(), roof.getZ()) > 0) {
                roof.setType(Material.WARPED_WART_BLOCK);
            }
            for (BlockFace face : BlockUtils.sixBlockFaces) {
                if (roof.getRelative(face).getType() == Material.LAVA) {
                    roof.getRelative(face).setType(Material.AIR);
                }
            }
        }

        if (!ceil.isAir()) {
            return;
        }

        if (GenUtils.chance(random, 1, 16)) {
            // Glow berries, kept sparse so the vines don't turn the cave green
            int h = Math.max(1, Math.min(5, caveHeight / 3));
            placeGlowBerries(random, ceil, GenUtils.randInt(random, 1, h));
        }
        else if (GenUtils.chance(random, 1, 12) && caveHeight > 10) {
            // Glowing wart drips, which also make up for the light the berries gave
            int h = GenUtils.randInt(random, 1, 3);
            for (int i = 0; i < h; i++) {
                if (!ceil.getDown(i).isAir()) {
                    break;
                }
                ceil.getDown(i).setType(i == h - 1 ? Material.SHROOMLIGHT : Material.WARPED_WART_BLOCK);
            }
        }
        else if (TConfig.arePlantsEnabled() && roof.isSolid() && GenUtils.chance(random, 1, 3)) {
            new MultipleFacingBuilder(Material.GLOW_LICHEN).setFace(BlockFace.UP, true).apply(ceil);
        }
    }

    private static void decorateFloor(@NotNull TerraformWorld tw,
                                      @NotNull Random random,
                                      @NotNull SimpleBlock floor,
                                      int caveHeight)
    {
        SimpleBlock up = floor.getUp();
        if (!up.isAir()) {
            return;
        }

        // Mushrooms are wide, so only grow them away from chunk edges
        int localX = floor.getX() & 0xF;
        int localZ = floor.getZ() & 0xF;
        boolean central = localX >= 3 && localX <= 12 && localZ >= 3 && localZ <= 12;
        if (central && TConfig.areTallMushroomsEnabled()) {
            FractalTypes.Mushroom[] pool = null;
            if (caveHeight >= 28 && GenUtils.chance(random, 1, 100) && hasRoom(up, 9, 16)) {
                pool = GIANT_MUSHROOMS;
            }
            else if (caveHeight >= 14 && GenUtils.chance(random, 1, 60) && hasRoom(up, 4, 8)) {
                pool = MEDIUM_MUSHROOMS;
            }
            else if (caveHeight >= 9 && GenUtils.chance(random, 1, 60) && hasRoom(up, 2, 4)) {
                pool = SMALL_MUSHROOMS;
            }
            if (pool != null) {
                spawnWarpedMushroom(tw, random, floor, pool[random.nextInt(pool.length)], caveHeight);
                return;
            }
        }

        if (caveHeight >= 6 && GenUtils.chance(random, 1, 30)) {
            spawnMushroomLamp(random, up, caveHeight);
            return;
        }

        if (GenUtils.chance(random, 1, 45)) {
            // A glowing patch in the grass
            floor.setType(Material.SHROOMLIGHT);
            return;
        }

        if (!TConfig.arePlantsEnabled()) {
            return;
        }

        int roll = random.nextInt(100);
        if (roll < 9) {
            up.setType(Material.WARPED_FUNGUS);
        }
        else if (roll < 19) {
            up.setType(Material.WARPED_ROOTS);
        }
        else if (roll < 27) {
            up.setType(Material.NETHER_SPROUTS);
        }
        else if (roll < 31) {
            int h = GenUtils.randInt(random, 1, 3);
            // Measure first so the last vine placed is always the tip
            int len = 0;
            while (len < h && up.getUp(len).isAir() && up.getUp(len + 1).isAir()) {
                len++;
            }
            for (int i = 0; i < len; i++) {
                up.getUp(i).setType(i == len - 1 ? Material.TWISTING_VINES : Material.TWISTING_VINES_PLANT);
            }
        }
        else if (roll < 41) {
            new MultipleFacingBuilder(Material.GLOW_LICHEN).setFace(BlockFace.DOWN, true).apply(up);
        }
        else if (roll < 56) {
            PlantBuilder.GRASS.build(up);
        }
        else if (roll < 62) {
            PlantBuilder.FERN.build(up);
        }
        else if (roll < 66 && up.getUp().isAir()) {
            PlantBuilder.TALL_GRASS.build(up);
        }
    }

    /**
     * A number from 0 to 35 that only depends on the seed and the position
     */
    private static int positionRoll(long seed, int x, int y, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return (int) Math.floorMod(h, 36L);
    }

    /**
     * Whether there's open space around where a mushroom cap would go, so
     * that caps don't get buried in the cave walls
     */
    private static boolean hasRoom(@NotNull SimpleBlock base, int radius, int capHeight) {
        int diagonal = Math.round(radius * 0.7f);
        int[][] offsets = {
                {radius, 0}, {-radius, 0}, {0, radius}, {0, -radius},
                {diagonal, diagonal}, {diagonal, -diagonal}, {-diagonal, diagonal}, {-diagonal, -diagonal}
        };
        // Asks the cavern shape rather than the blocks, as blocks out there
        // may belong to a neighbouring chunk that hasn't been decorated yet
        TerraformWorld tw = base.getPopData().getTerraformWorld();
        FastNoise lush = LushNoiseClusterPopulator.getThresholdNoise(tw);
        float inside = BlueshroomSelector.getCavernThreshold() + BlueshroomSelector.CAVERN_DETAIL;
        for (int[] offset : offsets) {
            int x = base.getX() + offset[0];
            int y = base.getY() + capHeight;
            int z = base.getZ() + offset[1];
            if (BlueshroomSelector.getCavernValue(tw, lush, x, y, z) <= inside) {
                return false;
            }
        }
        return true;
    }

    /**
     * Mushrooms from MushroomBuilder, made of warped blocks with glowing
     * shroomlight spots and gills.
     */
    private static void spawnWarpedMushroom(@NotNull TerraformWorld tw,
                                            @NotNull Random random,
                                            @NotNull SimpleBlock floor,
                                            @NotNull FractalTypes.Mushroom type,
                                            int caveHeight)
    {
        boolean giant = type.toString().startsWith("GIANT");
        List<SimpleBlock> caps = new ArrayList<>();
        new MushroomBuilder(type)
                .warped()
                .setStemType(giant ? Material.WARPED_HYPHAE : Material.WARPED_STEM)
                .collectCaps(caps)
                .build(tw, floor.getPopData(), floor.getX(), floor.getY() + 1, floor.getZ());

        // Light the cap: shroomlight on the underside, and some spots on top.
        // Only touches blocks this mushroom just placed, and picks them by
        // position rather than from the shared random, so wart from other
        // chunks is never changed and chunk order can't affect the result.
        long seed = tw.getSeed();
        for (SimpleBlock b : caps) {
            if (b.getType() != Material.WARPED_WART_BLOCK) {
                continue;
            }
            int roll = positionRoll(seed, b.getX(), b.getY(), b.getZ());
            boolean airBelow = b.getDown().isAir();
            if ((airBelow && roll % 12 == 0)
                || (!airBelow && b.getUp().isAir() && roll % 18 == 0))
            {
                b.setType(Material.SHROOMLIGHT);
            }
        }
    }

    /**
     * A small hand built warped fungus: a short stem with a wart cap and
     * shroomlight hanging under it.
     */
    private static void spawnMushroomLamp(@NotNull Random random, @NotNull SimpleBlock base, int caveHeight) {
        int h = GenUtils.randInt(random, 1, Math.min(4, caveHeight - 3));
        for (int i = 0; i < h; i++) {
            if (!base.getUp(i).isAir()) {
                return;
            }
        }
        SimpleBlock top = base.getUp(h);
        if (!top.isAir() || !top.getUp().isAir()) {
            return;
        }
        for (int i = 0; i < h; i++) {
            base.getUp(i).setType(Material.WARPED_STEM);
        }
        top.setType(Material.WARPED_WART_BLOCK);
        boolean lit = false;
        for (BlockFace face : BlockUtils.directBlockFaces) {
            SimpleBlock side = top.getRelative(face);
            if (!side.isAir()) {
                continue;
            }
            side.setType(Material.WARPED_WART_BLOCK);
            SimpleBlock under = side.getDown();
            if (under.isAir() && (!lit || random.nextBoolean())) {
                under.setType(Material.SHROOMLIGHT);
                lit = true;
            }
        }
        if (!lit) {
            top.setType(Material.SHROOMLIGHT);
        }
    }

    private static void decorateWalls(@NotNull Random random,
                                      @NotNull FastNoise patches,
                                      @NotNull SimpleBlock ceil,
                                      @NotNull SimpleBlock floor)
    {
        SimpleBlock target = floor.getUp();
        while (target.getY() < ceil.getY()) {
            boolean open = BlockUtils.isAir(target.getType());
            for (BlockFace face : BlockUtils.directBlockFaces) {
                SimpleBlock rel = target.getRelative(face);
                if (!BlockUtils.isStoneLike(rel.getType())) {
                    continue;
                }

                if (rel.getUp().isAir()) {
                    // Ledges get blue grass, as their top can be seen
                    rel.setType(Material.GRASS_BLOCK);
                }
                else if (GenUtils.chance(random, 1, 40)) {
                    rel.setType(Material.SHROOMLIGHT);
                }
                else if (patches.GetNoise(rel.getX(), rel.getY(), rel.getZ()) > 0.3f) {
                    rel.setType(Material.WARPED_WART_BLOCK);
                }
                else if (open && TConfig.arePlantsEnabled() && GenUtils.chance(random, 1, 3)) {
                    new MultipleFacingBuilder(Material.GLOW_LICHEN).setFace(face, true).apply(target);
                }
            }
            target = target.getUp();
        }
    }

    private static void placeGlowBerries(@NotNull Random random, @NotNull SimpleBlock top, int length) {
        if (!TConfig.arePlantsEnabled()) {
            return;
        }
        int realLength = 0;
        while (realLength < length && top.getDown(realLength).isAir() && top.getDown(realLength + 1).isAir()) {
            realLength++;
        }
        for (int i = 0; i < realLength; i++) {
            CaveVinesPlant vines = (CaveVinesPlant) Bukkit.createBlockData(i == realLength - 1
                                                                           ? Material.CAVE_VINES
                                                                           : Material.CAVE_VINES_PLANT);
            vines.setBerries(random.nextInt(3) != 0);
            top.getDown(i).setBlockData(vines);
        }
    }

    @Override
    public void applyBiome(@NotNull PopulatorDataICABiomeWriterAbstract data, int x, int floorY, int ceilY, int z) {
        if (ceilY - floorY < MIN_CAVE_HEIGHT) {
            for (int y = floorY; y < ceilY; y++) {
                data.setBiome(x, y, z, Biome.LUSH_CAVES);
            }
            return;
        }
        for (int y = floorY; y <= ceilY; y++) {
            data.setBiome(x, y, z, CustomBiomeType.BLUESHROOM_CAVES, Biome.MUSHROOM_FIELDS);
        }
    }

    /**
     * Sets the blueshroom biome from the floor to the ceiling of this column
     */
    public static void applyBiome(@NotNull SimpleBlock ceil, @NotNull SimpleBlock floor) {
        if (TerraformGeneratorPlugin.injector.getICAData(ceil.getPopData()) instanceof PopulatorDataICABiomeWriterAbstract data) {
            for (int y = floor.getY(); y <= ceil.getY(); y++) {
                data.setBiome(floor.getX(), y, floor.getZ(), CustomBiomeType.BLUESHROOM_CAVES, Biome.MUSHROOM_FIELDS);
            }
        }
    }

    private static @NotNull FastNoise getPatchNoise(@NotNull TerraformWorld tw) {
        return NoiseCacheHandler.getNoise(tw, NoiseCacheEntry.BIOME_CAVE_BLUESHROOM_PATCHNOISE, world -> {
            FastNoise n = new FastNoise((int) (world.getSeed() ^ 0x1D6A7E35L));
            n.SetNoiseType(FastNoise.NoiseType.Simplex);
            n.SetFrequency(0.09f);
            return n;
        });
    }
}
