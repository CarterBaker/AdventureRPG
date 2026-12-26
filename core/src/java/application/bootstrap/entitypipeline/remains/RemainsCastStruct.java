package application.bootstrap.entitypipeline.remains;

import engine.root.StructPackage;

public class RemainsCastStruct extends StructPackage {

    /*
     * Which body lying in the world a ray meets first, on which part of it and how far along the ray. Filled by
     * RemainsManager.cast() and reused in place by its owner.
     */

    // Hit
    private RemainsInstance remainsInstance;
    private int part;
    private float distance;

    // Management \\

    public void clear(float distance) {

        this.remainsInstance = null;
        this.distance = distance;
    }

    public void set(RemainsInstance remainsInstance, int part, float distance) {

        this.remainsInstance = remainsInstance;
        this.part = part;
        this.distance = distance;
    }

    // Accessible \\

    public boolean isHit() {
        return remainsInstance != null;
    }

    public RemainsInstance getRemains() {
        return remainsInstance;
    }

    public int getPart() {
        return part;
    }

    public float getDistance() {
        return distance;
    }
}
