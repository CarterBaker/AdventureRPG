package application.bootstrap.entitypipeline.race;

import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;

public class BodyPartStruct extends StructPackage {

    /*
     * One part of a race's body as it lies once dead: the bone it hangs from, which carries every bone below it that no
     * other part claims, the part it hangs on, its share of the body's weight, the balls its flesh is felt as against
     * the ground, placed from its joint at rest, and how far its joint bends each way from rest, in degrees about each
     * axis. A part that can come off has a toughness, the share of a body's health a severing blow must spend on it,
     * and the radius it is cut across. Its container is the item whose space holds what lies on the part once it lies
     * alone, and its equipment boxes are the gear that goes with it. Immutable, owned by the race.
     */

    // Identity
    private final String partName;
    private final int boneIndex;
    private final int parentIndex;

    // Body
    private final float mass;
    private final float[] points;

    // Joint
    private final Vector3 bendMin;
    private final Vector3 bendMax;

    // Severing
    private final float toughness;
    private final float cutRadius;

    // Contents
    private final String containerItemName;
    private final int[] equipmentBoxIndexes;

    // Constructor \\

    public BodyPartStruct(
            String partName,
            int boneIndex,
            int parentIndex,
            float mass,
            float[] points,
            Vector3 bendMin,
            Vector3 bendMax,
            float toughness,
            float cutRadius,
            String containerItemName,
            int[] equipmentBoxIndexes) {

        // Identity
        this.partName = partName;
        this.boneIndex = boneIndex;
        this.parentIndex = parentIndex;

        // Body
        this.mass = mass;
        this.points = points;

        // Joint
        this.bendMin = bendMin;
        this.bendMax = bendMax;

        // Severing
        this.toughness = toughness;
        this.cutRadius = cutRadius;

        // Contents
        this.containerItemName = containerItemName;
        this.equipmentBoxIndexes = equipmentBoxIndexes;
    }

    // Accessible \\

    public String getPartName() {
        return partName;
    }

    public int getBoneIndex() {
        return boneIndex;
    }

    public int getParentIndex() {
        return parentIndex;
    }

    public boolean isRoot() {
        return parentIndex == EngineSetting.INDEX_NOT_FOUND;
    }

    public float getMass() {
        return mass;
    }

    public float[] getPoints() {
        return points;
    }

    public Vector3 getBendMin() {
        return bendMin;
    }

    public Vector3 getBendMax() {
        return bendMax;
    }

    public boolean isSeverable() {
        return toughness > 0f;
    }

    public float getToughness() {
        return toughness;
    }

    public float getCutRadius() {
        return cutRadius;
    }

    public String getContainerItemName() {
        return containerItemName;
    }

    public int[] getEquipmentBoxIndexes() {
        return equipmentBoxIndexes;
    }
}
