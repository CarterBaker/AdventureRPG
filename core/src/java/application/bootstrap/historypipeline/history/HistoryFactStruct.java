package application.bootstrap.historypipeline.history;

import application.bootstrap.lorepipeline.lore.LoreSureness;
import engine.root.StructPackage;

public class HistoryFactStruct extends StructPackage {

    /*
     * One thing that can be known of what happened: the aspects it answers, how much deeper it lies than the history
     * it belongs to, how well somebody must be liked to be told it by one who is sure of it, and the line it is told in
     * for each way of knowing it.
     */

    // Knowing
    private final short[] aspectIDs;
    private final float depth;
    private final float trust;

    // Lines
    private final String[] lines;

    // Constructor \\

    public HistoryFactStruct(short[] aspectIDs, float depth, float trust, String[] lines) {

        // Knowing
        this.aspectIDs = aspectIDs;
        this.depth = depth;
        this.trust = trust;

        // Lines
        this.lines = lines;
    }

    // Accessible \\

    public short resolveAspectID(short askedAspectID) {

        for (int i = 0; i < aspectIDs.length; i++)
            if (aspectIDs[i] == askedAspectID)
                return askedAspectID;

        return aspectIDs[0];
    }

    public float getDepth() {
        return depth;
    }

    public float getTrust() {
        return trust;
    }

    public String getLine(LoreSureness loreSureness) {
        return lines[loreSureness.ordinal()];
    }
}
