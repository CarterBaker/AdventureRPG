package application.bootstrap.worldpipeline.passage;

import engine.root.EngineSetting;
import engine.root.StructPackage;

public class PassageFeatureStruct extends StructPackage {

    /*
     * One thing standing along a planned passage: its kind, the stretch of the line it takes, the side of the line
     * it lies on, two heights and a depth read as its kind means them. An arch runs from its underside up to its
     * top, its depth its rise; a bridge's deck lies at its low height; an alcove opens from its low height to its
     * high one, its depth how far it goes in; a fall drops from its high height; a boardwalk climbs from its low
     * height to its high one along its stretch.
     */

    // Kind
    private final PassageFeatureKind passageFeatureKind;

    // Stretch
    private final float startBlocks;
    private final float endBlocks;
    private final int side;

    // Shape
    private final int lowY;
    private final int highY;
    private final float depthBlocks;

    // Constructor \\

    public PassageFeatureStruct(
            PassageFeatureKind passageFeatureKind,
            float startBlocks,
            float endBlocks,
            int side,
            int lowY,
            int highY,
            float depthBlocks) {

        // Kind
        this.passageFeatureKind = passageFeatureKind;

        // Stretch
        this.startBlocks = startBlocks;
        this.endBlocks = endBlocks;
        this.side = side;

        // Shape
        this.lowY = lowY;
        this.highY = highY;
        this.depthBlocks = depthBlocks;
    }

    // Accessible \\

    public PassageFeatureKind getKind() {
        return passageFeatureKind;
    }

    public float getStartBlocks() {
        return startBlocks;
    }

    public float getEndBlocks() {
        return endBlocks;
    }

    public int getSide() {
        return side;
    }

    public int getLowY() {
        return lowY;
    }

    public int getHighY() {
        return highY;
    }

    public float getDepthBlocks() {
        return depthBlocks;
    }

    public float getMiddleBlocks() {
        return (startBlocks + endBlocks) * EngineSetting.HALF;
    }

    public float getHalfLengthBlocks() {
        return (endBlocks - startBlocks) * EngineSetting.HALF;
    }

    public boolean reaches(float along, float marginBlocks) {
        return along >= startBlocks - marginBlocks && along <= endBlocks + marginBlocks;
    }
}
