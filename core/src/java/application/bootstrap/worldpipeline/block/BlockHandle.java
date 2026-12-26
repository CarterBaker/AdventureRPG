package application.bootstrap.worldpipeline.block;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import engine.root.HandlePackage;
import engine.util.mathematics.extras.Direction3Vector;

public class BlockHandle extends HandlePackage {

    /*
     * Persistent block definition record. Wraps BlockData and delegates all
     * access through it. Registered in BlockManager from bootstrap to shutdown.
     */

    // Internal
    private BlockData blockData;

    // Constructor \\

    public void constructor(BlockData blockData) {
        this.blockData = blockData;
    }

    // Accessible \\

    public String getBlockName() {
        return blockData.getBlockName();
    }

    public String getLocalName() {
        return blockData.getLocalName();
    }

    public short getBlockID() {
        return blockData.getBlockID();
    }

    public DynamicGeometryType getGeometry() {
        return blockData.getGeometry();
    }

    public BlockRotationType getRotationType() {
        return blockData.getRotationType();
    }

    public boolean isNatural() {
        return blockData.isNatural();
    }

    public int getMaterialID() {
        return blockData.getMaterialID();
    }

    public int getTextureForFace(Direction3Vector direction3Vector) {
        return blockData.getTextureForFace(direction3Vector);
    }

    public int getMapColorForFace(Direction3Vector direction3Vector) {
        return blockData.getMapColorForFace(direction3Vector);
    }

    public boolean hasMapColor() {
        return blockData.hasMapColor();
    }

    public int getBreakTier() {
        return blockData.getBreakTier();
    }

    public short getRequiredToolTypeID() {
        return blockData.getRequiredToolTypeID();
    }

    public int getDurability() {
        return blockData.getDurability();
    }

    public boolean isUnbreakable() {
        return blockData.isUnbreakable();
    }

    public String getItemTextureName() {
        return blockData.getItemTextureName();
    }

    public boolean hasPiece() {
        return blockData.hasPiece();
    }

    public ValueMapStruct getMakeup() {
        return blockData.getMakeup();
    }

    public float getViscosity() {
        return blockData.getViscosity();
    }

    public boolean hasViscosity() {
        return blockData.hasViscosity();
    }

    public boolean melts() {
        return blockData.melts();
    }

    public float getMeltTemperature() {
        return blockData.getMeltTemperature();
    }

    public float getMeltRate() {
        return blockData.getMeltRate();
    }

    public boolean hasSoundSurface() {
        return blockData.hasSoundSurface();
    }

    public SoundSurfaceStruct getSoundSurface() {
        return blockData.getSoundSurface();
    }
}