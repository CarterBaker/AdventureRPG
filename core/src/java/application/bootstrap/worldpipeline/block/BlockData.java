package application.bootstrap.worldpipeline.block;

import application.bootstrap.geometrypipeline.dynamicgeometrymanager.DynamicGeometryType;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.soundpipeline.soundcue.SoundSurfaceStruct;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.DataPackage;
import engine.util.mathematics.extras.Direction3Vector;

public class BlockData extends DataPackage {

    /*
     * Immutable block definition. Viscosity is required for liquid blocks, and
     * natural marks blocks that receive the edge bevel and vertex jitter;
     * artificial blocks always meet their neighbors flat. A breakable solid
     * block names the tool that breaks it, the item texture its block piece is
     * drawn with and the substances it is made of. Every face also carries its texture's average
     * albedo, the color terrain drawn without textures stands in with. A block
     * that melts names the warmth it melts above and how many eighths of it go
     * for every degree over a day.
     */

    // Identity
    private final String blockName;
    private final String localName;
    private final short blockID;
    private final DynamicGeometryType dynamicGeometryType;
    private final BlockRotationType blockRotationType;
    private final boolean natural;

    // Rendering
    private final int materialID;
    private final int[] faceTextures;
    private final int[] faceMapColors;

    // Breaking
    private final int breakTier;
    private final short requiredToolTypeID;
    private final int durability;

    // Piece
    private final String itemTextureName;
    private final ValueMapStruct makeupValueMapStruct;

    // Physics
    private final float viscosity;
    private final float meltTemperature;
    private final float meltRate;

    // Sound
    private final SoundSurfaceStruct soundSurfaceStruct;

    // Constructor \\

    public BlockData(
            String blockName,
            String localName,
            short blockID,
            DynamicGeometryType dynamicGeometryType,
            BlockRotationType blockRotationType,
            boolean natural,
            int materialID,
            int northTexture, int eastTexture, int southTexture,
            int westTexture, int upTexture, int downTexture,
            int[] faceMapColors,
            int breakTier,
            short requiredToolTypeID,
            int durability,
            String itemTextureName,
            ValueMapStruct makeupValueMapStruct,
            float viscosity,
            float meltTemperature,
            float meltRate,
            SoundSurfaceStruct soundSurfaceStruct) {

        this.blockName = blockName;
        this.localName = localName;
        this.blockID = blockID;
        this.dynamicGeometryType = dynamicGeometryType;
        this.blockRotationType = blockRotationType;
        this.natural = natural;
        this.materialID = materialID;

        this.faceTextures = new int[Direction3Vector.LENGTH];
        this.faceTextures[Direction3Vector.NORTH.ordinal()] = northTexture;
        this.faceTextures[Direction3Vector.EAST.ordinal()] = eastTexture;
        this.faceTextures[Direction3Vector.SOUTH.ordinal()] = southTexture;
        this.faceTextures[Direction3Vector.WEST.ordinal()] = westTexture;
        this.faceTextures[Direction3Vector.UP.ordinal()] = upTexture;
        this.faceTextures[Direction3Vector.DOWN.ordinal()] = downTexture;
        this.faceMapColors = faceMapColors;

        this.breakTier = breakTier;
        this.requiredToolTypeID = requiredToolTypeID;
        this.durability = durability;

        this.itemTextureName = itemTextureName;
        this.makeupValueMapStruct = makeupValueMapStruct;

        this.viscosity = viscosity;
        this.meltTemperature = meltTemperature;
        this.meltRate = meltRate;

        this.soundSurfaceStruct = soundSurfaceStruct;
    }

    // Accessible \\

    public String getBlockName() {
        return blockName;
    }

    public String getLocalName() {
        return localName;
    }

    public short getBlockID() {
        return blockID;
    }

    public DynamicGeometryType getGeometry() {
        return dynamicGeometryType;
    }

    public BlockRotationType getRotationType() {
        return blockRotationType;
    }

    public boolean isNatural() {
        return natural;
    }

    public int getMaterialID() {
        return materialID;
    }

    public int getTextureForFace(Direction3Vector direction3Vector) {
        return faceTextures[direction3Vector.ordinal()];
    }

    public int getMapColorForFace(Direction3Vector direction3Vector) {
        return faceMapColors[direction3Vector.ordinal()];
    }

    public boolean hasMapColor() {
        return faceMapColors[Direction3Vector.UP.ordinal()] != WorldSetting.BLOCK_MAP_COLOR_UNDEFINED;
    }

    public int getBreakTier() {
        return breakTier;
    }

    public short getRequiredToolTypeID() {
        return requiredToolTypeID;
    }

    public int getDurability() {
        return durability;
    }

    public boolean isUnbreakable() {
        return breakTier < 0;
    }

    public String getItemTextureName() {
        return itemTextureName;
    }

    public boolean hasPiece() {
        return !itemTextureName.isEmpty();
    }

    public ValueMapStruct getMakeup() {
        return makeupValueMapStruct;
    }

    public float getViscosity() {
        return viscosity;
    }

    public boolean hasViscosity() {
        return viscosity != WorldSetting.BLOCK_VISCOSITY_UNDEFINED;
    }

    public boolean melts() {
        return meltRate > 0f;
    }

    public float getMeltTemperature() {
        return meltTemperature;
    }

    public float getMeltRate() {
        return meltRate;
    }

    public boolean hasSoundSurface() {
        return soundSurfaceStruct != null;
    }

    public SoundSurfaceStruct getSoundSurface() {
        return soundSurfaceStruct;
    }
}