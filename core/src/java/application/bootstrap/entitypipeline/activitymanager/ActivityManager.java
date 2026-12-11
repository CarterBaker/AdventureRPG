package application.bootstrap.entitypipeline.activitymanager;

import application.bootstrap.entitypipeline.activity.ActivityHandle;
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
     * them by hour. Every activity is resolved in awake(), before any
     * schedule or resident names one. Activity IDs are assigned in
     * registration order.
     */

    // Palette
    private Object2IntOpenHashMap<String> activityName2ActivityID;
    private ObjectArrayList<ActivityHandle> activityID2ActivityHandle;

    // Base \\

    @Override
    protected void create() {

        // Palette
        this.activityName2ActivityID = RegistryUtility.createNameIndex();
        this.activityID2ActivityHandle = RegistryUtility.createPalette();

        create(ActivityLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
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
    }

    // On-Demand \\

    public void request(String activityName) {
        ((ActivityLoader) internalLoader).request(activityName);
    }

    // Accessible \\

    public boolean hasActivity(String activityName) {
        return RegistryUtility.getHandle(activityName2ActivityID, activityID2ActivityHandle, activityName) != null;
    }

    // How many activities there are, counting the reserved slot, so every ID is below it
    public int getActivityIDCount() {
        return activityID2ActivityHandle.size();
    }

    // The activity of an ID, null for the reserved slot
    public ActivityHandle getActivityHandleFromActivityID(short activityID) {
        return activityID2ActivityHandle.get(activityID);
    }

    public ActivityHandle getActivityHandleFromActivityName(String activityName) {

        ActivityHandle handle = RegistryUtility.getHandle(
                activityName2ActivityID, activityID2ActivityHandle, activityName);

        if (handle == null) {
            request(activityName);
            handle = RegistryUtility.getHandle(activityName2ActivityID, activityID2ActivityHandle, activityName);
        }

        if (handle == null)
            throwException("Activity \"" + activityName + "\" was not registered after its on-demand load "
                    + "completed — check for a resource-name/path mismatch in the activity directory.");

        return handle;
    }

    public short getActivityIDFromActivityName(String activityName) {
        return getActivityHandleFromActivityName(activityName).getActivityID();
    }
}
