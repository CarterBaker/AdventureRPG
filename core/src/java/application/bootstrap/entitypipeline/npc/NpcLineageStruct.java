package application.bootstrap.entitypipeline.npc;

import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedColor;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class NpcLineageStruct extends StructPackage {

    /*
     * One being, as NpcManager works out whoever holds a spot or lives in a
     * place at a moment: its identity and the tenure of its line, the
     * calendar days it was born and dies on, the parent it took its place
     * from (none for a newcomer), the gender it was drawn
     * as, the palette entry of each of its colors, how far each shape strays
     * from its gender's start, from -1 to 1 of the race's variation, and the
     * traits its nature was drawn with. A member of a household also knows
     * its other parent and its mate (none when it has neither), the days it
     * comes to live in the home and leaves it while still alive (never, for
     * one who dies there), and the place it holds in the family. One who came
     * from elsewhere, a newcomer taking a home or a mate marrying into one,
     * also knows the home it was born in and the two who bore it there, once
     * its backstory is read, and every being knows the NPC it is made as and,
     * once it has left home, the last stay worked out for it.
     * Lineages are made once and refilled as tenures and households are
     * worked out, so a child takes after its parents without anything being
     * made while they are.
     */

    // Life
    private long identity;
    private int generation;
    private double birthDay;
    private double deathDay;
    private long parentIdentity;

    // Family
    private long otherParentIdentity;
    private long mateIdentity;
    private double arriveDay;
    private double leaveDay;
    private NpcHouseholdRole role;

    // Origin
    private short npcID;
    private boolean fromElsewhere;
    private boolean backstoryRead;
    private long originIdentity;

    // Looks
    private int genderIndex;
    private final int[] colorIndices;
    private float[] shapeOffsets;
    private int shapeCount;

    // Nature
    private final short[] traitIDs;
    private int traitCount;

    // Stay
    private final NpcStayStruct npcStayStruct;

    // Constructor \\

    public NpcLineageStruct() {

        // Looks
        this.colorIndices = new int[SkinnedColor.VALUES.length];
        this.shapeOffsets = new float[0];

        // Nature
        this.traitIDs = new short[EngineSetting.DIALOGUE_TRAIT_MAX];

        // Stay
        this.npcStayStruct = new NpcStayStruct();
        this.npcStayStruct.clear();
    }

    // Management \\

    public void live(long identity, int generation, double birthDay, double deathDay, long parentIdentity) {

        // Life
        this.identity = identity;
        this.generation = generation;
        this.birthDay = birthDay;
        this.deathDay = deathDay;
        this.parentIdentity = parentIdentity;

        // Family
        this.otherParentIdentity = ProgressionSetting.IDENTITY_NONE;
        this.mateIdentity = ProgressionSetting.IDENTITY_NONE;
        this.arriveDay = Double.NEGATIVE_INFINITY;
        this.leaveDay = Double.POSITIVE_INFINITY;
        this.role = NpcHouseholdRole.HOLDER;

        // Origin
        this.fromElsewhere = false;
        this.backstoryRead = false;
        this.originIdentity = ProgressionSetting.IDENTITY_NONE;

        // Stay
        npcStayStruct.clear();
    }

    public void relate(long otherParentIdentity, long mateIdentity) {

        this.otherParentIdentity = otherParentIdentity;
        this.mateIdentity = mateIdentity;
    }

    public void setMateIdentity(long mateIdentity) {
        this.mateIdentity = mateIdentity;
    }

    public void setNpcID(short npcID) {
        this.npcID = npcID;
    }

    public void comeFromElsewhere() {

        this.fromElsewhere = true;
        this.backstoryRead = false;
    }

    public void readBackstory(long originIdentity, long parentIdentity, long otherParentIdentity) {

        this.originIdentity = originIdentity;
        this.parentIdentity = parentIdentity;
        this.otherParentIdentity = otherParentIdentity;
        this.backstoryRead = true;
    }

    public void dwell(double arriveDay, double leaveDay) {

        this.arriveDay = arriveDay;
        this.leaveDay = leaveDay;
    }

    public void setRole(NpcHouseholdRole role) {
        this.role = role;
    }

    public void copyFrom(NpcLineageStruct npcLineageStruct) {

        live(npcLineageStruct.identity, npcLineageStruct.generation, npcLineageStruct.birthDay,
                npcLineageStruct.deathDay, npcLineageStruct.parentIdentity);
        relate(npcLineageStruct.otherParentIdentity, npcLineageStruct.mateIdentity);
        dwell(npcLineageStruct.arriveDay, npcLineageStruct.leaveDay);
        this.role = npcLineageStruct.role;
        this.npcID = npcLineageStruct.npcID;
        this.fromElsewhere = npcLineageStruct.fromElsewhere;
        this.backstoryRead = npcLineageStruct.backstoryRead;
        this.originIdentity = npcLineageStruct.originIdentity;
        this.genderIndex = npcLineageStruct.genderIndex;
        System.arraycopy(npcLineageStruct.colorIndices, 0, colorIndices, 0, colorIndices.length);
        prepareShapes(npcLineageStruct.shapeCount);
        System.arraycopy(npcLineageStruct.shapeOffsets, 0, shapeOffsets, 0, npcLineageStruct.shapeCount);
        System.arraycopy(npcLineageStruct.traitIDs, 0, traitIDs, 0, npcLineageStruct.traitCount);
        this.traitCount = npcLineageStruct.traitCount;
    }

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
        return parentIdentity != ProgressionSetting.IDENTITY_NONE;
    }

    public long getOtherParentIdentity() {
        return otherParentIdentity;
    }

    public long getMateIdentity() {
        return mateIdentity;
    }

    public boolean isChildOf(long identity) {
        return identity != ProgressionSetting.IDENTITY_NONE
                && (parentIdentity == identity || otherParentIdentity == identity);
    }

    public boolean isSiblingOf(NpcLineageStruct npcLineageStruct) {
        return parentIdentity != ProgressionSetting.IDENTITY_NONE && identity != npcLineageStruct.identity
                && (npcLineageStruct.isChildOf(parentIdentity) || npcLineageStruct.isChildOf(otherParentIdentity));
    }

    public double getArriveDay() {
        return arriveDay;
    }

    public double getLeaveDay() {
        return leaveDay;
    }

    public boolean isHomeOn(double day) {
        return arriveDay <= day && day < leaveDay && day < deathDay;
    }

    public NpcHouseholdRole getRole() {
        return role;
    }

    public short getNpcID() {
        return npcID;
    }

    public boolean isFromElsewhere() {
        return fromElsewhere;
    }

    public boolean isBackstoryRead() {
        return !fromElsewhere || backstoryRead;
    }

    public long getOriginIdentity() {
        return originIdentity;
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

    public NpcStayStruct getStay() {
        return npcStayStruct;
    }
}
