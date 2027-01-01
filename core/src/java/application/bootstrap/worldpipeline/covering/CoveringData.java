package application.bootstrap.worldpipeline.covering;

import application.bootstrap.shaderpipeline.texture.TextureRevealStruct;
import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.DataPackage;
import engine.util.registry.RegistryUtility;

public class CoveringData extends DataPackage {

    /*
     * Immutable covering definition: the grass, moss or litter that grows over the faces of the blocks it names as
     * hosts, never a block itself. Its top tiles cover a host's upper face and its optional side tiles its upright
     * faces, each revealed by its growth map as the cell's level rises. It grows a level by its growth chance each
     * tick, spreads to a bare host beside it by its spread chance once it reaches its spread level, recedes under a
     * solid block when it needs an open top, and grows or spreads only near liquid when it names a moisture radius. Its
     * tint strength is how far the biome's tint colors it, its reveals how its top and side tiles show at every level,
     * which distant faces and maps stand in for it with, and a fully grown cell broken whole hands out its drop item,
     * if it names one. It may name the loot table of what is gathered from it by hand, which cuts it short.
     */

    // Identity
    private final String coveringName;
    private final short coveringID;
    private final int nameSeed;

    // Hosts
    private final long[] hostBlockMask;

    // Rendering
    private final int topTileID;
    private final int sideTileID;
    private final TextureRevealStruct topTextureRevealStruct;
    private final TextureRevealStruct sideTextureRevealStruct;
    private final float tintStrength;

    // Growth
    private final float growthChance;
    private final float spreadChance;
    private final int spreadLevel;
    private final boolean requiresOpenTop;
    private final int moistureRadius;

    // Drop
    private final String dropItemName;
    private final String gathersLootTableName;

    // Sound
    private final SoundSurfaceStruct soundSurfaceStruct;

    // Constructor \\

    public CoveringData(
            String coveringName,
            short coveringID,
            int nameSeed,
            long[] hostBlockMask,
            int topTileID,
            int sideTileID,
            TextureRevealStruct topTextureRevealStruct,
            TextureRevealStruct sideTextureRevealStruct,
            float tintStrength,
            float growthChance,
            float spreadChance,
            int spreadLevel,
            boolean requiresOpenTop,
            int moistureRadius,
            String dropItemName,
            String gathersLootTableName,
            SoundSurfaceStruct soundSurfaceStruct) {

        // Identity
        this.coveringName = coveringName;
        this.coveringID = coveringID;
        this.nameSeed = nameSeed;

        // Hosts
        this.hostBlockMask = hostBlockMask;

        // Rendering
        this.topTileID = topTileID;
        this.sideTileID = sideTileID;
        this.topTextureRevealStruct = topTextureRevealStruct;
        this.sideTextureRevealStruct = sideTextureRevealStruct;
        this.tintStrength = tintStrength;

        // Growth
        this.growthChance = growthChance;
        this.spreadChance = spreadChance;
        this.spreadLevel = spreadLevel;
        this.requiresOpenTop = requiresOpenTop;
        this.moistureRadius = moistureRadius;

        // Drop
        this.dropItemName = dropItemName;
        this.gathersLootTableName = gathersLootTableName;

        // Sound
        this.soundSurfaceStruct = soundSurfaceStruct;
    }

    // Accessible \\

    public String getCoveringName() {
        return coveringName;
    }

    public short getCoveringID() {
        return coveringID;
    }

    public int getNameSeed() {
        return nameSeed;
    }

    public boolean canHost(short blockID) {
        return RegistryUtility.hasID(hostBlockMask, blockID);
    }

    public int getTopTileID() {
        return topTileID;
    }

    public int getSideTileID() {
        return sideTileID;
    }

    public boolean hasSide() {
        return sideTileID != WorldSetting.BLOCK_TEXTURE_UNDEFINED;
    }

    public TextureRevealStruct getTopReveal() {
        return topTextureRevealStruct;
    }

    public TextureRevealStruct getSideReveal() {
        return sideTextureRevealStruct;
    }

    public float getTintStrength() {
        return tintStrength;
    }

    public float getGrowthChance() {
        return growthChance;
    }

    public float getSpreadChance() {
        return spreadChance;
    }

    public int getSpreadLevel() {
        return spreadLevel;
    }

    public boolean requiresOpenTop() {
        return requiresOpenTop;
    }

    public int getMoistureRadius() {
        return moistureRadius;
    }

    public boolean requiresMoisture() {
        return moistureRadius > 0;
    }

    public String getDropItemName() {
        return dropItemName;
    }

    public boolean hasDrop() {
        return !dropItemName.equals(WorldSetting.COVERING_DROP_NONE);
    }

    public String getGathersLootTableName() {
        return gathersLootTableName;
    }

    public boolean isGathered() {
        return !gathersLootTableName.equals(WorldSetting.COVERING_GATHERS_NONE);
    }

    public boolean hasSoundSurface() {
        return soundSurfaceStruct != null;
    }

    public SoundSurfaceStruct getSoundSurface() {
        return soundSurfaceStruct;
    }
}
