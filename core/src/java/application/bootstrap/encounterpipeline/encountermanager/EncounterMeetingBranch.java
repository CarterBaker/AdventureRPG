package application.bootstrap.encounterpipeline.encountermanager;

import application.bootstrap.dialoguepipeline.dialogue.DialogueExchangeInstance;
import application.bootstrap.dialoguepipeline.dialogue.DialogueStandingStruct;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.encounterpipeline.EncounterSetting;
import application.bootstrap.encounterpipeline.effectmanager.EffectManager;
import application.bootstrap.encounterpipeline.encounter.EncounterAnswerStruct;
import application.bootstrap.encounterpipeline.encounter.EncounterBegin;
import application.bootstrap.encounterpipeline.encounter.EncounterHandle;
import application.bootstrap.encounterpipeline.encounter.EncounterMeetingInstance;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.encounterpipeline.factmanager.FactManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

class EncounterMeetingBranch extends BranchPackage {

    /*
     * Holds every encounter going on, for EncounterManager, from its opening to whatever comes of it. meet() has a
     * being that is minded to it set out to a player, one to each player at a time and none for a while after the last,
     * but an urgent one; speak() says what it came to say; and part() ends one nobody answered. A talk the player opens
     * takes up the one it is being waited on with, or whatever the being has to open a talk with, and everything else
     * that stands to be said to it: brief() lists the answers open at that moment, settle() carries out the one the
     * player gave, and closeTalk() takes walking off from an opening as an answer of its own. Each that is settled is
     * kept by EncounterMemoryBranch.
     */

    // Internal
    private EncounterManager encounterManager;
    private FactManager factManager;
    private EffectManager effectManager;
    private DialogueManager dialogueManager;
    private NpcManager npcManager;
    private ProgressionManager progressionManager;
    private EncounterDrawBranch encounterDrawBranch;
    private EncounterMemoryBranch encounterMemoryBranch;

    // Meetings
    private ObjectArrayList<EncounterMeetingInstance> meetings;
    private Long2DoubleOpenHashMap playerIdentity2QuietTime;

    // Scratch
    private DialogueExchangeInstance scratchDialogueExchangeInstance;
    private EncounterTurnStruct encounterTurnStruct;

    // Internal \\

    @Override
    protected void create() {

        // Meetings
        this.meetings = new ObjectArrayList<>();
        this.playerIdentity2QuietTime = new Long2DoubleOpenHashMap();
        this.playerIdentity2QuietTime.defaultReturnValue(Double.NEGATIVE_INFINITY);

        // Scratch
        this.encounterTurnStruct = new EncounterTurnStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.encounterManager = get(EncounterManager.class);
        this.factManager = get(FactManager.class);
        this.effectManager = get(EffectManager.class);
        this.dialogueManager = get(DialogueManager.class);
        this.npcManager = get(NpcManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.encounterDrawBranch = get(EncounterDrawBranch.class);
        this.encounterMemoryBranch = get(EncounterMemoryBranch.class);
    }

    @Override
    protected void start() {

        // Scratch
        this.scratchDialogueExchangeInstance = dialogueManager.createExchange();
    }

    // Meet \\

    boolean isMinded(
            int resident,
            EntityInstance beingEntityInstance,
            EntityInstance playerEntityInstance,
            float distance) {
        return encounterDrawBranch.isMinded(
                encounterTurnStruct.set(resident, beingEntityInstance, playerEntityInstance,
                        scratchDialogueExchangeInstance),
                EncounterBegin.MEETING, distance, isQuiet(playerEntityInstance));
    }

    boolean meet(
            int resident,
            EntityInstance beingEntityInstance,
            EntityInstance playerEntityInstance,
            float distance) {

        scratchDialogueExchangeInstance.begin(beingEntityInstance.getConductHandle().getIdentity()
                ^ playerEntityInstance.getConductHandle().getIdentity());
        npcManager.brief(resident, playerEntityInstance, scratchDialogueExchangeInstance);

        short encounterID = encounterDrawBranch.find(
                encounterTurnStruct.set(resident, beingEntityInstance, playerEntityInstance,
                        scratchDialogueExchangeInstance),
                EncounterBegin.MEETING, distance, isQuiet(playerEntityInstance));

        if (encounterID == EngineSetting.REGISTRY_RESERVED_ID)
            return false;

        begin(beingEntityInstance, playerEntityInstance).open(encounterID);

        return true;
    }

    private boolean isQuiet(EntityInstance playerEntityInstance) {
        return progressionManager.getTime()
                < playerIdentity2QuietTime.get(playerEntityInstance.getConductHandle().getIdentity());
    }

    private EncounterMeetingInstance begin(EntityInstance beingEntityInstance, EntityInstance playerEntityInstance) {

        EncounterMeetingInstance encounterMeetingInstance = takeMeeting();

        encounterMeetingInstance.begin(
                beingEntityInstance, playerEntityInstance, EncounterSetting.ENCOUNTER_COMING_SECONDS);

        return encounterMeetingInstance;
    }

    private EncounterMeetingInstance takeMeeting() {

        for (int i = 0; i < meetings.size(); i++)
            if (!meetings.get(i).isGoingOn())
                return meetings.get(i);

        EncounterMeetingInstance encounterMeetingInstance = create(EncounterMeetingInstance.class);

        encounterMeetingInstance.constructor();
        meetings.add(encounterMeetingInstance);

        return encounterMeetingInstance;
    }

    EncounterMeetingInstance find(EntityInstance beingEntityInstance) {

        for (int i = 0; i < meetings.size(); i++)
            if (meetings.get(i).getBeing() == beingEntityInstance)
                return meetings.get(i);

        return null;
    }

    boolean isMet(EntityInstance playerEntityInstance) {

        for (int i = 0; i < meetings.size(); i++)
            if (meetings.get(i).getPlayer() == playerEntityInstance)
                return true;

        return false;
    }

    // Speak \\

    CharSequence speak(int resident, EncounterMeetingInstance encounterMeetingInstance) {

        EncounterHandle encounterHandle =
                encounterManager.getEncounterHandleFromEncounterID(encounterMeetingInstance.getOpenedEncounterID());
        EntityInstance beingEntityInstance = encounterMeetingInstance.getBeing();
        EntityInstance playerEntityInstance = encounterMeetingInstance.getPlayer();

        scratchDialogueExchangeInstance.begin(
                beingEntityInstance.getConductHandle().getIdentity() ^ encounterHandle.getSeed());
        npcManager.brief(resident, playerEntityInstance, scratchDialogueExchangeInstance);
        dialogueManager.utter(
                scratchDialogueExchangeInstance, beingEntityInstance, playerEntityInstance,
                encounterHandle.getOpeningReplyID(), null);
        encounterMeetingInstance.say(
                scratchDialogueExchangeInstance.getSaid(), encounterHandle.getPatienceSeconds());
        open(resident, encounterMeetingInstance, encounterHandle, scratchDialogueExchangeInstance);

        return scratchDialogueExchangeInstance.getSaid();
    }

    private void open(
            int resident,
            EncounterMeetingInstance encounterMeetingInstance,
            EncounterHandle encounterHandle,
            DialogueExchangeInstance dialogueExchangeInstance) {

        effectManager.act(encounterHandle.getOpeningEffects(), encounterTurnStruct.set(
                resident, encounterMeetingInstance.getBeing(), encounterMeetingInstance.getPlayer(),
                dialogueExchangeInstance));

        if (encounterHandle.getAnswers().length > 0)
            return;

        keep(encounterMeetingInstance, encounterHandle, EncounterSetting.ENCOUNTER_NONE);
        encounterMeetingInstance.settle(encounterHandle.getEncounterID());

        if (!encounterMeetingInstance.isTalking())
            end(encounterMeetingInstance);
    }

    // Part \\

    void part(int resident, EncounterMeetingInstance encounterMeetingInstance) {

        if (encounterMeetingInstance.isSaid())
            ignore(resident, encounterMeetingInstance);

        end(encounterMeetingInstance);
    }

    private void ignore(int resident, EncounterMeetingInstance encounterMeetingInstance) {

        if (!encounterMeetingInstance.isOpened())
            return;

        EncounterHandle encounterHandle =
                encounterManager.getEncounterHandleFromEncounterID(encounterMeetingInstance.getOpenedEncounterID());

        keep(encounterMeetingInstance, encounterHandle, EncounterSetting.ENCOUNTER_NONE);
        effectManager.act(encounterHandle.getIgnoredEffects(), encounterTurnStruct.set(
                resident, encounterMeetingInstance.getBeing(), encounterMeetingInstance.getPlayer(),
                scratchDialogueExchangeInstance));
    }

    private void end(EncounterMeetingInstance encounterMeetingInstance) {

        playerIdentity2QuietTime.put(
                encounterMeetingInstance.getPlayer().getConductHandle().getIdentity(),
                progressionManager.getTime() + EncounterSetting.ENCOUNTER_QUIET_SECONDS);
        encounterMeetingInstance.end();
    }

    void drop(EntityInstance beingEntityInstance) {

        EncounterMeetingInstance encounterMeetingInstance = find(beingEntityInstance);

        if (encounterMeetingInstance != null)
            encounterMeetingInstance.end();
    }

    // Talk \\

    boolean openTalk(
            int resident,
            EntityInstance beingEntityInstance,
            EntityInstance playerEntityInstance,
            DialogueExchangeInstance dialogueExchangeInstance) {

        EncounterMeetingInstance encounterMeetingInstance = find(beingEntityInstance);

        if (encounterMeetingInstance == null)
            encounterMeetingInstance = begin(beingEntityInstance, playerEntityInstance);
        else if (encounterMeetingInstance.getPlayer() != playerEntityInstance)
            return false;

        encounterTurnStruct.set(
                resident, beingEntityInstance, playerEntityInstance, dialogueExchangeInstance);

        if (!encounterMeetingInstance.isOpened()) {

            short encounterID = encounterDrawBranch.find(encounterTurnStruct, EncounterBegin.TALK, 0f, false);

            if (encounterID != EngineSetting.REGISTRY_RESERVED_ID)
                encounterMeetingInstance.open(encounterID);
        }

        encounterDrawBranch.stand(encounterTurnStruct, encounterMeetingInstance);

        if (encounterMeetingInstance.getStandingEncounterIDs().isEmpty()) {
            encounterMeetingInstance.end();
            return false;
        }

        encounterMeetingInstance.talk();

        if (!encounterMeetingInstance.isOpened())
            return false;

        EncounterHandle encounterHandle =
                encounterManager.getEncounterHandleFromEncounterID(encounterMeetingInstance.getOpenedEncounterID());

        dialogueManager.utter(
                dialogueExchangeInstance, beingEntityInstance, playerEntityInstance,
                encounterHandle.getOpeningReplyID(),
                encounterMeetingInstance.isSaid() ? encounterMeetingInstance.getLine() : null);

        if (!encounterMeetingInstance.isSaid()) {
            encounterMeetingInstance.say(dialogueExchangeInstance.getSaid(), encounterHandle.getPatienceSeconds());
            open(resident, encounterMeetingInstance, encounterHandle, dialogueExchangeInstance);
        }

        return true;
    }

    void brief(
            int resident,
            EntityInstance beingEntityInstance,
            EntityInstance playerEntityInstance,
            DialogueExchangeInstance dialogueExchangeInstance) {

        EncounterMeetingInstance encounterMeetingInstance = find(beingEntityInstance);

        dialogueExchangeInstance.clearStandings();

        if (encounterMeetingInstance == null || !encounterMeetingInstance.isTalking()
                || encounterMeetingInstance.getPlayer() != playerEntityInstance)
            return;

        ShortArrayList standingEncounterIDs = encounterMeetingInstance.getStandingEncounterIDs();

        encounterTurnStruct.set(
                resident, beingEntityInstance, playerEntityInstance, dialogueExchangeInstance);

        for (int i = 0; i < standingEncounterIDs.size(); i++)
            for (EncounterAnswerStruct encounterAnswerStruct : encounterManager
                    .getEncounterHandleFromEncounterID(standingEncounterIDs.getShort(i)).getAnswers())
                if (factManager.isMet(encounterAnswerStruct.getFacts(), encounterTurnStruct))
                    dialogueExchangeInstance.addStanding(encounterAnswerStruct.getStanding());
    }

    // Settle \\

    boolean settle(
            int resident,
            EntityInstance beingEntityInstance,
            EntityInstance playerEntityInstance,
            DialogueExchangeInstance dialogueExchangeInstance) {

        EncounterMeetingInstance encounterMeetingInstance = find(beingEntityInstance);
        DialogueStandingStruct dialogueStandingStruct = dialogueExchangeInstance.getGivenStanding();

        if (encounterMeetingInstance == null || dialogueStandingStruct == null)
            return false;

        ShortArrayList standingEncounterIDs = encounterMeetingInstance.getStandingEncounterIDs();

        for (int i = 0; i < standingEncounterIDs.size(); i++) {

            EncounterHandle encounterHandle =
                    encounterManager.getEncounterHandleFromEncounterID(standingEncounterIDs.getShort(i));

            for (EncounterAnswerStruct encounterAnswerStruct : encounterHandle.getAnswers())
                if (encounterAnswerStruct.getStanding() == dialogueStandingStruct) {
                    carryOut(
                            encounterMeetingInstance, encounterHandle, encounterAnswerStruct, encounterTurnStruct.set(
                                    resident, beingEntityInstance, playerEntityInstance, dialogueExchangeInstance));
                    return encounterAnswerStruct.isEnding();
                }
        }

        return false;
    }

    private void carryOut(
            EncounterMeetingInstance encounterMeetingInstance,
            EncounterHandle encounterHandle,
            EncounterAnswerStruct encounterAnswerStruct,
            EncounterTurnStruct encounterTurnStruct) {

        if (encounterAnswerStruct.isStaying())
            encounterMeetingInstance.answer(encounterHandle.getEncounterID());
        else
            encounterMeetingInstance.settle(encounterHandle.getEncounterID());

        if (encounterAnswerStruct.isLeading())
            encounterMeetingInstance.open(encounterAnswerStruct.getNextEncounterID());

        keep(encounterMeetingInstance, encounterHandle, encounterAnswerStruct.getAnswerName());
        effectManager.act(encounterAnswerStruct.getEffects(), encounterTurnStruct);
    }

    private void keep(
            EncounterMeetingInstance encounterMeetingInstance,
            EncounterHandle encounterHandle,
            String answerName) {
        encounterMemoryBranch.keep(
                encounterMeetingInstance.getBeing().getWorldHandle(), encounterHandle,
                encounterMeetingInstance.getBeing().getConductHandle().getIdentity(),
                encounterMeetingInstance.getPlayer().getConductHandle().getIdentity(), answerName);
    }

    // Close \\

    void closeTalk(int resident, EntityInstance beingEntityInstance) {

        EncounterMeetingInstance encounterMeetingInstance = find(beingEntityInstance);

        if (encounterMeetingInstance == null || !encounterMeetingInstance.isTalking())
            return;

        ignore(resident, encounterMeetingInstance);

        if (encounterMeetingInstance.isGoingOn())
            end(encounterMeetingInstance);
    }
}
