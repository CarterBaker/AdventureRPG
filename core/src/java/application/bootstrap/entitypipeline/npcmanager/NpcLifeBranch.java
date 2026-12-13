package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedColor;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.savepipeline.savemanager.SaveManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcLifeBranch extends BranchPackage {

    /*
     * The lives of residents for NpcManager, drawn from noise and the
     * calendar and never saved, so the same world always holds the same
     * people and who holds a spot or a home on any day is decided by code as
     * the world's ground is, worked out from that day alone and never walked
     * from the world's start: a world left unvisited for centuries is found
     * aged, dead and replaced as it would have been at the cost of a world
     * visited yesterday. Every line of holders is cut into tenures
     * (resolveTenure(), resolveTenureStart()), one keeper to each, each
     * lasting about as long as its race takes to come of age and some years
     * more, its start strayed later by a draw. Every age, lifespan and
     * handing on is drawn by the being's identity salted with the world's
     * seed (draw()), and the being itself, its gender, looks and nature, by
     * its identity alone (drawBeing()). describe() gives one being its life,
     * gender, looks and traits, a child taking after the parents it inherits
     * from in each by a draw of its own: every color kept from one of them by
     * chance, its shapes leaning toward theirs, and each of their traits its
     * pool holds inherited by chance. trace() finds whoever holds a spot set
     * by hand now: its tenure's holder, of age as it takes the spot, the last
     * holder's child when a draw says so and one was born in time, a
     * newcomer otherwise, and when the holder has died before the tenure ends
     * a newcomer standing in from that day. A family's looks and nature are
     * passed down for at most NPC_INHERIT_ERA_TENURES tenures before a line
     * draws them afresh, so describing anyone looks back a bounded way.
     * NpcHouseholdBranch lays a home's tenures through the same draws. Every
     * life ends no later than the day the world's saves say the being fell
     * by a blow, so a death in play runs through everything traced after it.
     * isCheckDue() spaces out the looks taken over residents, and isUnseen()
     * says whether one may come, go or be stood anew without any player
     * seeing it.
     */

    // Internal
    private NpcTableStruct residents;
    private ClockManager clockManager;
    private DialogueManager dialogueManager;
    private SaveManager saveManager;
    private NpcPerceptionBranch npcPerceptionBranch;

    // Lineage — the holder traced and the one before it, traded at every tenure described, and the world traced in
    // with its seed
    private NpcLineageStruct holder;
    private NpcLineageStruct parent;
    private WorldHandle worldHandle;
    private long worldSeed;

    // Scratch — both parents' traits, laid end to end for a child to inherit from
    private short[] parentTraitScratch;

    // Check
    private float checkSeconds;

    // Base \\

    @Override
    protected void create() {

        // Lineage
        this.holder = new NpcLineageStruct();
        this.parent = new NpcLineageStruct();

        // Scratch
        this.parentTraitScratch = new short[EngineSetting.DIALOGUE_TRAIT_MAX * 2];
    }

    @Override
    protected void get() {

        // Internal
        this.residents = get(NpcManager.class).getResidents();
        this.clockManager = get(ClockManager.class);
        this.dialogueManager = get(DialogueManager.class);
        this.saveManager = get(SaveManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
    }

    // Trace \\

    // Whoever holds the spot of an identity in a world now, read before the next trace: its tenure's holder, described
    // from the first holder of its line its looks are passed down from, or the newcomer standing in once it has died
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

        while (holder.getDeathDay() <= now && standIn < EngineSetting.NPC_STAND_IN_MAX)
            standIn(spawnIdentity, tenure, ++standIn, holder.getDeathDay(), npcHandle, raceData, daysPerYear);

        return holder;
    }

    // The identity of whoever holds the spot of an identity now, by dates alone, so a holder can be found replaced
    // without describing anyone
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

        for (int standIn = 1; deathDay <= now && standIn <= EngineSetting.NPC_STAND_IN_MAX; standIn++) {

            double arriveDay = deathDay;

            identity = resolveStandInIdentity(spawnIdentity, tenure, standIn);
            birthDay = drawNewcomerBirthDay(identity, arriveDay, raceData, daysPerYear);
            deathDay = resolveLifeEnd(identity, birthDay, arriveDay, raceData, daysPerYear);
        }

        return identity;
    }

    // One tenure's holder described into the holder, the last one described becoming its parent when it inherits
    private void describeHolder(
            long spawnIdentity,
            int tenure,
            boolean inherits,
            double spanDays,
            NpcHandle npcHandle,
            RaceData raceData,
            int daysPerYear) {

        NpcLineageStruct before = holder;

        holder = parent;
        parent = before;

        long identity = IdentityUtility.fromLineage(spawnIdentity, tenure);
        double birthDay = resolveHolderBirthDay(spawnIdentity, tenure, raceData, daysPerYear);
        boolean born = isSpotHeir(spawnIdentity, tenure, spanDays, raceData, daysPerYear);

        describe(
                holder,
                identity,
                tenure,
                birthDay,
                resolveLifeEnd(identity, birthDay, resolveTenureStart(spawnIdentity, tenure, spanDays), raceData,
                        daysPerYear),
                born ? IdentityUtility.fromLineage(spawnIdentity, tenure - 1) : EngineSetting.IDENTITY_NONE,
                EngineSetting.IDENTITY_NONE,
                inherits ? parent : null,
                null,
                npcHandle,
                raceData);
    }

    // A newcomer of age standing in for the tenure's holder from the day the one before it died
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
                holder,
                identity,
                tenure,
                birthDay,
                resolveLifeEnd(identity, birthDay, arriveDay, raceData, daysPerYear),
                EngineSetting.IDENTITY_NONE,
                EngineSetting.IDENTITY_NONE,
                null,
                null,
                npcHandle,
                raceData);
    }

    // True when a spot's tenure holder takes after the one before it: its child, born in time and while that one
    // lived, and within the stretch of tenures a family's looks are passed down through
    private boolean inheritsSpot(long spawnIdentity, int tenure, double spanDays, RaceData raceData, int daysPerYear) {
        return Math.floorMod(tenure, EngineSetting.NPC_INHERIT_ERA_TENURES) != 0
                && isSpotHeir(spawnIdentity, tenure, spanDays, raceData, daysPerYear);
    }

    // True when a spot's tenure passes to the last holder's child: by a draw, and only when that child was born once
    // the last holder came of age, within its bearing years and before it died
    private boolean isSpotHeir(long spawnIdentity, int tenure, double spanDays, RaceData raceData, int daysPerYear) {

        long identity = IdentityUtility.fromLineage(spawnIdentity, tenure);

        if (draw(identity, EngineSetting.NPC_LINEAGE_SALT) >= EngineSetting.NPC_LINEAGE_CHILD_CHANCE)
            return false;

        long parentIdentity = IdentityUtility.fromLineage(spawnIdentity, tenure - 1);
        double parentBirthDay = resolveHolderBirthDay(spawnIdentity, tenure - 1, raceData, daysPerYear);
        double parentDeathDay = resolveLifeEnd(parentIdentity, parentBirthDay,
                resolveTenureStart(spawnIdentity, tenure - 1, spanDays), raceData, daysPerYear);
        double birthDay = resolveHolderBirthDay(spawnIdentity, tenure, raceData, daysPerYear);
        double adultDays = raceData.getAdultYears() * daysPerYear;

        return birthDay >= parentBirthDay + adultDays
                && birthDay < parentBirthDay + adultDays + EngineSetting.NPC_HOUSEHOLD_BEARING_YEARS * daysPerYear
                && birthDay < parentDeathDay;
    }

    // The day a spot's tenure holder was born, of age by a drawn span as its tenure starts
    private double resolveHolderBirthDay(long spawnIdentity, int tenure, RaceData raceData, int daysPerYear) {
        return drawKeeperBirthDay(
                IdentityUtility.fromLineage(spawnIdentity, tenure),
                resolveTenureStart(spawnIdentity, tenure, resolveTenureDays(raceData, daysPerYear)),
                raceData,
                daysPerYear);
    }

    private static long resolveStandInIdentity(long spawnIdentity, int tenure, int standIn) {
        return IdentityUtility.fromMember(spawnIdentity ^ EngineSetting.NPC_STAND_IN_SALT, tenure, standIn);
    }

    // Tenure \\

    // How many days one tenure of a line of a race's beings lasts before its start strays: its coming of age and
    // some years more
    double resolveTenureDays(RaceData raceData, int daysPerYear) {
        return (raceData.getAdultYears() + EngineSetting.NPC_TENURE_PAST_ADULT_YEARS) * daysPerYear;
    }

    // The tenure of a line a day falls in
    int resolveTenure(long lineIdentity, double day, double spanDays) {

        double phase = draw(lineIdentity, EngineSetting.NPC_TENURE_PHASE_SALT) * spanDays;
        int tenure = (int) Math.floor((day - phase) / spanDays);

        return day < resolveTenureStart(lineIdentity, tenure, spanDays) ? tenure - 1 : tenure;
    }

    // The day a tenure of a line starts: its place on the line's grid, strayed later by a drawn share
    double resolveTenureStart(long lineIdentity, int tenure, double spanDays) {

        double phase = draw(lineIdentity, EngineSetting.NPC_TENURE_PHASE_SALT) * spanDays;

        return phase + (tenure + drawAt(lineIdentity, EngineSetting.NPC_TENURE_JITTER_SALT, tenure)
                * EngineSetting.NPC_TENURE_JITTER_SHARE) * spanDays;
    }

    // How many tenures before a day's a being of a race who took up its place in one may still be there: the most
    // years a life runs past coming of age, over the shortest a tenure lasts
    int resolveLookback(RaceData raceData) {

        float shortest = (raceData.getAdultYears() + EngineSetting.NPC_TENURE_PAST_ADULT_YEARS)
                * (1f - EngineSetting.NPC_TENURE_JITTER_SHARE);
        float longest = raceData.getLifespanYears() + raceData.getLifespanSpreadYears()
                + EngineSetting.NPC_LIFE_LEFT_MIN_YEARS + EngineSetting.NPC_TENURE_TAKEOVER_SPAN_YEARS;

        return (int) Math.ceil(longest / shortest) + 1;
    }

    // Draw \\

    // The world every timeline draw that follows is salted with the seed of, and whose saves every life is ended by
    void prepare(WorldHandle worldHandle) {
        this.worldHandle = worldHandle;
        this.worldSeed = worldHandle.getSeed();
    }

    // A draw of the timeline, by the identity and the world's seed
    float draw(long identity, long salt) {
        return BiomeFieldUtility.hash01(identity ^ salt ^ worldSeed);
    }

    // The window of game time a span of real seconds of play marks off now, counted from the calendar's first day, so
    // every being keeps the same time whenever it is watched
    long resolveWindow(float seconds) {
        return (long) Math.floor(clockManager.getCalendarDay() * resolveSecondsPerDay() / seconds);
    }

    // How many real seconds of play one calendar day lasts
    double resolveSecondsPerDay() {
        return EngineSetting.MILLIS_PER_REAL_DAY
                / (double) clockManager.getCalendarHandle().getDaysPerDay() / EngineSetting.MILLIS_PER_SECOND;
    }

    // A draw of the timeline within a window of game time, by the identity and the world's seed
    float drawAt(long identity, long salt, long window) {
        return draw(identity ^ (window * EngineSetting.NPC_WINDOW_MIX), salt);
    }

    // A draw of the being itself, by its identity alone, so a spot's first holder is the same being in any world
    float drawBeing(long identity, long salt) {
        return BiomeFieldUtility.hash01(identity ^ salt);
    }

    // A lifespan about the race's, as far off it either way as its spread, nearer it more often than not
    float drawLifespan(long identity, RaceData raceData) {

        float stray = draw(identity, EngineSetting.NPC_LIFESPAN_SALT)
                + draw(identity, EngineSetting.NPC_LIFESPAN_SALT + 1) - 1f;

        return raceData.getLifespanYears() + stray * raceData.getLifespanSpreadYears();
    }

    // The day a keeper taking up its tenure on a day was born, of age by a drawn span by then
    double drawKeeperBirthDay(long identity, double takeDay, RaceData raceData, int daysPerYear) {
        return takeDay - (raceData.getAdultYears() + draw(identity, EngineSetting.NPC_AGE_SALT)
                * EngineSetting.NPC_TENURE_TAKEOVER_SPAN_YEARS) * daysPerYear;
    }

    // The day a being born on a day dies, never before some years past a day it lives to see, and no later than the
    // day the world's saves say it fell by a blow
    double resolveLifeEnd(long identity, double birthDay, double livesToDay, RaceData raceData, int daysPerYear) {
        return Math.min(
                resolveDeathDay(identity, birthDay, livesToDay, raceData, daysPerYear),
                saveManager.getFallenDay(worldHandle, identity));
    }

    // The day a being drawn to come of age when it arrives on a day was born
    double drawNewcomerBirthDay(long identity, double arriveDay, RaceData raceData, int daysPerYear) {
        return arriveDay - (raceData.getAdultYears() + draw(identity, EngineSetting.NPC_AGE_SALT)
                * EngineSetting.NPC_NEWCOMER_AGE_SPAN_YEARS) * daysPerYear;
    }

    // The day a being born on a day dies, its drawn lifespan never ending sooner than some years past a day it lives
    // to see
    double resolveDeathDay(long identity, double birthDay, double livesToDay, RaceData raceData, int daysPerYear) {

        float lifespanYears = Math.max(
                drawLifespan(identity, raceData),
                (float) ((livesToDay - birthDay) / daysPerYear) + EngineSetting.NPC_LIFE_LEFT_MIN_YEARS);

        return birthDay + lifespanYears * daysPerYear;
    }

    // Describe \\

    // A being's life, ended no later than the day it fell by a blow, its gender, looks and nature, taken after the
    // parents it inherits from, either or both of which may be none, whoever its parents are
    void describe(
            NpcLineageStruct lineage,
            long identity,
            int generation,
            double birthDay,
            double deathDay,
            long parentIdentity,
            long otherParentIdentity,
            NpcLineageStruct mother,
            NpcLineageStruct father,
            NpcHandle npcHandle,
            RaceData raceData) {

        NpcLineageStruct first = mother != null ? mother : father;
        NpcLineageStruct second = mother != null ? father : null;

        lineage.live(
                identity,
                generation,
                birthDay,
                Math.min(deathDay, saveManager.getFallenDay(worldHandle, identity)),
                parentIdentity);
        lineage.relate(otherParentIdentity, EngineSetting.IDENTITY_NONE);
        lineage.setNpcID(npcHandle.getNpcID());
        lineage.setGenderIndex(Math.min(
                raceData.getGenderCount() - 1,
                (int) (drawBeing(identity, EngineSetting.NPC_GENDER_SALT) * raceData.getGenderCount())));
        drawLooks(lineage, first, second, raceData);
        lineage.setTraitCount(dialogueManager.drawTraits(
                npcHandle.getTraitIDs(),
                npcHandle.getTraitPoolIDs(),
                npcHandle.getTraitDraws(),
                identity,
                parentTraitScratch,
                gatherTraits(first, second),
                lineage.getTraitIDs()));
    }

    // Every trait either parent was drawn with, laid end to end, returned by count
    private int gatherTraits(NpcLineageStruct first, NpcLineageStruct second) {

        int count = 0;

        if (first != null) {
            System.arraycopy(first.getTraitIDs(), 0, parentTraitScratch, count, first.getTraitCount());
            count += first.getTraitCount();
        }

        if (second != null) {
            System.arraycopy(second.getTraitIDs(), 0, parentTraitScratch, count, second.getTraitCount());
            count += second.getTraitCount();
        }

        return count;
    }

    // Every color a palette entry and every shape an offset, a child keeping each color of one parent or the other by
    // a draw and its shapes leaning toward theirs
    private void drawLooks(
            NpcLineageStruct lineage,
            NpcLineageStruct first,
            NpcLineageStruct second,
            RaceData raceData) {

        if (!raceData.hasAppearance()) {
            lineage.prepareShapes(0);
            return;
        }

        AppearanceData appearanceData = raceData.getAppearanceData();
        long identity = lineage.getIdentity();
        boolean born = first != null;

        for (int i = 0; i < SkinnedColor.VALUES.length; i++) {

            int length = appearanceData.getPalette(SkinnedColor.VALUES[i]).length;
            boolean inherits = born && drawBeing(identity, EngineSetting.NPC_INHERIT_SALT + i)
                    < EngineSetting.NPC_COLOR_INHERIT_CHANCE;
            NpcLineageStruct giver = second != null
                    && drawBeing(identity, EngineSetting.NPC_PARENT_PICK_SALT + i) < EngineSetting.NPC_PARENT_PICK_SHARE
                    ? second
                    : first;

            lineage.setColorIndex(i, inherits
                    ? giver.getColorIndex(i)
                    : Math.min(length - 1, (int) (drawBeing(identity, EngineSetting.NPC_LOOKS_SALT + i) * length)));
        }

        lineage.prepareShapes(appearanceData.getShapeCount());

        for (int i = 0; i < lineage.getShapeCount(); i++) {

            float fresh = drawBeing(identity, EngineSetting.NPC_LOOKS_SALT + SkinnedColor.VALUES.length + i) * 2f - 1f;
            float inherited = !born
                    ? fresh
                    : second != null
                            ? (first.getShapeOffset(i) + second.getShapeOffset(i)) * 0.5f
                            : first.getShapeOffset(i);

            lineage.setShapeOffset(i, fresh + (inherited - fresh) * EngineSetting.NPC_SHAPE_INHERIT_SHARE);
        }
    }

    // Passing \\

    // True once every NPC_LIFE_CHECK_SECONDS, when the residents are looked over for having outlived their years
    boolean isCheckDue(float deltaTime) {

        checkSeconds -= deltaTime;

        if (checkSeconds > 0f)
            return false;

        checkSeconds = EngineSetting.NPC_LIFE_CHECK_SECONDS;

        return true;
    }

    // True when the resident may come, go or be stood anew unseen: calm, free of any talk, and out of every player's
    // sight
    boolean isUnseen(int resident) {
        return residents.getMind(resident) == NpcMind.CALM
                && !residents.isTalking(resident)
                && residents.getChat(resident) == null
                && !npcPerceptionBranch.isWatched(resident);
    }
}
