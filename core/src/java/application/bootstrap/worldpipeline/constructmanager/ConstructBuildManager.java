package application.bootstrap.worldpipeline.constructmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.build.BuildInstance;
import application.bootstrap.craftingpipeline.build.BuildKeeper;
import application.bootstrap.craftingpipeline.build.BuildStoreStruct;
import application.bootstrap.craftingpipeline.buildmanager.BuildManager;
import application.bootstrap.craftingpipeline.buildmaterial.BuildMaterialHandle;
import application.bootstrap.craftingpipeline.buildmaterialmanager.BuildMaterialManager;
import application.bootstrap.craftingpipeline.util.DraftNameUtility;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.placementmanager.PlacementManager;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.architecturemanager.ArchitectureManager;
import application.bootstrap.worldpipeline.construct.ConstructBuildInstance;
import application.bootstrap.worldpipeline.construct.ConstructBuildPlanStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.construct.ConstructStagesHandle;
import application.bootstrap.worldpipeline.constructdraftmanager.ConstructDraftManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.util.ConstructPlacementUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.bootstrap.worldpipeline.worldmanager.WorldManager;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;

public class ConstructBuildManager extends ManagerPackage implements BuildKeeper {

    /*
     * Owns every structure of a player's that is still going up, in the order its ARPG file sets, as BuildManager has
     * it worked on. A placement the builder's bench lays out carries a store until its last course is fitted, which
     * makes it a placement like any other. resolvePlan() hands the threads that stand the ground up the plan each is
     * stamped from; a plan is cut once and kept until its structure is finished, taken down or drawn anew.
     * ConstructBuildLayBranch shows each course in the loaded world as it is fitted. takeApart() hands back what a
     * structure was built of, finished or not, and describeCost() is the line the bench shows of it.
     */

    // Internal
    private ArchitectureManager architectureManager;
    private BuildManager buildManager;
    private BuildMaterialManager buildMaterialManager;
    private ConstructDraftManager constructDraftManager;
    private ConstructManager constructManager;
    private PlacementManager placementManager;
    private WorldManager worldManager;
    private WorldStreamManager worldStreamManager;

    // Branches
    private ConstructBuildPlanBranch constructBuildPlanBranch;
    private ConstructBuildLayBranch constructBuildLayBranch;

    // Stages
    private ConstructStagesHandle constructStagesHandle;

    // Plans
    private Reference2ObjectOpenHashMap<WorldPlacementStruct, ConstructBuildPlanStruct> placement2Plan;

    // Builds
    private ObjectArrayList<ConstructBuildInstance> builds;
    private ObjectArrayList<WorldPlacementStruct> placements;
    private ObjectArrayList<WorldHandle> knownWorldHandles;
    private int knownPlacementRevision;
    private int knownConstructRevision;

    // Look
    private float lookNear;
    private float lookFar;

    // Scratch
    private Vector3 spotScratch;
    private StringBuilder stringBuilder;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.constructBuildPlanBranch = create(ConstructBuildPlanBranch.class);
        this.constructBuildLayBranch = create(ConstructBuildLayBranch.class);

        // Plans
        this.placement2Plan = new Reference2ObjectOpenHashMap<>();

        // Builds
        this.builds = new ObjectArrayList<>();
        this.placements = new ObjectArrayList<>();
        this.knownWorldHandles = new ObjectArrayList<>();

        // Scratch
        this.spotScratch = new Vector3();
        this.stringBuilder = new StringBuilder();

        create(ConstructStageLoader.class);
    }

    @Override
    protected void get() {

        // Internal
        this.architectureManager = get(ArchitectureManager.class);
        this.buildManager = get(BuildManager.class);
        this.buildMaterialManager = get(BuildMaterialManager.class);
        this.constructDraftManager = get(ConstructDraftManager.class);
        this.constructManager = get(ConstructManager.class);
        this.placementManager = get(PlacementManager.class);
        this.worldManager = get(WorldManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();
        buildManager.addKeeper(this);

        if (constructStagesHandle == null)
            throwException("No file in " + WorldSetting.CONSTRUCT_STAGES_PATH
                    + " sets the stages structures go up in.");
    }

    @Override
    protected void update() {
        if (isStale())
            refresh();
    }

    // Management \\

    void setStages(ConstructStagesHandle constructStagesHandle) {

        if (this.constructStagesHandle != null)
            throwException("Two files in " + WorldSetting.CONSTRUCT_STAGES_PATH + " set the stages of structures.");

        this.constructStagesHandle = constructStagesHandle;
    }

    // Update \\

    private boolean isStale() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();

        if (knownPlacementRevision != worldManager.getStructureRevision()
                || knownConstructRevision != constructManager.getRevision()
                || knownWorldHandles.size() != grids.size())
            return true;

        for (int i = 0; i < grids.size(); i++)
            if (knownWorldHandles.get(i) != grids.get(i).getWorldHandle())
                return true;

        return false;
    }

    private void refresh() {

        ObjectArrayList<GridInstance> grids = worldStreamManager.getGrids();

        this.knownPlacementRevision = worldManager.getStructureRevision();
        this.knownConstructRevision = constructManager.getRevision();
        knownWorldHandles.clear();
        placements.clear();

        for (int i = 0; i < grids.size(); i++) {

            WorldHandle worldHandle = grids.get(i).getWorldHandle();

            if (!knownWorldHandles.contains(worldHandle))
                collect(worldHandle);

            knownWorldHandles.add(worldHandle);
        }

        for (int i = builds.size() - 1; i >= 0; i--)
            if (!placements.contains(builds.get(i).getPlacement()))
                builds.remove(i);

        synchronized (placement2Plan) {
            placement2Plan.keySet().removeIf(worldPlacementStruct -> !placements.contains(worldPlacementStruct));
        }
    }

    private void collect(WorldHandle worldHandle) {

        WorldPlacementStruct[] structurePlacements = worldManager.getStructurePlacements(worldHandle);

        for (int i = 0; i < structurePlacements.length; i++) {

            if (!structurePlacements[i].isBuilding()
                    || !constructManager.hasConstruct(structurePlacements[i].getName()))
                continue;

            ConstructBuildInstance constructBuildInstance = findBuild(structurePlacements[i]);

            placements.add(structurePlacements[i]);

            if (constructBuildInstance != null
                    && constructBuildInstance.getPlan().isCutFrom(constructBuildInstance.getConstructHandle()))
                continue;

            builds.remove(constructBuildInstance);
            builds.add(createBuild(worldHandle, structurePlacements[i]));
        }
    }

    private ConstructBuildInstance findBuild(WorldPlacementStruct worldPlacementStruct) {

        for (int i = 0; i < builds.size(); i++)
            if (builds.get(i).getPlacement() == worldPlacementStruct)
                return builds.get(i);

        return null;
    }

    private ConstructBuildInstance createBuild(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {

        ConstructBuildInstance constructBuildInstance = create(ConstructBuildInstance.class);

        constructBuildInstance.constructor(
                this,
                resolvePlan(worldHandle, worldPlacementStruct),
                worldHandle,
                worldPlacementStruct,
                constructManager.getConstructHandleFromConstructName(worldPlacementStruct.getName()),
                resolveArchitecture(worldPlacementStruct));

        return constructBuildInstance;
    }

    // Plan \\

    ConstructBuildPlanStruct resolvePlan(WorldHandle worldHandle, WorldPlacementStruct worldPlacementStruct) {

        ConstructHandle constructHandle =
                constructManager.getConstructHandleFromConstructName(worldPlacementStruct.getName());

        synchronized (placement2Plan) {

            ConstructBuildPlanStruct constructBuildPlanStruct = placement2Plan.get(worldPlacementStruct);

            if (constructBuildPlanStruct != null && constructBuildPlanStruct.isCutFrom(constructHandle))
                return constructBuildPlanStruct;

            constructBuildPlanStruct = constructBuildPlanBranch.plan(
                    constructStagesHandle, constructHandle, resolveArchitecture(worldPlacementStruct),
                    toTitle(constructHandle), worldHandle.getSeed(), worldPlacementStruct.getWorldX(),
                    worldPlacementStruct.getWorldZ());
            placement2Plan.put(worldPlacementStruct, constructBuildPlanStruct);
            return constructBuildPlanStruct;
        }
    }

    private ArchitectureHandle resolveArchitecture(WorldPlacementStruct worldPlacementStruct) {
        return worldPlacementStruct.hasArchitecture()
                ? architectureManager.getArchitectureHandleFromArchitectureName(
                        worldPlacementStruct.getArchitectureName())
                : null;
    }

    private static String toTitle(ConstructHandle constructHandle) {

        String constructName = constructHandle.getConstructName();

        return DraftNameUtility.toWords(
                constructName.substring(constructName.lastIndexOf(EngineSetting.PATH_SEPARATOR) + 1));
    }

    public String describeCost(ConstructHandle constructHandle) {

        ConstructBuildPlanStruct constructBuildPlanStruct;

        synchronized (placement2Plan) {
            constructBuildPlanStruct = constructBuildPlanBranch.plan(
                    constructStagesHandle, constructHandle, null, toTitle(constructHandle), 0L, 0L, 0L);
        }

        stringBuilder.setLength(0);

        for (short materialID = 1; materialID <= buildMaterialManager.getMaterialCount(); materialID++) {

            BuildMaterialHandle buildMaterialHandle = buildMaterialManager.getMaterialHandleFromMaterialID(materialID);
            float kilograms = constructBuildPlanStruct.resolveNeed(
                    buildMaterialHandle, 1, constructBuildPlanStruct.getCourseCount());

            if (kilograms <= 0f)
                continue;

            if (!stringBuilder.isEmpty())
                stringBuilder.append(CraftingSetting.NOTE_SEPARATOR);

            stringBuilder.append(String.format(CraftingSetting.BUILD_FORMAT_COST, kilograms))
                    .append(buildMaterialHandle.getRecipeMaterial().getLabel());
        }

        return stringBuilder.toString();
    }

    // Keeper \\

    @Override
    public ObjectArrayList<ConstructBuildInstance> getBuilds() {
        return builds;
    }

    @Override
    public ConstructBuildInstance findTarget(EntityInstance entityInstance, Vector3 origin, Vector3 direction) {

        for (int i = 0; i < builds.size(); i++)
            if (isBeside(entityInstance, builds.get(i)) && faces(builds.get(i), origin, direction)
                    && placementManager.findTargetItem(entityInstance, origin, direction) == null)
                return builds.get(i);

        return null;
    }

    private boolean faces(ConstructBuildInstance constructBuildInstance, Vector3 origin, Vector3 direction) {

        ConstructHandle constructHandle = constructBuildInstance.getConstructHandle();
        int turns = constructBuildInstance.getQuarterTurns();

        this.lookNear = 0f;
        this.lookFar = CraftingSetting.WORKSHOP_REACH_METERS;
        clip(spotScratch.x + ConstructPlacementUtility.resolveTurnedMinX(constructHandle, turns),
                spotScratch.x + ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, turns),
                origin.x, direction.x);
        clip(spotScratch.y + constructHandle.getMinOffsetY(), spotScratch.y + constructHandle.getMaxOffsetY(),
                origin.y, direction.y);
        clip(spotScratch.z + ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, turns),
                spotScratch.z + ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, turns),
                origin.z, direction.z);

        return lookNear <= lookFar;
    }

    private void clip(float firstBlock, float lastBlock, float origin, float direction) {

        float entry = (firstBlock - WorldSetting.CONSTRUCT_BUILD_LOOK_MARGIN - origin) / direction;
        float exit = (lastBlock + 1f + WorldSetting.CONSTRUCT_BUILD_LOOK_MARGIN - origin) / direction;

        this.lookNear = Math.max(lookNear, Math.min(entry, exit));
        this.lookFar = Math.min(lookFar, Math.max(entry, exit));
    }

    @Override
    public boolean isBeside(EntityInstance entityInstance, BuildInstance buildInstance) {

        ConstructBuildInstance constructBuildInstance = (ConstructBuildInstance) buildInstance;

        if (entityInstance.getWorldHandle() != constructBuildInstance.getWorldHandle()
                || !placeAnchor(entityInstance, constructBuildInstance))
            return false;

        ConstructHandle constructHandle = constructBuildInstance.getConstructHandle();
        int turns = constructBuildInstance.getQuarterTurns();
        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        float gapX = resolveGap(position.x - spotScratch.x,
                ConstructPlacementUtility.resolveTurnedMinX(constructHandle, turns),
                ConstructPlacementUtility.resolveTurnedMaxX(constructHandle, turns));
        float gapY = resolveGap(
                position.y - spotScratch.y, constructHandle.getMinOffsetY(), constructHandle.getMaxOffsetY());
        float gapZ = resolveGap(position.z - spotScratch.z,
                ConstructPlacementUtility.resolveTurnedMinZ(constructHandle, turns),
                ConstructPlacementUtility.resolveTurnedMaxZ(constructHandle, turns));

        return gapX * gapX + gapY * gapY + gapZ * gapZ
                <= CraftingSetting.WORKSHOP_REACH_METERS * CraftingSetting.WORKSHOP_REACH_METERS;
    }

    private static float resolveGap(float offset, int minimum, int maximum) {
        return Math.max(0f, Math.max(minimum - offset, offset - maximum - 1));
    }

    private boolean placeAnchor(EntityInstance entityInstance, ConstructBuildInstance constructBuildInstance) {

        GridInstance gridInstance = worldStreamManager.getGridForFocal(entityInstance);

        if (gridInstance == null)
            return false;

        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();

        constructBuildLayBranch.locate(constructBuildInstance, gridInstance, chunkCoordinate);
        spotScratch.set(
                constructBuildInstance.getAnchorX()
                        - (long) Coordinate2Long.unpackX(chunkCoordinate) * EngineSetting.CHUNK_SIZE,
                constructBuildInstance.getAnchorY(),
                constructBuildInstance.getAnchorZ()
                        - (long) Coordinate2Long.unpackY(chunkCoordinate) * EngineSetting.CHUNK_SIZE);

        return true;
    }

    @Override
    public void placeSpot(EntityInstance entityInstance, BuildInstance buildInstance, StationStruct stationStruct) {

        ConstructBuildInstance constructBuildInstance = (ConstructBuildInstance) buildInstance;

        placeAnchor(entityInstance, constructBuildInstance);
        stationStruct.setSpot(spotScratch, constructBuildInstance.getConstructHandle().getHorizontalReachBlocks()
                + CraftingSetting.WORKSHOP_REACH_METERS);
    }

    @Override
    public void placeCourse(EntityInstance entityInstance, BuildInstance buildInstance, int course, Vector3 out) {

        ConstructBuildInstance constructBuildInstance = (ConstructBuildInstance) buildInstance;

        placeAnchor(entityInstance, constructBuildInstance);
        out.set(spotScratch);
        constructBuildLayBranch.placeCourse(constructBuildInstance, course, out);
    }

    @Override
    public void showCourse(BuildInstance buildInstance, int course) {
        constructBuildLayBranch.showCourse((ConstructBuildInstance) buildInstance, course);
    }

    @Override
    public boolean isFinishedAtOnce() {
        return true;
    }

    @Override
    public boolean finish(EntityInstance entityInstance, BuildInstance buildInstance) {

        ConstructBuildInstance constructBuildInstance = (ConstructBuildInstance) buildInstance;
        WorldPlacementStruct worldPlacementStruct = constructBuildInstance.getPlacement();

        builds.remove(constructBuildInstance);
        worldManager.replaceStructurePlacement(constructBuildInstance.getWorldHandle(), worldPlacementStruct,
                worldPlacementStruct.withBuildStore(null));
        constructDraftManager.restreamPlacement(constructBuildInstance.getWorldHandle(), worldPlacementStruct);

        return true;
    }

    @Override
    public void clear(EntityInstance entityInstance, BuildInstance buildInstance) {

        ConstructBuildInstance constructBuildInstance = (ConstructBuildInstance) buildInstance;

        builds.remove(constructBuildInstance);
        worldManager.removeStructurePlacement(
                constructBuildInstance.getWorldHandle(), constructBuildInstance.getPlacement());
        constructDraftManager.restreamPlacement(
                constructBuildInstance.getWorldHandle(), constructBuildInstance.getPlacement());
    }

    // Take Apart \\

    public void takeApart(
            EntityInstance entityInstance,
            WorldHandle worldHandle,
            WorldPlacementStruct worldPlacementStruct) {

        ConstructBuildInstance constructBuildInstance = findBuild(worldPlacementStruct);

        if (constructBuildInstance == null) {
            constructBuildInstance = createBuild(
                    worldHandle, worldPlacementStruct.withBuildStore(new BuildStoreStruct()));
            fill(constructBuildInstance);
        }

        constructBuildInstance.getStore().setFittedCount(1);
        buildManager.handBack(entityInstance, constructBuildInstance);
    }

    private void fill(ConstructBuildInstance constructBuildInstance) {

        ConstructBuildPlanStruct constructBuildPlanStruct = constructBuildInstance.getPlan();

        for (short materialID = 1; materialID <= buildMaterialManager.getMaterialCount(); materialID++) {

            BuildMaterialHandle buildMaterialHandle = buildMaterialManager.getMaterialHandleFromMaterialID(materialID);
            ItemDefinitionHandle itemDefinitionHandle = buildMaterialHandle.getRecipeMaterial().getShownItem();
            int count = (int) ((constructBuildPlanStruct.resolveNeed(
                    buildMaterialHandle, 1, constructBuildPlanStruct.getCourseCount())
                    + CraftingSetting.MATERIAL_EPSILON) / itemDefinitionHandle.getWeight());

            if (count > 0)
                constructBuildInstance.getStore().getStoredItems().addTo(itemDefinitionHandle, count);
        }
    }
}
