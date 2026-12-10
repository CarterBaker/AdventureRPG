package application.bootstrap.entitypipeline.npc;

import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedColor;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class NpcLineageStruct extends StructPackage {

    /*
     * One holder of a resident's spot, as NpcManager traces the spot's line
     * from its first holder to whoever holds it at a moment: its identity
     * and generation, the calendar days it was born and dies on, the parent
     * it took the spot from (none for a newcomer), the gender it was drawn
     * as, the palette entry of each of its colors, how far each shape strays
     * from its gender's start, from -1 to 1 of the race's variation, and the
     * traits its nature was drawn with. Two are kept and traded back and
     * forth, a holder and the one before it, so a child takes after its
     * parent without anything being made while the line is walked.
     */

    // Life
    private long identity;
    private int generation;
    private double birthDay;
    private double deathDay;
    private long parentIdentity;

    // Looks
    private int genderIndex;
    private final int[] colorIndices;
    private float[] shapeOffsets;
    private int shapeCount;

    // Nature
    private final short[] traitIDs;
    private int traitCount;

    // Constructor \\

    public NpcLineageStruct() {

        // Looks
        this.colorIndices = new int[SkinnedColor.VALUES.length];
        this.shapeOffsets = new float[0];

        // Nature
        this.traitIDs = new short[EngineSetting.DIALOGUE_TRAIT_MAX];
    }

    // Management \\

    public void live(long identity, int generation, double birthDay, double deathDay, long parentIdentity) {

        // Life
        this.identity = identity;
        this.generation = generation;
        this.birthDay = birthDay;
        this.deathDay = deathDay;
        this.parentIdentity = parentIdentity;
    }

    // Room for every shape of the race walked, grown only the first time a race holds more than any before it
    public void prepareShapes(int shapeCount) {

        if (shapeOffsets.length < shapeCount)
            shapeOffsets = new float[shapeCount];

        this.shapeCount = shapeCount;
    }

    public void setGenderIndex(int genderIndex) {
        this.genderIndex = genderIndex;
    }

    public void setColorIndex(int colorIndex, int paletteIndex) {
        colorIndices[colorIndex] = paletteIndex;
    }

    public void setShapeOffset(int shapeIndex, float offset) {
        shapeOffsets[shapeIndex] = offset;
    }

    public void setTraitCount(int traitCount) {
        this.traitCount = traitCount;
    }

    // Accessible \\

    public long getIdentity() {
        return identity;
    }

    public int getGeneration() {
        return generation;
    }

    public double getBirthDay() {
        return birthDay;
    }

    public double getDeathDay() {
        return deathDay;
    }

    public long getParentIdentity() {
        return parentIdentity;
    }

    public boolean isBornToSpot() {
        return parentIdentity != EngineSetting.IDENTITY_NONE;
    }

    public int getGenderIndex() {
        return genderIndex;
    }

    public int getColorIndex(int colorIndex) {
        return colorIndices[colorIndex];
    }

    public int getShapeCount() {
        return shapeCount;
    }

    public float getShapeOffset(int shapeIndex) {
        return shapeOffsets[shapeIndex];
    }

    public short[] getTraitIDs() {
        return traitIDs;
    }

    public int getTraitCount() {
        return traitCount;
    }
}
