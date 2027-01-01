package application.bootstrap.worldpipeline.covering;

import application.bootstrap.shaderpipeline.texture.TextureRevealStruct;
import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import engine.root.HandlePackage;

public class CoveringHandle extends HandlePackage {

    /*
     * Persistent covering definition record. Wraps CoveringData and delegates all access through it. Registered in
     * CoveringManager from bootstrap to shutdown.
     */

    // Internal
    private CoveringData coveringData;

    // Constructor \\

    public void constructor(CoveringData coveringData) {
        this.coveringData = coveringData;
    }

    // Accessible \\

    public String getCoveringName() {
        return coveringData.getCoveringName();
    }

    public short getCoveringID() {
        return coveringData.getCoveringID();
    }

    public int getNameSeed() {
        return coveringData.getNameSeed();
    }

    public boolean canHost(short blockID) {
        return coveringData.canHost(blockID);
    }

    public int getTopTileID() {
        return coveringData.getTopTileID();
    }

    public int getSideTileID() {
        return coveringData.getSideTileID();
    }

    public boolean hasSide() {
        return coveringData.hasSide();
    }

    public TextureRevealStruct getTopReveal() {
        return coveringData.getTopReveal();
    }

    public TextureRevealStruct getSideReveal() {
        return coveringData.getSideReveal();
    }

    public float getTintStrength() {
        return coveringData.getTintStrength();
    }

    public float getGrowthChance() {
        return coveringData.getGrowthChance();
    }

    public float getSpreadChance() {
        return coveringData.getSpreadChance();
    }

    public int getSpreadLevel() {
        return coveringData.getSpreadLevel();
    }

    public boolean requiresOpenTop() {
        return coveringData.requiresOpenTop();
    }

    public int getMoistureRadius() {
        return coveringData.getMoistureRadius();
    }

    public boolean requiresMoisture() {
        return coveringData.requiresMoisture();
    }

    public String getDropItemName() {
        return coveringData.getDropItemName();
    }

    public boolean hasDrop() {
        return coveringData.hasDrop();
    }

    public String getGathersLootTableName() {
        return coveringData.getGathersLootTableName();
    }

    public boolean isGathered() {
        return coveringData.isGathered();
    }

    public boolean hasSoundSurface() {
        return coveringData.hasSoundSurface();
    }

    public SoundSurfaceStruct getSoundSurface() {
        return coveringData.getSoundSurface();
    }
}
