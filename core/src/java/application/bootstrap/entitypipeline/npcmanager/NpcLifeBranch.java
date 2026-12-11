package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.progression.LifeHandle;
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
     * people and the whole timeline of a spot or a home is decided by code
     * as the world's ground is: however long the world went unvisited, its
     * people are found aged, dead and replaced as they would have been.
     * Every age, lifespan and handing on is drawn by the being's identity
     * salted with the world's seed (draw()), and the being itself, its
     * gender, looks and nature, by its identity alone (drawBeing()), so a
     * first holder is the same being in any world. describe() gives one
     * being its life, gender, looks and traits, a child taking after its
     * parents in each by a draw of its own: every color kept from one of
     * them by chance, its shapes leaning toward theirs, and each of their
     * traits its pool holds inherited by chance. trace() walks a spot set by
     * hand from the being holding it as the world starts to whoever holds it
     * now: the first of age somewhere within its life as the world starts,
     * and when one dies the spot passes to its child, born when it was of age
     * and grown by then, or to a newcomer of age. NpcHouseholdBranch walks a
     * home's family through the same draws. Every life ends no later than the
     * day the world's saves say the being fell by a blow, so a death in play
     * runs through everything traced after it. isCheckDue() spaces out the looks
     * taken over residents, and hasPassed() says whether one has outlived its
     * years and may pass away: calm, free of any talk, and with no player
     * near enough to see it go.
     */

    // Internal
    private NpcTableStruct residents;
    private ClockManager clockManager;
    private DialogueManager dialogueManager;
    private SaveManager saveManager;
    private NpcPerceptionBranch npcPerceptionBranch;

    // Lineage — the holder traced and the one before it, traded at every generation, and the world traced in with
    // its seed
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

    // Whoever holds the spot of an identity in a world now, read before the next trace
    NpcLineageStruct trace(long spawnIdentity, WorldHandle worldHandle, NpcHandle npcHandle, RaceData raceData) {

        prepare(worldHandle);

        double now = clockManager.getCalendarDay();
        int daysPerYear = clockManager.getDaysPerYear();
        float adultYears = raceData.getAdultYears();
        float lifespanYears = drawLifespan(spawnIdentity, raceData);
        float ageYears = adultYears + draw(spawnIdentity, EngineSetting.NPC_AGE_SALT) * (lifespanYears - adultYears);
        double birthDay = clockManager.getStartCalendarDay() - ageYears * daysPerYear;

        describe(
                holder,
                spawnIdentity,
                0,
                birthDay,
                birthDay + lifespanYears * daysPerYear,
                null,
                null,
                npcHandle,
                raceData);

        while (holder.getDeathDay() <= now && holder.getGeneration() < EngineSetting.NPC_GENERATION_MAX)
            succeed(spawnIdentity, npcHandle, raceData, daysPerYear);

        return holder;
    }

    // The spot passed on at the holder's death, to its child when it had one grown by then, else to a newcomer
    private void succeed(long spawnIdentity, NpcHandle npcHandle, RaceData raceData, int daysPerYear) {

        NpcLineageStruct before = holder;

        holder = parent;
        parent = before;

        int generation = parent.getGeneration() + 1;
        long identity = IdentityUtility.fromLineage(spawnIdentity, generation);
        double handoverDay = parent.getDeathDay();
        float adultYears = raceData.getAdultYears();
        double childBirthDay = parent.getBirthDay()
                + (adultYears + draw(identity, EngineSetting.NPC_AGE_SALT) * EngineSetting.NPC_PARENT_AGE_SPAN_YEARS)
                        * daysPerYear;
        boolean born = draw(identity, EngineSetting.NPC_LINEAGE_SALT) < EngineSetting.NPC_LINEAGE_CHILD_CHANCE
                && handoverDay - childBirthDay >= adultYears * daysPerYear;
        double birthDay = born ? childBirthDay : drawNewcomerBirthDay(identity, handoverDay, raceData, daysPerYear);

        describe(
                holder,
                identity,
                generation,
                birthDay,
                resolveDeathDay(identity, birthDay, handoverDay, raceData, daysPerYear),
                born ? parent : null,
                null,
                npcHandle,
                raceData);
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

        double secondsPerDay = EngineSetting.MILLIS_PER_REAL_DAY
                / (double) clockManager.getCalendarHandle().getDaysPerDay() / EngineSetting.MILLIS_PER_SECOND;

        return (long) Math.floor(clockManager.getCalendarDay() * secondsPerDay / seconds);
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

    // A being's life, ended no later than the day it fell by a blow, its gender, looks and nature, a child's taken
    // after its parents, either or both of which may be none
    void describe(
            NpcLineageStruct lineage,
            long identity,
            int generation,
            double birthDay,
            double deathDay,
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
                first != null ? first.getIdentity() : EngineSetting.IDENTITY_NONE);
        lineage.relate(
                second != null ? second.getIdentity() : EngineSetting.IDENTITY_NONE,
                EngineSetting.IDENTITY_NONE);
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

    // True when the resident has outlived its years and may pass away unseen
    boolean hasPassed(int resident) {

        LifeHandle lifeHandle = residents.getEntityInstance(resident).getLifeHandle();

        return lifeHandle.isKnown()
                && lifeHandle.getDeathDay() <= clockManager.getCalendarDay()
                && isUnseen(resident);
    }

    // True when the resident may come or go unseen: calm, free of any talk, and with no player near
    boolean isUnseen(int resident) {
        return residents.getMind(resident) == NpcMind.CALM
                && !residents.isTalking(resident)
                && residents.getChat(resident) == null
                && !npcPerceptionBranch.isPlayerWithin(resident, EngineSetting.NPC_LIFE_UNSEEN_BLOCKS);
    }
}
