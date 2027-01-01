package application.bootstrap.reputepipeline.reputemanager;

import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.encounterpipeline.factmanager.FactBranch;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.reputepipeline.ReputeSetting;
import application.bootstrap.reputepipeline.guise.GuiseHandle;
import application.bootstrap.reputepipeline.guisemanager.GuiseManager;

class ReputeFactBranch extends FactBranch {

    /*
     * Facts of who the being takes the player for, lent to encounters: how well known it is here and whether the
     * being knows it, whether its face is hidden, the guise it is in and whether that is believed, what is offered
     * for it and what it is owed for outlaws it felled; and the guise the being itself is in without a right to one.
     */

    // Internal
    private ReputeManager reputeManager;
    private GuiseManager guiseManager;
    private NpcManager npcManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.reputeManager = get(ReputeManager.class);
        this.guiseManager = get(GuiseManager.class);
        this.npcManager = get(NpcManager.class);

        super.get();
    }

    // Declare \\

    @Override
    protected void declare() {

        declare(ReputeSetting.FACT_FAME, this::readFame);
        declare(ReputeSetting.FACT_KNOWN, this::readKnown);
        declare(ReputeSetting.FACT_NAME_TOLD, this::readNameTold);
        declare(ReputeSetting.FACT_FACE_HIDDEN, this::readFaceHidden);
        declare(ReputeSetting.FACT_GUISE, this::readGuise, guiseManager::getGuiseIDFromGuiseName);
        declare(ReputeSetting.FACT_GUISE_RIGHTFUL, this::readGuiseRightful);
        declare(ReputeSetting.FACT_GUISE_BELIEVED, this::readGuiseBelieved);
        declare(ReputeSetting.FACT_BEING_GUISE, this::readBeingGuise, guiseManager::getGuiseIDFromGuiseName);
        declare(ReputeSetting.FACT_BOUNTY, this::readBounty);
        declare(ReputeSetting.FACT_BOUNTY_DUE, this::readBountyDue);
        declare(ReputeSetting.FACT_BEING_WANTED, this::readBeingWanted);
    }

    // Read \\

    private float readFame(EncounterTurnStruct encounterTurnStruct, int reference) {
        return reputeManager.getFame(encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeing());
    }

    private float readKnown(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(!reputeManager.isStranger(encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeing()));
    }

    private float readNameTold(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(encounterTurnStruct.getBeing().getDispositionHandle()
                .getCalledName(encounterTurnStruct.getPlayerIdentity()) != null);
    }

    private float readFaceHidden(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(reputeManager.isCovered(encounterTurnStruct.getPlayer()));
    }

    private float readGuise(EncounterTurnStruct encounterTurnStruct, int reference) {

        GuiseHandle guiseHandle = reputeManager.findGuise(encounterTurnStruct.getPlayer());

        return toFact(guiseHandle != null && guiseHandle.getGuiseID() == reference);
    }

    private float readGuiseRightful(EncounterTurnStruct encounterTurnStruct, int reference) {

        GuiseHandle guiseHandle = reputeManager.findGuise(encounterTurnStruct.getPlayer());

        return toFact(guiseHandle != null && guiseHandle.isRightful(encounterTurnStruct.getPlayer().getCareerHandle()));
    }

    private float readGuiseBelieved(EncounterTurnStruct encounterTurnStruct, int reference) {

        GuiseHandle guiseHandle = reputeManager.findGuise(encounterTurnStruct.getPlayer());

        return toFact(guiseHandle != null && reputeManager.isBelieved(
                encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeing(), guiseHandle));
    }

    private float readBeingGuise(EncounterTurnStruct encounterTurnStruct, int reference) {

        GuiseHandle guiseHandle = reputeManager.findGuise(encounterTurnStruct.getBeing());

        return toFact(guiseHandle != null && guiseHandle.getGuiseID() == reference
                && !guiseHandle.isRightful(encounterTurnStruct.getBeing().getCareerHandle()));
    }

    private float readBounty(EncounterTurnStruct encounterTurnStruct, int reference) {
        return reputeManager.getBounty(encounterTurnStruct.getPlayer(), encounterTurnStruct.getBeing());
    }

    private float readBountyDue(EncounterTurnStruct encounterTurnStruct, int reference) {
        return reputeManager.getBountyDue(encounterTurnStruct.getPlayer());
    }

    private float readBeingWanted(EncounterTurnStruct encounterTurnStruct, int reference) {
        return toFact(npcManager.isOutlaw(encounterTurnStruct.getResident()));
    }
}
