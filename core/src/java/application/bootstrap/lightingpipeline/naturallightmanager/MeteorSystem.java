package application.bootstrap.lightingpipeline.naturallightmanager;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.lightingpipeline.LightingSetting;
import application.bootstrap.lightingpipeline.meteor.MeteorStruct;
import application.bootstrap.universepipeline.planet.MeteorShowerStruct;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.universepipeline.util.PlanetUniformUtility;
import application.bootstrap.universepipeline.util.SpaceFrameUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.mathematics.vectors.Vector4;

class MeteorSystem extends SystemPackage {

    /*
     * Lets the played planet's meteor showers fall. While the calendar stands
     * inside a shower's days its meteors are lit at random, as many an hour of
     * the clock as the shower brings that day, few at its ends and most in its
     * middle, each streaming away from the shower's radiant to any side. A
     * meteor burns in air, so the thinner a planet's air the fewer are seen,
     * and none without any. They fall over the whole star sphere, and the sky
     * shows those above its own horizon at night.
     */

    // Internal
    private ClockManager clockManager;
    private WorldManager worldManager;
    private SpaceManager spaceManager;

    // Meteors
    private MeteorStruct[] meteorStructs;
    private double lastCalendarDay;
    private double owed;

    // Output
    private Vector4[] heads;
    private Vector4[] tails;
    private int count;

    // Scratch
    private Vector3Double side;

    // Internal \\

    @Override
    protected void create() {

        // Meteors
        this.meteorStructs = new MeteorStruct[LightingSetting.SKY_MAX_METEORS];

        for (int i = 0; i < meteorStructs.length; i++)
            meteorStructs[i] = new MeteorStruct();

        // Output
        this.heads = PlanetUniformUtility.createVectors(LightingSetting.SKY_MAX_METEORS);
        this.tails = PlanetUniformUtility.createVectors(LightingSetting.SKY_MAX_METEORS);

        // Scratch
        this.side = new Vector3Double();
    }

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.worldManager = get(WorldManager.class);
        this.spaceManager = get(SpaceManager.class);
    }

    // Update \\

    void advance() {

        WorldHandle worldHandle = worldManager.getActiveWorld();
        MeteorShowerStruct[] meteorShowerStructs = worldHandle.getMeteorShowers();
        double calendarDay = clockManager.getCalendarDay();
        double hours = (calendarDay - lastCalendarDay) * clockManager.getCalendarHandle().getHoursPerDay();

        this.lastCalendarDay = calendarDay;

        for (int i = 0; i < meteorShowerStructs.length; i++)
            fall(
                    meteorShowerStructs[i], calendarDay, hours * worldHandle.getAtmosphere().getSkyThickness());

        pack(spaceManager.getBody(worldHandle).getEquator());
    }

    private void fall(MeteorShowerStruct meteorShowerStruct, double calendarDay, double hours) {

        double strength = resolveStrength(meteorShowerStruct, calendarDay);

        if (strength <= 0.0 || hours <= 0.0 || hours > LightingSetting.METEOR_LONGEST_STEP_HOURS)
            return;

        this.owed += meteorShowerStruct.getHourlyCount() * strength * hours;

        while (owed >= 1.0) {
            light(meteorShowerStruct);
            this.owed--;
        }
    }

    private double resolveStrength(MeteorShowerStruct meteorShowerStruct, double calendarDay) {

        CalendarHandle calendarHandle = clockManager.getCalendarHandle();
        int daysPerYear = calendarHandle.getTotalDaysInYear();
        double startDay = calendarHandle.getDayOfYearZeroIndexed(
                meteorShowerStruct.getStartMonth(), meteorShowerStruct.getStartDayOfMonth());
        double since = (calendarDay % daysPerYear - startDay + daysPerYear) % daysPerYear;

        if (since >= meteorShowerStruct.getDays())
            return 0.0;

        return Math.sin(since / meteorShowerStruct.getDays() * Math.PI);
    }

    // Light \\

    private void light(MeteorShowerStruct meteorShowerStruct) {
        for (int i = 0; i < meteorStructs.length; i++)
            if (!meteorStructs[i].isAlight()) {
                light(meteorStructs[i], meteorShowerStruct.getRadiant());
                return;
            }
    }

    private void light(MeteorStruct meteorStruct, Vector3Double radiant) {

        ThreadLocalRandom random = ThreadLocalRandom.current();
        double startAngle = random.nextDouble(
                LightingSetting.METEOR_NEAREST_RADIANS, LightingSetting.METEOR_FARTHEST_RADIANS);
        double foreshortening = Math.sin(startAngle);

        resolveSide(radiant, random.nextDouble() * EngineSetting.FULL_TURN_RADIANS_DOUBLE);

        meteorStruct.light(
                radiant,
                side,
                startAngle,
                random.nextDouble(LightingSetting.METEOR_SHORTEST_RADIANS, LightingSetting.METEOR_LONGEST_RADIANS)
                * foreshortening,
                LightingSetting.METEOR_TRAIL_RADIANS * foreshortening,
                random.nextFloat(LightingSetting.METEOR_SHORTEST_SECONDS, LightingSetting.METEOR_LONGEST_SECONDS),
                random.nextFloat(LightingSetting.METEOR_FAINTEST_LIGHT, 1f));
    }

    private void resolveSide(Vector3Double radiant, double turn) {

        double flat = Math.sqrt(radiant.x * radiant.x + radiant.y * radiant.y);
        double eastX = flat > 0.0 ? -radiant.y / flat : 1.0;
        double eastY = flat > 0.0 ? radiant.x / flat : 0.0;
        double cosTurn = Math.cos(turn);
        double sinTurn = Math.sin(turn);

        side.set(
                eastX * cosTurn - radiant.z * eastY * sinTurn,
                eastY * cosTurn + radiant.z * eastX * sinTurn,
                (radiant.x * eastY - radiant.y * eastX) * sinTurn);
    }

    // Pack \\

    private void pack(Matrix3Double equator) {

        this.count = 0;

        for (int i = 0; i < meteorStructs.length; i++) {

            MeteorStruct meteorStruct = meteorStructs[i];

            if (!meteorStruct.isAlight())
                continue;

            meteorStruct.pack(LightingSetting.METEOR_WIDTH_RADIANS, heads[count], tails[count]);
            turnToSystem(equator, heads[count]);
            turnToSystem(equator, tails[count]);
            meteorStruct.advance(internal.getDeltaTime());
            this.count++;
        }
    }

    private void turnToSystem(Matrix3Double equator, Vector4 place) {

        SpaceFrameUtility.turnOut(equator, place.x, place.y, place.z, side);
        place.set((float) side.x, (float) side.y, (float) side.z, place.w);
    }

    // Accessible \\

    Vector4[] getHeads() {
        return heads;
    }

    Vector4[] getTails() {
        return tails;
    }

    int getCount() {
        return count;
    }
}
