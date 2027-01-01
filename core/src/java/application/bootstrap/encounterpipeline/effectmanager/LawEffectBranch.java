package application.bootstrap.encounterpipeline.effectmanager;

import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.lawpipeline.lawmanager.LawManager;

class LawEffectBranch extends EffectBranch {

    /*
     * Effects on what the player is charged with: a new wrong done to the being, seen or only suspected, the fine
     * paid and the goods handed back, the charge let go, or the player banished for it.
     */

    // Internal
    private LawManager lawManager;
    private CrimeManager crimeManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.lawManager = get(LawManager.class);
        this.crimeManager = get(CrimeManager.class);

        super.get();
    }

    // Declare \\

    @Override
    protected void declare() {

        declare(EncounterSetting.EFFECT_CHARGE, this::doCharge, crimeManager::getCrimeIDFromCrimeName);
        declare(EncounterSetting.EFFECT_SUSPECT, this::doSuspect, crimeManager::getCrimeIDFromCrimeName);
        declare(EncounterSetting.EFFECT_ATONE, this::doAtone);
        declare(EncounterSetting.EFFECT_DISMISS, this::doDismiss);
        declare(EncounterSetting.EFFECT_DEFY, this::doDefy);
    }

    // Act \\

    private void doCharge(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        lawManager.charge(
                encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeingIdentity(), (short) reference, amount,
                true);
    }

    private void doSuspect(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        lawManager.charge(
                encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeingIdentity(), (short) reference, amount,
                false);
    }

    private void doAtone(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        lawManager.atone(encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeing());
    }

    private void doDismiss(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        lawManager.dismiss(encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeing());
    }

    private void doDefy(EncounterTurnStruct encounterTurnStruct, int reference, float amount) {
        lawManager.defy(encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeing());
    }
}
