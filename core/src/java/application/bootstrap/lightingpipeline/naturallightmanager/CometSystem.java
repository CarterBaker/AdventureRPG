package application.bootstrap.lightingpipeline.naturallightmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.lightingpipeline.LightingSetting;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.space.SpaceFrameStruct;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.universepipeline.universe.CometStruct;
import application.bootstrap.universepipeline.universe.StarSystemStruct;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import application.bootstrap.universepipeline.util.PlanetUniformUtility;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.mathematics.vectors.Vector4;

class CometSystem extends SystemPackage {

    /*
     * Places the comets of the star the played planet circles, each frame,
     * from the calendar. Each is found along its own ellipse, seen from where
     * the planet stands on its own, and packed for the sky while it shines
     * enough to be seen: a comet's light falls off with the square of its
     * distance from the watcher and the fourth power of its distance from the
     * star, as the star both lights it and boils off the gas that glows, so it
     * is only seen for the weeks it spends close in. Its tail always points
     * away from the star and grows as it nears it.
     */

    // Internal
    private ClockManager clockManager;
    private UniverseManager universeManager;
    private WorldManager worldManager;
    private SpaceManager spaceManager;

    // Comets
    private StarSystemStruct starSystemStruct;

    // Output
    private Vector4[] heads;
    private Vector4[] tails;
    private Vector4[] colors;
    private int count;

    // Scratch
    private Vector3Double watcherPlace;
    private Vector3Double cometPlace;
    private Vector3Double headPlace;
    private Vector3Double tailPlace;

    // Internal \\

    @Override
    protected void create() {

        // Output
        this.heads = PlanetUniformUtility.createVectors(UniverseSetting.SYSTEM_MAX_COMETS);
        this.tails = PlanetUniformUtility.createVectors(UniverseSetting.SYSTEM_MAX_COMETS);
        this.colors = PlanetUniformUtility.createVectors(UniverseSetting.SYSTEM_MAX_COMETS);

        // Scratch
        this.watcherPlace = new Vector3Double();
        this.cometPlace = new Vector3Double();
        this.headPlace = new Vector3Double();
        this.tailPlace = new Vector3Double();
    }

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.universeManager = get(UniverseManager.class);
        this.worldManager = get(WorldManager.class);
        this.spaceManager = get(SpaceManager.class);
    }

    // Update \\

    void advance(SpaceFrameStruct spaceFrameStruct) {

        this.starSystemStruct =
                universeManager.getStarSystemFromPlanetName(worldManager.getActiveWorld().getWorldName());
        this.count = 0;

        CometStruct[] cometStructs = starSystemStruct.getComets();
        double years = clockManager.getCalendarDay() / clockManager.getDaysPerYear();

        watcherPlace.set(spaceFrameStruct.getPlace()).multiply(1.0 / spaceManager.getAstronomicalUnit());

        for (int i = 0; i < cometStructs.length; i++)
            place(cometStructs[i], years);
    }

    private void place(CometStruct cometStruct, double years) {

        CelestialUtility.resolveCometPlace(cometStruct, years, cometPlace);

        double starReach = cometPlace.length();

        headPlace.set(cometPlace).subtract(watcherPlace);

        double watcherReach = headPlace.length();
        double light = cometStruct.getBrightness() * starSystemStruct.getLuminosity()
                / (starReach * starReach * starReach * starReach * watcherReach * watcherReach);

        if (light < LightingSetting.COMET_FAINTEST_LIGHT)
            return;

        double tailReach = cometStruct.getTailLength() * Math.min(1.0, 1.0 / (starReach * starReach));

        tailPlace.set(cometPlace).multiply(1.0 + tailReach / starReach).subtract(watcherPlace).normalize();
        headPlace.normalize();

        heads[count].set((float) headPlace.x, (float) headPlace.y, (float) headPlace.z,
                (float) Math.min(LightingSetting.COMET_BRIGHTEST_LIGHT, light));
        tails[count].set((float) tailPlace.x, (float) tailPlace.y, (float) tailPlace.z, 0f);
        PlanetUniformUtility.packVector(cometStruct.getColor(), 1f, colors[count]);
        this.count++;
    }

    // Accessible \\

    Vector4[] getHeads() {
        return heads;
    }

    Vector4[] getTails() {
        return tails;
    }

    Vector4[] getColors() {
        return colors;
    }

    int getCount() {
        return count;
    }
}
