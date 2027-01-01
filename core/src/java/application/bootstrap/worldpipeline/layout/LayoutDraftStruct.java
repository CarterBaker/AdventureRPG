package application.bootstrap.worldpipeline.layout;

import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.passage.PassagePathStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LayoutDraftStruct extends StructPackage {

    /*
     * A layout while it is being planned: the world and reference column it
     * is measured around, the layout it follows, null for the roads between
     * settlements, the architecture its constructs are built in, null
     * to build each as authored, the roads, passages, walls and lots laid so far, and every
     * centreline a lot must keep clear of, each with how close a lot may come
     * to it. LayoutManager fits lots against it and seals it into an
     * immutable LayoutPlanStruct once planning ends.
     */

    // World
    private final long planKey;
    private final WorldHandle worldHandle;
    private final double referenceX;
    private final double referenceZ;

    // Style
    private final LayoutHandle layoutHandle;
    private final ArchitectureHandle architectureHandle;

    // Contents
    private final ObjectArrayList<RoadPathStruct> paths;
    private final ObjectArrayList<PassagePathStruct> passages;
    private final ObjectArrayList<LayoutWallStruct> walls;
    private final ObjectArrayList<LayoutLotStruct> lots;

    // Obstacles
    private final ObjectArrayList<RoadPathStruct> obstacles;
    private final DoubleArrayList obstacleClearances;

    // Constructor \\

    public LayoutDraftStruct(
            long planKey,
            WorldHandle worldHandle,
            double referenceX,
            double referenceZ,
            LayoutHandle layoutHandle,
            ArchitectureHandle architectureHandle) {

        // World
        this.planKey = planKey;
        this.worldHandle = worldHandle;
        this.referenceX = referenceX;
        this.referenceZ = referenceZ;

        // Style
        this.layoutHandle = layoutHandle;
        this.architectureHandle = architectureHandle;

        // Contents
        this.paths = new ObjectArrayList<>();
        this.passages = new ObjectArrayList<>();
        this.walls = new ObjectArrayList<>();
        this.lots = new ObjectArrayList<>();

        // Obstacles
        this.obstacles = new ObjectArrayList<>();
        this.obstacleClearances = new DoubleArrayList();
    }

    // Management \\

    public void addPath(RoadPathStruct roadPathStruct) {
        paths.add(roadPathStruct);
    }

    public void addPassage(PassagePathStruct passagePathStruct) {
        passages.add(passagePathStruct);
    }

    public void addWall(LayoutWallStruct layoutWallStruct) {
        walls.add(layoutWallStruct);
    }

    public void addLot(LayoutLotStruct layoutLotStruct) {
        lots.add(layoutLotStruct);
    }

    public void addObstacle(RoadPathStruct roadPathStruct, double clearanceBlocks) {

        obstacles.add(roadPathStruct);
        obstacleClearances.add(clearanceBlocks);
    }

    // Accessible \\

    public long getPlanKey() {
        return planKey;
    }

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public double getReferenceX() {
        return referenceX;
    }

    public double getReferenceZ() {
        return referenceZ;
    }

    public LayoutHandle getLayoutHandle() {
        return layoutHandle;
    }

    public ArchitectureHandle getArchitectureHandle() {
        return architectureHandle;
    }

    public ObjectArrayList<RoadPathStruct> getPaths() {
        return paths;
    }

    public ObjectArrayList<PassagePathStruct> getPassages() {
        return passages;
    }

    public ObjectArrayList<LayoutWallStruct> getWalls() {
        return walls;
    }

    public ObjectArrayList<LayoutLotStruct> getLots() {
        return lots;
    }

    public int getObstacleCount() {
        return obstacles.size();
    }

    public RoadPathStruct getObstacle(int index) {
        return obstacles.get(index);
    }

    public double getObstacleClearance(int index) {
        return obstacleClearances.getDouble(index);
    }
}
