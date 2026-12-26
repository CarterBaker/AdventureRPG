package application.bootstrap.worldpipeline.particle;

import engine.graphics.color.Color;
import engine.root.StructPackage;

public class PuffStyleStruct extends StructPackage {

    /*
     * How the flakes of one kind of puff look and fly: their colour, the pull on them in metres per second squared,
     * below zero for what rises as steam does, how much they glow of themselves, and how long they last against a flake
     * of snow. Held by whatever throws them up and never changed.
     */

    // Look
    private final Color color;
    private final float glow;

    // Flight
    private final float gravity;
    private final float lifeScale;

    // Constructor \\

    public PuffStyleStruct(Color color, float glow, float gravity, float lifeScale) {

        // Look
        this.color = color;
        this.glow = glow;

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

    public float getGravity() {
        return gravity;
    }

    public float getLifeScale() {
        return lifeScale;
    }
}
