package application.bootstrap.encounterpipeline.effectmanager;

import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;

class ActionEffectBranch extends EffectBranch {

    /*
     * Effects on what the being does next: turn on the player or run from it.
     */

    // Internal
    private NpcManager npcManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.npcManager = get(NpcManager.class);

        super.get();
    }

    // Declare \\

    @Override
    protected void declare() {

        declare(EncounterSetting.EFFECT_ATTACK, this::doAttack);
        declare(EncounterSetting.EFFECT_FLEE, this::doFlee);
    }

    // Act \\

    private void doAttack(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        npcManager.confront(encounterTurnStruct.getResident(), encounterTurnStruct.getPlayer());
    }

    private void doFlee(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        npcManager.frighten(encounterTurnStruct.getResident(), encounterTurnStruct.getPlayer());
    }
}
