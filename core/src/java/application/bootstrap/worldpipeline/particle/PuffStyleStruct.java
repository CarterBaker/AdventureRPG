package application.bootstrap.worldpipeline.particle;

import engine.graphics.color.Color;
import engine.root.StructPackage;

public class PuffStyleStruct extends StructPackage {

    /*
     * How the flakes of one kind of puff look and fly: their colour, the pull on them in metres per second squared,
     * below zero for what rises as steam does and none for what an explosion throws out every way, how much they glow
     * of themselves, and how long they last and how large they are against a flake of snow. Held by whatever throws
     * them up and never changed.
     */

    // Look
    private final Color color;
    private final float glow;
    private final float sizeScale;

    // Flight
    private final float gravity;
    private final float lifeScale;

    // Constructor \\

    public PuffStyleStruct(Color color, float glow, float gravity, float lifeScale, float sizeScale) {

        // Look
        this.color = color;
        this.glow = glow;
        this.sizeScale = sizeScale;

        // Flight
        this.gravity = gravity;
        this.lifeScale = lifeScale;
    }

    // Accessible \\

    public Color getColor() {
        return color;
    }

    public float getGlow() {
        return glow;
    }

    public float getSizeScale() {
        return sizeScale;
    }

    public float getGravity() {
        return gravity;
    }

    public float getLifeScale() {
        return lifeScale;
    }
}
