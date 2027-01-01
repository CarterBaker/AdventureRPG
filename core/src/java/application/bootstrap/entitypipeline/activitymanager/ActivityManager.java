package application.bootstrap.entitypipeline.activitymanager;

import application.bootstrap.craftingpipeline.buildmaterialmanager.BuildMaterialManager;
import application.bootstrap.entitypipeline.activity.ActivityHandle;
import application.bootstrap.entitypipeline.activity.ActivityPlace;
import application.bootstrap.entitypipeline.activity.ActivityRepair;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ActivityManager extends ManagerPackage {

    /*
     * Owns the activity palette: every thing a being keeps to for a while of
     * its day — sweeping, sitting, sleeping, working, lying ill — each kept
     * at a place, with a clip or idle, still or walking about. Schedules draw
     * them by hour, save those kept only while mending a building, which
     * getRepairActivity() finds by the stage of it and what it is made of:
     * the one for that material, or else the one for any. Every activity is
     * resolved in awake(), before any schedule or resident names one.
     * Activity IDs are assigned in registration order.
     */

    // Internal
    private BuildMaterialManager buildMaterialManager;

    // Palette
    private Object2IntOpenHashMap<String> activityName2ActivityID;
    private ObjectArrayList<ActivityHandle> activityID2ActivityHandle;

    // Repair
    private ActivityHandle[] anyRepairActivityHandles;
    private ActivityHandle[][] repairActivityHandles;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.activityName2ActivityID = RegistryUtility.createNameIndex();
        this.activityID2ActivityHandle = RegistryUtility.createPalette();

        create(ActivityLoader.class);
    }

    @Override
    protected void get() {
        this.buildMaterialManager = get(BuildMaterialManager.class);
    }

    @Override
    protected void awake() {

        // Repair
        this.anyRepairActivityHandles = new ActivityHandle[ActivityRepair.VALUES.length];
        this.repairActivityHandles =
                new ActivityHandle[ActivityRepair.VALUES.length][buildMaterialManager.getMaterialCount() + 1];

        internalLoader.requestAll();

        for (ActivityRepair activityRepair : ActivityRepair.VALUES)
            if (activityRepair != ActivityRepair.NONE && anyRepairActivityHandles[activityRepair.ordinal()] == null)
                throwException("No activity has the \"repair\" stage " + activityRepair + " for any material — a "
                        + "building is mended through all of them, whatever it is made of.");
    }

    // Management \\

    short registerActivityName(String activityName) {
        return (short) RegistryUtility.registerID(
                activityName2ActivityID, activityID2ActivityHandle, activityName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addActivityHandle(ActivityHandle activityHandle) {

        short activityID = activityHandle.getActivityID();

        if (activityID2ActivityHandle.get(activityID) != null)
            throwException("Duplicate activity name: '" + activityHandle.getActivityName()
                    + "' was registered more than once");

        activityID2ActivityHandle.set(activityID, activityHandle);

        if (activityHandle.getRepair() != ActivityRepair.NONE)
            addRepair(activityHandle);
        else if (activityHandle.getPlace() == ActivityPlace.REPAIR)
            throwException("Activity \"" + activityHandle.getActivityName()
                    + "\" is kept where a building is mended but names no \"repair\" stage.");
    }

    private void addRepair(ActivityHandle activityHandle) {

        int stage = activityHandle.getRepair().ordinal();

        if (activityHandle.getMaterialIDs().length == 0)
            anyRepairActivityHandles[stage] = activityHandle;

        for (short materialID : activityHandle.getMaterialIDs())
            repairActivityHandles[stage][materialID] = activityHandle;
    }

    // On-Demand \\

    public void request(String activityName) {
        ((ActivityLoader) internalLoader).request(activityName);
    }

    // Accessible \\

    public ActivityHandle getRepairActivity(ActivityRepair activityRepair, short materialID) {

        ActivityHandle activityHandle = repairActivityHandles[activityRepair.ordinal()][materialID];

        return activityHandle != null ? activityHandle : anyRepairActivityHandles[activityRepair.ordinal()];
    }

    public boolean hasActivity(String activityName) {
        return RegistryUtility.getHandle(activityName2ActivityID, activityID2ActivityHandle, activityName) != null;
    }

    public int getActivityIDCount() {
        return activityID2ActivityHandle.size();
    }

    public ActivityHandle getActivityHandleFromActivityID(short activityID) {
        return activityID2ActivityHandle.get(activityID);
    }

    public ActivityHandle getActivityHandleFromActivityName(String activityName) {

        ActivityHandle activityHandle = RegistryUtility.getHandle(
                activityName2ActivityID, activityID2ActivityHandle, activityName);

        if (activityHandle == null) {
            request(activityName);
            activityHandle = RegistryUtility.getHandle(activityName2ActivityID, activityID2ActivityHandle,
                    activityName);
        }

        if (activityHandle == null)
            throwException("Activity \"" + activityName + "\" was not registered after its on-demand load "
                    + "completed — check for a resource-name/path mismatch in the activity directory.");

        return activityHandle;
    }
}
