package application.bootstrap.worldpipeline.passagemanager;

import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructPassageStruct;
import application.bootstrap.worldpipeline.layout.LayoutExitStruct;
import application.bootstrap.worldpipeline.layout.LayoutRandomStruct;
import application.bootstrap.worldpipeline.passage.PassageFeatureStruct;
import application.bootstrap.worldpipeline.passage.PassageStandStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import engine.root.AsyncContainerPackage;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class PassagePlanAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for planning one passage: what is planned and where it may reach, the site surveyed for
     * a way across it and for water to lead in, the line being laid with the land, floor, width and height at
     * every point, its walls, its stream, and what is stood along it, with the stretches of floor, ledge and rim
     * already taken. A plan allocates only what it hands back.
     */

    // Plan
    WorldHandle worldHandle;
    ConstructHandle constructHandle;
    ConstructPassageStruct constructPassageStruct;
    ArchitectureHandle architectureHandle;
    LayoutRandomStruct layoutRandomStruct;
    LayoutExitStruct fromLayoutExitStruct;
    LayoutExitStruct toLayoutExitStruct;
    long seed;
    int depth;

    // Shape
    int depthBlocks;
    int ledgeBlocks;
    int chamberRadiusBlocks;
    int chamberHeightBlocks;

    // Site
    double centerX;
    double centerZ;
    double radiusBlocks;
    TerrainSurfaceSampleStruct terrainSurfaceSampleStruct;

    // Survey
    int surveySide;
    FloatArrayList surveyGround;
    FloatArrayList surveyLevel;
    BooleanArrayList surveyWet;
    double siteAngle;
    double siteLength;
    double siteX;
    double siteZ;

    // Points
    DoubleArrayList pointX;
    DoubleArrayList pointZ;
    FloatArrayList distances;
    FloatArrayList ground;
    BooleanArrayList wet;
    FloatArrayList floor;
    FloatArrayList halfWidth;
    FloatArrayList top;
    int deepPoint;
    boolean surfaced;

    // Walls
    int baseY;
    float[][] wallRunBlocks;
    int ledgeY;

    // Stream
    float streamStart;
    float pool;
    float[] streamOffset;
    int streamSide;
    RoadPathStruct feederRoadPathStruct;
    DoubleArrayList feederX;
    DoubleArrayList feederZ;

    // Features
    ObjectArrayList<PassageFeatureStruct> features;
    ObjectArrayList<LayoutExitStruct> exits;
    ObjectArrayList<PassageStandStruct> stands;

    // Taken
    IntArrayList takenLanes;
    IntArrayList takenSides;
    FloatArrayList takenStarts;
    FloatArrayList takenEnds;

    // Internal \\

    @Override
    protected void create() {

        // Site
        this.terrainSurfaceSampleStruct = new TerrainSurfaceSampleStruct();

        // Survey
        this.surveyGround = new FloatArrayList();
        this.surveyLevel = new FloatArrayList();
        this.surveyWet = new BooleanArrayList();

        // Points
        this.pointX = new DoubleArrayList();
        this.pointZ = new DoubleArrayList();
        this.distances = new FloatArrayList();
        this.ground = new FloatArrayList();
        this.wet = new BooleanArrayList();
        this.floor = new FloatArrayList();
        this.halfWidth = new FloatArrayList();
        this.top = new FloatArrayList();

        // Stream
        this.feederX = new DoubleArrayList();
        this.feederZ = new DoubleArrayList();

        // Features
        this.features = new ObjectArrayList<>();
        this.exits = new ObjectArrayList<>();
        this.stands = new ObjectArrayList<>();

        // Taken
        this.takenLanes = new IntArrayList();
        this.takenSides = new IntArrayList();
        this.takenStarts = new FloatArrayList();
        this.takenEnds = new FloatArrayList();
    }

    // Management \\

    void clearLine() {

        pointX.clear();
        pointZ.clear();
        distances.clear();
        ground.clear();
        wet.clear();
        floor.clear();
        halfWidth.clear();
        top.clear();
    }

    // Accessible \\

    @Override
    public void reset() {

        worldHandle = null;
        constructHandle = null;
        constructPassageStruct = null;
        architectureHandle = null;
        layoutRandomStruct = null;
        fromLayoutExitStruct = null;
        toLayoutExitStruct = null;
        terrainSurfaceSampleStruct.getBlend().reset();
        surveySide = 0;
        surveyGround.clear();
        surveyLevel.clear();
        surveyWet.clear();
        clearLine();
        wallRunBlocks = null;
        streamOffset = null;
        feederRoadPathStruct = null;
        feederX.clear();
        feederZ.clear();
        features.clear();
        exits.clear();
        stands.clear();
        takenLanes.clear();
        takenSides.clear();
        takenStarts.clear();
        takenEnds.clear();
    }
}
