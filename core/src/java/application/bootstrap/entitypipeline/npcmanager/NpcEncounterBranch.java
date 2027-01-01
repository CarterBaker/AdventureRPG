package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.encounterpipeline.encounter.EncounterMeetingInstance;
import application.bootstrap.encounterpipeline.encountermanager.EncounterManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcEncounterBranch extends BranchPackage {

    /*
     * The body of every encounter a resident sets out on, for NpcManager. advance() looks, every
     * NPC_ENCOUNTER_CHECK_SECONDS, for a calm resident free of anything else that is minded to one with a player it
     * sees, where nobody already has that player's ear, and lets EncounterManager begin it. attend() then takes the
     * resident off its day: it goes up to the player, or calls from where it stands, says what it came to say over its
     * head, and waits to be spoken to for as long as the encounter has it wait. What a resident is minded to, what it
     * says and what comes of it are EncounterManager's alone.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private EncounterManager encounterManager;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcRoutineBranch npcRoutineBranch;
    private NpcSteerBranch npcSteerBranch;
    private NpcSpeechBranch npcSpeechBranch;
    private NpcLifeBranch npcLifeBranch;

    // State
    private long checkWindow;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.checkWindow = Long.MIN_VALUE;
    }

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.encounterManager = get(EncounterManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
        this.npcRoutineBranch = get(NpcRoutineBranch.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.npcSpeechBranch = get(NpcSpeechBranch.class);
        this.npcLifeBranch = get(NpcLifeBranch.class);
    }

    // Update \\

    void advance(ObjectArrayList<EntityInstance> players) {

        long window = npcLifeBranch.resolveWindow(EntitySetting.NPC_ENCOUNTER_CHECK_SECONDS);

        if (window == checkWindow)
            return;

        this.checkWindow = window;
        dropTroubled();

        for (int i = 0; i < players.size(); i++)
            if (!encounterManager.isMet(players.get(i)) && !isEngaged(players.get(i)))
                seek(players.get(i));
    }

    private void dropTroubled() {
        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);

            if (npcTableStruct.getMind(resident) != NpcMind.CALM && !npcTableStruct.isTalking(resident))
                encounterManager.drop(npcTableStruct.getEntityInstance(resident));
        }
    }

    private boolean isEngaged(EntityInstance playerEntityInstance) {

        for (int i = 0; i < npcTableStruct.getCount(); i++)
            if (npcTableStruct.getTalker(npcTableStruct.get(i)) == playerEntityInstance
                    || npcTableStruct.getSuspect(npcTableStruct.get(i)) == playerEntityInstance)
                return true;

        return false;
    }

    private void seek(EntityInstance playerEntityInstance) {
        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);

            if (!isFree(resident) || !npcPerceptionBranch.isStanding(resident, playerEntityInstance))
                continue;

            EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
            float distance = (float) Math.sqrt(
                    npcPerceptionBranch.resolveDistanceSquared(resident, playerEntityInstance));

            if (distance <= EntitySetting.NPC_ENCOUNTER_SIGHT_BLOCKS
                    && encounterManager.isMinded(resident, entityInstance, playerEntityInstance, distance)
                    && npcPerceptionBranch.notices(
                            resident, playerEntityInstance, EntitySetting.NPC_ENCOUNTER_SIGHT_BLOCKS)
                    && encounterManager.meet(resident, entityInstance, playerEntityInstance, distance))
                return;
        }
    }

    private boolean isFree(int resident) {
        return npcTableStruct.isPlaced(resident) && !npcTableStruct.isFallen(resident)
                && npcTableStruct.getMind(resident) == NpcMind.CALM && !npcTableStruct.isTalking(resident)
                && npcTableStruct.getChat(resident) == null && npcTableStruct.getSuspect(resident) == null;
    }

    // Attend \\

    boolean attend(int resident, float deltaTime) {

        EncounterMeetingInstance encounterMeetingInstance =
                encounterManager.findMeeting(npcTableStruct.getEntityInstance(resident));

        if (encounterMeetingInstance == null)
            return false;

        EntityInstance playerEntityInstance = encounterMeetingInstance.getPlayer();

        encounterMeetingInstance.advance(deltaTime);

        if (encounterMeetingInstance.isOver() || !npcPerceptionBranch.isStanding(resident, playerEntityInstance)
                || npcPerceptionBranch.resolveDistanceSquared(resident, playerEntityInstance)
                        > EntitySetting.NPC_ENCOUNTER_LOSE_BLOCKS * EntitySetting.NPC_ENCOUNTER_LOSE_BLOCKS) {
            encounterManager.part(resident, encounterMeetingInstance);
            return false;
        }

        if (!encounterManager.isApproaching(encounterMeetingInstance)) {
            npcRoutineBranch.pause(resident);
        } else {

            npcRoutineBranch.release(resident);

            if (approach(resident, playerEntityInstance, deltaTime))
                return true;
        }

        npcSteerBranch.face(npcTableStruct.getEntityInstance(resident), playerEntityInstance);

        if (!encounterMeetingInstance.isSaid())
            npcSpeechBranch.say(
                    npcTableStruct.getEntityInstance(resident),
                    encounterManager.speak(resident, encounterMeetingInstance));

        return true;
    }

    private boolean approach(int resident, EntityInstance playerEntityInstance, float deltaTime) {

        Vector3 position = playerEntityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = playerEntityInstance.getSize();

        return npcSteerBranch.steer(
                resident,
                playerEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF,
                position.y,
                position.z + size.z * EngineSetting.HALF,
                EntitySetting.NPC_ENCOUNTER_REACH_BLOCKS,
                deltaTime);
    }
}
