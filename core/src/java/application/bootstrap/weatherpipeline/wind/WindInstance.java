package application.bootstrap.weatherpipeline.wind;

import application.bootstrap.weatherpipeline.climate.AirStruct;
import engine.root.InstancePackage;
import engine.util.mathematics.vectors.Vector3;

public class WindInstance extends InstancePackage {

    /*
     * One grid's own local wind state — direction and speed. Owned directly
     * by GridInstance so every window's location tracks its own wind
     * independently.
     */

    // Air
    private AirStruct airStruct;
    private float airX;
    private float airZ;

    // Wind
    private Vector3 localWindDirection;
    private float localWindSpeed;

    // Internal \\

    @Override
    protected void create() {

        // Air
        this.airStruct = new AirStruct();

        // Wind
        this.localWindDirection = new Vector3();
    }

    // Constructor \\

    public void constructor() {

        this.localWindDirection.set(0f, 0f, 0f);
        this.localWindSpeed = 0f;
    }

    // Air \\

    public void turnAir(double northHeading) {

        float cosHeading = (float) Math.cos(northHeading);
        float sinHeading = (float) Math.sin(northHeading);

        this.airX = airStruct.getWindNorth() * sinHeading - airStruct.getWindEast() * cosHeading;
        this.airZ = airStruct.getWindNorth() * cosHeading + airStruct.getWindEast() * sinHeading;
    }

    public AirStruct getAir() {
        return airStruct;
    }

    public float getAirX() {
        return airX;
    }

    public float getAirZ() {
        return airZ;
    }

    // Local Wind \\

    public void setLocalWindDirection(float x, float y, float z) {
        localWindDirection.set(x, y, z);
    }

    public Vector3 getLocalWindDirection() {
        return localWindDirection;
    }

    public void setLocalWindSpeed(float localWindSpeed) {
        this.localWindSpeed = localWindSpeed;
    }

    public float getLocalWindSpeed() {
        return localWindSpeed;
    }
}
