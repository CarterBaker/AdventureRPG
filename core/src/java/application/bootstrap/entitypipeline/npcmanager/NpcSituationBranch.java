package application.bootstrap.entitypipeline.npcmanager;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.activity.ActivityHandle;
import application.bootstrap.entitypipeline.activitymanager.ActivityManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.progression.DispositionHandle;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class NpcSituationBranch extends BranchPackage {

    /*
     * Puts somebody into a made-up situation for a trained talk, for NpcManager, so a trainer meets every kind of
     * moment without waiting for it. choose() draws anyone at all who can be talked with near a speaker. begin() draws
     * the situation by chance: a mood, how it stands toward the speaker, the part of the day, the weather, what it is
     * busy with, and who is armed, hurt or dead. The mood and the regard are truly its own while the talk lasts and are
     * put back by end(); the rest is only written over the true moment as the talk is briefed, and changes nothing in
     * the world. One talk is trained at a time.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private NpcManager npcManager;
    private ActivityManager activityManager;
    private MoodManager moodManager;
    private ProgressionManager progressionManager;

    // Situation
    private EntityInstance residentEntityInstance;
    private long speakerIdentity;
    private long mask;
    private String hourName;
    private String saying;

    // Before
    private float[] beforeMoodLevels;
    private double beforeMoodTime;
    private float beforeAffinity;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.npcManager = get(NpcManager.class);
        this.npcTableStruct = npcManager.getResidents();
        this.activityManager = get(ActivityManager.class);
        this.moodManager = get(MoodManager.class);
        this.progressionManager = get(ProgressionManager.class);
    }

    @Override
    protected void awake() {

        // Before
        this.beforeMoodLevels = new float[moodManager.getMoodIDCount()];
    }

    // Choose \\

    int choose(EntityInstance speakerEntityInstance) {

        int chosen = EntitySetting.NPC_TABLE_SLOT_NONE;
        int count = 0;

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.isFallen(resident) || !npcTableStruct.isPlaced(resident)
                    || !npcManager.isApproachable(resident) || npcTableStruct.getEntityInstance(resident)
                            .getWorldHandle() != speakerEntityInstance.getWorldHandle())
                continue;

            count++;

            if (ThreadLocalRandom.current().nextInt(count) == 0)
                chosen = resident;
        }

        return chosen;
    }

    // Begin \\

    void begin(int resident, EntityInstance speakerEntityInstance) {

        this.residentEntityInstance = npcTableStruct.getEntityInstance(resident);
        this.speakerIdentity = speakerEntityInstance.getConductHandle().getIdentity();

        remember();
        drawNature();
        drawMoment();
    }

    private void remember() {

        DispositionHandle dispositionHandle = residentEntityInstance.getDispositionHandle();

        for (short moodID = 0; moodID < beforeMoodLevels.length; moodID++)
            beforeMoodLevels[moodID] = dispositionHandle.getMoodLevel(moodID);

        this.beforeMoodTime = dispositionHandle.getMoodTime();
        this.beforeAffinity = residentEntityInstance.getConductHandle().getAffinity(speakerIdentity);
    }

    private void drawNature() {

        DispositionHandle dispositionHandle = residentEntityInstance.getDispositionHandle();
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (short moodID = 0; moodID < beforeMoodLevels.length; moodID++)
            dispositionHandle.setMoodLevel(moodID, 0f);

        dispositionHandle.setMoodTime(progressionManager.getTime());

        if (happens(EntitySetting.NPC_SITUATION_MOOD_CHANCE))
            dispositionHandle.setMoodLevel(
                    (short) random.nextInt(EngineSetting.REGISTRY_RESERVED_ID + 1, beforeMoodLevels.length),
                    random.nextFloat(EntitySetting.NPC_SITUATION_MOOD_MIN, 1f));

        residentEntityInstance.getConductHandle().setAffinity(
                speakerIdentity,
                happens(EntitySetting.NPC_SITUATION_MET_CHANCE)
                        ? random.nextFloat(
                                EntitySetting.NPC_SITUATION_AFFINITY_MIN, EntitySetting.NPC_SITUATION_AFFINITY_MAX)
                        : 0f);
    }

    private void drawMoment() {

        ThreadLocalRandom random = ThreadLocalRandom.current();
        ActivityHandle activityHandle = activityManager.getActivityHandleFromActivityID(
                (short) random.nextInt(EngineSetting.REGISTRY_RESERVED_ID + 1, activityManager.getActivityIDCount()));

        this.mask = 0L;
        this.hourName = EntitySetting.NPC_HOUR_NAMES[random.nextInt(EntitySetting.NPC_HOUR_NAMES.length)];
        this.saying = activityHandle.getSaying();

        if (!activityHandle.isAsleep())
            draw(DialogueMatter.BUSY, EntitySetting.NPC_SITUATION_BUSY_CHANCE);

        draw(DialogueMatter.HURT, EntitySetting.NPC_SITUATION_HURT_CHANCE);
        draw(DialogueMatter.ARMED, EntitySetting.NPC_SITUATION_ARMED_CHANCE);
        draw(DialogueMatter.BLEEDING, EntitySetting.NPC_SITUATION_BLEEDING_CHANCE);
        draw(DialogueMatter.DEATH, EntitySetting.NPC_SITUATION_DEATH_CHANCE);
        draw(DialogueMatter.WINDY, EntitySetting.NPC_SITUATION_WINDY_CHANCE);

        if (happens(EntitySetting.NPC_SITUATION_FALLING_CHANCE))
            this.mask |= EntitySetting.NPC_SITUATION_SKIES[random.nextInt(EntitySetting.NPC_SITUATION_SKIES.length)]
                    .toMask();

        if ((mask & DialogueMatter.SNOWING.toMask()) != 0)
            this.mask |= DialogueMatter.COLD.toMask();
        else if (happens(EntitySetting.NPC_SITUATION_WARMTH_CHANCE))
            this.mask |= (random.nextBoolean() ? DialogueMatter.COLD : DialogueMatter.HOT).toMask();
    }

    private void draw(DialogueMatter matter, float chance) {
        if (happens(chance))
            this.mask |= matter.toMask();
    }

    private boolean happens(float chance) {
        return ThreadLocalRandom.current().nextFloat() < chance;
    }

    // Brief \\

    void brief(int resident, DialogueMatterStruct dialogueMatterStruct) {

        if (npcTableStruct.getEntityInstance(resident) != residentEntityInstance)
            return;

        dialogueMatterStruct.replace(EntitySetting.NPC_SITUATION_MATTERS, mask);
        dialogueMatterStruct.beginWords(DialogueValue.HOUR).append(hourName);

        if ((mask & DialogueMatter.BUSY.toMask()) != 0)
            dialogueMatterStruct.beginWords(DialogueValue.DOING).append(saying);
    }

    // End \\

    void end() {

        DispositionHandle dispositionHandle = residentEntityInstance.getDispositionHandle();

        for (short moodID = 0; moodID < beforeMoodLevels.length; moodID++)
            dispositionHandle.setMoodLevel(moodID, beforeMoodLevels[moodID]);

        dispositionHandle.setMoodTime(beforeMoodTime);
        residentEntityInstance.getConductHandle().setAffinity(speakerIdentity, beforeAffinity);
        this.residentEntityInstance = null;
    }
}
