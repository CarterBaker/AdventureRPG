package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.entitypipeline.appearance.AppearanceData;
import application.bootstrap.entitypipeline.npc.NpcHandle;
import application.bootstrap.entitypipeline.npc.NpcInstance;
import application.bootstrap.entitypipeline.npc.NpcLineageStruct;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.progression.LifeHandle;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.geometrypipeline.skinnedbuffer.SkinnedColor;
import application.bootstrap.progressionpipeline.util.IdentityUtility;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcLifeBranch extends BranchPackage {

    /*
     * The lives of residents for NpcManager, drawn from noise and the
     * calendar and never saved, so the same world always holds the same
     * people and the whole timeline of a spot is decided by code as the
     * world's ground is: however long the world went unvisited, its people
     * are found aged, dead and replaced as they would have been. Every age,
     * lifespan and handing on is drawn by the holder's identity salted with
     * the world's seed. trace() walks a spot's line from the being holding it as the
     * world starts to whoever holds it now: each holder's lifespan is drawn
     * by its identity about its race's, the first of age somewhere within its
     * life as the world starts, and when one dies its spot passes either to
     * its child, born when it was of age and grown by then, or to a newcomer
     * of age; which, and every age, by the identity of the one taking it.
     * Each holder is drawn a gender, looks and traits, a child taking after
     * its parent in each by a draw of its own. isCheckDue() spaces out the
     * looks taken over residents, and hasPassed() says whether one has
     * outlived its years and may pass away: calm, free of any talk, and with
     * no player near enough to see it go.
     */

    // Internal
    private ClockManager clockManager;
    private DialogueManager dialogueManager;
    private NpcPerceptionBranch npcPerceptionBranch;

    // Lineage — the holder traced and the one before it, traded at every generation, and the seed of the world
    // traced in
    private NpcLineageStruct holder;
    private NpcLineageStruct parent;
    private long worldSeed;

    // Check
    private float checkSeconds;

    // Base \\

    @Override
    protected void create() {

        // Lineage
        this.holder = new NpcLineageStruct();
        this.parent = new NpcLineageStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.dialogueManager = get(DialogueManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
    }

    // Trace \\

    // Whoever holds the spot of an identity in a world of a seed now, read before the next trace
    NpcLineageStruct trace(long spawnIdentity, long worldSeed, NpcHandle npcHandle, RaceData raceData) {

        this.worldSeed = worldSeed;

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
                EngineSetting.IDENTITY_NONE,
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
        double birthDay = born
                ? childBirthDay
                : handoverDay - (adultYears + draw(identity, EngineSetting.NPC_AGE_SALT)
                        * EngineSetting.NPC_NEWCOMER_AGE_SPAN_YEARS) * daysPerYear;
        float lifespanYears = Math.max(
                drawLifespan(identity, raceData),
                (float) ((handoverDay - birthDay) / daysPerYear) + EngineSetting.NPC_LIFE_LEFT_MIN_YEARS);

        describe(
                holder,
                identity,
                generation,
                birthDay,
                birthDay + lifespanYears * daysPerYear,
                born ? parent.getIdentity() : EngineSetting.IDENTITY_NONE,
                npcHandle,
                raceData);
    }

    // A holder's life, gender, looks and nature, a child's taken after the parent before it
    private void describe(
            NpcLineageStruct lineage,
            long identity,
            int generation,
            double birthDay,
            double deathDay,
            long parentIdentity,
            NpcHandle npcHandle,
            RaceData raceData) {

        lineage.live(identity, generation, birthDay, deathDay, parentIdentity);
        lineage.setGenderIndex(Math.min(
                raceData.getGenderCount() - 1,
                (int) (drawBeing(identity, EngineSetting.NPC_GENDER_SALT) * raceData.getGenderCount())));
        drawLooks(lineage, raceData);
        lineage.setTraitCount(dialogueManager.drawTraits(
                npcHandle.getTraitIDs(),
                npcHandle.getTraitPoolIDs(),
                npcHandle.getTraitDraws(),
                identity,
                parent.getTraitIDs(),
                lineage.isBornToSpot() ? parent.getTraitCount() : 0,
                lineage.getTraitIDs()));
    }

    // Every color a palette entry and every shape an offset, a child keeping each of its parent's colors by a draw
    // and its shapes leaning toward its parent's
    private void drawLooks(NpcLineageStruct lineage, RaceData raceData) {

        if (!raceData.hasAppearance()) {
            lineage.prepareShapes(0);
            return;
        }

        AppearanceData appearanceData = raceData.getAppearanceData();
        long identity = lineage.getIdentity();
        boolean born = lineage.isBornToSpot();

        for (int i = 0; i < SkinnedColor.VALUES.length; i++) {

            int length = appearanceData.getPalette(SkinnedColor.VALUES[i]).length;
            boolean inherits = born && drawBeing(identity, EngineSetting.NPC_INHERIT_SALT + i)
                    < EngineSetting.NPC_COLOR_INHERIT_CHANCE;

            lineage.setColorIndex(i, inherits
                    ? parent.getColorIndex(i)
                    : Math.min(length - 1, (int) (drawBeing(identity, EngineSetting.NPC_LOOKS_SALT + i) * length)));
        }

        lineage.prepareShapes(appearanceData.getShapeCount());

        for (int i = 0; i < lineage.getShapeCount(); i++) {

            float fresh = drawBeing(identity, EngineSetting.NPC_LOOKS_SALT + SkinnedColor.VALUES.length + i) * 2f - 1f;

            lineage.setShapeOffset(i, born
                    ? fresh + (parent.getShapeOffset(i) - fresh) * EngineSetting.NPC_SHAPE_INHERIT_SHARE
                    : fresh);
        }
    }

    // A lifespan about the race's, as far off it either way as its spread, nearer it more often than not
    private float drawLifespan(long identity, RaceData raceData) {

        float stray = draw(identity, EngineSetting.NPC_LIFESPAN_SALT)
                + draw(identity, EngineSetting.NPC_LIFESPAN_SALT + 1) - 1f;

        return raceData.getLifespanYears() + stray * raceData.getLifespanSpreadYears();
    }

    // A draw of the timeline, by the identity and the world's seed
    private float draw(long identity, long salt) {
        return BiomeFieldUtility.hash01(identity ^ salt ^ worldSeed);
    }

    // A draw of the holder itself, by its identity alone, so a spot's first holder is the same being in any world
    private float drawBeing(long identity, long salt) {
        return BiomeFieldUtility.hash01(identity ^ salt);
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

    // True when the resident has outlived its years and may pass away unseen: calm, free of any talk, no player near
    boolean hasPassed(NpcInstance resident) {

        LifeHandle lifeHandle = resident.getEntityInstance().getLifeHandle();

        return lifeHandle.isKnown()
                && lifeHandle.getDeathDay() <= clockManager.getCalendarDay()
                && resident.getMind() == NpcMind.CALM
                && !resident.isTalking()
                && resident.getChat() == null
                && !npcPerceptionBranch.isPlayerWithin(resident, EngineSetting.NPC_LIFE_UNSEEN_BLOCKS);
    }
}
