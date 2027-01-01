package application.bootstrap.worldpipeline.layout;

import engine.root.DataPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LayoutData extends DataPackage {

    /*
     * Immutable layout built from ARPG by LayoutBuilder: the shape of a place, planned through its steps in order, and
     * how large it grows, whatever architecture builds it. Its naming is the word list each place grown from it is
     * named from, none where such places go nameless. Its placement says whether free settlement sites grow it or only
     * a world places it, its weight how often a free site grows one among the others, its ground where one may stand,
     * its seat how strong a ruler it is built for, none at 0. Its link names the kind of road it is joined to its
     * neighbours by, and its reach is the farthest anything its steps lay can stand from its site.
     */

    // Identity
    private final String layoutName;
    private final short layoutID;
    private final int nameSeed;
    private final String displayName;
    private final String namingName;
    private final LayoutPlacement placement;

    // Frequency
    private final float weight;
    private final int seat;

    // Ground
    private final int radiusBlocks;
    private final int minGroundHeightBlocks;
    private final int maxGroundHeightBlocks;
    private final int maxSlopeBlocks;

    // Steps
    private final ObjectArrayList<LayoutStepStruct> steps;

    // Links
    private final LayoutRoadKind link;

    // Reach
    private final int reachBlocks;

    // Constructor \\

    public LayoutData(
            String layoutName,
            short layoutID,
            int nameSeed,
            String displayName,
            String namingName,
            LayoutPlacement placement,
            float weight,
            int seat,
            int radiusBlocks,
            int minGroundHeightBlocks,
            int maxGroundHeightBlocks,
            int maxSlopeBlocks,
            ObjectArrayList<LayoutStepStruct> steps,
            LayoutRoadKind link,
            int reachBlocks) {

        // Identity
        this.layoutName = layoutName;
        this.layoutID = layoutID;
        this.nameSeed = nameSeed;
        this.displayName = displayName;
        this.namingName = namingName;
        this.placement = placement;

        // Frequency
        this.weight = weight;
        this.seat = seat;

        // Ground
        this.radiusBlocks = radiusBlocks;
        this.minGroundHeightBlocks = minGroundHeightBlocks;
        this.maxGroundHeightBlocks = maxGroundHeightBlocks;
        this.maxSlopeBlocks = maxSlopeBlocks;

        // Steps
        this.steps = steps;

        // Links
        this.link = link;

        // Reach
        this.reachBlocks = reachBlocks;
    }

    // Accessible \\

    public String getLayoutName() {
        return layoutName;
    }

    public short getLayoutID() {
        return layoutID;
    }

    public int getNameSeed() {
        return nameSeed;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean hasNaming() {
        return namingName != null;
    }

    public String getNamingName() {
        return namingName;
    }

    public LayoutPlacement getPlacement() {
        return placement;
    }

    public float getWeight() {
        return weight;
    }

    public int getSeat() {
        return seat;
    }

    public int getRadiusBlocks() {
        return radiusBlocks;
    }

    public int getMinGroundHeightBlocks() {
        return minGroundHeightBlocks;
    }

    public int getMaxGroundHeightBlocks() {
        return maxGroundHeightBlocks;
    }

    public int getMaxSlopeBlocks() {
        return maxSlopeBlocks;
    }

    public ObjectArrayList<LayoutStepStruct> getSteps() {
        return steps;
    }

    public LayoutRoadKind getLink() {
        return link;
    }

    public int getReachBlocks() {
        return reachBlocks;
    }
}
