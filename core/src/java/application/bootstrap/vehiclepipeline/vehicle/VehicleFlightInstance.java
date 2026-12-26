package application.bootstrap.vehiclepipeline.vehicle;

import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.vehiclepipeline.VehicleSetting;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

public class VehicleFlightInstance extends InstancePackage {

    /*
     * What one flying vehicle is doing beyond what any vehicle does: whether it rests on the ground or the sea or hangs
     * in the air, how hard its engines burn, how far its landing gear is down, how far its shield is raised and how
     * much of it is left, where it was last struck and how long ago, how badly it is hurt, which cells aboard the air
     * outside has reached and whether that has to be worked out again, where its lasers point and how lately they
     * fired, what its navigation table shows, the planet someone looks at over it and the one its course is laid for,
     * how it is steered there, and the last thing it has to tell whoever is aboard. Glows are what it lights up this
     * frame, eight floats each: from, to, half the width and which glow. Held by every vehicle, and at rest on those
     * that never fly.
     */

    // Flight
    private boolean landed;
    private boolean touching;
    private float effort;
    private float restSeconds;
    private float sinkSpeed;

    // Gear
    private boolean gearDown;
    private float gearOpening;

    // Shield
    private boolean shieldUp;
    private float shieldRaise;
    private float shieldCharge;
    private float damage;
    private float[] shieldImpacts;
    private int shieldImpactCursor;

    // Air
    private long[] openAir;
    private boolean airStale;
    private boolean outsideBreathable;

    // Lasers
    private float laserYaw;
    private float laserPitch;
    private float laserClock;
    private float laserReach;

    // Course
    private boolean wideChart;
    private SpaceBodyStruct sightedSpaceBodyStruct;
    private SpaceBodyStruct courseSpaceBodyStruct;
    private float guideWheel;
    private float guideLift;

    // Glow
    private FloatArrayList glows;

    // Notice
    private String notice;

    // Internal \\

    @Override
    protected void create() {

        // Flight
        this.landed = true;

        // Shield
        this.shieldCharge = 1f;
        this.shieldImpacts = new float[VehicleSetting.SHIELD_IMPACTS * VehicleSetting.SHIELD_IMPACT_FLOATS];
        ageShieldImpacts(1f);

        // Air
        this.airStale = true;
        this.outsideBreathable = true;

        // Lasers
        this.laserClock = VehicleSetting.LASER_RELOAD_SECONDS;

        // Glow
        this.glows = new FloatArrayList();
    }

    // Constructor \\

    public void constructor(VehicleHandle vehicleHandle) {
        this.openAir = new long[vehicleHandle.getFlight().getAir().getWordCount()];
    }

    // Flight \\

    public void setLanded(boolean landed) {
        this.landed = landed;
    }

    public void setTouching(boolean touching) {
        this.touching = touching;
    }

    public void setEffort(float effort) {
        this.effort = effort;
    }

    public void setRestSeconds(float restSeconds) {
        this.restSeconds = restSeconds;
    }

    public void setSinkSpeed(float sinkSpeed) {
        this.sinkSpeed = sinkSpeed;
    }

    // Gear \\

    public void setGearDown(boolean gearDown) {
        this.gearDown = gearDown;
    }

    public void setGearOpening(float gearOpening) {
        this.gearOpening = gearOpening;
    }

    // Shield \\

    public void setShieldUp(boolean shieldUp) {
        this.shieldUp = shieldUp;
    }

    public void setShieldRaise(float shieldRaise) {
        this.shieldRaise = shieldRaise;
    }

    public void setShieldCharge(float shieldCharge) {
        this.shieldCharge = shieldCharge;
    }

    public void setDamage(float damage) {
        this.damage = damage;
    }

    public void addShieldImpact(float x, float y, float z) {

        int slot = shieldImpactCursor * VehicleSetting.SHIELD_IMPACT_FLOATS;

        shieldImpacts[slot + VehicleSetting.SHIELD_IMPACT_X] = x;
        shieldImpacts[slot + VehicleSetting.SHIELD_IMPACT_Y] = y;
        shieldImpacts[slot + VehicleSetting.SHIELD_IMPACT_Z] = z;
        shieldImpacts[slot + VehicleSetting.SHIELD_IMPACT_AGE] = 0f;

        this.shieldImpactCursor = (shieldImpactCursor + 1) % VehicleSetting.SHIELD_IMPACTS;
    }

    public void ageShieldImpacts(float share) {
        for (int slot = VehicleSetting.SHIELD_IMPACT_AGE; slot < shieldImpacts.length;
                slot += VehicleSetting.SHIELD_IMPACT_FLOATS)
            shieldImpacts[slot] = Math.min(1f, shieldImpacts[slot] + share);
    }

    // Air \\

    public void setAirStale(boolean airStale) {
        this.airStale = airStale;
    }

    public void setOutsideBreathable(boolean outsideBreathable) {
        this.outsideBreathable = outsideBreathable;
    }

    // Lasers \\

    public void aimLasers(float laserYaw, float laserPitch, float laserReach) {

        this.laserYaw = laserYaw;
        this.laserPitch = laserPitch;
        this.laserReach = laserReach;
    }

    public void setLaserClock(float laserClock) {
        this.laserClock = laserClock;
    }

    // Course \\

    public void setWideChart(boolean wideChart) {
        this.wideChart = wideChart;
    }

    public void setSightedBody(SpaceBodyStruct sightedSpaceBodyStruct) {
        this.sightedSpaceBodyStruct = sightedSpaceBodyStruct;
    }

    public void setCourse(SpaceBodyStruct courseSpaceBodyStruct) {

        this.courseSpaceBodyStruct = courseSpaceBodyStruct;
        guide(0f, 0f);
    }

    public void guide(float guideWheel, float guideLift) {

        this.guideWheel = guideWheel;
        this.guideLift = guideLift;
    }

    // Glow \\

    public void addGlow(
            float fromX,
            float fromY,
            float fromZ,
            float toX,
            float toY,
            float toZ,
            float halfWidth,
            int glow) {

        glows.add(fromX);
        glows.add(fromY);
        glows.add(fromZ);
        glows.add(toX);
        glows.add(toY);
        glows.add(toZ);
        glows.add(halfWidth);
        glows.add(glow);
    }

    public void addGlow(Vector3 place, float halfWidth, int glow) {
        addGlow(place.x, place.y, place.z, place.x, place.y, place.z, halfWidth, glow);
    }

    // Notice \\

    public void tell(String notice) {
        this.notice = notice;
    }

    public String takeNotice() {

        String told = notice;

        this.notice = null;

        return told;
    }

    // Accessible \\

    public boolean isLanded() {
        return landed;
    }

    public boolean isTouching() {
        return touching;
    }

    public float getEffort() {
        return effort;
    }

    public float getRestSeconds() {
        return restSeconds;
    }

    public float getSinkSpeed() {
        return sinkSpeed;
    }

    public boolean isGearDown() {
        return gearDown;
    }

    public float getGearOpening() {
        return gearOpening;
    }

    public boolean isShieldUp() {
        return shieldUp;
    }

    public float getShieldRaise() {
        return shieldRaise;
    }

    public boolean isShielded() {
        return shieldRaise > EngineSetting.HALF && shieldCharge > 0f;
    }

    public float getShieldCharge() {
        return shieldCharge;
    }

    public float getDamage() {
        return damage;
    }

    public float getShieldImpact(int impact, int field) {
        return shieldImpacts[impact * VehicleSetting.SHIELD_IMPACT_FLOATS + field];
    }

    public long[] getOpenAir() {
        return openAir;
    }

    public boolean isAirStale() {
        return airStale;
    }

    public boolean isOutsideBreathable() {
        return outsideBreathable;
    }

    public float getLaserYaw() {
        return laserYaw;
    }

    public float getLaserPitch() {
        return laserPitch;
    }

    public float getLaserClock() {
        return laserClock;
    }

    public float getLaserReach() {
        return laserReach;
    }

    public boolean isWideChart() {
        return wideChart;
    }

    public SpaceBodyStruct getSightedBody() {
        return sightedSpaceBodyStruct;
    }

    public SpaceBodyStruct getCourse() {
        return courseSpaceBodyStruct;
    }

    public float getGuideWheel() {
        return guideWheel;
    }

    public float getGuideLift() {
        return guideLift;
    }

    public FloatArrayList getGlows() {
        return glows;
    }
}
