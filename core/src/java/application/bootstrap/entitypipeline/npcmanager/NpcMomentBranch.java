package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.activitymanager.ActivityManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.itempipeline.util.ItemRegistryUtility;
import application.bootstrap.weatherpipeline.snow.SnowHandle;
import application.bootstrap.weatherpipeline.snowmanager.SnowManager;
import application.bootstrap.weatherpipeline.util.SnowUtility;
import application.bootstrap.weatherpipeline.weather.WeatherInstance;
import application.bootstrap.weatherpipeline.weatherpatternmanager.WeatherPatternManager;
import application.bootstrap.worldpipeline.grid.GridInstance;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.placemanager.PlaceManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcMomentBranch extends BranchPackage {

    /*
     * Writes the moment a talk is held in into it before every turn, for NpcManager.brief(), so what a resident says
     * fits what both can see: its own age and whether it is a child, what it is busy with, the part of the day by the
     * sun where it is, the date, the season, the world and the town they stand in, the weather over them and how warm
     * it is, whether whoever it talks with has a weapon in hand or is bleeding, whether it is hurt itself, and whether
     * somebody lies dead before it.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private ActivityManager activityManager;
    private SnowManager snowManager;
    private WeatherPatternManager weatherPatternManager;
    private WorldStreamManager worldStreamManager;
    private SettlementManager settlementManager;
    private PlaceManager placeManager;
    private NpcFrameBranch npcFrameBranch;
    private NpcInquestBranch npcInquestBranch;

    // Land
    private WorldHandle namedWorldHandle;
    private String landName;

    // Season
    private String namedSeasonName;
    private String seasonName;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.clockManager = get(ClockManager.class);
        this.activityManager = get(ActivityManager.class);
        this.snowManager = get(SnowManager.class);
        this.weatherPatternManager = get(WeatherPatternManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.placeManager = get(PlaceManager.class);
        this.npcFrameBranch = get(NpcFrameBranch.class);
        this.npcInquestBranch = get(NpcInquestBranch.class);
    }

    // Brief \\

    void brief(int resident, EntityInstance entityInstance, DialogueMatterStruct dialogueMatterStruct) {

        EntityInstance residentEntityInstance = npcTableStruct.getEntityInstance(resident);

        briefSelf(resident, residentEntityInstance, dialogueMatterStruct);
        briefTime(residentEntityInstance, dialogueMatterStruct);
        briefPlace(residentEntityInstance, dialogueMatterStruct);
        briefWeather(residentEntityInstance, dialogueMatterStruct);
        briefSpeaker(entityInstance, dialogueMatterStruct);
    }

    private void briefSelf(
            int resident,
            EntityInstance residentEntityInstance,
            DialogueMatterStruct dialogueMatterStruct) {

        double ageDays = clockManager.getCalendarDay() - residentEntityInstance.getLifeHandle().getBirthDay();
        short activityID = npcTableStruct.getActivityID(resident);

        dialogueMatterStruct.beginWords(DialogueValue.AGE).append((int) (ageDays / clockManager.getDaysPerYear()));

        if (npcTableStruct.isYoung(resident))
            dialogueMatterStruct.add(DialogueMatter.YOUNG);

        if (activityID != EngineSetting.REGISTRY_RESERVED_ID) {
            dialogueMatterStruct.add(DialogueMatter.BUSY);
            dialogueMatterStruct.beginWords(DialogueValue.DOING)
                    .append(activityManager.getActivityHandleFromActivityID(activityID).getSaying());
        }

        if (residentEntityInstance.getStatisticsHandle().getHealth() < EntitySetting.NPC_MOMENT_HURT_SHARE)
            dialogueMatterStruct.add(DialogueMatter.HURT);

        if (npcInquestBranch.isBeforeDead(resident))
            dialogueMatterStruct.add(DialogueMatter.DEATH);
    }

    private void briefSpeaker(EntityInstance entityInstance, DialogueMatterStruct dialogueMatterStruct) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();

        if (inventoryHandle.hasMainHand() && inventoryHandle.getMainHand().getItemDefinitionHandle().hasWeapon())
            dialogueMatterStruct.add(DialogueMatter.ARMED);

        if (entityInstance.getStatisticsHandle().getBleed() > 0f)
            dialogueMatterStruct.add(DialogueMatter.BLEEDING);
    }

    // Time \\

    private void briefTime(EntityInstance residentEntityInstance, DialogueMatterStruct dialogueMatterStruct) {

        WorldHandle worldHandle = residentEntityInstance.getWorldHandle();
        ClockHandle clockHandle = clockManager.getClockHandle();
        CalendarHandle calendarHandle = clockManager.getCalendarHandle();

        dialogueMatterStruct.beginWords(DialogueValue.HOUR).append(resolveHourName(clockManager.computeLocalTimeOfDay(
                worldHandle, residentEntityInstance.getWorldPositionStruct().getChunkCoordinate())));

        StringBuilder dateStringBuilder = dialogueMatterStruct.beginWords(DialogueValue.DATE)
                .append(calendarHandle.getDay(clockHandle.getCurrentDayOfWeek() - 1))
                .append(EntitySetting.NPC_MOMENT_DATE_DAY)
                .append(clockHandle.getCurrentDayOfMonth())
                .append(EntitySetting.NPC_MOMENT_DATE_MONTH)
                .append(calendarHandle.getMonthName(clockHandle.getCurrentMonth()))
                .append(EntitySetting.NPC_MOMENT_DATE_YEAR)
                .append(clockHandle.getCurrentYear());

        calendarHandle.appendAge(clockHandle.getCurrentAge(), dateStringBuilder);
        dialogueMatterStruct.beginWords(DialogueValue.SEASON).append(resolveSeasonName(
                clockManager.getSeasonOfDay(worldHandle, (long) Math.floor(clockManager.getCalendarDay()))));
    }

    private String resolveHourName(double localTimeOfDay) {

        int hour = 0;

        while (hour + 1 < EntitySetting.NPC_HOUR_STARTS.length
                && localTimeOfDay >= EntitySetting.NPC_HOUR_STARTS[hour + 1])
            hour++;

        return EntitySetting.NPC_HOUR_NAMES[hour];
    }

    private String resolveSeasonName(String seasonName) {

        if (!seasonName.equals(namedSeasonName)) {
            this.namedSeasonName = seasonName;
            this.seasonName = ItemRegistryUtility.toDisplayName(seasonName).toLowerCase();
        }

        return this.seasonName;
    }

    // Place \\

    private void briefPlace(EntityInstance residentEntityInstance, DialogueMatterStruct dialogueMatterStruct) {

        WorldHandle worldHandle = residentEntityInstance.getWorldHandle();

        dialogueMatterStruct.beginWords(DialogueValue.LAND).append(resolveLandName(worldHandle));

        if (!worldHandle.isGlobe())
            return;

        npcFrameBranch.locate(residentEntityInstance);

        LayoutPlanStruct layoutPlanStruct = settlementManager.findTown(
                worldHandle, npcFrameBranch.getLocatedX(),
                residentEntityInstance.getWorldPositionStruct().getPosition().y, npcFrameBranch.getLocatedZ());

        if (layoutPlanStruct == null)
            return;

        dialogueMatterStruct.add(DialogueMatter.TOWN);
        dialogueMatterStruct.beginWords(DialogueValue.TOWN).append(
                placeManager.resolveTown(worldHandle, layoutPlanStruct).getPlaceName());
    }

    private String resolveLandName(WorldHandle worldHandle) {

        if (namedWorldHandle != worldHandle) {

            String worldName = worldHandle.getWorldName();

            this.namedWorldHandle = worldHandle;
            this.landName = ItemRegistryUtility.toDisplayName(worldName.substring(worldName.lastIndexOf('/') + 1));
        }

        return landName;
    }

    // Weather \\

    private void briefWeather(EntityInstance residentEntityInstance, DialogueMatterStruct dialogueMatterStruct) {

        GridInstance gridInstance = worldStreamManager.getGridForChunk(
                residentEntityInstance.getWorldPositionStruct().getChunkCoordinate());

        if (gridInstance == null || !gridInstance.getWeatherInstance().isConfigured())
            return;

        WeatherInstance weatherInstance = gridInstance.getWeatherInstance();
        float temperature = weatherPatternManager.resolveTemperatureAt(
                gridInstance, residentEntityInstance.getWorldPositionStruct());

        if (weatherInstance.getBlendedPrecipitationIntensity() >= EntitySetting.NPC_MOMENT_RAIN_MIN)
            dialogueMatterStruct.add(isSnow(residentEntityInstance.getWorldHandle(), temperature)
                    ? DialogueMatter.SNOWING : DialogueMatter.RAINING);
        else if (weatherInstance.getBlendedVisibility() <= EntitySetting.NPC_MOMENT_FOG_VISIBILITY_MAX)
            dialogueMatterStruct.add(DialogueMatter.FOGGY);

        if (weatherInstance.getBlendedWindSpeedScale() >= EntitySetting.NPC_MOMENT_WIND_MIN)
            dialogueMatterStruct.add(DialogueMatter.WINDY);

        if (temperature <= EntitySetting.NPC_MOMENT_COLD_CELSIUS)
            dialogueMatterStruct.add(DialogueMatter.COLD);
        else if (temperature >= EntitySetting.NPC_MOMENT_HOT_CELSIUS)
            dialogueMatterStruct.add(DialogueMatter.HOT);
    }

    private boolean isSnow(WorldHandle worldHandle, float temperature) {

        SnowHandle snowHandle = snowManager.findSnowHandle(worldHandle);

        return snowHandle != null
                && SnowUtility.resolveSnowShare(snowHandle, temperature) >= EngineSetting.HALF;
    }
}
