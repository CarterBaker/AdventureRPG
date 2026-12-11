package application.bootstrap.worldpipeline.awaylife;

import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import engine.root.DataPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

public class AwayLifeData extends DataPackage {

    /*
     * Immutable away life built from ARPG by AwayLifeBuilder: what a player
     * who stays away from the game makes of the time in the land it is named
     * for. Each race it names has its own stages, in the order of the days
     * they take, and every other race takes the stages it gives for any race;
     * a game day spent there carries a chance of not living through it, and
     * the warning given before leaving the game there says so. A character
     * away there at least so many days sets down what it carries in the
     * equipment slots named, at the structure it is found at, to be picked
     * back up.
     */

    // Identity
    private final String awayLifeName;
    private final short awayLifeID;

    // Peril
    private final float perilPerDay;
    private final String warning;

    // Stages
    private final AwayLifeStageStruct[] stages;
    private final Object2ObjectOpenHashMap<String, AwayLifeStageStruct[]> raceName2Stages;

    // Set Down
    private final EquipmentSlot[] setDownSlots;
    private final float setDownDays;

    // Constructor \\

    public AwayLifeData(
            String awayLifeName,
            short awayLifeID,
            float perilPerDay,
            String warning,
            AwayLifeStageStruct[] stages,
            Object2ObjectOpenHashMap<String, AwayLifeStageStruct[]> raceName2Stages,
            EquipmentSlot[] setDownSlots,
            float setDownDays) {

        // Identity
        this.awayLifeName = awayLifeName;
        this.awayLifeID = awayLifeID;

        // Peril
        this.perilPerDay = perilPerDay;
        this.warning = warning;

        // Stages
        this.stages = stages;
        this.raceName2Stages = raceName2Stages;

        // Set Down
        this.setDownSlots = setDownSlots;
        this.setDownDays = setDownDays;
    }

    // Accessible \\

    public String getAwayLifeName() {
        return awayLifeName;
    }

    public short getAwayLifeID() {
        return awayLifeID;
    }

    public float getPerilPerDay() {
        return perilPerDay;
    }

    public String getWarning() {
        return warning;
    }

    // The equipment slots whose things a character away long enough sets down
    public EquipmentSlot[] getSetDownSlots() {
        return setDownSlots;
    }

    // How many days away a character sets its things down after
    public float getSetDownDays() {
        return setDownDays;
    }

    // The stages a being of a race lives through, those for any race when the race is not named
    public AwayLifeStageStruct[] getStages(String raceName) {

        AwayLifeStageStruct[] raceStages = raceName2Stages.get(raceName);

        return raceStages != null ? raceStages : stages;
    }
}
