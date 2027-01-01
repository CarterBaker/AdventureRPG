package application.bootstrap.entitypipeline.schedulemanager;

import java.io.File;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.activity.ActivityHandle;
import application.bootstrap.entitypipeline.activity.ActivityRepair;
import application.bootstrap.entitypipeline.activitymanager.ActivityManager;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.schedule.ScheduleBlockStruct;
import application.bootstrap.entitypipeline.schedule.ScheduleData;
import application.bootstrap.entitypipeline.schedule.ScheduleHandle;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.extras.WeightedTableUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

class ScheduleBuilder extends BuilderPackage {

    /*
     * Parses one schedule ARPG file into a ScheduleData and wraps it in a
     * ScheduleHandle. Its "blocks" are tried in order: each runs "from" an
     * hour "to" another (past midnight when it ends before it starts), may
     * keep to the household "roles" it names and the ages from "age_min" to
     * "age_max", and lists its "activities", each an "activity" and an
     * optional "weight". The optional "deathbed" names the "activity" kept
     * through a life's last "days", and the optional "night_fear" the
     * "activity" a child up to "age_max" keeps in place of the one it
     * "replaces" on a night it is afraid, at its "chance". Every activity is
     * resolved here, so a schedule naming an unknown one, or one kept only
     * while a building is mended, fails at boot.
     */

    // Internal
    private ScheduleManager scheduleManager;
    private ActivityManager activityManager;

    // Internal \\

    @Override
    protected void get() {

        this.scheduleManager = get(ScheduleManager.class);
        this.activityManager = get(ActivityManager.class);
    }

    // Build \\

    ScheduleHandle build(File file, String scheduleName) {

        short scheduleID = scheduleManager.registerScheduleName(scheduleName);
        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        ArpgArrayStruct blocksArpg = ArpgUtility.validateArray(arpg, EntitySetting.SCHEDULE_KEY_BLOCKS);
        ScheduleBlockStruct[] blocks = new ScheduleBlockStruct[blocksArpg.size()];

        for (int i = 0; i < blocks.length; i++)
            blocks[i] = parseBlock(blocksArpg.get(i).getAsObject(), scheduleName + " block " + i);

        ArpgObjectStruct deathbedArpg = arpg.getAsObject(EntitySetting.SCHEDULE_KEY_DEATHBED);
        ArpgObjectStruct fearArpg = arpg.getAsObject(EntitySetting.SCHEDULE_KEY_NIGHT_FEAR);

        ScheduleData scheduleData = new ScheduleData(
                scheduleName,
                scheduleID,
                blocks,
                deathbedArpg != null ? resolveActivity(deathbedArpg, EntitySetting.SCHEDULE_KEY_ACTIVITY)
                : EngineSetting.REGISTRY_RESERVED_ID,
                deathbedArpg != null ? ArpgUtility.getFloat(deathbedArpg, EntitySetting.SCHEDULE_KEY_DAYS, 0f) : 0f,
                fearArpg != null ? resolveActivity(fearArpg, EntitySetting.SCHEDULE_KEY_ACTIVITY)
                : EngineSetting.REGISTRY_RESERVED_ID,
                fearArpg != null ? resolveActivity(fearArpg, EntitySetting.SCHEDULE_KEY_REPLACES)
                : EngineSetting.REGISTRY_RESERVED_ID,
                fearArpg != null ? ArpgUtility.getFloat(fearArpg, EntitySetting.SCHEDULE_KEY_AGE_MAX, 0f) : 0f,
                fearArpg != null ? ArpgUtility.getFloat(fearArpg, EntitySetting.SCHEDULE_KEY_CHANCE, 0f) : 0f);

        ScheduleHandle scheduleHandle = create(ScheduleHandle.class);

        scheduleHandle.constructor(scheduleData);

        return scheduleHandle;
    }

    private ScheduleBlockStruct parseBlock(ArpgObjectStruct blockArpg, String ownerName) {

        float fromHour = ArpgUtility.validateFloat(blockArpg, EntitySetting.SCHEDULE_KEY_FROM);
        float toHour = ArpgUtility.validateFloat(blockArpg, EntitySetting.SCHEDULE_KEY_TO);
        float ageMinYears = ArpgUtility.getFloat(blockArpg, EntitySetting.SCHEDULE_KEY_AGE_MIN, 0f);
        float ageMaxYears = ArpgUtility.getFloat(blockArpg, EntitySetting.SCHEDULE_KEY_AGE_MAX, Float.MAX_VALUE);
        ArpgArrayStruct activitiesArpg = ArpgUtility.validateArray(blockArpg, EntitySetting.SCHEDULE_KEY_ACTIVITIES);
        short[] activityIDs = new short[activitiesArpg.size()];
        FloatArrayList weights = new FloatArrayList(activityIDs.length);
        int roleMask = 0;

        if (fromHour < 0f || toHour < 0f || fromHour == toHour)
            throwException("Schedule \"" + ownerName + "\" runs from hour " + fromHour + " to " + toHour
                    + " — hours must be 0 or more and the two must differ.");

        if (ArpgUtility.hasArray(blockArpg, EntitySetting.SCHEDULE_KEY_ROLES))
            for (int i = 0; i < blockArpg.getAsArray(EntitySetting.SCHEDULE_KEY_ROLES).size(); i++)
                roleMask |= 1 << ArpgUtility.toEnum(
                        blockArpg.getAsArray(EntitySetting.SCHEDULE_KEY_ROLES).get(i).getAsString(),
                        NpcHouseholdRole.class).ordinal();

        for (int i = 0; i < activityIDs.length; i++) {

            ArpgObjectStruct entryArpg = activitiesArpg.get(i).getAsObject();

            activityIDs[i] = resolveActivity(entryArpg, EntitySetting.SCHEDULE_KEY_ACTIVITY);
            weights.add(ArpgUtility.getFloat(entryArpg, EntitySetting.SCHEDULE_KEY_WEIGHT, 1f));
        }

        return new ScheduleBlockStruct(
                fromHour,
                toHour,
                roleMask,
                ageMinYears,
                ageMaxYears,
                activityIDs,
                WeightedTableUtility.buildCumulative(weights, ownerName));
    }

    private short resolveActivity(ArpgObjectStruct arpg, String key) {

        ActivityHandle activityHandle = activityManager.getActivityHandleFromActivityName(
                ArpgUtility.validateString(arpg, key));

        if (activityHandle.getRepair() != ActivityRepair.NONE)
            throwException("A schedule names activity \"" + activityHandle.getActivityName()
                    + "\", a \"repair\" stage: only the mending of a building gives those.");

        return activityHandle.getActivityID();
    }
}
