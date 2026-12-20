package application.bootstrap.worldpipeline.macrochunk;

import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.renderpipeline.render.RetainedCallInstance;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MacroChunkInstance extends InstancePackage {

    /*
     * One distant, world-aligned tile of MACRO_CHUNK_SIZE² chunks drawn as a
     * single coarse heightfield mesh. Pooled by MacroQueueManager. The ring
     * sets the lattice resolution the tile should be built at and the upload
     * records the one it was built at, so a tile whose resolution band moves
     * is rebuilt while its old mesh keeps drawing, as is one whose terrain a
     * live edit changed. Geometry waits in the sync container between build
     * and upload, while the mesh, model, position and coverage UBOs are
     * main-thread only and survive pooling, so a reused macro reuploads into
     * the buffers it already owns. Its land, canopy and trees are each held
     * as the retained call that draws their model. Its canopy and stand-ins
     * are a model of their own beside its land, replaced at once whenever the
     * tile is built again. The coverage words mark
     * every chunk of the tile the grid currently draws, together with the
     * anchor and drawn revision they were resolved against, and the water
     * slot records which patch of the grid's open water mask the tile wrote.
     * Its frame is where the grid's chart lays the chunk at its heart, the
     * home every sample of the tile is read through.
     */

    // Internal
    private MacroDataSyncContainer macroDataSyncContainer;
    private WorldHandle worldHandle;
    private long coordinate;

    // Frame
    private long homeChunk;
    private GlobeFrameStruct globeFrameStruct;

    // GPU
    private MeshInstance meshInstance;
    private RetainedCallInstance retainedCallInstance;
    private RetainedCallInstance canopyRetainedCallInstance;
    private ObjectArrayList<RetainedCallInstance> treeRetainedCalls;
    private ObjectArrayList<RetainedCallInstance> fadingTreeRetainedCalls;
    private float treeFadeAge;
    private UBOInstance positionUBOInstance;
    private UBOInstance coverageUBOInstance;
    private boolean rendered;
    private boolean hasGeometry;

    // Target
    private int targetCellsPerSide;
    private boolean targetTreeModels;

    // Built
    private int builtCellsPerSide;
    private boolean builtTreeModels;

    // Coverage
    private int[] coverageWords;
    private boolean coverageCurrent;
    private long coverageAnchorCoordinate;
    private int coverageRevision;

    // Water
    private int waterMaskSlot;

    // Placement
    private float angleFromCenter;
    private float angularRadius;

    // Internal \\

    @Override
    protected void create() {

        this.macroDataSyncContainer = create(MacroDataSyncContainer.class);
        this.globeFrameStruct = new GlobeFrameStruct();
        this.coverageWords = new int[WorldSetting.MACRO_COVERAGE_WORD_COUNT];
        this.treeRetainedCalls = new ObjectArrayList<>();
        this.fadingTreeRetainedCalls = new ObjectArrayList<>();
    }

    // Constructor \\

    public void constructor(WorldHandle worldHandle, long coordinate) {

        this.worldHandle = worldHandle;
        this.coordinate = coordinate;
        this.homeChunk = Coordinate2Long.pack(
                Coordinate2Long.unpackX(coordinate) + EngineSetting.HALF_MACRO_CHUNK_SIZE,
                Coordinate2Long.unpackY(coordinate) + EngineSetting.HALF_MACRO_CHUNK_SIZE);

        reset();
    }

    // Reset \\

    public void reset() {

        macroDataSyncContainer.resetData();
        this.rendered = false;
        this.hasGeometry = false;
        this.builtCellsPerSide = 0;
        this.coverageCurrent = false;
        this.waterMaskSlot = EngineSetting.INDEX_NOT_FOUND;
    }

    // GPU \\

    public void setModel(MeshInstance meshInstance, RetainedCallInstance retainedCallInstance) {

        this.meshInstance = meshInstance;
        this.retainedCallInstance = retainedCallInstance;
    }

    public void clearModel() {

        this.meshInstance = null;
        this.retainedCallInstance = null;
    }

    public RetainedCallInstance getCanopyRetainedCall() {
        return canopyRetainedCallInstance;
    }

    public void setCanopyRetainedCall(RetainedCallInstance canopyRetainedCallInstance) {
        this.canopyRetainedCallInstance = canopyRetainedCallInstance;
    }

    public void setPositionUBO(UBOInstance positionUBOInstance) {
        this.positionUBOInstance = positionUBOInstance;
    }

    public void setCoverageUBO(UBOInstance coverageUBOInstance) {
        this.coverageUBOInstance = coverageUBOInstance;
    }

    public void setRendered(boolean rendered) {
        this.rendered = rendered;
    }

    public void setHasGeometry(boolean hasGeometry) {
        this.hasGeometry = hasGeometry;
    }

    public void setTreeFadeAge(float treeFadeAge) {
        this.treeFadeAge = treeFadeAge;
    }

    // Target \\

    public void setTarget(int cellsPerSide, boolean treeModels) {

        this.targetCellsPerSide = cellsPerSide;
        this.targetTreeModels = treeModels;
    }

    public boolean needsRebuild() {
        return builtCellsPerSide != targetCellsPerSide || builtTreeModels != targetTreeModels;
    }

    // Built \\

    public void setBuilt(int cellsPerSide, boolean treeModels) {

        this.builtCellsPerSide = cellsPerSide;
        this.builtTreeModels = treeModels;
    }

    public void invalidateBuild() {
        this.builtCellsPerSide = 0;
    }

    // Coverage \\

    public boolean isCoverageCurrent(long anchorCoordinate, int drawnRevision) {
        return coverageCurrent && coverageAnchorCoordinate == anchorCoordinate && coverageRevision == drawnRevision;
    }

    public void setCoverageCurrent(long anchorCoordinate, int drawnRevision) {

        this.coverageCurrent = true;
        this.coverageAnchorCoordinate = anchorCoordinate;
        this.coverageRevision = drawnRevision;
    }

    // Water \\

    public void setWaterMaskSlot(int waterMaskSlot) {
        this.waterMaskSlot = waterMaskSlot;
    }

    public int getWaterMaskSlot() {
        return waterMaskSlot;
    }

    public boolean hasWaterMaskSlot() {
        return waterMaskSlot != EngineSetting.INDEX_NOT_FOUND;
    }

    // Placement \\

    public void setPlacement(float angleFromCenter, float angularRadius) {

        this.angleFromCenter = angleFromCenter;
        this.angularRadius = angularRadius;
    }

    // Accessible \\

    public MacroDataSyncContainer getMacroDataSyncContainer() {
        return macroDataSyncContainer;
    }

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public long getCoordinate() {
        return coordinate;
    }

    public long getHomeChunk() {
        return homeChunk;
    }

    public GlobeFrameStruct getFrame() {
        return globeFrameStruct;
    }

    public MeshInstance getMeshInstance() {
        return meshInstance;
    }

    public RetainedCallInstance getRetainedCall() {
        return retainedCallInstance;
    }

    public ModelInstance getModelInstance() {
        return retainedCallInstance.getModelInstance();
    }

    public UBOInstance getPositionUBO() {
        return positionUBOInstance;
    }

    public UBOInstance getCoverageUBO() {
        return coverageUBOInstance;
    }

    public int[] getCoverageWords() {
        return coverageWords;
    }

    public boolean isRendered() {
        return rendered;
    }

    public boolean hasGeometry() {
        return hasGeometry;
    }

    public int getTargetCellsPerSide() {
        return targetCellsPerSide;
    }

    public boolean isTargetTreeModels() {
        return targetTreeModels;
    }

    public ObjectArrayList<RetainedCallInstance> getTreeRetainedCalls() {
        return treeRetainedCalls;
    }

    public ObjectArrayList<RetainedCallInstance> getFadingTreeRetainedCalls() {
        return fadingTreeRetainedCalls;
    }

    public float getTreeFadeAge() {
        return treeFadeAge;
    }

    public float getAngleFromCenter() {
        return angleFromCenter;
    }

    public float getAngularRadius() {
        return angularRadius;
    }
}
