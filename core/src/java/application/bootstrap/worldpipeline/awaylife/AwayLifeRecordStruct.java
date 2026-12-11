package application.bootstrap.worldpipeline.awaylife;

import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class AwayLifeRecordStruct extends StructPackage {

    /*
     * The life a character has made for itself while away from the game, kept
     * in its save: the game day it was last seen on, the day its present life
     * away began and how many days it has spent living it, how many of its
     * stages it has reached, and every structure it stood along the way, the
     * first the place the rest are stood about, and the structure it set its
     * things down at while away with those of them not yet standing there. A
     * character never seen yet holds no day, and makes nothing of the time
     * before it was.
     */

    // Seen
    private double seenDay;

    // Life
    private double beganDay;
    private double daysLived;
    private int stagesReached;
    private final ObjectArrayList<WorldPlacementStruct> structures;

    // Set Down — the structure the character's things were set down at, none when none were, and those of them still
    // to stand there
    private WorldPlacementStruct setDownAt;
    private final ObjectArrayList<ItemInstance> setDown;

    // Constructor \\

    public AwayLifeRecordStruct() {

        // Life
        this.structures = new ObjectArrayList<>();

        // Set Down
        this.setDown = new ObjectArrayList<>();

        reset();
    }

    // Management \\

    // Never seen, with no life made
    public void reset() {
        this.seenDay = Double.NaN;
        beginLife(Double.NaN);
        clearSetDown();
    }

    // A life away begun afresh on a day, nothing yet made of it
    public void beginLife(double day) {
        this.beganDay = day;
        this.daysLived = 0.0;
        this.stagesReached = 0;
        structures.clear();
    }

    // Everything as another record holds it
    public void copyFrom(AwayLifeRecordStruct other) {
        this.seenDay = other.seenDay;
        this.beganDay = other.beganDay;
        this.daysLived = other.daysLived;
        this.stagesReached = other.stagesReached;
        structures.clear();
        structures.addAll(other.structures);
        this.setDownAt = other.setDownAt;
        setDown.clear();
        setDown.addAll(other.setDown);
    }

    public void see(double day) {
        this.seenDay = day;
    }

    public void live(double days) {
        this.daysLived += days;
    }

    public void reachStage() {
        this.stagesReached++;
    }

    public void restore(double seenDay, double beganDay, double daysLived, int stagesReached) {
        this.seenDay = seenDay;
        this.beganDay = beganDay;
        this.daysLived = daysLived;
        this.stagesReached = stagesReached;
    }

    public void addStructure(WorldPlacementStruct placement) {
        structures.add(placement);
    }

    // The structure last stood taken off the record, none when nothing was stood
    public WorldPlacementStruct takeLastStructure() {
        return structures.isEmpty() ? null : structures.remove(structures.size() - 1);
    }

    // Set Down \\

    // A thing the character carried set down while away at a structure, to stand there once it is in the world
    public void setDown(WorldPlacementStruct at, ItemInstance itemInstance) {
        this.setDownAt = at;
        setDown.add(itemInstance);
    }

    // Every thing still to be set down let go, stood or handed back
    public void clearSetDown() {
        this.setDownAt = null;
        setDown.clear();
    }

    public boolean hasSetDown() {
        return !setDown.isEmpty();
    }

    // The structure the character's things were set down at, none when none were
    public WorldPlacementStruct getSetDownAt() {
        return setDownAt;
    }

    public ObjectArrayList<ItemInstance> getSetDown() {
        return setDown;
    }

    // Accessible \\

    public boolean isSeen() {
        return !Double.isNaN(seenDay);
    }

    public double getSeenDay() {
        return seenDay;
    }

    public boolean hasLife() {
        return !Double.isNaN(beganDay);
    }

    public double getBeganDay() {
        return beganDay;
    }

    public double getDaysLived() {
        return daysLived;
    }

    public int getStagesReached() {
        return stagesReached;
    }

    public int getStructureCount() {
        return structures.size();
    }

    public WorldPlacementStruct getStructure(int index) {
        return structures.get(index);
    }

    // The structure the rest of a life stands about, none when nothing was stood
    public WorldPlacementStruct getFirstStructure() {
        return structures.isEmpty() ? null : structures.get(0);
    }

    // The structure stood last, where the character is found, none when nothing was stood
    public WorldPlacementStruct getLastStructure() {
        return structures.isEmpty() ? null : structures.get(structures.size() - 1);
    }

    // The number of the stage the next is, counted from the first
    public int getNextStage() {
        return stagesReached;
    }

    // True when two placements stand the same construct at the same place and turn
    public static boolean isSamePlacement(WorldPlacementStruct first, WorldPlacementStruct second) {
        return first.getName().equals(second.getName())
                && first.getWorldX() == second.getWorldX()
                && first.getWorldZ() == second.getWorldZ()
                && first.getQuarterTurns() == second.getQuarterTurns()
                && first.getAnchorY() == second.getAnchorY()
                && first.getKind() == second.getKind()
                && first.getLayout() == second.getLayout();
    }
}
