package application.bootstrap.entitypipeline.npc;

import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedColor;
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

    // Origin — the NPC it is made as, and for one from elsewhere the home it was born in, none until it is read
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

    // Stay — the last one worked out, for one that left home
    private final NpcStayStruct stay;

    // Constructor \\

    public NpcLineageStruct() {

        // Looks
        this.colorIndices = new int[SkinnedColor.VALUES.length];
        this.shapeOffsets = new float[0];

        // Nature
        this.traitIDs = new short[EngineSetting.DIALOGUE_TRAIT_MAX];

        // Stay
        this.stay = new NpcStayStruct();
        this.stay.clear();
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
        this.otherParentIdentity = EngineSetting.IDENTITY_NONE;
        this.mateIdentity = EngineSetting.IDENTITY_NONE;
        this.arriveDay = Double.NEGATIVE_INFINITY;
        this.leaveDay = Double.POSITIVE_INFINITY;
        this.role = NpcHouseholdRole.HOLDER;

        // Origin
        this.fromElsewhere = false;
        this.backstoryRead = false;
        this.originIdentity = EngineSetting.IDENTITY_NONE;

        // Stay
        stay.clear();
    }

    // The other parent it was born to and the mate it has taken, none for either it lacks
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

    // Come from elsewhere, its backstory still to be read
    public void comeFromElsewhere() {
        this.fromElsewhere = true;
        this.backstoryRead = false;
    }

    // Its backstory read: the home it was born in and the two who bore it there, none for each it never had
    public void readBackstory(long originIdentity, long parentIdentity, long otherParentIdentity) {
        this.originIdentity = originIdentity;
        this.parentIdentity = parentIdentity;
        this.otherParentIdentity = otherParentIdentity;
        this.backstoryRead = true;
    }

    // The days it comes to live in its home and leaves it alive, the latter never for one who dies there
    public void dwell(double arriveDay, double leaveDay) {
        this.arriveDay = arriveDay;
        this.leaveDay = leaveDay;
    }

    public void setRole(NpcHouseholdRole role) {
        this.role = role;
    }

    // Every field of another lineage taken over, so one worked out may be kept while others are
    public void copyFrom(NpcLineageStruct other) {

        live(other.identity, other.generation, other.birthDay, other.deathDay, other.parentIdentity);
        relate(other.otherParentIdentity, other.mateIdentity);
        dwell(other.arriveDay, other.leaveDay);
        this.role = other.role;
        this.npcID = other.npcID;
        this.fromElsewhere = other.fromElsewhere;
        this.backstoryRead = other.backstoryRead;
        this.originIdentity = other.originIdentity;
        this.genderIndex = other.genderIndex;
        System.arraycopy(other.colorIndices, 0, colorIndices, 0, colorIndices.length);
        prepareShapes(other.shapeCount);
        System.arraycopy(other.shapeOffsets, 0, shapeOffsets, 0, other.shapeCount);
        System.arraycopy(other.traitIDs, 0, traitIDs, 0, other.traitCount);
        this.traitCount = other.traitCount;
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

    public long getOtherParentIdentity() {
        return otherParentIdentity;
    }

    public long getMateIdentity() {
        return mateIdentity;
    }

    // True when the other is its mother or father
    public boolean isChildOf(long identity) {
        return identity != EngineSetting.IDENTITY_NONE
                && (parentIdentity == identity || otherParentIdentity == identity);
    }

    // True when the two share a parent
    public boolean isSiblingOf(NpcLineageStruct other) {
        return parentIdentity != EngineSetting.IDENTITY_NONE && identity != other.identity
                && (other.isChildOf(parentIdentity) || other.isChildOf(otherParentIdentity));
    }

    public double getArriveDay() {
        return arriveDay;
    }

    public double getLeaveDay() {
        return leaveDay;
    }

    // True while it lives in its home on a calendar day: come, not yet gone, and alive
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

    // True once it is known where one from elsewhere was born, and always for one born to its home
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

    // The last stay worked out for it, to be refilled once a day past it is asked about
    public NpcStayStruct getStay() {
        return stay;
    }
}
