package application.bootstrap.weatherpipeline.climate;

import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3Double;

public class AirStruct extends StructPackage {

    /*
     * The air over one place, given by its direction from the planet's
     * centre, at one moment: how strongly it rises, how much
     * warmer or colder than the season it is, which way it blows and how
     * hard against the planet's usual wind, and the two shares the weather is
     * picked by, how unsettled it is against all the planet's air and how
     * fast it blows against air as unsettled.
     */

    // Place
    private final Vector3Double direction;

    // Air
    private float lift;
    private float warmth;
    private float windEast;
    private float windNorth;

    // Shares
    private float severity;
    private float breeze;

    // Constructor \\

    public AirStruct() {
        this.direction = new Vector3Double();
    }

    // Management \\

    public void set(float lift, float warmth, float windEast, float windNorth) {

        this.lift = lift;
        this.warmth = warmth;
        this.windEast = windEast;
        this.windNorth = windNorth;
    }

    public void setShares(float severity, float breeze) {

        this.severity = severity;
        this.breeze = breeze;
    }

    // Accessible \\

    public Vector3Double getDirection() {
        return direction;
    }

    public float getLift() {
        return lift;
    }

    public float getWarmth() {
        return warmth;
    }

    public float getWindEast() {
        return windEast;
    }

    public float getWindNorth() {
        return windNorth;
    }

    public float getWindSpeed() {
        return (float) Math.sqrt(windEast * windEast + windNorth * windNorth);
    }

    public float getSeverity() {
        return severity;
    }

    public float getBreeze() {
        return breeze;
    }
}
