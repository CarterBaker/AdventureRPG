package application.bootstrap.encounterpipeline.effectmanager;

import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.moodmanager.MoodManager;
import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;

class RegardEffectBranch extends EffectBranch {

    /*
     * Effects on what the two think and make of each other: the being's regard for the player, its mood, what the
     * player is held to have done, and the names they know each other by.
     */

    // Internal
    private ProgressionManager progressionManager;
    private MoodManager moodManager;
    private DeedManager deedManager;
    private DialogueManager dialogueManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.progressionManager = get(ProgressionManager.class);
        this.moodManager = get(MoodManager.class);
        this.deedManager = get(DeedManager.class);
        this.dialogueManager = get(DialogueManager.class);

        super.get();
    }

    // Declare \\

    @Override
    protected void declare() {

        declare(EncounterSetting.EFFECT_REGARD, this::doRegard);
        declare(EncounterSetting.EFFECT_MOOD, this::doMood, moodManager::getMoodIDFromMoodName);
        declare(EncounterSetting.EFFECT_DEED, this::doDeed, deedManager::getDeedIDFromDeedName);
        declare(EncounterSetting.EFFECT_GIVE_NAME, this::doGiveName);
        declare(EncounterSetting.EFFECT_LEARN_NAME, this::doLearnName);
        declare(EncounterSetting.EFFECT_WOUND, this::doWound);
        declare(EncounterSetting.EFFECT_HEAL, this::doHeal);
    }

    // Act \\

    private void doRegard(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        progressionManager.shiftAffinity(encounterTurnStruct.getBeing(), encounterTurnStruct.getPlayer(), amount);
    }

    private void doMood(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        encounterTurnStruct.getBeing().getDispositionHandle().setMoodLevel((short) reference, Math.clamp(
                encounterTurnStruct.getBeing().getDispositionHandle().getMoodLevel((short) reference) + amount, 0f,
                1f));
    }

    private void doDeed(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        progressionManager.perform(encounterTurnStruct.getPlayer(), (short) reference, amount);
    }

    private void doGiveName(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        dialogueManager.introduceBeing(encounterTurnStruct.getBeing(), encounterTurnStruct.getPlayer());
    }

    private void doLearnName(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        dialogueManager.callBeing(
                encounterTurnStruct.getBeing(), encounterTurnStruct.getPlayer(),
                encounterTurnStruct.getExchange().hasGiven()
                        ? encounterTurnStruct.getExchange().getGiven()
                        : encounterTurnStruct.getPlayer().getDispositionHandle().getName());
    }

    private void doWound(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        progressionManager.wound(encounterTurnStruct.getPlayer(), amount, false);
    }

    private void doHeal(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        progressionManager.restore(encounterTurnStruct.getPlayer());
    }
}
