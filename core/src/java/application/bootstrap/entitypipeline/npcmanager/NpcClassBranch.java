package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.coursepipeline.course.CourseHandle;
import application.bootstrap.coursepipeline.coursemanager.CourseManager;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.activity.ActivityPlace;
import application.bootstrap.entitypipeline.activitymanager.ActivityManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcHouseholdRole;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.entitypipeline.schedule.ScheduleBlockStruct;
import application.bootstrap.entitypipeline.schedulemanager.ScheduleManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcClassBranch extends BranchPackage {

    /*
     * Lessons, for NpcManager. One who teaches is the head of a home a room of its school names as its teacher's, and
     * the course is that room's chair, drawn for the school by CourseManager. brief() writes into a talk with a player
     * what is taught, when, what the rest of the term costs and whether the player is enrolled, cannot pay or knows it
     * all already; enrol() takes the money. advance() counts the time players spend standing in a room while its
     * teacher teaches there, and every few seconds turns it into practice for those enrolled.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private PlayerManager playerManager;
    private ActivityManager activityManager;
    private ScheduleManager scheduleManager;
    private CourseManager courseManager;
    private ShopManager shopManager;
    private NpcLifeBranch npcLifeBranch;
    private NpcPlaceBranch npcPlaceBranch;

    // State
    private float attendedSeconds;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.clockManager = get(ClockManager.class);
        this.playerManager = get(PlayerManager.class);
        this.activityManager = get(ActivityManager.class);
        this.scheduleManager = get(ScheduleManager.class);
        this.courseManager = get(CourseManager.class);
        this.shopManager = get(ShopManager.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
        this.npcPlaceBranch = get(NpcPlaceBranch.class);
    }

    // Talk \\

    void brief(int resident, EntityInstance entityInstance, DialogueMatterStruct dialogueMatterStruct) {

        int place = playerManager.isPlayer(entityInstance)
                ? findTaughtPlace(resident) : EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;

        if (place == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            return;

        CourseHandle courseHandle = resolveCourse(place);
        int tuition = courseManager.resolveTuition(courseHandle);
        int daysLeft = courseManager.resolveDaysLeft();

        dialogueMatterStruct.add(DialogueMatter.TEACHES);
        dialogueMatterStruct.beginWords(DialogueValue.COURSE).append(courseHandle.getCalled());
        dialogueMatterStruct.beginWords(DialogueValue.TERM).append(daysLeft)
                .append(daysLeft == 1 ? EntitySetting.NPC_CLASS_DAY : EntitySetting.NPC_CLASS_DAYS);
        shopManager.appendMoney(tuition, dialogueMatterStruct.beginWords(DialogueValue.TUITION));
        describeLessons(resident, dialogueMatterStruct.beginWords(DialogueValue.LESSONS));

        if (courseManager.isMastered(entityInstance, courseHandle))
            dialogueMatterStruct.add(DialogueMatter.PROVEN);

        if (courseManager.isEnrolled(entityInstance, courseHandle, npcPlaceBranch.resolveSchool(place)))
            dialogueMatterStruct.add(DialogueMatter.OWNED);
        else if (shopManager.countMoney(entityInstance) < tuition)
            dialogueMatterStruct.add(DialogueMatter.DEAR);
    }

    void enrol(int resident, EntityInstance entityInstance) {

        int place = findTaughtPlace(resident);

        if (place != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE)
            courseManager.enrol(entityInstance, resolveCourse(place), npcPlaceBranch.resolveSchool(place));
    }

    private void describeLessons(int resident, StringBuilder out) {

        NpcHandle npcHandle = npcTableStruct.getNpcHandle(resident);

        if (!npcHandle.hasSchedule())
            return;

        float ageYears = npcTableStruct.getEntityInstance(resident).getLifeHandle().resolveAgeYears(
                clockManager.getCalendarDay(), clockManager.getDaysPerYear());

        for (ScheduleBlockStruct scheduleBlockStruct : scheduleManager.getScheduleHandleFromScheduleID(
                npcHandle.getScheduleID()).getBlocks())
            if (scheduleBlockStruct.admits(
                    scheduleBlockStruct.getFromHour(), npcTableStruct.getRole(resident), ageYears)
                    && isLesson(scheduleBlockStruct)) {

                if (!out.isEmpty())
                    out.append(EntitySetting.NPC_CLASS_LESSONS_AND);

                out.append((int) scheduleBlockStruct.getFromHour()).append(EntitySetting.NPC_CLASS_LESSONS_TO)
                        .append((int) scheduleBlockStruct.getToHour());
            }
    }

    private boolean isLesson(ScheduleBlockStruct scheduleBlockStruct) {

        for (short activityID : scheduleBlockStruct.getActivityIDs())
            if (isInClass(activityID))
                return true;

        return false;
    }

    // Course \\

    private int findTaughtPlace(int resident) {

        int home = npcTableStruct.getRole(resident) == NpcHouseholdRole.HEAD
                ? npcPlaceBranch.getPlaces().find(npcTableStruct.getHomeIdentity(resident))
                : EntitySetting.NPC_PLACE_TABLE_INDEX_NONE;

        return home == EntitySetting.NPC_PLACE_TABLE_INDEX_NONE ? home : npcPlaceBranch.resolveTaughtPlace(home);
    }

    private CourseHandle resolveCourse(int place) {
        return courseManager.resolveCourse(
                npcPlaceBranch.resolveSchool(place), npcPlaceBranch.getPlaces().getDwelling(place).getNumber());
    }

    private boolean isInClass(short activityID) {
        return activityID != EngineSetting.REGISTRY_RESERVED_ID
                && activityManager.getActivityHandleFromActivityID(activityID).getPlace() == ActivityPlace.CLASS;
    }

    // Lesson \\

    void advance(ObjectArrayList<EntityInstance> players, float deltaTime) {

        this.attendedSeconds += deltaTime;

        if (attendedSeconds < EntitySetting.NPC_CLASS_SECONDS)
            return;

        float hours = (float) (attendedSeconds / npcLifeBranch.resolveSecondsPerDay()
                * clockManager.getCalendarHandle().getHoursPerDay());

        this.attendedSeconds = 0f;

        for (int i = 0; i < npcTableStruct.getCount() && !players.isEmpty(); i++) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.getRole(resident) == NpcHouseholdRole.HEAD
                    && isInClass(npcTableStruct.getActivityID(resident))
                    && npcTableStruct.getJourney(resident).isArrived())
                teach(resident, players, hours);
        }
    }

    private void teach(int resident, ObjectArrayList<EntityInstance> players, float hours) {

        int place = findTaughtPlace(resident);

        for (int i = 0; i < players.size() && place != EntitySetting.NPC_PLACE_TABLE_INDEX_NONE; i++) {

            EntityInstance entityInstance = players.get(i);

            if (!npcPlaceBranch.isInside(entityInstance, place))
                continue;

            CourseHandle courseHandle = resolveCourse(place);

            if (courseManager.isEnrolled(entityInstance, courseHandle, npcPlaceBranch.resolveSchool(place)))
                courseManager.attend(entityInstance, courseHandle, hours);
        }
    }
}
