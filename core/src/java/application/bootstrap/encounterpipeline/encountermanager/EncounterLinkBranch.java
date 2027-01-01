package application.bootstrap.encounterpipeline.encountermanager;

import application.bootstrap.encounterpipeline.effectmanager.EffectManager;
import application.bootstrap.encounterpipeline.encounter.EncounterAnswerStruct;
import application.bootstrap.encounterpipeline.encounter.EncounterHandle;
import application.bootstrap.encounterpipeline.factmanager.FactManager;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class EncounterLinkBranch extends BranchPackage {

    /*
     * Looks up everything the encounters name elsewhere, for EncounterManager, once every registry has loaded: what
     * their facts and effects are of, the encounters their answers lead into, and the people and professions they come
     * of. A name nothing answers to fails here, at boot, rather than when the encounter first comes up.
     */

    // Internal
    private EncounterManager encounterManager;
    private FactManager factManager;
    private EffectManager effectManager;
    private NpcManager npcManager;
    private ProfessionManager professionManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.encounterManager = get(EncounterManager.class);
        this.factManager = get(FactManager.class);
        this.effectManager = get(EffectManager.class);
        this.npcManager = get(NpcManager.class);
        this.professionManager = get(ProfessionManager.class);
    }

    // Link \\

    void link() {
        for (short encounterID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                encounterID < encounterManager.getEncounterIDCount(); encounterID++)
            link(encounterManager.getEncounterHandleFromEncounterID(encounterID));
    }

    private void link(EncounterHandle encounterHandle) {

        factManager.link(encounterHandle.getFacts());
        effectManager.link(encounterHandle.getOpeningEffects());
        effectManager.link(encounterHandle.getIgnoredEffects());
        verifyNpcs(encounterHandle, encounterHandle.getWho().getNpcNames());
        verifyNpcs(encounterHandle, encounterHandle.getWho().getExcludedNpcNames());

        for (String professionName : encounterHandle.getWho().getProfessionNames())
            if (!professionManager.hasProfession(professionName))
                throwException("Encounter '" + encounterHandle.getEncounterName() + "' comes of the profession \""
                        + professionName + "\", which there is none of.");

        for (EncounterAnswerStruct encounterAnswerStruct : encounterHandle.getAnswers()) {

            factManager.link(encounterAnswerStruct.getFacts());
            effectManager.link(encounterAnswerStruct.getEffects());

            if (encounterAnswerStruct.isLeading())
                encounterAnswerStruct.link(encounterManager.getEncounterIDFromEncounterName(
                        encounterAnswerStruct.getNextEncounterName()));
        }
    }

    private void verifyNpcs(EncounterHandle encounterHandle, ObjectOpenHashSet<String> npcNames) {
        for (String npcName : npcNames)
            if (!npcManager.hasNpc(npcName))
                throwException("Encounter '" + encounterHandle.getEncounterName() + "' names the NPC \"" + npcName
                        + "\", which there is none of.");
    }
}
