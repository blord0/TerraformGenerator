package org.terraform.structure.village.plains;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.*;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;
import org.terraform.small_items.PlantBuilder;
import org.terraform.structure.village.VillagePopulator;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;
import org.terraform.utils.StoneUtils;
import org.terraform.utils.StoneUtils.StoneType;
import org.terraform.utils.WoodUtils;
import org.terraform.utils.WoodUtils.WoodType;

import java.util.Locale;
import java.util.Random;

public class PlainsVillagePopulator extends VillagePopulator {
    public @NotNull Material woodSlab = Material.OAK_SLAB;
    public @NotNull Material woodPlank = Material.OAK_PLANKS;
    public @NotNull Material woodLog = Material.OAK_LOG;
    public @NotNull Material woodStrippedLog = Material.STRIPPED_OAK_LOG;
    public @NotNull Material woodFence = Material.OAK_FENCE;
    public @NotNull Material woodButton = Material.OAK_BUTTON;
    public @NotNull Material woodTrapdoor = Material.OAK_TRAPDOOR;
    public @NotNull Material woodDoor = Material.OAK_DOOR;
    public @NotNull Material woodStairs = Material.OAK_STAIRS;
    public @NotNull Material woodLeaves = Material.OAK_LEAVES;
    public @NotNull Material woodPressurePlate = Material.OAK_PRESSURE_PLATE;
    public @NotNull String wood = "oak_";
    public @NotNull Material stoneBrick = Material.STONE_BRICKS;
    public @NotNull Material mossyStoneBrick = Material.MOSSY_STONE_BRICKS;
    public @NotNull Material crackedStoneBrick = Material.CRACKED_STONE_BRICKS;
    public @NotNull Material chiseledStoneBrick = Material.CHISELED_STONE_BRICKS;
    public @NotNull Material stoneBrickStairs = Material.STONE_BRICK_STAIRS;
    public @NotNull Material mossyStoneBrickStairs = Material.MOSSY_STONE_BRICK_STAIRS;
    public @NotNull Material stoneBrickSlab = Material.STONE_BRICK_SLAB;
    public @NotNull Material mossyStoneBrickSlab = Material.MOSSY_STONE_BRICK_SLAB;
    public @NotNull Material stoneBrickWall = Material.STONE_BRICK_WALL;
    public @NotNull Material mossyStoneBrickWall = Material.MOSSY_STONE_BRICK_WALL;
    public @NotNull Material cobblestone = Material.COBBLESTONE;
    public @NotNull Material mossyCobblestone = Material.MOSSY_COBBLESTONE;
    public @NotNull Material cobblestoneStairs = Material.COBBLESTONE_STAIRS;
    public @NotNull Material mossyCobblestoneStairs = Material.MOSSY_COBBLESTONE_STAIRS;
    public @NotNull Material cobblestoneSlab = Material.COBBLESTONE_SLAB;
    public @NotNull Material mossyCobblestoneSlab = Material.MOSSY_COBBLESTONE_SLAB;
    public @NotNull Material cobblestoneWall = Material.COBBLESTONE_WALL;
    public @NotNull Material mossyCobblestoneWall = Material.MOSSY_COBBLESTONE_WALL;
    public @NotNull Material terracottaAccent = Material.WHITE_TERRACOTTA;
    public int VILLAGE_SIZE = TConfig.c.STRUCTURES_VILLAGE_SIZE;

    @Override
    public void populate(@NotNull TerraformWorld tw, @NotNull PopulatorDataAbstract data) {
        MegaChunk mc = new MegaChunk(data.getChunkX(), data.getChunkZ());
        CoordPair coords = mc.getCenterBiomeSectionBlockCoords(); // getCoordsFromMegaChunk(tw, mc);
        int x = coords.x();// data.getChunkX()*16 + random.nextInt(16);
        int z = coords.z();// data.getChunkZ()*16 + random.nextInt(16);
        // Height set to 50 as plains village will settle its own height.
        spawnPlainsVillage(tw, this.getHashedRandom(tw, data.getChunkX(), data.getChunkZ()), data, x, 50, z);
    }

    /**
     *
     */
    private void ensureFarmHouseEntrance(@NotNull Random rand,
                                         @NotNull DirectionalCubeRoom room,
                                         @NotNull PopulatorDataAbstract data)
    {
        int frontSpaceGuarantee = 11;
        Wall w = new Wall(
                new SimpleBlock(data, room.getX(), room.getY(), room.getZ()).getGround(),
                room.getDirection()
        ).getUp(4);


        int elevation = GenUtils.randInt(rand, 2, 4);
        int max = 30;
        while (max > 0 && !isFrontSpaceClear(w, frontSpaceGuarantee)) {
            switch (rand.nextInt(2 + 1)) {
                case 0 -> // Move the house forward
                        w = w.getFront().getGround().getRelative(0, elevation, 0);
                case 1 -> // Turn the house
                        w = new Wall(w.get(), BlockUtils.getTurnBlockFace(rand, w.getDirection()));
                case 2 -> elevation += 2; // elevate more
            }
            max--;
        }

        // If the block above is wet, find another area.
        Wall temp = w.getGround().getUp(elevation);
        while (BlockUtils.isWet(temp) || BlockUtils.isWet(temp.getDown())) {
            temp = temp.getUp();
            elevation++;
        }

        if (max == 0) { // Maybe it's a mountain or stuck in the middle of eroded plains
            TerraformGeneratorPlugin.logger.info("Village at " + w.get().toVector() + " may have a weird spawn.");
        }

        room.setX(w.getX());
        room.setY(w.getY());
        room.setZ(w.getZ());
        room.setDirection(w.getDirection());
        ((PlainsVillageTownhallPopulator) room.getPop()).setElevation(elevation);
    }

    private boolean isFrontSpaceClear(@NotNull Wall w, int space) {
        for (int i = 0; i < space; i++) {
            if (w.getFront(i).isSolid()) {
                return false;
            }
        }
        return true;
    }

    public void spawnPlainsVillage(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data,
                                   int x,
                                   int y,
                                   int z)
    {


        BlockFace pathStart = BlockUtils.getDirectBlockFace(random);
        TerraformGeneratorPlugin.logger.info("Spawning plains village at " + x + "," + y + "," + z);
        DirectionalCubeRoom townHall = new DirectionalCubeRoom(pathStart, 24, 24, 24, x, y, z);
        PlainsVillageTownhallPopulator townHallPop = new PlainsVillageTownhallPopulator(tw, random, false, false);
        townHall.setRoomPopulator(townHallPop);

        ensureFarmHouseEntrance(random, townHall, data);
        pathStart = townHall.getDirection();

        setPaletteForBiome(getPaletteBiome(tw, townHall.getX(), townHall.getZ()));

        // Re-get x and z because they change after ensureFarmHouseEntrance.
        // 13 because that's the width of the townhall.
        BlockFace[] startSides = BlockUtils.getAdjacentFaces(pathStart);
        PlainsPathRecursiveSpawner spawner = new PlainsPathRecursiveSpawner(new SimpleBlock(
                data,
                townHall.getX() + pathStart.getModX() * 13,
                y,
                townHall.getZ() + pathStart.getModZ() * 13
        ), VILLAGE_SIZE, pathStart, startSides[0], startSides[1]);
        spawner.forceRegisterRoom(townHall);
        spawner.setVillageDensity(TConfig.c.STRUCTURES_VILLAGE_DENSITY);
        spawner.setPathPop(new PlainsVillagePathPopulator(tw, spawner.getRooms().values(), random));
        spawner.registerRoomPopulator(new PlainsVillageStandardHousePopulator(this, random, false, false));
        spawner.registerRoomPopulator(new PlainsVillageTemplePopulator(this, random, false, true));
        spawner.registerRoomPopulator(new PlainsVillageForgePopulator(this, random, false, true));
        spawner.registerRoomPopulator(new PlainsVillageCropFarmPopulator(this, random, false, false));
        spawner.registerRoomPopulator(new PlainsVillageAnimalPenPopulator(this, random, false, false));
        spawner.registerRoomPopulator(new PlainsVillageWellPopulator(this, random, false, false));
        spawner.registerRoomPopulator(new PlainsVillageFountainPopulator(this, random, false, true));
        spawner.registerRoomPopulator(new PlainsVillagePondPopulator(random, false, false));

        // Re-theme the palette to match each room's own biome right before it is built,
        // so a village spanning multiple biomes gets buildings that match the ground
        // they're actually standing on instead of being locked to the town hall's biome.
        spawner.setPreRoomPopulateHook(room -> setPaletteForBiome(getPaletteBiome(tw, room.getX(), room.getZ())));

        spawner.generate(random);
        spawner.build(random);
    }

    /**
     * The biome that village materials at this location are picked for. Dappled
     * forests have no river biome of their own, so their rivers count as dappled
     * forest here to keep the wood consistent.
     */
    public static @NotNull BiomeBank getPaletteBiome(@NotNull TerraformWorld tw, int x, int z) {
        BiomeBank biome = tw.getBiomeBank(x, z);
        if (biome == BiomeBank.RIVER
            && BiomeBank.calculateHeightIndependentBiome(tw, x, z) == BiomeBank.DAPPLED_FOREST)
        {
            return BiomeBank.DAPPLED_FOREST;
        }
        return biome;
    }

    private static boolean isDappledForest(@NotNull BiomeBank biome) {
        return biome == BiomeBank.DAPPLED_FOREST || biome == BiomeBank.DAPPLEDFOREST_BEACH;
    }

    /**
     * Slab for paths over water. Oak everywhere except in dappled forests.
     */
    static @NotNull Material getPathSlab(@NotNull TerraformWorld tw, int x, int z) {
        BiomeBank biome = getPaletteBiome(tw, x, z);
        return isDappledForest(biome) ? WoodUtils.getWoodForBiome(biome, WoodType.SLAB) : Material.OAK_SLAB;
    }

    /**
     * Leaves beside paths and ponds. Oak everywhere except in dappled forests.
     */
    static void placeDecorativeLeaves(@NotNull SimpleBlock target) {
        BiomeBank biome = getPaletteBiome(target.getPopData().getTerraformWorld(), target.getX(), target.getZ());
        boolean replaceable = !target.isSolid();
        // Always place the oak leaves first, so that every biome uses up the same
        // amount of randomness. The rest of the village depends on it.
        PlantBuilder.OAK_LEAVES.build(target);
        if (replaceable && TConfig.arePlantsEnabled()) {
            // Persistent, so these don't decay.
            target.setType(isDappledForest(biome)
                           ? WoodUtils.getWoodForBiome(biome, WoodType.LEAVES)
                           : Material.OAK_LEAVES);
        }
    }

    public void setPaletteForBiome(@NotNull BiomeBank biome) {
        woodSlab = WoodUtils.getWoodForBiome(biome, WoodType.SLAB);
        woodPlank = WoodUtils.getWoodForBiome(biome, WoodType.PLANKS);
        woodLog = WoodUtils.getWoodForBiome(biome, WoodType.LOG);
        woodStairs = WoodUtils.getWoodForBiome(biome, WoodType.STAIRS);
        woodFence = WoodUtils.getWoodForBiome(biome, WoodType.FENCE);
        woodStrippedLog = WoodUtils.getWoodForBiome(biome, WoodType.STRIPPED_LOG);
        woodButton = WoodUtils.getWoodForBiome(biome, WoodType.BUTTON);
        woodTrapdoor = WoodUtils.getWoodForBiome(biome, WoodType.TRAPDOOR);
        woodPressurePlate = WoodUtils.getWoodForBiome(biome, WoodType.PRESSURE_PLATE);
        woodDoor = WoodUtils.getWoodForBiome(biome, WoodType.DOOR);
        woodLeaves = WoodUtils.getWoodForBiome(biome, WoodType.LEAVES);
        wood = woodPlank.toString().toLowerCase(Locale.ENGLISH).replace("planks", "");

        stoneBrick = StoneUtils.getStoneForBiome(biome, StoneType.BRICK);
        mossyStoneBrick = StoneUtils.getStoneForBiome(biome, StoneType.MOSSY_BRICK);
        crackedStoneBrick = StoneUtils.getStoneForBiome(biome, StoneType.CRACKED_BRICK);
        chiseledStoneBrick = StoneUtils.getStoneForBiome(biome, StoneType.CHISELED_BRICK);
        stoneBrickStairs = StoneUtils.getStoneForBiome(biome, StoneType.BRICK_STAIRS);
        mossyStoneBrickStairs = StoneUtils.getStoneForBiome(biome, StoneType.MOSSY_BRICK_STAIRS);
        stoneBrickSlab = StoneUtils.getStoneForBiome(biome, StoneType.BRICK_SLAB);
        mossyStoneBrickSlab = StoneUtils.getStoneForBiome(biome, StoneType.MOSSY_BRICK_SLAB);
        stoneBrickWall = StoneUtils.getStoneForBiome(biome, StoneType.BRICK_WALL);
        mossyStoneBrickWall = StoneUtils.getStoneForBiome(biome, StoneType.MOSSY_BRICK_WALL);
        cobblestone = StoneUtils.getStoneForBiome(biome, StoneType.COBBLE);
        mossyCobblestone = StoneUtils.getStoneForBiome(biome, StoneType.MOSSY_COBBLE);
        cobblestoneStairs = StoneUtils.getStoneForBiome(biome, StoneType.COBBLE_STAIRS);
        mossyCobblestoneStairs = StoneUtils.getStoneForBiome(biome, StoneType.MOSSY_COBBLE_STAIRS);
        cobblestoneSlab = StoneUtils.getStoneForBiome(biome, StoneType.COBBLE_SLAB);
        mossyCobblestoneSlab = StoneUtils.getStoneForBiome(biome, StoneType.MOSSY_COBBLE_SLAB);
        cobblestoneWall = StoneUtils.getStoneForBiome(biome, StoneType.COBBLE_WALL);
        mossyCobblestoneWall = StoneUtils.getStoneForBiome(biome, StoneType.MOSSY_COBBLE_WALL);
        terracottaAccent = StoneUtils.getStoneForBiome(biome, StoneType.ACCENT);
    }

}
