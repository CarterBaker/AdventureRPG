package application.bootstrap.craftingpipeline.worktypemanager;

import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorkTypeManager extends ManagerPackage {

    /*
     * Owns the palette of the kinds of work things are made by, as sawing, forging and joining are, and which of them
     * each station is for. Every one is loaded in awake(), ahead of the recipes naming them, and a name declared twice
     * is rejected. IDs are assigned in registration order.
     */

    // Palette
    private Object2IntOpenHashMap<String> workTypeName2WorkTypeID;
    private ObjectArrayList<WorkTypeHandle> workTypeID2WorkTypeHandle;

    // Index
    private Object2ObjectOpenHashMap<String, ObjectArrayList<WorkTypeHandle>> stationName2WorkTypeHandles;
    private ObjectArrayList<WorkTypeHandle> noWorkTypes;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.workTypeName2WorkTypeID = RegistryUtility.createNameIndex();
        this.workTypeID2WorkTypeHandle = RegistryUtility.createPalette();

        // Index
        this.stationName2WorkTypeHandles = new Object2ObjectOpenHashMap<>();
        this.noWorkTypes = new ObjectArrayList<>();

        create(WorkTypeLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerWorkTypeName(String workTypeName) {
        return (short) RegistryUtility.registerID(
                workTypeName2WorkTypeID, workTypeID2WorkTypeHandle, workTypeName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addWorkTypeHandle(WorkTypeHandle workTypeHandle) {

        short workTypeID = workTypeHandle.getWorkTypeID();

        if (workTypeID2WorkTypeHandle.get(workTypeID) != null)
            throwException("Duplicate work name: '" + workTypeHandle.getWorkTypeName()
                    + "' is declared more than once — every work name must be unique");

        workTypeID2WorkTypeHandle.set(workTypeID, workTypeHandle);

        for (String stationName : workTypeHandle.getStationNames())
            stationName2WorkTypeHandles.computeIfAbsent(stationName, name -> new ObjectArrayList<>())
                    .add(workTypeHandle);
    }

    // Accessible \\

    public boolean hasWorkType(String workTypeName) {
        return RegistryUtility.getHandle(
                workTypeName2WorkTypeID, workTypeID2WorkTypeHandle, workTypeName) != null;
    }

    public WorkTypeHandle getWorkTypeHandleFromWorkTypeName(String workTypeName) {

        if (!hasWorkType(workTypeName))
            throwException("Work not found: \"" + workTypeName + "\"");

        return workTypeID2WorkTypeHandle.get(workTypeName2WorkTypeID.getInt(workTypeName));
    }

    public ObjectArrayList<WorkTypeHandle> getStationWorkTypes(String stationName) {
        return stationName2WorkTypeHandles.getOrDefault(stationName, noWorkTypes);
    }
}
