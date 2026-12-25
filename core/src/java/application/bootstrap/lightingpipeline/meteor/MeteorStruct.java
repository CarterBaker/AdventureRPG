package application.bootstrap.lightingpipeline.meteor;

import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.mathematics.vectors.Vector4;

public class MeteorStruct extends StructPackage {

    /*
     * One meteor burning across the sky: it runs along a great circle away
     * from its shower's radiant, from one angle off it to another, over a
     * second or so, brightening and dying as it goes, its trail closing up
     * behind it. It is packed as the two ends of its trail, on the star
     * sphere, with its light and its width.
     */

    // Path
    private final Vector3Double radiant;
    private final Vector3Double side;
    private double startAngle;
    private double pathAngle;
    private double trailAngle;

    // State
    private float seconds;
    private float lifeSeconds;
    private float light;
    private boolean alight;

    // Constructor \\

    public MeteorStruct() {

        // Path
        this.radiant = new Vector3Double();
        this.side = new Vector3Double();
    }

    // Management \\

    public void light(
            Vector3Double radiant,
            Vector3Double side,
            double startAngle,
            double pathAngle,
            double trailAngle,
            float lifeSeconds,
            float light) {

        // Path
        this.radiant.set(radiant);
        this.side.set(side);
        this.startAngle = startAngle;
        this.pathAngle = pathAngle;
        this.trailAngle = trailAngle;

        // State
        this.seconds = 0f;
        this.lifeSeconds = lifeSeconds;
        this.light = light;
        this.alight = true;
    }

    public void advance(float deltaSeconds) {

        this.seconds += deltaSeconds;
        this.alight = seconds < lifeSeconds;
    }

    // Pack \\

    public void pack(float width, Vector4 outHead, Vector4 outTail) {

        double progress = seconds / lifeSeconds;
        double headAngle = startAngle + pathAngle * progress;

        packPlace(headAngle, light * (float) Math.sin(progress * Math.PI), outHead);
        packPlace(headAngle - Math.min(trailAngle, pathAngle * progress), width, outTail);
    }

    private void packPlace(double angle, float value, Vector4 out) {

        double cosAngle = Math.cos(angle);
        double sinAngle = Math.sin(angle);

        out.set(
                (float) (radiant.x * cosAngle + side.x * sinAngle),
                (float) (radiant.y * cosAngle + side.y * sinAngle),
                (float) (radiant.z * cosAngle + side.z * sinAngle),
                value);
    }

    // Accessible \\

    public boolean isAlight() {
        return alight;
    }
}
