package application.bootstrap.craftingpipeline.workshopmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.craftingpipeline.work.WorkInstance;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.itempipeline.ItemSetting;
import application.bootstrap.itempipeline.container.ContainerInstance;
import application.bootstrap.itempipeline.item.ItemInstance;
import engine.root.BranchPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;

class TendBranch extends BranchPackage {

    /*
     * Looks after the stations around a being for WorkshopManager while it is there. Every so often the stations are
     * looked for anew, work that goes on by itself is caught up with the clock, and a fire throws up its smoke; at a
     * steady beat the being works whatever it was told to make, a stroke at a time, for as long as it has the tool; and
     * a station that needs no hands, as a furnace, sets off by itself once what lies in it makes something and has lain
     * still for a moment.
     */

    // Internal
    private WorkshopManager workshopManager;
    private StationBranch stationBranch;
    private MaterialBranch materialBranch;
    private WorkBranch workBranch;

    // State
    private float surveySeconds;
    private float strokeSeconds;
    private float kindleSeconds;
    private Reference2IntOpenHashMap<ContainerInstance> container2Revision;
    private Reference2IntOpenHashMap<ContainerInstance> container2EarlierRevision;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.container2Revision = new Reference2IntOpenHashMap<>();
        this.container2EarlierRevision = new Reference2IntOpenHashMap<>();
    }

    @Override
    protected void get() {

        // Internal
        this.workshopManager = get(WorkshopManager.class);
        this.stationBranch = get(StationBranch.class);
        this.materialBranch = get(MaterialBranch.class);
        this.workBranch = get(WorkBranch.class);
    }

    // Tend \\

    void tend(EntityInstance entityInstance, float deltaTime) {

        this.surveySeconds += deltaTime;
        this.strokeSeconds += deltaTime;
        this.kindleSeconds += deltaTime;

        if (surveySeconds >= CraftingSetting.WORKSHOP_SURVEY_SECONDS) {
            this.surveySeconds = 0f;
            stationBranch.survey(entityInstance);
            progress(entityInstance);
        }

        if (strokeSeconds >= CraftingSetting.WORKSHOP_STROKE_SECONDS) {
            this.strokeSeconds = 0f;
            strike(entityInstance);
        }

        if (kindleSeconds >= CraftingSetting.WORKSHOP_KINDLE_SECONDS) {
            this.kindleSeconds = 0f;
            kindle(entityInstance);
        }
    }

    // Progress \\

    private void progress(EntityInstance entityInstance) {

        ObjectArrayList<StationStruct> stations = stationBranch.getStations();

        for (int i = 0; i < stations.size(); i++) {

            WorkInstance workInstance = stationBranch.findWork(stations.get(i));

            if (workInstance == null || !workInstance.isBegun())
                continue;

            if (workInstance.isGoing() && workInstance.getWorkType().isBurning())
                workBranch.smoke(entityInstance, stations.get(i), workInstance.getWorkType());

            workBranch.progress(entityInstance, stations.get(i), workInstance);
        }
    }

    // Strike \\

    private void strike(EntityInstance entityInstance) {

        ObjectArrayList<StationStruct> stations = stationBranch.getStations();

        for (int i = 0; i < stations.size(); i++) {

            StationStruct stationStruct = stations.get(i);
            WorkInstance workInstance = stationBranch.findWork(stationStruct);

            if (workInstance == null || !workInstance.isBegun() || !workInstance.isAutomatic()
                    || workInstance.isGoing() || stationStruct.getDistance() > CraftingSetting.WORKSHOP_REACH_METERS)
                continue;

            ItemInstance toolItemInstance = null;

            if (workInstance.getWorkType().needsTool()) {
                materialBranch.survey(entityInstance, stationStruct);
                toolItemInstance = materialBranch.findTool(workInstance.getWorkType().getToolTypeID());

                if (toolItemInstance == null)
                    continue;
            }

            workBranch.stroke(entityInstance, stationStruct, workInstance, toolItemInstance,
                    CraftingSetting.WORK_CARE_AUTOMATIC);
        }
    }

    // Kindle \\

    private void kindle(EntityInstance entityInstance) {

        Reference2IntOpenHashMap<ContainerInstance> swappedContainer2Revision = container2EarlierRevision;

        this.container2EarlierRevision = container2Revision;
        this.container2Revision = swappedContainer2Revision;
        container2Revision.clear();

        ObjectArrayList<StationStruct> stations = stationBranch.getStations();

        for (int i = 0; i < stations.size(); i++) {

            ItemInstance itemInstance = stationBranch.findItem(stations.get(i));

            if (itemInstance == null || itemInstance.getContainerInstance().isEmpty()
                    || itemInstance.getWork() != null && itemInstance.getWork().isBegun())
                continue;

            ContainerInstance containerInstance = itemInstance.getContainerInstance();
            int revision = containerInstance.getRevision();

            container2Revision.put(containerInstance, revision);

            if (container2EarlierRevision.containsKey(containerInstance)
                    && container2EarlierRevision.getInt(containerInstance) == revision
                    && stations.get(i).getDistance() <= CraftingSetting.WORKSHOP_REACH_METERS
                    && workshopManager.goesByItself(stations.get(i)))
                workshopManager.start(entityInstance, stations.get(i), ItemSetting.TOOL_NONE);
        }
    }
}
