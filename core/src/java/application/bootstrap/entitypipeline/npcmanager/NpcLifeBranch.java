package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.CalendarSetting;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.DialogueSetting;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcLifeBranch extends BranchPackage {

    /*
     * The lives of residents for NpcManager, drawn from noise and the calendar
     * and never saved, so the same world always holds the same people and who
     * holds a spot or a home on any day is decided by code as the world's
     * ground is, worked out from that day alone and never walked from the
     * world's start: a world left unvisited for centuries is found aged, dead
     * and replaced as it would have been at the cost of a world visited
     * yesterday. Every line of holders is cut into tenures (resolveTenure(),
     * resolveTenureStart()), one keeper to each, each lasting about as long as
     * its race takes to come of age and some years more, its start strayed
     * later by a draw. Every birth, lifespan and handing on is drawn by the
     * identity of the being or its line alone (drawBeing()), as its gender and
     * looks are, and every identity comes from the bloodline seed, so the same
     * families run the same course in every universe. Its nature and all it
     * does are drawn by its identity salted with the universe's personality
     * seed (draw(), resolveNature()). describe() gives one being its life,
     * gender, looks and traits, a child taking after the parents it inherits
     * from in each by a draw of its own: every color kept from one of them by
     * chance, its shapes leaning toward theirs, and each of their traits its
     * pool holds inherited by chance. trace() finds whoever holds a spot set
     * by hand now: its tenure's holder, of age as it takes the spot, the last
     * holder's child when a draw says so and one was born in time, a newcomer
     * otherwise, and when the holder has died before the tenure ends a
     * newcomer standing in from that day. A family's looks and nature are
     * passed down for at most NPC_INHERIT_ERA_TENURES tenures before a line
     * draws them afresh, so describing anyone looks back a bounded way.
     * NpcHouseholdBranch lays a home's tenures through the same draws. Every
     * life ends no later than the day the world's saves say the being fell by
     * a blow, so a death in play runs through everything traced after it.
     * isCheckDue() spaces out the looks taken over residents, and isUnseen()
     * says whether one may come, go or be stood anew without any player seeing
     * it.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private DialogueManager dialogueManager;
    private SaveManager saveManager;
    private NpcPerceptionBranch npcPerceptionBranch;

    // Lineage
    private NpcLineageStruct holderNpcLineageStruct;
    private NpcLineageStruct parentNpcLineageStruct;
    private WorldHandle worldHandle;
    private long personalitySeed;

    // Scratch
    private short[] parentTraitScratch;

    // Check
    private float checkSeconds;

    // Internal \\

    @Override
    protected void create() {

        // Lineage
        this.holderNpcLineageStruct = new NpcLineageStruct();
        this.parentNpcLineageStruct = new NpcLineageStruct();

        // Scratch
        this.parentTraitScratch = new short[DialogueSetting.DIALOGUE_TRAIT_MAX * EntitySetting.NPC_PARENT_COUNT];
    }

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.clockManager = get(ClockManager.class);
        this.dialogueManager = get(DialogueManager.class);
        this.saveManager = get(SaveManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
    }

    // Trace \\

    NpcLineageStruct trace(long spawnIdentity, WorldHandle worldHandle, NpcHandle npcHandle, RaceData raceData) {

        prepare(worldHandle);

        double now = clockManager.getCalendarDay();
        int daysPerYear = clockManager.getDaysPerYear();
        double spanDays = resolveTenureDays(raceData, daysPerYear);
        int tenure = resolveTenure(spawnIdentity, now, spanDays);
        int first = tenure;

        while (inheritsSpot(spawnIdentity, first, spanDays, raceData, daysPerYear))
            first--;

        for (int index = first; index <= tenure; index++)
            describeHolder(spawnIdentity, index, index > first, spanDays, npcHandle, raceData, daysPerYear);

        int standIn = 0;

        while (holderNpcLineageStruct.getDeathDay() <= now && standIn < EntitySetting.NPC_STAND_IN_MAX)
            standIn(spawnIdentity, tenure, ++standIn, holderNpcLineageStruct.getDeathDay(), npcHandle, raceData,
                    daysPerYear);

        return holderNpcLineageStruct;
    }

    long resolveHolder(long spawnIdentity, WorldHandle worldHandle, RaceData raceData) {

        prepare(worldHandle);

        double now = clockManager.getCalendarDay();
        int daysPerYear = clockManager.getDaysPerYear();
        double spanDays = resolveTenureDays(raceData, daysPerYear);
        int tenure = resolveTenure(spawnIdentity, now, spanDays);
        long identity = IdentityUtility.fromLineage(spawnIdentity, tenure);
        double birthDay = resolveHolderBirthDay(spawnIdentity, tenure, raceData, daysPerYear);
        double deathDay = resolveLifeEnd(
                identity, birthDay, resolveTenureStart(spawnIdentity, tenure, spanDays), raceData, daysPerYear);

        for (int standIn = 1; deathDay <= now && standIn <= EntitySetting.NPC_STAND_IN_MAX; standIn++) {

            double arriveDay = deathDay;

            identity = resolveStandInIdentity(spawnIdentity, tenure, standIn);
            birthDay = drawNewcomerBirthDay(identity, arriveDay, raceData, daysPerYear);
            deathDay = resolveLifeEnd(identity, birthDay, arriveDay, raceData, daysPerYear);
        }

        return identity;
    }

    private void describeHolder(
            long spawnIdentity,
            int tenure,
            boolean inherits,
            double spanDays,
            NpcHandle npcHandle,
            RaceData raceData,
            int daysPerYear) {

        NpcLineageStruct npcLineageStruct = holderNpcLineageStruct;

        holderNpcLineageStruct = parentNpcLineageStruct;
        parentNpcLineageStruct = npcLineageStruct;

        long identity = IdentityUtility.fromLineage(spawnIdentity, tenure);
        double birthDay = resolveHolderBirthDay(spawnIdentity, tenure, raceData, daysPerYear);
        boolean born = isSpotHeir(spawnIdentity, tenure, spanDays, raceData, daysPerYear);

        describe(
                holderNpcLineageStruct,
                identity,
                tenure,
                birthDay,
                resolveLifeEnd(identity, birthDay, resolveTenureStart(spawnIdentity, tenure, spanDays), raceData,
                        daysPerYear),
                born ? IdentityUtility.fromLineage(spawnIdentity, tenure - 1) : ProgressionSetting.IDENTITY_NONE,
                ProgressionSetting.IDENTITY_NONE,
                inherits ? parentNpcLineageStruct : null,
                null,
                npcHandle,
                raceData);
    }

    private void standIn(
            long spawnIdentity,
            int tenure,
            int standIn,
            double arriveDay,
            NpcHandle npcHandle,
            RaceData raceData,
            int daysPerYear) {

        long identity = resolveStandInIdentity(spawnIdentity, tenure, standIn);
        double birthDay = drawNewcomerBirthDay(identity, arriveDay, raceData, daysPerYear);

        describe(
                holderNpcLineageStruct,
                identity,
                tenure,
                birthDay,
                resolveLifeEnd(identity, birthDay, arriveDay, raceData, daysPerYear),
                ProgressionSetting.IDENTITY_NONE,
                ProgressionSetting.IDENTITY_NONE,
                null,
                null,
                npcHandle,
                raceData);
    }

    private boolean inheritsSpot(long spawnIdentity, int tenure, double spanDays, RaceData raceData, int daysPerYear) {
        return Math.floorMod(tenure, EntitySetting.NPC_INHERIT_ERA_TENURES) != 0
                && isSpotHeir(spawnIdentity, tenure, spanDays, raceData, daysPerYear);
    }

    private boolean isSpotHeir(long spawnIdentity, int tenure, double spanDays, RaceData raceData, int daysPerYear) {

        long identity = IdentityUtility.fromLineage(spawnIdentity, tenure);

        if (drawBeing(identity, EntitySetting.NPC_LINEAGE_SALT) >= EntitySetting.NPC_LINEAGE_CHILD_CHANCE)
            return false;

        long parentIdentity = IdentityUtility.fromLineage(spawnIdentity, tenure - 1);
        double parentBirthDay = resolveHolderBirthDay(spawnIdentity, tenure - 1, raceData, daysPerYear);
        double parentDeathDay = resolveLifeEnd(parentIdentity, parentBirthDay,
                resolveTenureStart(spawnIdentity, tenure - 1, spanDays), raceData, daysPerYear);
        double birthDay = resolveHolderBirthDay(spawnIdentity, tenure, raceData, daysPerYear);
        double adultDays = raceData.getAdultYears() * daysPerYear;

        return birthDay >= parentBirthDay + adultDays
                && birthDay < parentBirthDay + adultDays + EntitySetting.NPC_HOUSEHOLD_BEARING_YEARS * daysPerYear
                && birthDay < parentDeathDay;
    }

    private double resolveHolderBirthDay(long spawnIdentity, int tenure, RaceData raceData, int daysPerYear) {
        return drawKeeperBirthDay(
                IdentityUtility.fromLineage(spawnIdentity, tenure),
                resolveTenureStart(spawnIdentity, tenure, resolveTenureDays(raceData, daysPerYear)),
                raceData,
                daysPerYear);
    }

    private static long resolveStandInIdentity(long spawnIdentity, int tenure, int standIn) {
        return IdentityUtility.fromMember(spawnIdentity ^ EntitySetting.NPC_STAND_IN_SALT, tenure, standIn);
    }

    // Tenure \\

    double resolveTenureDays(RaceData raceData, int daysPerYear) {
        return (raceData.getAdultYears() + EntitySetting.NPC_TENURE_PAST_ADULT_YEARS) * daysPerYear;
    }

    int resolveTenure(long lineIdentity, double day, double spanDays) {

        double phase = drawBeing(lineIdentity, EntitySetting.NPC_TENURE_PHASE_SALT) * spanDays;
        int tenure = (int) Math.floor((day - phase) / spanDays);

        return day < resolveTenureStart(lineIdentity, tenure, spanDays) ? tenure - 1 : tenure;
    }

    double resolveTenureStart(long lineIdentity, int tenure, double spanDays) {

        double phase = drawBeing(lineIdentity, EntitySetting.NPC_TENURE_PHASE_SALT) * spanDays;

        return phase + (tenure + drawBeing(
                lineIdentity ^ (tenure * EntitySetting.NPC_WINDOW_MIX), EntitySetting.NPC_TENURE_JITTER_SALT)
                * EntitySetting.NPC_TENURE_JITTER_SHARE) * spanDays;
    }

    int resolveLookback(RaceData raceData) {

        float shortest = (raceData.getAdultYears() + EntitySetting.NPC_TENURE_PAST_ADULT_YEARS)
                * (1f - EntitySetting.NPC_TENURE_JITTER_SHARE);
        float longest = raceData.getLifespanYears() + raceData.getLifespanSpreadYears()
                + EntitySetting.NPC_LIFE_LEFT_MIN_YEARS + EntitySetting.NPC_TENURE_TAKEOVER_SPAN_YEARS;

        return (int) Math.ceil(longest / shortest) + 1;
    }

    // Draw \\

    void prepare(WorldHandle worldHandle) {

        this.worldHandle = worldHandle;
        this.personalitySeed = worldHandle.getPersonalitySeed();
    }

    float draw(long identity, long salt) {
        return BiomeFieldUtility.hash01(resolveNature(identity) ^ salt);
    }

    long resolveNature(long identity) {
        return identity ^ personalitySeed;
    }

    long resolveWindow(float seconds) {
        return (long) Math.floor(clockManager.getCalendarDay() * resolveSecondsPerDay() / seconds);
    }

    double resolveSecondsPerDay() {
        return CalendarSetting.MILLIS_PER_REAL_DAY
                / (double) clockManager.getCalendarHandle().getDaysPerDay() / EngineSetting.MILLIS_PER_SECOND;
    }

    float drawAt(long identity, long salt, long window) {
        return draw(identity ^ (window * EntitySetting.NPC_WINDOW_MIX), salt);
    }

    int drawIndex(long identity, long salt, long window, int count) {
        return Math.min(count - 1, (int) (drawAt(identity, salt, window) * count));
    }

    float drawBeing(long identity, long salt) {
        return BiomeFieldUtility.hash01(identity ^ salt);
    }

    float drawLifespan(long identity, RaceData raceData) {

        float stray = drawBeing(identity, EntitySetting.NPC_LIFESPAN_SALT)
                + drawBeing(identity, EntitySetting.NPC_LIFESPAN_SALT + 1) - 1f;

        return raceData.getLifespanYears() + stray * raceData.getLifespanSpreadYears();
    }

    double drawKeeperBirthDay(long identity, double takeDay, RaceData raceData, int daysPerYear) {
        return takeDay - (raceData.getAdultYears() + drawBeing(identity, EntitySetting.NPC_AGE_SALT)
                * EntitySetting.NPC_TENURE_TAKEOVER_SPAN_YEARS) * daysPerYear;
    }

    double resolveLifeEnd(long identity, double birthDay, double livesToDay, RaceData raceData, int daysPerYear) {
        return Math.min(
                resolveDeathDay(identity, birthDay, livesToDay, raceData, daysPerYear),
                saveManager.getFallenDay(worldHandle, identity));
    }

    double drawNewcomerBirthDay(long identity, double arriveDay, RaceData raceData, int daysPerYear) {
        return arriveDay - (raceData.getAdultYears() + drawBeing(identity, EntitySetting.NPC_AGE_SALT)
                * EntitySetting.NPC_NEWCOMER_AGE_SPAN_YEARS) * daysPerYear;
    }

    double resolveDeathDay(long identity, double birthDay, double livesToDay, RaceData raceData, int daysPerYear) {

        float lifespanYears = Math.max(
                drawLifespan(identity, raceData),
                (float) ((livesToDay - birthDay) / daysPerYear) + EntitySetting.NPC_LIFE_LEFT_MIN_YEARS);

        return birthDay + lifespanYears * daysPerYear;
    }

    // Describe \\

    void describe(
            NpcLineageStruct npcLineageStruct,
            long identity,
            int generation,
            double birthDay,
            double deathDay,
            long parentIdentity,
            long otherParentIdentity,
            NpcLineageStruct motherNpcLineageStruct,
            NpcLineageStruct fatherNpcLineageStruct,
            NpcHandle npcHandle,
            RaceData raceData) {

        NpcLineageStruct firstNpcLineageStruct = motherNpcLineageStruct != null ? motherNpcLineageStruct
                : fatherNpcLineageStruct;
        NpcLineageStruct secondNpcLineageStruct = motherNpcLineageStruct != null ? fatherNpcLineageStruct : null;

        npcLineageStruct.live(
                identity,
                generation,
                birthDay,
                Math.min(deathDay, saveManager.getFallenDay(worldHandle, identity)),
                parentIdentity);
        npcLineageStruct.relate(otherParentIdentity, ProgressionSetting.IDENTITY_NONE);
        npcLineageStruct.setNpcID(npcHandle.getNpcID());
        npcLineageStruct.setGenderIndex(Math.min(
                raceData.getGenderCount() - 1,
                (int) (drawBeing(identity, EntitySetting.NPC_GENDER_SALT) * raceData.getGenderCount())));
        drawLooks(npcLineageStruct, firstNpcLineageStruct, secondNpcLineageStruct, raceData);
        npcLineageStruct.setTraitCount(dialogueManager.drawTraits(
                npcHandle.getTraitIDs(),
                npcHandle.getTraitPoolIDs(),
                npcHandle.getTraitDraws(),
                resolveNature(identity),
                parentTraitScratch,
                gatherTraits(firstNpcLineageStruct, secondNpcLineageStruct),
                npcLineageStruct.getTraitIDs()));
    }

    private int gatherTraits(NpcLineageStruct firstNpcLineageStruct, NpcLineageStruct secondNpcLineageStruct) {

        int count = 0;

        if (firstNpcLineageStruct != null) {
            System.arraycopy(firstNpcLineageStruct.getTraitIDs(), 0, parentTraitScratch, count,
                    firstNpcLineageStruct.getTraitCount());
            count += firstNpcLineageStruct.getTraitCount();
        }

        if (secondNpcLineageStruct != null) {
            System.arraycopy(secondNpcLineageStruct.getTraitIDs(), 0, parentTraitScratch, count,
                    secondNpcLineageStruct.getTraitCount());
            count += secondNpcLineageStruct.getTraitCount();
        }

        return count;
    }

    private void drawLooks(
            NpcLineageStruct npcLineageStruct,
            NpcLineageStruct firstNpcLineageStruct,
            NpcLineageStruct secondNpcLineageStruct,
            RaceData raceData) {

        if (!raceData.hasAppearance()) {
            npcLineageStruct.prepareShapes(0);
            return;
        }

        AppearanceData appearanceData = raceData.getAppearanceData();
        long identity = npcLineageStruct.getIdentity();
        boolean born = firstNpcLineageStruct != null;

        npcLineageStruct.prepareColors(appearanceData.getColorCount());

        for (int i = 0; i < appearanceData.getColorCount(); i++) {

            int length = appearanceData.getPalette(i).length;
            boolean inherits = born && drawBeing(identity, EntitySetting.NPC_INHERIT_SALT + i)
                    < EntitySetting.NPC_COLOR_INHERIT_CHANCE;
            NpcLineageStruct giverNpcLineageStruct = secondNpcLineageStruct != null
                    && drawBeing(identity, EntitySetting.NPC_PARENT_PICK_SALT + i) < EntitySetting.NPC_PARENT_PICK_SHARE
                    ? secondNpcLineageStruct
                    : firstNpcLineageStruct;

            npcLineageStruct.setColorIndex(i, inherits
                    ? giverNpcLineageStruct.getColorIndex(i)
                    : Math.min(length - 1, (int) (drawBeing(identity, EntitySetting.NPC_LOOKS_SALT + i) * length)));
        }

        npcLineageStruct.prepareShapes(appearanceData.getShapeCount());

        for (int i = 0; i < npcLineageStruct.getShapeCount(); i++) {

            float fresh = drawBeing(identity, EntitySetting.NPC_SHAPE_SALT + i)
                    * EngineSetting.SIGNED_UNIT_SPAN - 1f;
            float inherited = !born
                    ? fresh
                    : secondNpcLineageStruct != null
                            ? (firstNpcLineageStruct.getShapeOffset(i) + secondNpcLineageStruct.getShapeOffset(i))
                            * EngineSetting.HALF
                            : firstNpcLineageStruct.getShapeOffset(i);

            npcLineageStruct.setShapeOffset(i, fresh + (inherited - fresh) * EntitySetting.NPC_SHAPE_INHERIT_SHARE);
        }
    }

    // Passing \\

    boolean isCheckDue(float deltaTime) {

        checkSeconds -= deltaTime;

        if (checkSeconds > 0f)
            return false;

        checkSeconds = EntitySetting.NPC_LIFE_CHECK_SECONDS;

        return true;
    }

    boolean isUnseen(int resident) {
        return npcTableStruct.getMind(resident) == NpcMind.CALM
                && !npcTableStruct.isTalking(resident)
                && npcTableStruct.getChat(resident) == null
                && !npcPerceptionBranch.isWatched(resident);
    }
}
