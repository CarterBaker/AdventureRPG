package application.bootstrap.worldpipeline.layout;

import application.bootstrap.worldpipeline.architecture.ArchitectureWallStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import engine.root.StructPackage;

public class LayoutWallStruct extends StructPackage {

    /*
     * One curtain wall a layout raises: its centreline planned against the
     * land like a road, so its foot rolls with the ground, the wall it is
     * built as, and the stretches along it, by distance along the
     * centreline, left open as gates where a road passes through.
     */

    // Wall
    private final RoadPathStruct centerlineRoadPathStruct;
    private final ArchitectureWallStruct architectureWallStruct;

    // Gates
    private final float[] gateStarts;
    private final float[] gateEnds;

    // Constructor \\

    public LayoutWallStruct(
            RoadPathStruct centerlineRoadPathStruct,
            ArchitectureWallStruct architectureWallStruct,
            float[] gateStarts,
            float[] gateEnds) {

        // Wall
        this.centerlineRoadPathStruct = centerlineRoadPathStruct;
        this.architectureWallStruct = architectureWallStruct;

        // Gates
        this.gateStarts = gateStarts;
        this.gateEnds = gateEnds;
    }

    // Accessible \\

    public RoadPathStruct getCenterline() {
        return centerlineRoadPathStruct;
    }

    public ArchitectureWallStruct getWall() {
        return architectureWallStruct;
    }

    public boolean isGate(float along) {

        for (int i = 0; i < gateStarts.length; i++)
            if (along >= gateStarts[i] && along <= gateEnds[i])
                return true;

        return false;
    }
}
