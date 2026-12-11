package application.bootstrap.entitypipeline.schedulemanager;

import application.bootstrap.entitypipeline.schedule.ScheduleHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ScheduleManager extends ManagerPackage {

    /*
     * Owns the schedule palette: how the beings of each NPC keep their day,
     * hour by hour, and how the last days of a life and a young child's
     * fears in the night override it. Every schedule is resolved in awake(),
     * after every activity it names and before any NPC names it. Schedule
     * IDs are assigned in registration order.
     */

    // Palette
    private Object2IntOpenHashMap<String> scheduleName2ScheduleID;
    private ObjectArrayList<ScheduleHandle> scheduleID2ScheduleHandle;

    // Base \\

    @Override
    protected void create() {

        // Palette
        this.scheduleName2ScheduleID = RegistryUtility.createNameIndex();
        this.scheduleID2ScheduleHandle = RegistryUtility.createPalette();

        create(ScheduleLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerScheduleName(String scheduleName) {
        return (short) RegistryUtility.registerID(
                scheduleName2ScheduleID, scheduleID2ScheduleHandle, scheduleName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addScheduleHandle(ScheduleHandle scheduleHandle) {

        short scheduleID = scheduleHandle.getScheduleID();

        if (scheduleID2ScheduleHandle.get(scheduleID) != null)
            throwException("Duplicate schedule name: '" + scheduleHandle.getScheduleName()
                    + "' was registered more than once");

        scheduleID2ScheduleHandle.set(scheduleID, scheduleHandle);
    }

    // On-Demand \\

    public void request(String scheduleName) {
        ((ScheduleLoader) internalLoader).request(scheduleName);
    }

    // Accessible \\

    public boolean hasSchedule(String scheduleName) {
        return RegistryUtility.getHandle(scheduleName2ScheduleID, scheduleID2ScheduleHandle, scheduleName) != null;
    }

    // How many schedules there are, counting the reserved slot, so every ID is below it
    public int getScheduleIDCount() {
        return scheduleID2ScheduleHandle.size();
    }

    // The schedule of an ID, null for the reserved slot
    public ScheduleHandle getScheduleHandleFromScheduleID(short scheduleID) {
        return scheduleID2ScheduleHandle.get(scheduleID);
    }

    public ScheduleHandle getScheduleHandleFromScheduleName(String scheduleName) {

        ScheduleHandle handle = RegistryUtility.getHandle(
                scheduleName2ScheduleID, scheduleID2ScheduleHandle, scheduleName);

        if (handle == null) {
            request(scheduleName);
            handle = RegistryUtility.getHandle(scheduleName2ScheduleID, scheduleID2ScheduleHandle, scheduleName);
        }

        if (handle == null)
            throwException("Schedule \"" + scheduleName + "\" was not registered after its on-demand load "
                    + "completed — check for a resource-name/path mismatch in the schedule directory.");

        return handle;
    }

    public short getScheduleIDFromScheduleName(String scheduleName) {
        return getScheduleHandleFromScheduleName(scheduleName).getScheduleID();
    }
}
