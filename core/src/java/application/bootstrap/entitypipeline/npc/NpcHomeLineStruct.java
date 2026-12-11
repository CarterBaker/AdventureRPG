package application.bootstrap.entitypipeline.npc;

import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class NpcHomeLineStruct extends StructPackage {

    /*
     * The line of one home as walked so far from the world's start, kept so
     * a home is walked once however often it is asked about: every member
     * walked, in the order walked, and for each generation its keeper, its
     * keeper's mate (none when it took none), its children, the heir who
     * keeps the home after it (none when no child outlives the couple), the
     * day the home passes on, the day the last of the keeping couple dies,
     * and the day the next keeper comes — later than the last death when the
     * home stands empty a while. It is walked further only as later days are
     * asked about, a generation at a time.
     */

    // Members
    private final ObjectArrayList<NpcLineageStruct> members;

    // Generations
    private final IntArrayList keepers;
    private final IntArrayList mates;
    private final IntArrayList childStarts;
    private final IntArrayList childCounts;
    private final IntArrayList heirs;
    private final DoubleArrayList handedOnDays;
    private final DoubleArrayList lineEndDays;
    private final DoubleArrayList nextArriveDays;
    private boolean ended;

    // Constructor \\

    public NpcHomeLineStruct() {

        // Members
        this.members = new ObjectArrayList<>();

        // Generations
        this.keepers = new IntArrayList();
        this.mates = new IntArrayList();
        this.childStarts = new IntArrayList();
        this.childCounts = new IntArrayList();
        this.heirs = new IntArrayList();
        this.handedOnDays = new DoubleArrayList();
        this.lineEndDays = new DoubleArrayList();
        this.nextArriveDays = new DoubleArrayList();
    }

    // Management \\

    // A member walked, a fresh lineage to fill, returned by its index
    public int addMember() {
        members.add(new NpcLineageStruct());
        return members.size() - 1;
    }

    // A generation walked in full: its keeper, its mate, its children laid one after another, its heir among them,
    // and the days the home passes on, the couple's line ends and the next keeper comes
    public void addGeneration(
            int keeper,
            int mate,
            int childStart,
            int childCount,
            int heir,
            double handedOnDay,
            double lineEndDay,
            double nextArriveDay) {

        keepers.add(keeper);
        mates.add(mate);
        childStarts.add(childStart);
        childCounts.add(childCount);
        heirs.add(heir);
        handedOnDays.add(handedOnDay);
        lineEndDays.add(lineEndDay);
        nextArriveDays.add(nextArriveDay);
    }

    // No generation follows the last walked
    public void end() {
        this.ended = true;
    }

    // Accessible \\

    public int getMemberCount() {
        return members.size();
    }

    public NpcLineageStruct getMember(int index) {
        return members.get(index);
    }

    public int getGenerationCount() {
        return keepers.size();
    }

    public boolean isEnded() {
        return ended;
    }

    public int getKeeper(int generation) {
        return keepers.getInt(generation);
    }

    // The keeper's mate in a generation, INDEX_NOT_FOUND when it took none
    public int getMate(int generation) {
        return mates.getInt(generation);
    }

    public int getChildStart(int generation) {
        return childStarts.getInt(generation);
    }

    public int getChildCount(int generation) {
        return childCounts.getInt(generation);
    }

    // The member who keeps the home after a generation, INDEX_NOT_FOUND when none does
    public int getHeir(int generation) {
        return heirs.getInt(generation);
    }

    public boolean hasHeir(int generation) {
        return heirs.getInt(generation) != EngineSetting.INDEX_NOT_FOUND;
    }

    public double getHandedOnDay(int generation) {
        return handedOnDays.getDouble(generation);
    }

    public double getLineEndDay(int generation) {
        return lineEndDays.getDouble(generation);
    }

    public double getNextArriveDay(int generation) {
        return nextArriveDays.getDouble(generation);
    }

    // The day after which nothing is yet walked: the day the last generation walked hands the home on
    public double getWalkedThrough() {
        return handedOnDays.isEmpty() ? Double.NEGATIVE_INFINITY : handedOnDays.getDouble(handedOnDays.size() - 1);
    }
}
