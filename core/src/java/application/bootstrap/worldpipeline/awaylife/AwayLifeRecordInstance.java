package application.bootstrap.worldpipeline.awaylife;

import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class AwayLifeRecordInstance extends InstancePackage {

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
    private ObjectArrayList<WorldPlacementStruct> structures;

    // Set Down
    private WorldPlacementStruct setDownAtWorldPlacementStruct;
    private ObjectArrayList<ItemInstance> setDown;

    // Constructor \\

    public void constructor() {

        // Life
        this.structures = new ObjectArrayList<>();

        // Set Down
        this.setDown = new ObjectArrayList<>();

        reset();
    }

    // Management \\

    public void reset() {

        this.seenDay = Double.NaN;
        beginLife(Double.NaN);
        clearSetDown();
    }

    public void beginLife(double day) {

        this.beganDay = day;
        this.daysLived = 0.0;
        this.stagesReached = 0;
        structures.clear();
    }

    public void copyFrom(AwayLifeRecordInstance awayLifeRecordInstance) {

        this.seenDay = awayLifeRecordInstance.seenDay;
        this.beganDay = awayLifeRecordInstance.beganDay;
        this.daysLived = awayLifeRecordInstance.daysLived;
        this.stagesReached = awayLifeRecordInstance.stagesReached;
        structures.clear();
        structures.addAll(awayLifeRecordInstance.structures);
        this.setDownAtWorldPlacementStruct = awayLifeRecordInstance.setDownAtWorldPlacementStruct;
        setDown.clear();
        setDown.addAll(awayLifeRecordInstance.setDown);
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

    public void addStructure(WorldPlacementStruct worldPlacementStruct) {
        structures.add(worldPlacementStruct);
    }

    public WorldPlacementStruct takeLastStructure() {
        return structures.isEmpty() ? null : structures.remove(structures.size() - 1);
    }

    // Set Down \\

    public void setDown(WorldPlacementStruct worldPlacementStruct, ItemInstance itemInstance) {

        this.setDownAtWorldPlacementStruct = worldPlacementStruct;
        setDown.add(itemInstance);
    }

    public void clearSetDown() {

        this.setDownAtWorldPlacementStruct = null;
        setDown.clear();
    }

    public boolean hasSetDown() {
        return !setDown.isEmpty();
    }

    public WorldPlacementStruct getSetDownAt() {
        return setDownAtWorldPlacementStruct;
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

    public WorldPlacementStruct getFirstStructure() {
        return structures.isEmpty() ? null : structures.get(0);
    }

    public WorldPlacementStruct getLastStructure() {
        return structures.isEmpty() ? null : structures.get(structures.size() - 1);
    }

    public int getNextStage() {
        return stagesReached;
    }

    public static boolean isSamePlacement(
            WorldPlacementStruct firstWorldPlacementStruct,
            WorldPlacementStruct secondWorldPlacementStruct) {
        return firstWorldPlacementStruct.getName().equals(secondWorldPlacementStruct.getName())
                && firstWorldPlacementStruct.getWorldX() == secondWorldPlacementStruct.getWorldX()
                && firstWorldPlacementStruct.getWorldZ() == secondWorldPlacementStruct.getWorldZ()
                && firstWorldPlacementStruct.getQuarterTurns() == secondWorldPlacementStruct.getQuarterTurns()
                && firstWorldPlacementStruct.getAnchorY() == secondWorldPlacementStruct.getAnchorY()
                && firstWorldPlacementStruct.getKind() == secondWorldPlacementStruct.getKind()
                && firstWorldPlacementStruct.getLayout() == secondWorldPlacementStruct.getLayout();
    }
}
