package application.bootstrap.itempipeline.itemdefinition;

import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.StructPackage;

public class ItemServingStruct extends StructPackage {

    /*
     * What eating or drinking an item does: the kind of serving it is, one of each kind doing its good at a time, the
     * word for having it, the share of health it gives back and the seconds it takes to, and what it adds to a being's
     * stats for as long as it lasts. Part of its item's definition.
     */

    // Identity
    private final String kind;
    private final String verb;

    // Health
    private final float healthShare;
    private final float healthSeconds;

    // Stats
    private final float lastingSeconds;
    private final ValueMapStruct statsValueMapStruct;

    // Sound
    private final int cueID;

    // Constructor \\

    public ItemServingStruct(
            String kind,
            String verb,
            float healthShare,
            float healthSeconds,
            float lastingSeconds,
            ValueMapStruct statsValueMapStruct,
            int cueID) {

        // Identity
        this.kind = kind;
        this.verb = verb;

        // Health
        this.healthShare = healthShare;
        this.healthSeconds = healthSeconds;

        // Stats
        this.lastingSeconds = lastingSeconds;
        this.statsValueMapStruct = statsValueMapStruct;

        // Sound
        this.cueID = cueID;
    }

    // Accessible \\

    public String getKind() {
        return kind;
    }

    public String getVerb() {
        return verb;
    }

    public float getHealthShare() {
        return healthShare;
    }

    public float getHealthSeconds() {
        return healthSeconds;
    }

    public float getLastingSeconds() {
        return lastingSeconds;
    }

    public ValueMapStruct getStats() {
        return statsValueMapStruct;
    }

    public int getCueID() {
        return cueID;
    }
}
