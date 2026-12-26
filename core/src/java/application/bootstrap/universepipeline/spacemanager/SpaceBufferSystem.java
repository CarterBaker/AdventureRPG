package application.bootstrap.universepipeline.spacemanager;

import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.planet.PlanetAtmosphereStruct;
import application.bootstrap.universepipeline.planet.PlanetRingStruct;
import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.space.SpaceFrameStruct;
import application.bootstrap.universepipeline.util.PlanetUniformUtility;
import application.bootstrap.universepipeline.util.SpaceFrameUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.grid.GridInstance;
import engine.assets.image.Pixmap;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class SpaceBufferSystem extends SystemPackage {

    /*
     * Hands the sky every planet of the star system, and every moon with a
     * ground of its own, as a grid's camera sees it. Each body goes into the
     * grid's SpaceData UBO, the farthest first so a nearer one covers it:
     * where it stands in its own radii, those swollen while it is far, which
     * way its sun lies, how bright a point it makes from afar, none at all
     * from out among the stars, the color of its air and the turn that finds a
     * place on its ground, marked on a moon of the planet the grid stands on,
     * whose picture its globe gives way to there. With them go the rings of
     * whichever ringed planet stands largest and the ground painted under a
     * ship near one. The overviews of every planet share one texture, a row to
     * a body, its six faces side by side, made anew for each star system.
     */

    // Internal
    private TextureManager textureManager;
    private UBOManager uboManager;

    // Globes
    private int globeTexture;

    // Order
    private SpaceBodyStruct[] sortedSpaceBodyStructs;
    private double[] sortedDistances;

    // Buffer
    private Vector4[] places;
    private Vector4[] suns;
    private Vector4[] airs;
    private Vector4[] turns;
    private Vector4[] ringSpans;
    private Vector4[] ringColors;
    private Vector4 ringPlace;
    private Vector4 ringPole;
    private Vector4 groundCenter;
    private Vector4 groundAxisS;
    private Vector4 groundAxisT;
    private Vector4 view;

    // Scratch
    private Vector3Double offsetScratch;
    private Vector3Double turnScratch;

    // Internal \\

    @Override
    protected void create() {

        // Order
        this.sortedSpaceBodyStructs = new SpaceBodyStruct[UniverseSetting.SPACE_MAX_BODIES];
        this.sortedDistances = new double[UniverseSetting.SPACE_MAX_BODIES];

        // Buffer
        this.places = PlanetUniformUtility.createVectors(UniverseSetting.SPACE_MAX_BODIES);
        this.suns = PlanetUniformUtility.createVectors(UniverseSetting.SPACE_MAX_BODIES);
        this.airs = PlanetUniformUtility.createVectors(UniverseSetting.SPACE_MAX_BODIES);
        this.turns = PlanetUniformUtility.createVectors(UniverseSetting.SPACE_TURN_ROWS);
        this.ringSpans = PlanetUniformUtility.createVectors(UniverseSetting.PLANET_MAX_RINGS);
        this.ringColors = PlanetUniformUtility.createVectors(UniverseSetting.PLANET_MAX_RINGS);
        this.ringPlace = new Vector4();
        this.ringPole = new Vector4();
        this.groundCenter = new Vector4();
        this.groundAxisS = new Vector4();
        this.groundAxisT = new Vector4();
        this.view = new Vector4();

        // Scratch
        this.offsetScratch = new Vector3Double();
        this.turnScratch = new Vector3Double();
    }

    @Override
    protected void get() {

        this.textureManager = get(TextureManager.class);
        this.uboManager = get(UBOManager.class);
    }

    // Globes \\

    void paintGlobes(ObjectArrayList<SpaceBodyStruct> spaceBodyStructs) {

        int side = WorldSetting.WORLD_MAP_PAGE_TEXELS;
        int width = side * WorldSetting.GLOBE_FACE_COUNT;

        if (globeTexture != EngineSetting.GL_HANDLE_NONE)
            textureManager.deleteTexture2D(globeTexture);

        this.globeTexture = textureManager.createTexture2D(
                width, side * spaceBodyStructs.size(), EngineSetting.GL_CLAMP_TO_EDGE, EngineSetting.GL_LINEAR);

        for (int i = 0; i < spaceBodyStructs.size(); i++) {

            Pixmap overview = spaceBodyStructs.get(i).getWorldHandle().getMap().getOverview();

            if (overview != null && overview.getHeight() == side)
                textureManager.updateTexture2D(globeTexture, 0, i * side, width, side, overview.getPixels());
        }
    }

    // Push \\

    void push(
            GridInstance gridInstance,
            ObjectArrayList<SpaceBodyStruct> spaceBodyStructs,
            SpaceFrameStruct spaceFrameStruct,
            SpaceBodyStruct homeSpaceBodyStruct,
            SpaceGroundBranch spaceGroundBranch,
            double lightYear) {

        sort(spaceBodyStructs, spaceFrameStruct);
        ringPlace.set(0f, 0f, 0f, UniverseSetting.SPACE_BODY_NONE);

        float shown = 1f - CurveUtility.smoothstep(
                UniverseSetting.STAR_SIGHT_FIRST_LIGHT_YEARS, UniverseSetting.STAR_SIGHT_LAST_LIGHT_YEARS,
                (float) (spaceFrameStruct.getPlace().length() / lightYear));
        double ringReach = UniverseSetting.SPACE_RING_FARTHEST_RADII;
        int homeSlot = 0;
        int groundSlot = UniverseSetting.SPACE_BODY_NONE;
        int ringCount = 0;

        for (int slot = 0; slot < spaceBodyStructs.size(); slot++) {

            SpaceBodyStruct spaceBodyStruct = sortedSpaceBodyStructs[slot];
            PlanetRingStruct[] planetRingStructs = spaceBodyStruct.getWorldHandle().getRings();
            double reach = sortedDistances[slot] / spaceBodyStruct.getRadius();

            packBody(slot, spaceBodyStruct, spaceFrameStruct, spaceBodyStruct.getParent() == homeSpaceBodyStruct,
                    shown);

            if (spaceBodyStruct == homeSpaceBodyStruct)
                homeSlot = slot;

            if (spaceBodyStruct == spaceGroundBranch.getPaintedBody())
                groundSlot = slot;

            if (planetRingStructs.length == 0 || reach >= ringReach)
                continue;

            ringReach = reach;
            ringCount = planetRingStructs.length;
            packRings(slot, spaceBodyStruct, planetRingStructs, spaceFrameStruct);
        }

        packGround(groundSlot, spaceGroundBranch);
        view.set(spaceBodyStructs.size(), homeSlot, ringCount, 0f);
        pushBuffer(gridInstance.getSpaceDataUBO());
    }

    private void sort(ObjectArrayList<SpaceBodyStruct> spaceBodyStructs, SpaceFrameStruct spaceFrameStruct) {
        for (int i = 0; i < spaceBodyStructs.size(); i++) {

            SpaceBodyStruct spaceBodyStruct = spaceBodyStructs.get(i);
            double distance = offsetScratch.set(spaceBodyStruct.getPlace())
                    .subtract(spaceFrameStruct.getPlace()).length();
            int slot = i;

            while (slot > 0 && sortedDistances[slot - 1] < distance) {
                sortedDistances[slot] = sortedDistances[slot - 1];
                sortedSpaceBodyStructs[slot] = sortedSpaceBodyStructs[slot - 1];
                slot--;
            }

            sortedDistances[slot] = distance;
            sortedSpaceBodyStructs[slot] = spaceBodyStruct;
        }
    }

    private void packBody(
            int slot,
            SpaceBodyStruct spaceBodyStruct,
            SpaceFrameStruct spaceFrameStruct,
            boolean homeMoon,
            float shown) {

        Matrix3Double basis = spaceFrameStruct.getBasis();
        double radius = spaceBodyStruct.getRadius()
                * SpaceFrameUtility.resolveSwell(sortedDistances[slot] / spaceBodyStruct.getRadius());
        Vector3Double place = spaceBodyStruct.getPlace();
        PlanetAtmosphereStruct planetAtmosphereStruct = spaceBodyStruct.getWorldHandle().getAtmosphere();

        offsetScratch.set(place).subtract(spaceFrameStruct.getPlace());
        turnInto(basis, offsetScratch, 1.0 / radius, spaceBodyStruct.getBodyIndex(), places[slot]);
        turnInto(basis, place, -1.0 / spaceBodyStruct.getStarDistance(),
                resolvePointLight(sortedDistances[slot], spaceBodyStruct, shown), suns[slot]);

        Vector3 scattering = planetAtmosphereStruct.getScattering();
        float strongest = Math.max(
                UniverseSetting.SPACE_AIR_LEAST_SCATTERING,
                Math.max(scattering.x, Math.max(scattering.y, scattering.z)));

        airs[slot].set(scattering.x / strongest, scattering.y / strongest, scattering.z / strongest,
                Math.min(1f, planetAtmosphereStruct.getSkyThickness()));
        packTurn(slot * EngineSetting.AXIS_COUNT, basis, spaceBodyStruct.getGlobe(), homeMoon ? 1f : 0f);
    }

    private float resolvePointLight(double distance, SpaceBodyStruct spaceBodyStruct, float shown) {

        double seen = spaceBodyStruct.getRadius() / (distance * spaceBodyStruct.getStarDistance());

        return shown * (float) Math.clamp(
                Math.pow(seen * UniverseSetting.SPACE_POINT_REFERENCE_METERS, UniverseSetting.SPACE_POINT_EXPONENT),
                UniverseSetting.SPACE_POINT_FAINTEST, UniverseSetting.SPACE_POINT_BRIGHTEST);
    }

    private void packTurn(int row, Matrix3Double basis, Matrix3Double globe, float mark) {
        for (int axis = 0; axis < EngineSetting.AXIS_COUNT; axis++) {

            int column = axis * EngineSetting.AXIS_COUNT;

            offsetScratch.set(
                    globe.val[column], globe.val[column + EngineSetting.AXIS_Y],
                    globe.val[column + EngineSetting.AXIS_Z]);
            turnInto(basis, offsetScratch, 1.0, mark, turns[row + axis]);
        }
    }

    private void packRings(
            int slot,
            SpaceBodyStruct spaceBodyStruct,
            PlanetRingStruct[] planetRingStructs,
            SpaceFrameStruct spaceFrameStruct) {

        Matrix3Double equator = spaceBodyStruct.getEquator();

        PlanetUniformUtility.packRings(planetRingStructs, ringSpans, ringColors);
        ringPlace.set(places[slot].x, places[slot].y, places[slot].z, slot);
        offsetScratch.set(equator.getM02(), equator.getM12(), equator.getM22());
        turnInto(spaceFrameStruct.getBasis(), offsetScratch, 1.0, 0f, ringPole);
    }

    private void packGround(int groundSlot, SpaceGroundBranch spaceGroundBranch) {

        float scale = groundSlot == UniverseSetting.SPACE_BODY_NONE
                ? 0f
                : (float) (1.0 / spaceGroundBranch.getExtent());

        pack(spaceGroundBranch.getCenter(), groundSlot, groundCenter);
        pack(spaceGroundBranch.getAxisS(), scale, groundAxisS);
        pack(spaceGroundBranch.getAxisT(), scale, groundAxisT);
    }

    private void pack(Vector3Double source, float value, Vector4 out) {
        out.set((float) source.x, (float) source.y, (float) source.z, value);
    }

    private void turnInto(Matrix3Double basis, Vector3Double source, double scale, float value, Vector4 out) {

        SpaceFrameUtility.turnIn(basis, source.x * scale, source.y * scale, source.z * scale, turnScratch);
        pack(turnScratch, value, out);
    }

    private void pushBuffer(UBOInstance uboInstance) {

        uboInstance.updateUniform(UniverseSetting.UNIFORM_SPACE_PLACES, places);
        uboInstance.updateUniform(UniverseSetting.UNIFORM_SPACE_SUNS, suns);
        uboInstance.updateUniform(UniverseSetting.UNIFORM_SPACE_AIRS, airs);
        uboInstance.updateUniform(UniverseSetting.UNIFORM_SPACE_TURNS, turns);
        uboInstance.updateUniform(UniverseSetting.UNIFORM_RING_SPANS, ringSpans);
        uboInstance.updateUniform(UniverseSetting.UNIFORM_RING_COLORS, ringColors);
        uboInstance.updateUniform(UniverseSetting.UNIFORM_RING_PLACE, ringPlace);
        uboInstance.updateUniform(UniverseSetting.UNIFORM_RING_POLE, ringPole);
        uboInstance.updateUniform(UniverseSetting.UNIFORM_GROUND_CENTER, groundCenter);
        uboInstance.updateUniform(UniverseSetting.UNIFORM_GROUND_AXIS_S, groundAxisS);
        uboInstance.updateUniform(UniverseSetting.UNIFORM_GROUND_AXIS_T, groundAxisT);
        uboInstance.updateUniform(UniverseSetting.UNIFORM_SPACE_VIEW, view);
        uboManager.push(uboInstance);
    }

    // Accessible \\

    int getGlobeTexture() {
        return globeTexture;
    }
}
