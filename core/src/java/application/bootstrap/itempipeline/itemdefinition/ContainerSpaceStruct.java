package application.bootstrap.itempipeline.itemdefinition;

import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Int;

public class ContainerSpaceStruct extends StructPackage {

    /*
     * The space a container item holds, measured in sub-voxels. A space with
     * an offset lies inside the item's own model grid at that cell, so a
     * chest's contents rest inside the chest itself. A space without one is a
     * pocket: it is bigger than the item looks, so it is only ever shown in
     * the inventory's menus, as its own open box of walls textured with the
     * pocket texture. Every container carries the clearance its lid needs
     * before it opens in the world. A workshop station's space is its open
     * top: it lies over the model at its offset, and has no lid to clear. The
     * frame is what a menu showing it fits into view: the space itself, or
     * the model of a station whatever hangs over it, about a center
     * measured from the space's own corner.
     */

    // Size
    private final Vector3Int size;

    // Placement
    private final Vector3Int offset;

    // Pocket
    private final String pocketTextureName;

    // Lid
    private final LidClearanceStruct lidClearanceStruct;

    // Frame
    private final Vector3 frameCenter;
    private final float frameRadius;
    private final float frameReach;

    // Constructor \\

    public ContainerSpaceStruct(
            Vector3Int size,
            Vector3Int offset,
            String pocketTextureName,
            LidClearanceStruct lidClearanceStruct,
            ItemShapeStruct framedItemShapeStruct) {

        // Size
        this.size = size;

        // Placement
        this.offset = offset;

        // Pocket
        this.pocketTextureName = pocketTextureName;

        // Lid
        this.lidClearanceStruct = lidClearanceStruct;

        // Frame
        this.frameCenter = new Vector3(
                size.x * EngineSetting.HALF, size.y * EngineSetting.HALF, size.z * EngineSetting.HALF);

        Vector3 frameSize = new Vector3(size.x, size.y, size.z);

        if (framedItemShapeStruct != null) {
            frameSize.set(
                    framedItemShapeStruct.getSizeX(),
                    framedItemShapeStruct.getSizeY(),
                    framedItemShapeStruct.getSizeZ());
            frameCenter.set(
                    framedItemShapeStruct.getOffsetX() - offset.x + frameSize.x * EngineSetting.HALF,
                    framedItemShapeStruct.getOffsetY() - offset.y + frameSize.y * EngineSetting.HALF,
                    framedItemShapeStruct.getOffsetZ() - offset.z + frameSize.z * EngineSetting.HALF);
        }

        this.frameRadius = (float) Math.sqrt(frameSize.x * frameSize.x + frameSize.y * frameSize.y
                + frameSize.z * frameSize.z) * EngineSetting.HALF;
        this.frameReach = Math.max(frameSize.x, frameSize.z) * EngineSetting.HALF;
    }

    // Accessible \\

    public boolean holds(ItemShapeStruct itemShapeStruct) {

        if (itemShapeStruct.getSizeY() > size.y)
            return false;

        return itemShapeStruct.getSizeX() <= size.x && itemShapeStruct.getSizeZ() <= size.z
                || itemShapeStruct.getSizeZ() <= size.x && itemShapeStruct.getSizeX() <= size.z;
    }

    public Vector3Int getSize() {
        return size;
    }

    public boolean isPocket() {
        return offset == null;
    }

    public Vector3Int getOffset() {
        return offset;
    }

    public String getPocketTextureName() {
        return pocketTextureName;
    }

    public LidClearanceStruct getLidClearance() {
        return lidClearanceStruct;
    }

    public Vector3 getFrameCenter() {
        return frameCenter;
    }

    public float getFrameRadius() {
        return frameRadius;
    }

    public float getFrameReach() {
        return frameReach;
    }
}
