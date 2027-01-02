package org.terraform.biome.cavepopulators.noisecluster;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.MultipleFacing;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataICABiomeWriterAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.small_items.PlantBuilder;
import org.terraform.structure.chinacity.CaveCityVariant;
import org.terraform.structure.chinacity.ChinaCaveCity;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;
import org.terraform.utils.blockdata.DirectionalBuilder;
import org.terraform.utils.version.V_1_19;
import org.terraform.utils.version.V_26_2;

import java.util.Random;

/**
 * Applies the 3D cave biome and decorates the vaulted dome ceiling, upper walls,
 * and outer cavern rim of an underground Chinese cave city.
 */
public class ChinaCaveCityPopulator extends AbstractNoiseClusterPopulator {

    @Override
    public boolean canSpawnCluster(TerraformWorld tw, int x, int y, int z) {
        return ChinaCaveCity.isInCavern(tw, x, y, z);
    }

    @Override
    public void applyBiome(@NotNull PopulatorDataICABiomeWriterAbstract data, int x, int floorY, int ceilY, int z) {
        ChinaCaveCity.CaveSite cave = ChinaCaveCity.caveSiteNear(data.getTerraformWorld(), x, z, 0);
        if (cave != null) {
            cave.variant.applyBiome(data, x, floorY, ceilY, z);
        }
    }

    @Override
    public void populate(@NotNull TerraformWorld tw,
                         @NotNull Random random,
                         @NotNull SimpleBlock ceil,
                         @NotNull SimpleBlock floor)
    {
        ChinaCaveCity.CaveSite cave = ChinaCaveCity.caveSiteNear(tw, ceil.getX(), ceil.getZ(), 0);
        if (cave == null) {
            return;
        }
        int caveHeight = ceil.getY() - floor.getY();
        if (caveHeight < 4) {
            return;
        }

        // Solid rock immediately above the open ceiling air block
        SimpleBlock roof = ceil.getUp();
        clearAdjacentLava(roof);

        boolean outsideCity = cave.district(ceil.getX() - cave.x, ceil.getZ() - cave.z) == null;
        CaveCityVariant variant = cave.variant;

        decorateCeiling(random, variant, roof, ceil, caveHeight);
        decorateUpperWalls(tw, cave, random, variant, ceil, floor, outsideCity);
        if (outsideCity && !BlockUtils.isWet(floor.getUp())) {
            decorateOuterFloor(random, variant, floor, caveHeight);
        }
    }

    private static void clearAdjacentLava(@NotNull SimpleBlock roof) {
        for (BlockFace face : BlockUtils.sixBlockFaces) {
            SimpleBlock rel = roof.getRelative(face);
            if (rel.getType() == Material.LAVA) {
                rel.setType(Material.DEEPSLATE);
            }
        }
    }

    private static void decorateCeiling(@NotNull Random random,
                                        @NotNull CaveCityVariant variant,
                                        @NotNull SimpleBlock roof,
                                        @NotNull SimpleBlock ceil,
                                        int caveHeight)
    {
        boolean stoneRoof = BlockUtils.isStoneLike(roof.getType());
        switch (variant) {
            case CLASSIC -> {
                if (stoneRoof && GenUtils.chance(random, 1, 5)) {
                    roof.setType(random.nextBoolean() ? Material.DEEPSLATE : Material.TUFF);
                }
            }
            case LUSH -> {
                if (stoneRoof) {
                    if (GenUtils.chance(random, 1, 8)) {
                        roof.setType(Material.ROOTED_DIRT);
                        if (ceil.isAir() && random.nextBoolean()) {
                            PlantBuilder.HANGING_ROOTS.build(ceil);
                        }
                    }
                    else {
                        roof.setType(Material.MOSS_BLOCK);
                        if (ceil.isAir() && GenUtils.chance(random, 1, 18)) {
                            PlantBuilder.SPORE_BLOSSOM.build(ceil);
                        }
                    }
                }
                if (ceil.isAir() && GenUtils.chance(random, 1, 7)) {
                    int h = Math.max(1, Math.min(5, caveHeight / 5));
                    BlockUtils.downLCaveVines(h, ceil);
                }
            }
            case DRIPSTONE -> {
                if (stoneRoof) {
                    roof.setType(GenUtils.chance(random, 1, 6) ? Material.CALCITE : Material.DRIPSTONE_BLOCK);
                }
                if (ceil.isAir() && GenUtils.chance(random, 1, 6)) {
                    int h = Math.max(1, Math.min(4, caveHeight / 6));
                    BlockUtils.downLPointedDripstone(GenUtils.randInt(1, h), ceil);
                }
            }
            case DEEP_DARK -> {
                if (stoneRoof && V_1_19.SCULK != null) {
                    if (GenUtils.chance(random, 2, 3)) {
                        roof.setType(V_1_19.SCULK);
                    }
                    else {
                        roof.setType(Material.DEEPSLATE);
                        if (ceil.isAir() && V_1_19.SCULK_VEIN != null) {
                            MultipleFacing vein = (MultipleFacing) Bukkit.createBlockData(V_1_19.SCULK_VEIN);
                            vein.setFace(BlockFace.UP, true);
                            ceil.setBlockData(vein);
                        }
                    }
                }
            }
            case BLUESHROOM -> {
                if (stoneRoof) {
                    if (GenUtils.chance(random, 1, 12)) {
                        roof.setType(Material.SHROOMLIGHT);
                    }
                    else if (GenUtils.chance(random, 1, 3)) {
                        roof.setType(Material.WARPED_WART_BLOCK);
                    }
                }
                if (ceil.isAir() && GenUtils.chance(random, 1, 10)) {
                    int h = Math.max(1, Math.min(4, caveHeight / 6));
                    BlockUtils.downLCaveVines(h, ceil);
                }
            }
            case CRYSTALLINE -> {
                if (stoneRoof && !BlockUtils.isOre(roof.getType())) {
                    roof.setType(GenUtils.chance(random, 1, 4) ? Material.CALCITE : Material.AMETHYST_BLOCK);
                    if (ceil.isAir() && GenUtils.chance(random, 1, 6)) {
                        new DirectionalBuilder(Material.AMETHYST_CLUSTER).setFacing(BlockFace.DOWN).apply(ceil);
                    }
                }
            }
            case SULFUR -> {
                if (stoneRoof) {
                    int r = random.nextInt(5);
                    roof.setType(r < 2 ? V_26_2.SULFUR : r == 2 ? Material.GRANITE : r == 3 ? V_26_2.CINNABAR : Material.TUFF);
                    if (r < 2 && ceil.isAir() && GenUtils.chance(random, 1, 7)) {
                        int h = Math.max(1, Math.min(4, caveHeight / 6));
                        V_26_2.downLPointedSulfurSpike(GenUtils.randInt(1, h), ceil);
                    }
                }
            }
        }
    }

    private static void decorateUpperWalls(@NotNull TerraformWorld tw,
                                           ChinaCaveCity.@NotNull CaveSite cave,
                                           @NotNull Random random,
                                           @NotNull CaveCityVariant variant,
                                           @NotNull SimpleBlock ceil,
                                           @NotNull SimpleBlock floor,
                                           boolean outsideCity)
    {
        int startY = outsideCity ? floor.getY() + 1 : Math.min(ceil.getY(), floor.getY() + 10);
        SimpleBlock target = floor.getAtY(startY);
        while (target.getY() <= ceil.getY()) {
            boolean open = BlockUtils.isAir(target.getType());
            MultipleFacing cover = null;
            for (BlockFace face : BlockUtils.directBlockFaces) {
                SimpleBlock rel = target.getRelative(face);
                if (!BlockUtils.isStoneLike(rel.getType())
                    || cave.isInCavern(tw, rel.getX(), rel.getY(), rel.getZ()))
                {
                    continue;
                }
                switch (variant) {
                    case CLASSIC -> {
                        if (open && TConfig.arePlantsEnabled() && GenUtils.chance(random, 1, 14)) {
                            cover = addFace(cover, Material.GLOW_LICHEN, face);
                        }
                    }
                    case LUSH -> {
                        rel.setType(Material.MOSS_BLOCK);
                        if (open && TConfig.arePlantsEnabled() && GenUtils.chance(random, 1, 5)) {
                            cover = addFace(cover, Material.GLOW_LICHEN, face);
                        }
                    }
                    case DRIPSTONE -> {
                        rel.setType(GenUtils.chance(random, 1, 5) ? Material.CALCITE : Material.DRIPSTONE_BLOCK);
                    }
                    case DEEP_DARK -> {
                        if (V_1_19.SCULK != null) {
                            rel.setType(GenUtils.chance(random, 2, 3) ? V_1_19.SCULK : Material.DEEPSLATE);
                            if (open && V_1_19.SCULK_VEIN != null && GenUtils.chance(random, 1, 4)) {
                                cover = addFace(cover, V_1_19.SCULK_VEIN, face);
                            }
                        }
                    }
                    case BLUESHROOM -> {
                        if (GenUtils.chance(random, 1, 30)) {
                            rel.setType(Material.SHROOMLIGHT);
                        }
                        else if (GenUtils.chance(random, 1, 4)) {
                            rel.setType(Material.WARPED_WART_BLOCK);
                        }
                        else if (open && TConfig.arePlantsEnabled() && GenUtils.chance(random, 1, 5)) {
                            cover = addFace(cover, Material.GLOW_LICHEN, face);
                        }
                    }
                    case CRYSTALLINE -> {
                        if (!BlockUtils.isOre(rel.getType())) {
                            rel.setType(GenUtils.chance(random, 1, 4) ? Material.CALCITE : Material.AMETHYST_BLOCK);
                            if (open && TConfig.arePlantsEnabled() && GenUtils.chance(random, 1, 4)) {
                                cover = addFace(cover, Material.GLOW_LICHEN, face);
                            }
                        }
                    }
                    case SULFUR -> {
                        int r = random.nextInt(4);
                        rel.setType(r == 0 ? V_26_2.SULFUR : r == 1 ? V_26_2.CINNABAR : r == 2 ? Material.GRANITE : Material.TUFF);
                    }
                }
            }
            if (cover != null) {
                target.setBlockData(cover);
            }
            target = target.getUp();
        }
    }

    private static @NotNull MultipleFacing addFace(MultipleFacing existing,
                                                   @NotNull Material mat,
                                                   @NotNull BlockFace face)
    {
        MultipleFacing data = existing != null && existing.getMaterial() == mat
                              ? existing
                              : (MultipleFacing) Bukkit.createBlockData(mat);
        data.setFace(face, true);
        return data;
    }

    private static void decorateOuterFloor(@NotNull Random random,
                                           @NotNull CaveCityVariant variant,
                                           @NotNull SimpleBlock floor,
                                           int caveHeight)
    {
        if (!floor.isSolid() || !floor.getUp().isAir()) {
            return;
        }
        switch (variant) {
            case CLASSIC -> {
                if (GenUtils.chance(random, 1, 4)) {
                    floor.setType(random.nextBoolean() ? Material.DEEPSLATE : Material.TUFF);
                }
            }
            case LUSH -> {
                floor.setType(Material.MOSS_BLOCK);
                if (GenUtils.chance(random, 1, 14)) {
                    (random.nextBoolean() ? PlantBuilder.AZALEA : PlantBuilder.FLOWERING_AZALEA).build(floor.getUp());
                }
                else if (GenUtils.chance(random, 1, 7)) {
                    PlantBuilder.MOSS_CARPET.build(floor.getUp());
                }
            }
            case DRIPSTONE -> {
                floor.setType(GenUtils.chance(random, 1, 5) ? Material.CALCITE : Material.DRIPSTONE_BLOCK);
                if (GenUtils.chance(random, 1, 7)) {
                    int h = Math.max(1, Math.min(3, caveHeight / 6));
                    BlockUtils.upLPointedDripstone(GenUtils.randInt(1, h), floor.getUp());
                }
            }
            case DEEP_DARK -> {
                // Never place sculk shriekers
                if (V_1_19.SCULK != null) {
                    floor.setType(V_1_19.SCULK);
                    if (V_1_19.SCULK_CATALYST != null && GenUtils.chance(random, 1, 28)) {
                        floor.getUp().setType(V_1_19.SCULK_CATALYST);
                    }
                    else if (V_1_19.SCULK_SENSOR != null && GenUtils.chance(random, 1, 24)) {
                        floor.getUp().setType(V_1_19.SCULK_SENSOR);
                    }
                }
            }
            case BLUESHROOM -> {
                floor.setType(Material.GRASS_BLOCK);
                if (GenUtils.chance(random, 1, 12)) {
                    floor.getUp().setType(random.nextBoolean() ? Material.WARPED_FUNGUS : Material.WARPED_ROOTS);
                }
            }
            case CRYSTALLINE -> {
                floor.setType(GenUtils.chance(random, 1, 4) ? Material.CALCITE : Material.AMETHYST_BLOCK);
                if (GenUtils.chance(random, 1, 7)) {
                    new DirectionalBuilder(Material.AMETHYST_CLUSTER).setFacing(BlockFace.UP).apply(floor.getUp());
                }
            }
            case SULFUR -> {
                int r = random.nextInt(4);
                floor.setType(r < 2 ? V_26_2.SULFUR : r == 2 ? Material.TUFF : Material.GRANITE);
                if (r < 2 && GenUtils.chance(random, 1, 8)) {
                    int h = Math.max(1, Math.min(3, caveHeight / 6));
                    V_26_2.upLPointedSulfurSpike(GenUtils.randInt(1, h), floor.getUp());
                }
            }
        }
    }
}
