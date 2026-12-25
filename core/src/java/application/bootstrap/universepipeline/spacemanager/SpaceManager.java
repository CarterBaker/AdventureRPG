package application.bootstrap.universepipeline.spacemanager;

import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clock.ClockInstance;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.planet.PlanetMoonStruct;
import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.space.SpaceFrameStruct;
import application.bootstrap.universepipeline.universe.StarSystemStruct;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import application.bootstrap.universepipeline.util.SpaceFrameUtility;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.assets.camera.CameraInstance;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SpaceManager extends ManagerPackage {

    /*
     * Knows where everything in the star system being played stands. Each
     * frame every planet of the active world's star takes its place along its
     * own orbit, to the universe's scale, tilted on its equator and turned to
     * the hour, and every grid is told where its camera is among them: over
     * the ground its player stands on, or out where the ship its player rides
     * has flown. Out there the ship's own place aims the sun and the moons, so
     * space and the ground share one sky. Planets near a camera have their
     * ground painted by SpaceGroundBranch and all of them reach the sky
     * through SpaceBufferSystem. A place is found again on a planet's ground
     * through resolveGroundPlace(), which is how a ship flown in from space
     * comes down where it was aimed.
     */

    // Internal
    private ClockManager clockManager;
    private UniverseManager universeManager;
    private WorldManager worldManager;
    private WorldStreamManager worldStreamManager;
    private VehicleManager vehicleManager;

    // Branches
    private SpaceBufferSystem spaceBufferSystem;
    private SpaceGroundBranch spaceGroundBranch;

    // Bodies
    private StarSystemStruct starSystemStruct;
    private ObjectArrayList<SpaceBodyStruct> spaceBodyStructs;

    // Scale
    private double astronomicalUnit;
    private double starRadius;

    // Scratch
    private Vector3Double placeScratch;
    private Vector3Double directionScratch;
    private Vector3Double turnScratch;
    private GlobeTexelStruct globeTexelStruct;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.spaceBufferSystem = create(SpaceBufferSystem.class);
        this.spaceGroundBranch = create(SpaceGroundBranch.class);

        // Bodies
        this.spaceBodyStructs = new ObjectArrayList<>();

        // Scratch
        this.placeScratch = new Vector3Double();
        this.directionScratch = new Vector3Double();
        this.turnScratch = new Vector3Double();
        this.globeTexelStruct = new GlobeTexelStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.universeManager = get(UniverseManager.class);
        this.worldManager = get(WorldManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.vehicleManager = get(VehicleManager.class);
    }

    // Update \\

    public void advance() {

        gatherSystem(universeManager.getStarSystemFromPlanetName(worldManager.getActiveWorld().getWorldName()));

        for (int i = 0; i < spaceBodyStructs.size(); i++)
            advanceBody(spaceBodyStructs.get(i));

        vehicleManager.carryVoyages();

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();

        for (int i = 0; i < grids.size(); i++)
            advanceGrid(grids.get(i));
    }

    private void gatherSystem(StarSystemStruct activeStarSystemStruct) {

        if (activeStarSystemStruct == starSystemStruct)
            return;

        this.starSystemStruct = activeStarSystemStruct;
        this.astronomicalUnit = UniverseSetting.ASTRONOMICAL_UNIT_METERS * universeManager.getScale();
        this.starRadius = UniverseSetting.SUN_RADIUS_METERS * universeManager.getScale()
                * activeStarSystemStruct.getRadius();
        spaceBodyStructs.clear();

        ObjectArrayList<String> planetNames = universeManager.getPlanetNames();

        for (int i = 0; i < planetNames.size() && spaceBodyStructs.size() < UniverseSetting.SPACE_MAX_BODIES; i++)
            if (universeManager.getStarSystemFromPlanetName(planetNames.get(i)) == activeStarSystemStruct)
                addBody(worldManager.getWorldHandleFromWorldName(planetNames.get(i)));

        spaceBufferSystem.paintGlobes(spaceBodyStructs);
    }

    private void addBody(WorldHandle worldHandle) {

        SpaceBodyStruct spaceBodyStruct = new SpaceBodyStruct(
                worldHandle,
                spaceBodyStructs.size(),
                GlobeUtility.resolvePlanetRadiusBlocks(worldHandle),
                Math.max(
                        UniverseSetting.SPACE_MIN_CEILING_METERS,
                        worldHandle.getAtmosphere().getScaleHeight() * UniverseSetting.SPACE_CEILING_SCALE_HEIGHTS));

        SpaceFrameUtility.resolvePath(worldHandle.getOrbit(), astronomicalUnit, spaceBodyStruct.getPath());
        spaceBodyStructs.add(spaceBodyStruct);
    }

    private void advanceBody(SpaceBodyStruct spaceBodyStruct) {

        WorldHandle worldHandle = spaceBodyStruct.getWorldHandle();
        ClockHandle clockHandle = clockManager.resolveSkyClock(worldHandle);
        double longitude = worldHandle.getOrbit().getLongitude();
        double starDistance = worldHandle.getOrbit().getDistance() * clockHandle.getSolarDistance() * astronomicalUnit;
        double heading = clockHandle.getSolarLongitude() + longitude;
        double spin = CelestialUtility.resolveReferenceSiderealTime(clockHandle, worldHandle.getPlanetaryOffset())
                * EngineSetting.FULL_TURN_RADIANS_DOUBLE;

        spaceBodyStruct.setStarDistance(starDistance);
        spaceBodyStruct.setSpin(spin);
        spaceBodyStruct.getPlace().set(-Math.cos(heading) * starDistance, -Math.sin(heading) * starDistance, 0.0);
        SpaceFrameUtility.resolveEquator(
                longitude, Math.toRadians(worldHandle.getAxialTilt()), spaceBodyStruct.getEquator());
        SpaceFrameUtility.resolveGlobe(spaceBodyStruct.getEquator(), spin, spaceBodyStruct.getGlobe());
    }

    // Grids \\

    private void advanceGrid(GridInstance gridInstance) {

        SpaceBodyStruct homeSpaceBodyStruct = getBody(gridInstance.getWorldHandle());

        if (homeSpaceBodyStruct == null)
            return;

        SpaceFrameStruct spaceFrameStruct = gridInstance.getSpaceFrame();
        SpaceFrameStruct voyageSpaceFrameStruct = vehicleManager.findVoyageFrame(gridInstance.getFocalEntity());

        if (voyageSpaceFrameStruct == null)
            standOnGround(gridInstance, homeSpaceBodyStruct, spaceFrameStruct);
        else {
            spaceFrameStruct.set(voyageSpaceFrameStruct);
            aimSky(gridInstance.getClockInstance(), homeSpaceBodyStruct, spaceFrameStruct);
        }

        spaceGroundBranch.follow(findNearest(spaceFrameStruct), spaceFrameStruct);
        spaceBufferSystem.push(
                gridInstance, spaceBodyStructs, spaceFrameStruct, homeSpaceBodyStruct, spaceGroundBranch);
    }

    private void standOnGround(
            GridInstance gridInstance,
            SpaceBodyStruct homeSpaceBodyStruct,
            SpaceFrameStruct spaceFrameStruct) {

        ClockInstance clockInstance = gridInstance.getClockInstance();
        CameraInstance cameraInstance = gridInstance.getWindowInstance().getActiveCamera();
        double height = cameraInstance == null ? 0.0
                : Math.max(0.0, cameraInstance.getPosition().y - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS);

        CelestialUtility.resolveHorizonFrame(
                clockInstance.getSiderealTime(),
                CelestialUtility.resolveObserverLatitude(clockInstance.getLatitudeFactor()),
                clockInstance.getNorthHeading(),
                spaceFrameStruct.getBasis());
        liftFrame(homeSpaceBodyStruct, height, spaceFrameStruct);
    }

    private void liftFrame(SpaceBodyStruct spaceBodyStruct, double height, SpaceFrameStruct spaceFrameStruct) {

        Matrix3Double basis = spaceFrameStruct.getBasis();
        double reach = spaceBodyStruct.getRadius() + height;

        turnedBasis(spaceBodyStruct.getEquator(), basis);
        spaceFrameStruct.getPlace()
                .set(basis.getM01() * reach, basis.getM11() * reach, basis.getM21() * reach)
                .add(spaceBodyStruct.getPlace());
    }

    private void turnedBasis(Matrix3Double frame, Matrix3Double basis) {
        for (int column = 0; column < basis.val.length; column += EngineSetting.AXIS_COUNT) {

            SpaceFrameUtility.turnOut(
                    frame,
                    basis.val[column],
                    basis.val[column + EngineSetting.AXIS_Y],
                    basis.val[column + EngineSetting.AXIS_Z],
                    turnScratch);
            basis.val[column] = turnScratch.x;
            basis.val[column + EngineSetting.AXIS_Y] = turnScratch.y;
            basis.val[column + EngineSetting.AXIS_Z] = turnScratch.z;
        }
    }

    private void aimSky(
            ClockInstance clockInstance,
            SpaceBodyStruct homeSpaceBodyStruct,
            SpaceFrameStruct spaceFrameStruct) {

        double units = spaceFrameStruct.getPlace().length() / astronomicalUnit;

        clockInstance.enterSpace(
                starSystemStruct.resolveApparentScale(units), starSystemStruct.resolveBrightness(units));
        placeScratch.set(0.0, 0.0, 0.0);
        aim(spaceFrameStruct, placeScratch, clockInstance.getSunDirection());

        WorldHandle worldHandle = homeSpaceBodyStruct.getWorldHandle();
        ClockHandle clockHandle = clockManager.resolveSkyClock(worldHandle);
        double planetDistance = placeScratch.set(homeSpaceBodyStruct.getPlace())
                .subtract(spaceFrameStruct.getPlace()).length();

        for (int i = 0; i < clockHandle.getMoons().length; i++) {

            PlanetMoonStruct planetMoonStruct = clockHandle.getMoons()[i];
            Vector3Double lunarPlace = clockHandle.getLunarPlace(i);
            double reach = planetMoonStruct.getDistance() * homeSpaceBodyStruct.getRadius()
                    / clockHandle.getLunarSizeScale(i);

            SpaceFrameUtility.turnOut(
                    homeSpaceBodyStruct.getEquator(), lunarPlace.x * reach, lunarPlace.y * reach,
                    lunarPlace.z * reach, placeScratch);
            placeScratch.add(homeSpaceBodyStruct.getPlace());

            double distance = aim(spaceFrameStruct, placeScratch, clockInstance.getMoonDirection(i));

            clockInstance.setMoonSight(
                    i,
                    (float) (planetMoonStruct.getRadius() * homeSpaceBodyStruct.getRadius() / distance
                    / UniverseSetting.REFERENCE_MOON_APPARENT_SIZE),
                    distance < planetDistance);
        }
    }

    private double aim(SpaceFrameStruct spaceFrameStruct, Vector3Double place, Vector3 out) {

        place.subtract(spaceFrameStruct.getPlace());

        double distance = Math.max(1.0, place.length());

        SpaceFrameUtility.turnIn(
                spaceFrameStruct.getBasis(), place.x / distance, place.y / distance, place.z / distance, turnScratch);
        out.set((float) turnScratch.x, (float) turnScratch.y, (float) turnScratch.z);

        return distance;
    }

    // Places \\

    public void resolveFrame(
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position,
            SpaceFrameStruct out) {

        SpaceBodyStruct spaceBodyStruct = getBody(worldHandle);
        double blockX = (double) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE + position.x;
        double blockZ = (double) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE + position.z;

        resolveLevelBasis(spaceBodyStruct, blockX, blockZ, out.getBasis());

        Matrix3Double basis = out.getBasis();
        double reach = spaceBodyStruct.getRadius() + position.y - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS;

        out.getPlace().set(basis.getM01() * reach, basis.getM11() * reach, basis.getM21() * reach)
                .add(spaceBodyStruct.getPlace());
    }

    private void resolveLevelBasis(SpaceBodyStruct spaceBodyStruct, double blockX, double blockZ, Matrix3Double out) {

        WorldHandle worldHandle = spaceBodyStruct.getWorldHandle();
        double northHeading = GlobeUtility.resolveBlockNorthHeading(worldHandle, blockX, blockZ, directionScratch);

        CelestialUtility.resolveHorizonFrame(
                spaceBodyStruct.getSpin() / EngineSetting.FULL_TURN_RADIANS_DOUBLE
                + GlobeUtility.resolveLongitudeFraction(directionScratch),
                GlobeUtility.resolveLatitudeFactor(directionScratch) * EngineSetting.QUARTER_TURN_RADIANS_DOUBLE,
                northHeading,
                out);
        turnedBasis(spaceBodyStruct.getEquator(), out);
    }

    public float resolveGroundPlace(
            SpaceBodyStruct spaceBodyStruct,
            SpaceFrameStruct spaceFrameStruct,
            WorldPositionStruct out,
            Matrix3Double outBasis) {

        WorldHandle worldHandle = spaceBodyStruct.getWorldHandle();

        placeScratch.set(spaceFrameStruct.getPlace()).subtract(spaceBodyStruct.getPlace());

        double height = placeScratch.length() - spaceBodyStruct.getRadius();

        SpaceFrameUtility.turnIn(
                spaceBodyStruct.getGlobe(), placeScratch.x, placeScratch.y, placeScratch.z, directionScratch);
        directionScratch.normalize();
        GlobeUtility.locateBlock(
                worldHandle, directionScratch.x, directionScratch.y, directionScratch.z, globeTexelStruct);

        int faceBlocks = GlobeUtility.getFaceBlocks(worldHandle);
        double u = Math.clamp(globeTexelStruct.getX(), 0.0, Math.nextDown((double) faceBlocks));
        double v = Math.clamp(globeTexelStruct.getY(), 0.0, Math.nextDown((double) faceBlocks));
        double blockX = GlobeUtility.faceOriginX(globeTexelStruct.getFace(), faceBlocks) + u;
        int chunkX = (int) Math.floor(blockX / EngineSetting.CHUNK_SIZE);
        int chunkZ = (int) Math.floor(v / EngineSetting.CHUNK_SIZE);

        out.setChunkCoordinate(Coordinate2Long.pack(chunkX, chunkZ));
        out.getPosition().set(
                (float) (blockX - (double) chunkX * EngineSetting.CHUNK_SIZE),
                (float) (height + WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS),
                (float) (v - (double) chunkZ * EngineSetting.CHUNK_SIZE));
        resolveLevelBasis(spaceBodyStruct, blockX, v, outBasis);

        return resolveTurn(spaceFrameStruct.getBasis(), outBasis);
    }

    private float resolveTurn(Matrix3Double fromBasis, Matrix3Double toBasis) {

        SpaceFrameUtility.turnIn(toBasis, fromBasis.getM02(), fromBasis.getM12(), fromBasis.getM22(), turnScratch);

        return (float) Math.atan2(turnScratch.x, turnScratch.z);
    }

    // Query \\

    public SpaceBodyStruct findNearest(SpaceFrameStruct spaceFrameStruct) {

        SpaceBodyStruct nearestSpaceBodyStruct = null;
        double nearestHeight = Double.MAX_VALUE;

        for (int i = 0; i < spaceBodyStructs.size(); i++) {

            double height = resolveHeight(spaceBodyStructs.get(i), spaceFrameStruct);

            if (height >= nearestHeight)
                continue;

            nearestSpaceBodyStruct = spaceBodyStructs.get(i);
            nearestHeight = height;
        }

        return nearestSpaceBodyStruct;
    }

    public double resolveHeight(SpaceBodyStruct spaceBodyStruct, SpaceFrameStruct spaceFrameStruct) {
        return placeScratch.set(spaceFrameStruct.getPlace()).subtract(spaceBodyStruct.getPlace()).length()
                - spaceBodyStruct.getRadius();
    }

    // Accessible \\

    public SpaceBodyStruct getBody(WorldHandle worldHandle) {

        for (int i = 0; i < spaceBodyStructs.size(); i++)
            if (spaceBodyStructs.get(i).getWorldHandle() == worldHandle)
                return spaceBodyStructs.get(i);

        return null;
    }

    public ObjectArrayList<SpaceBodyStruct> getBodies() {
        return spaceBodyStructs;
    }

    public StarSystemStruct getStarSystem() {
        return starSystemStruct;
    }

    public double getAstronomicalUnit() {
        return astronomicalUnit;
    }

    public double getStarRadius() {
        return starRadius;
    }

    public int getGlobeTexture() {
        return spaceBufferSystem.getGlobeTexture();
    }

    public int getGroundTexture() {
        return spaceGroundBranch.getTexture();
    }
}
