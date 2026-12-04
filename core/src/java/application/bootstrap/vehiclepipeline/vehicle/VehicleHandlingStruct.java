package application.bootstrap.vehiclepipeline.vehicle;

import engine.root.StructPackage;

public class VehicleHandlingStruct extends StructPackage {

    /*
     * How one vehicle type handles, as its data tunes it. The hull's drag
     * through the water across and up its length, per block of hull under
     * water, its drag along the length following from the shape of its bow
     * and kept by its hull; how fast water floods in once the deck edge goes under and
     * how fast the crew pumps it out again; how hard its sails pull, how far
     * and how fast its yards brace and how fast a sail is set or taken in; how
     * far and how fast its rudder swings and how hard it bites; how hard its
     * motors drive and how much its envelope lifts at full inflation; and how
     * firmly its anchors hold and how much cable each can pay out, in blocks,
     * the deepest water it can reach the bottom in. Angles are radians.
     */

    // Hull
    private final float swayDrag;
    private final float heaveDrag;
    private final float floodRate;
    private final float pumpRate;

    // Rig
    private final float sailForce;
    private final float braceLimit;
    private final float braceRate;
    private final float hoistRate;

    // Steering
    private final float rudderLimit;
    private final float rudderRate;
    private final float rudderForce;

    // Drive
    private final float motorForce;
    private final float envelopeLift;

    // Anchor
    private final float anchorHold;
    private final float anchorReach;

    // Constructor \\

    public VehicleHandlingStruct(
            float swayDrag,
            float heaveDrag,
            float floodRate,
            float pumpRate,
            float sailForce,
            float braceLimit,
            float braceRate,
            float hoistRate,
            float rudderLimit,
            float rudderRate,
            float rudderForce,
            float motorForce,
            float envelopeLift,
            float anchorHold,
            float anchorReach) {

        // Hull
        this.swayDrag = swayDrag;
        this.heaveDrag = heaveDrag;
        this.floodRate = floodRate;
        this.pumpRate = pumpRate;

        // Rig
        this.sailForce = sailForce;
        this.braceLimit = braceLimit;
        this.braceRate = braceRate;
        this.hoistRate = hoistRate;

        // Steering
        this.rudderLimit = rudderLimit;
        this.rudderRate = rudderRate;
        this.rudderForce = rudderForce;

        // Drive
        this.motorForce = motorForce;
        this.envelopeLift = envelopeLift;

        // Anchor
        this.anchorHold = anchorHold;
        this.anchorReach = anchorReach;
    }

    // Accessible \\

    public float getSwayDrag() {
        return swayDrag;
    }

    public float getHeaveDrag() {
        return heaveDrag;
    }

    public float getFloodRate() {
        return floodRate;
    }

    public float getPumpRate() {
        return pumpRate;
    }

    public float getSailForce() {
        return sailForce;
    }

    public float getBraceLimit() {
        return braceLimit;
    }

    public float getBraceRate() {
        return braceRate;
    }

    public float getHoistRate() {
        return hoistRate;
    }

    public float getRudderLimit() {
        return rudderLimit;
    }

    public float getRudderRate() {
        return rudderRate;
    }

    public float getRudderForce() {
        return rudderForce;
    }

    // Tonnes of thrust a motor drives with at full throttle per block of the disc its blades sweep
    public float getMotorForce() {
        return motorForce;
    }

    // Tonnes an envelope lifts per block of its volume, fully inflated at the sea's surface
    public float getEnvelopeLift() {
        return envelopeLift;
    }

    public float getAnchorHold() {
        return anchorHold;
    }

    // How many blocks of cable each anchor can pay out
    public float getAnchorReach() {
        return anchorReach;
    }
}
