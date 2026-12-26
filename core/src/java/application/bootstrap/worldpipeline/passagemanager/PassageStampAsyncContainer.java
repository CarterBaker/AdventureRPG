package application.bootstrap.worldpipeline.passagemanager;

import application.bootstrap.worldpipeline.passage.PassageFeatureStruct;
import application.bootstrap.worldpipeline.road.RoadQueryStruct;
import engine.root.AsyncContainerPackage;

public class PassageStampAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for cutting a passage into a chunk, a column at a time: where the column stands against
     * the line, how high the floor lies there and how far beyond its edge the column is, straight and as the rough
     * wall reads it, how near the stream runs, the features reaching it and the blocks its land is made of.
     */

    // Query
    RoadQueryStruct roadQueryStruct;
    RoadQueryStruct feederRoadQueryStruct;

    // Column
    int localX;
    int localZ;
    double x;
    double z;
    double distance;
    double offset;
    int side;
    float along;
    float halfWidth;
    int floorY;
    float floorShare;
    double beyond;
    double beyondRough;
    float floorRun;
    int groundY;
    int groundTopY;

    // Stream
    float streamEdge;
    boolean pooled;

    // Features
    PassageFeatureStruct fallPassageFeatureStruct;
    PassageFeatureStruct archPassageFeatureStruct;
    PassageFeatureStruct alcovePassageFeatureStruct;

    // Blocks
    short soilBlockID;
    short cliffBlockID;
    short bankBlockID;
    short bedBlockID;

    // Internal \\

    @Override
    protected void create() {

        this.roadQueryStruct = new RoadQueryStruct();
        this.feederRoadQueryStruct = new RoadQueryStruct();
    }
}
