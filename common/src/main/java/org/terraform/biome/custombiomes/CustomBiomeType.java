package org.terraform.biome.custombiomes;

import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.terraform.utils.version.Version;

import java.util.Locale;

public enum CustomBiomeType {
    NONE,
    MUDDY_BOG("b8ad49", "9c8046", "b8ad49", "d9cd62", "ad8445", "ad8445"),
    CHERRY_GROVE("", "69faff", "", "87fffb", "ffa1fc", "acff96"),
    SCARLET_FOREST("", "", "", "", "fc3103", "ff7700"),
    CRYSTALLINE_CLUSTER("e54fff", "c599ff", "e54fff", "", "", ""),
    BLUESHROOM_FIELDS("2a4fd8", "1f45a8", "0d2a6e", "", "3a6ee8", "2f5fd8", true),
    BLUESHROOM_CAVES("2a4fd8", "3d6dff", "1a3a9e", "", "3f74ff", "4d7dff", true),
    ICY_FOREST("d4ecf8", "8fd3f0", "", "9cc3e8", "a8e6ff", "80b497"),
    WOKE_GROVE("ffd1f3", "ff85d0", "ff85d0", "ff8ee6", "ff5ad1", "5dff4a"),
    // Neon yellow water and leaves, grass stays the normal green
    YELLOW_RIVER("", "f5ff1f", "f5ff1f", "", "ffff00", ""),
    EMPTY_OCEAN("", "1c3f7a", "050d24", "", "", "", true),
    KARST_BAMBOO_VALLEY("d6e4e2", "3fc4a0", "1f7f68", "c4dbe2", "5fb552", "86c766"),
    EVIL_WOKE_GROVE("1f0d1c", "000000", "000000", "2b0f26", "4a1432", "3d2a38"),
    CHINA_PLAINS("d5dee6", "4f8fb0", "1c4a60", "8fbbe8", "6da83a", "8dbb45"),
    MONGOLIAN_GRASSLAND("cfe2f2", "3f86c9", "12406a", "6fb0f5", "7ea844", "97b84a"),
    LOESS_PLATEAU("e6d6ae", "9c8b58", "4d4228", "a9c4e0", "8f9a46", "b5a85a"),
    TIBETAN_PLATEAU("cde0f5", "2fc4d0", "0b5f78", "4f8fe6", "8a9a5a", "a9a565"),
    SICHUAN_BAMBOO_MOUNTAINS("c3d6cc", "3a9e86", "17564a", "a6c8d8", "3f9a3c", "63ad45"),
    ZHANGYE_DANXIA("f0d2b8", "5a93a8", "244a58", "86b6ee", "a89a48", "bfa755"),
    GOBI_DESERT("ded3bd", "6a93a0", "2c454c", "9dbfe0", "98945c", "aca06a"),
    CHINA_HEAVEN("e8edf6", "7fd0e0", "2a6a7c", "a9cdf7", "6fc58a", "8fd08a", true),
    ;

    private final @NotNull String key;
    private final String fogColor;
    private final String waterColor;
    private final String waterFogColor;
    private final String skyColor;
    private final String grassColor;
    private String foliageColor;
    //Store both for compat reasons
    private final Vector3fc fogColorVec;
    private final Vector3fc waterColorVec;
    private final Vector3fc waterFogColorVec;

    private final Vector3fc skyColorVec;
    private final Vector3fc grassColorVec;
    private final Vector3fc foliageColorVec;
    private float rainFall = 0.8f;
    private boolean isCold = false;
    // Registered on top of vanilla mushroom fields instead of forest, so
    // mob spawns (no hostiles, mooshrooms) come from there. Biome tags are
    // only copied on 1.21.3+, so older versions can still get patrols.
    private final boolean mushroomFieldsBase;

    CustomBiomeType() {
        this.key = "terraformgenerator:" + this.toString().toLowerCase(Locale.ENGLISH);
        this.fogColor = "";
        this.waterColor = "";
        this.waterFogColor = "";
        this.skyColor = "";
        this.foliageColor = "";
        this.grassColor = "";
        this.mushroomFieldsBase = false;

        this.fogColorVec = parseHexColor(fogColor);
        this.waterColorVec = parseHexColor(waterColor);
        this.waterFogColorVec = parseHexColor(waterFogColor);
        this.skyColorVec = parseHexColor(skyColor);
        this.foliageColorVec = parseHexColor(foliageColor);
        this.grassColorVec = parseHexColor(grassColor);
    }

    CustomBiomeType(String fogColor,
                    String waterColor,
                    String waterFogColor,
                    String skyColor,
                    String foliageColor,
                    String grassColor)
    {
        this(fogColor, waterColor, waterFogColor, skyColor, foliageColor, grassColor, false);
    }

    CustomBiomeType(String fogColor,
                    String waterColor,
                    String waterFogColor,
                    String skyColor,
                    String foliageColor,
                    String grassColor,
                    boolean mushroomFieldsBase)
    {
        this.key = "terraformgenerator:" + this.toString().toLowerCase(Locale.ENGLISH);
        this.fogColor = fogColor;
        this.waterColor = waterColor;
        this.waterFogColor = waterFogColor;
        this.skyColor = skyColor;
        this.foliageColor = foliageColor;
        this.grassColor = grassColor;
        this.mushroomFieldsBase = mushroomFieldsBase;

        //this.rainFall = 0.8f;
        this.isCold = false;
        // In 1.20, cherry trees no longer need the pink.
        if (Version.VERSION.isAtLeast(Version.v1_20) && this.foliageColor.equals("ffa1fc")) {
            this.foliageColor = "acff96";
        }

        this.fogColorVec = parseHexColor(fogColor);
        this.waterColorVec = parseHexColor(waterColor);
        this.waterFogColorVec = parseHexColor(waterFogColor);
        this.skyColorVec = parseHexColor(skyColor);
        this.foliageColorVec = parseHexColor(foliageColor);
        this.grassColorVec = parseHexColor(grassColor);
    }

    public @NotNull String getKey() {
        return key;
    }

    private Vector3fc parseHexColor(String col){
        try{
            float r = Integer.parseInt(col.substring(0,2), 16)/255f;
            float g = Integer.parseInt(col.substring(2,4), 16)/255f;
            float b = Integer.parseInt(col.substring(4,6), 16)/255f;
            return new Vector3f(r,g,b);
        }catch(Exception e){
            return new Vector3f(0,0,0);
        }
    }

    public Vector3fc getFogColorVec() {
        return fogColorVec;
    }

    public Vector3fc getWaterColorVec() {
        return waterColorVec;
    }

    public Vector3fc getSkyColorVec() {
        return skyColorVec;
    }

    public Vector3fc getWaterFogColorVec() {
        return waterFogColorVec;
    }
    //Grass colour override used by implementation doesn't use the vector.
    // Keep this around for now.
    public Vector3fc getGrassColorVec() {
        return grassColorVec;
    }

    public Vector3fc getFoliageColorVec() {
        return foliageColorVec;
    }
    public String getFogColor() {
        return fogColor;
    }

    public String getWaterColor() {
        return waterColor;
    }

    public String getWaterFogColor() {
        return waterFogColor;
    }

    public String getSkyColor() {
        return skyColor;
    }

    public String getFoliageColor() {
        return foliageColor;
    }

    public String getGrassColor() {
        return grassColor;
    }

    public float getRainFall() {
        return rainFall;
    }

    public boolean isCold() {
        return isCold;
    }

    /**
     * @return true if this biome should take its mob spawns from mushroom
     * fields, which have no hostile mobs
     */
    public boolean isMushroomFieldsBase() {
        return mushroomFieldsBase;
    }
}