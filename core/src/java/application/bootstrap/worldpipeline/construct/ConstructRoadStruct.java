package application.bootstrap.worldpipeline.construct;

import application.bootstrap.worldpipeline.road.RoadBridgeStruct;
import application.bootstrap.worldpipeline.road.RoadTunnelStruct;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class ConstructRoadStruct extends StructPackage {

    /*
     * The road a road construct lays, built from its "road" by
     * ConstructBuilder: what it is made of and how it meets the land. Its surface draws each column from a
     * weighted mix of blocks, a shoulder may soften its edges into the
     * ground, a base fills under it where it runs above the land, and it
     * keeps a clear height over itself. Its grade is how steeply it may climb
     * per block, smoothed slopes lay half-step slabs so it ramps rather than
     * stairs, and a bridge and a tunnel, each optional, carry it over what
     * it cannot climb. Each block may be laid in an architecture's block
     * slot, RESERVED for none, so the architecture building the road chooses
     * what it is made of.
     */

    // Surface
    private final float widthBlocks;
    private final short[] surfaceBlockIDs;
    private final short[] surfaceSlotIDs;
    private final float[] surfaceCumulativeWeights;
    private final boolean smoothSlopes;

    // Edges
    private final short shoulderBlockID;
    private final short shoulderSlotID;
    private final float shoulderWidthBlocks;
    private final short baseBlockID;
    private final short baseSlotID;
    private final int clearanceBlocks;

    // Grade
    private final float maxGrade;

    // Crossings
    private final RoadBridgeStruct roadBridgeStruct;
    private final RoadTunnelStruct roadTunnelStruct;

    // Constructor \\

    public ConstructRoadStruct(
            float widthBlocks,
            short[] surfaceBlockIDs,
            short[] surfaceSlotIDs,
            float[] surfaceCumulativeWeights,
            boolean smoothSlopes,
            short shoulderBlockID,
            short shoulderSlotID,
            float shoulderWidthBlocks,
            short baseBlockID,
            short baseSlotID,
            int clearanceBlocks,
            float maxGrade,
            RoadBridgeStruct roadBridgeStruct,
            RoadTunnelStruct roadTunnelStruct) {

        // Surface
        this.widthBlocks = widthBlocks;
        this.surfaceBlockIDs = surfaceBlockIDs;
        this.surfaceSlotIDs = surfaceSlotIDs;
        this.surfaceCumulativeWeights = surfaceCumulativeWeights;
        this.smoothSlopes = smoothSlopes;

        // Edges
        this.shoulderBlockID = shoulderBlockID;
        this.shoulderSlotID = shoulderSlotID;
        this.shoulderWidthBlocks = shoulderWidthBlocks;
        this.baseBlockID = baseBlockID;
        this.baseSlotID = baseSlotID;
        this.clearanceBlocks = clearanceBlocks;

        // Grade
        this.maxGrade = maxGrade;

        // Crossings
        this.roadBridgeStruct = roadBridgeStruct;
        this.roadTunnelStruct = roadTunnelStruct;
    }

    // Accessible \\

    public float getWidthBlocks() {
        return widthBlocks;
    }

    public float getHalfWidthBlocks() {
        return widthBlocks * EngineSetting.HALF;
    }

    public short[] getSurfaceBlockIDs() {
        return surfaceBlockIDs;
    }

    public short[] getSurfaceSlotIDs() {
        return surfaceSlotIDs;
    }

    public float[] getSurfaceCumulativeWeights() {
        return surfaceCumulativeWeights;
    }

    public boolean hasSmoothSlopes() {
        return smoothSlopes;
    }

    public short getShoulderBlockID() {
        return shoulderBlockID;
    }

    public short getShoulderSlotID() {
        return shoulderSlotID;
    }

    public float getShoulderWidthBlocks() {
        return shoulderWidthBlocks;
    }

    public boolean hasShoulder() {
        return shoulderWidthBlocks > 0f;
    }

    public short getBaseBlockID() {
        return baseBlockID;
    }

    public short getBaseSlotID() {
        return baseSlotID;
    }

    public int getClearanceBlocks() {
        return clearanceBlocks;
    }

    public float getMaxGrade() {
        return maxGrade;
    }

    public RoadBridgeStruct getBridge() {
        return roadBridgeStruct;
    }

    public boolean hasBridge() {
        return roadBridgeStruct != null;
    }

    public RoadTunnelStruct getTunnel() {
        return roadTunnelStruct;
    }

    public boolean hasTunnel() {
        return roadTunnelStruct != null;
    }
}
