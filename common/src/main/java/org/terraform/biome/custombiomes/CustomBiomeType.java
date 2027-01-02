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
    CHINA_CITY_SLUM("c9bfa8", "6b7a5a", "33402c", "a7b4bd", "7d7a4c", "8c8858"),
    CHINA_CITY_MIDDLE("d3d8d6", "4c8a9e", "1e4450", "94bce2", "6f9e46", "85ad50"),
    CHINA_CITY_RICH("e4dce6", "3fa6a8", "16545a", "8ec2f4", "5cab48", "78bc55"),
    CHINA_CITY_PALACE("f2e2bc", "3a93c4", "14486a", "7fb4f6", "66a43a", "85b846"),
    CHINA_CITY_OUTSKIRTS("d0d0c0", "5f8478", "2a4038", "9fbbd4", "749048", "8aa052"),
    CHINA_CITY_INNER_PALACE("f6dca8", "3aa0a8", "104c5c", "84b0f0", "70a838", "90bc48"),
    JAPAN_CASTLE("e6e8ee", "3a8fb0", "123f55", "8fb8ee", "6aa24a", "86b85c"),
    JAPAN_SAMURAI("e4e4e8", "3f97a8", "15495a", "90bcf0", "68a648", "84bc58"),
    JAPAN_MERCHANT("ded8d0", "4c8a9e", "1e4450", "98bce4", "729c48", "88ac54"),
    JAPAN_COMMONER("d4d0c4", "56828a", "253f46", "9cb8d4", "7a944c", "8ea258"),
    JAPAN_SLUM("c8c2b2", "657664", "2d3c30", "a4b4c2", "7c824e", "8c9058"),
    JAPAN_OUTSKIRTS("d6dfe0", "4f94a4", "1c4a58", "94c0ee", "78b044", "8cc052"),
    CHINA_HEAVEN("e8edf6", "7fd0e0", "2a6a7c", "a9cdf7", "6fc58a", "8fd08a", true),
    // The levels of the Backrooms, only in backrooms.worlds
    BACKROOMS_LOBBY("c9b765", "a89a4a", "5c5426", "c9b765", "a8a04a", "b0a850", true),
    BACKROOMS_GARAGE("6f7478", "4f6468", "2a3638", "6f7478", "7a8070", "808676", true),
    BACKROOMS_OFFICES("cfd6d8", "7f9ca4", "3a4c52", "cfd6d8", "7f9a70", "8aa47a", true),
    BACKROOMS_MALL("e6d3dc", "79c9cf", "2f6a70", "e6d3dc", "86a884", "92b48e", true),
    BACKROOMS_HOTEL("5a2f28", "7a5a48", "38241c", "5a2f28", "7a7a3c", "84843f", true),
    BACKROOMS_POOLROOMS("d3f0ef", "5fe0dc", "49b8c0", "d3f0ef", "8fd0a8", "9adab0", true),
    BACKROOMS_STILL_WATER("f2c9dc", "b9a4f0", "9a86d8", "f2c9dc", "ffb7dc", "a8e0b8", true),
    BACKROOMS_PLAYGROUND("3d3566", "5a6ad0", "3a3f8c", "2a2650", "3f8f55", "3f8f55", true),
    BACKROOMS_SKY_ROOMS("bfe0ff", "9fd0ff", "7fb4f0", "bfe0ff", "b4f0c0", "b4f0c0", true),
    BACKROOMS_MEADOW("ffd9ec", "a8c8ff", "88a8e8", "a9c4ff", "ffc4e4", "9be8a4", true),
    BACKROOMS_LIBRARY("4a3424", "6a7a58", "2c3424", "4a3424", "5f7a3c", "688444", true),
    BACKROOMS_STATION("5b6660", "3f6f66", "1f3a36", "5b6660", "5f7a60", "688468", true),
    BACKROOMS_PIPEWORKS("6e3418", "4a7a5a", "24402e", "6e3418", "7a6a30", "847236", true),
    BACKROOMS_DRY_SEA("e8d2a6", "58b0b8", "2f7a84", "9fd0d8", "b0a860", "bcb06a", true),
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

    /**
     * @return how far in blocks one can see before everything is fog, or 0 to
     * leave it to the client. Used from 26.3 on.
     */
    public float getFogDistance() {
        return switch (this) {
            case BACKROOMS_LOBBY, BACKROOMS_HOTEL -> 80;
            case BACKROOMS_GARAGE, BACKROOMS_OFFICES, BACKROOMS_PIPEWORKS -> 112;
            case BACKROOMS_MALL, BACKROOMS_POOLROOMS, BACKROOMS_STILL_WATER, BACKROOMS_LIBRARY, BACKROOMS_STATION -> 144;
            case BACKROOMS_PLAYGROUND, BACKROOMS_SKY_ROOMS, BACKROOMS_MEADOW, BACKROOMS_DRY_SEA -> 192;
            default -> 0;
        };
    }

    /**
     * @return the height of the clouds, or 0 for the usual one. Used from 1.21.11 on.
     */
    public float getCloudHeight() {
        // A level of the Backrooms that needs its own gets a case here
        return switch (this) {
            default -> name().startsWith("BACKROOMS_") ? 400 : 0;
        };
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