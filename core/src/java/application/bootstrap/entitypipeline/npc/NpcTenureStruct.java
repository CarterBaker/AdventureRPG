package application.bootstrap.entitypipeline.npc;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class NpcTenureStruct extends StructPackage {

    /*
     * One tenure of a home, as NpcManager works it out from the home's
     * identity, the tenure's index, the world's seed and the calendar alone:
     * the days it starts and the next starts, whether its keeper is the last
     * keeping couple's child (an heir) or a newcomer, or whether the home
     * stands empty for it, and the dates of everyone it brings: the keeper,
     * its mate (when it takes one), and their children, among them the heir
     * who keeps the next tenure when one does. Dates come first, cheaply,
     * for whatever only needs to know who is where; each member's whole
     * lineage, its looks and nature, is described only once something asks
     * for it. Kept in a bounded cache, never saved.
     */

    // Sentinel
    public static final int NONE = -1;

    // Tenure
    private long homeIdentity;
    private int index;
    private double start;
    private double end;
    private boolean heirHeld;
    private boolean vacant;

    // Keeper
    private long keeperIdentity;
    private double keeperBirthDay;
    private double keeperDeathDay;

    // Mate
    private boolean wed;
    private long mateIdentity;
    private double mateBirthDay;
    private double mateDeathDay;
    private double unionDay;

    // Children — laid one after another, the heir among them when the next tenure is an heir's
    private int childCount;
    private final long[] childIdentities;
    private final double[] childBirthDays;
    private final double[] childDeathDays;
    private final double[] childLeaveDays;
    private int heir;

    // Lineages — described only once asked for
    private boolean described;
    private final NpcLineageStruct keeper;
    private final NpcLineageStruct mate;
    private final NpcLineageStruct[] children;

    // Constructor \\

    public NpcTenureStruct() {

        int capacity = EngineSetting.NPC_HOUSEHOLD_CHILD_WEIGHTS.length;

        // Children
        this.childIdentities = new long[capacity];
        this.childBirthDays = new double[capacity];
        this.childDeathDays = new double[capacity];
        this.childLeaveDays = new double[capacity];

        // Lineages
        this.keeper = new NpcLineageStruct();
        this.mate = new NpcLineageStruct();
        this.children = new NpcLineageStruct[capacity];

        for (int i = 0; i < capacity; i++)
            children[i] = new NpcLineageStruct();
    }

    // Management \\

    // The tenure of a home's index begun afresh: its days, whether an heir holds it and whether it stands empty
    public void begin(long homeIdentity, int index, double start, double end, boolean heirHeld, boolean vacant) {

        // Tenure
        this.homeIdentity = homeIdentity;
        this.index = index;
        this.start = start;
        this.end = end;
        this.heirHeld = heirHeld;
        this.vacant = vacant;

        // Mate
        this.wed = false;
        this.mateIdentity = EngineSetting.IDENTITY_NONE;

        // Children
        this.childCount = 0;
        this.heir = NONE;

        // Lineages
        this.described = false;
    }

    public void keep(long identity, double birthDay, double deathDay) {
        this.keeperIdentity = identity;
        this.keeperBirthDay = birthDay;
        this.keeperDeathDay = deathDay;
    }

    public void wed(long identity, double birthDay, double deathDay, double unionDay) {
        this.wed = true;
        this.mateIdentity = identity;
        this.mateBirthDay = birthDay;
        this.mateDeathDay = deathDay;
        this.unionDay = unionDay;
    }

    // A child born, returned by its index; none past the most a couple has
    public int addChild(long identity, double birthDay, double deathDay, double leaveDay) {

        if (childCount == childIdentities.length)
            return NONE;

        int child = childCount++;

        childIdentities[child] = identity;
        childBirthDays[child] = birthDay;
        childDeathDays[child] = deathDay;
        childLeaveDays[child] = leaveDay;

        return child;
    }

    public void setHeir(int heir) {
        this.heir = heir;
    }

    public void setDescribed(boolean described) {
        this.described = described;
    }

    // Accessible \\

    // True when this struct holds a home's tenure of an index
    public boolean holds(long homeIdentity, int index) {
        return this.homeIdentity == homeIdentity && this.index == index;
    }

    public int getIndex() {
        return index;
    }

    public double getStart() {
        return start;
    }

    public double getEnd() {
        return end;
    }

    public boolean isHeirHeld() {
        return heirHeld;
    }

    public boolean isVacant() {
        return vacant;
    }

    public long getKeeperIdentity() {
        return keeperIdentity;
    }

    public double getKeeperBirthDay() {
        return keeperBirthDay;
    }

    public double getKeeperDeathDay() {
        return keeperDeathDay;
    }

    public boolean isWed() {
        return wed;
    }

    public long getMateIdentity() {
        return mateIdentity;
    }

    public double getMateBirthDay() {
        return mateBirthDay;
    }

    public double getMateDeathDay() {
        return mateDeathDay;
    }

    public double getUnionDay() {
        return unionDay;
    }

    public int getChildCount() {
        return childCount;
    }

    public long getChildIdentity(int child) {
        return childIdentities[child];
    }

    public double getChildBirthDay(int child) {
        return childBirthDays[child];
    }

    public double getChildDeathDay(int child) {
        return childDeathDays[child];
    }

    public double getChildLeaveDay(int child) {
        return childLeaveDays[child];
    }

    // The child who keeps the next tenure, NONE when a newcomer does or the home stands empty
    public int getHeir() {
        return heir;
    }

    public boolean isDescribed() {
        return described;
    }

    public NpcLineageStruct getKeeper() {
        return keeper;
    }

    public NpcLineageStruct getMate() {
        return mate;
    }

    public NpcLineageStruct getChild(int child) {
        return children[child];
    }
}
