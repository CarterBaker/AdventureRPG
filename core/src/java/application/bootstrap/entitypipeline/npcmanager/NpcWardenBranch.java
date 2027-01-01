package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.dialoguepipeline.dialogue.DialogueAction;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatter;
import application.bootstrap.dialoguepipeline.dialogue.DialogueMatterStruct;
import application.bootstrap.dialoguepipeline.dialogue.DialogueValue;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.lawpipeline.lawmanager.LawManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.reputepipeline.reputemanager.ReputeManager;
import application.bootstrap.shoppipeline.shopmanager.ShopManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcWardenBranch extends BranchPackage {

    /*
     * The law in the hands of the people who live by it, for NpcManager. ward() has whoever may enforce it, one who
     * defends others or one the wrong was done to, go to a player it sees and has heard something of, say what it is
     * charged with, and wait on it: pay, talk the suspicion away, or refuse. Paying has everybody after it give up.
     * Walking off or waiting it out is refusing, and whoever refused is banished: told to leave, and driven out by
     * force when it stays. One warden at a time takes up each player. brief() writes what a resident has heard of
     * whoever speaks to it into a talk and settle() carries out what the talk comes to. hearBlow() charges a player who
     * strikes somebody that meant it no harm, and hearFall() leaves a killing of one to whoever noticed it, through
     * NpcWitnessBranch, and to whoever finds the body, through NpcInquestBranch; witness() has whoever saw a wrong, and
     * whoever it was done to, think the less of the one who did it, and catchTaking() calls out at one with its hand on
     * another's things.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private PlayerManager playerManager;
    private LawManager lawManager;
    private CrimeManager crimeManager;
    private ShopManager shopManager;
    private ProgressionManager progressionManager;
    private ReputeManager reputeManager;
    private IntentManager intentManager;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcRoutineBranch npcRoutineBranch;
    private NpcSteerBranch npcSteerBranch;
    private NpcSpeechBranch npcSpeechBranch;
    private NpcWitnessBranch npcWitnessBranch;
    private NpcInquestBranch npcInquestBranch;

    // Scratch
    private ObjectArrayList<EntityInstance> playerScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.playerScratch = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.playerManager = get(PlayerManager.class);
        this.lawManager = get(LawManager.class);
        this.crimeManager = get(CrimeManager.class);
        this.shopManager = get(ShopManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.reputeManager = get(ReputeManager.class);
        this.intentManager = get(IntentManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
        this.npcRoutineBranch = get(NpcRoutineBranch.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.npcSpeechBranch = get(NpcSpeechBranch.class);
        this.npcWitnessBranch = get(NpcWitnessBranch.class);
        this.npcInquestBranch = get(NpcInquestBranch.class);
    }

    // Ward \\

    boolean ward(int resident, float deltaTime) {

        EntityInstance suspectEntityInstance = npcTableStruct.getSuspect(resident);

        npcTableStruct.advanceWard(resident, deltaTime);

        if (suspectEntityInstance == null) {

            if (npcTableStruct.isWardOver(resident))
                npcTableStruct.ward(resident, findSuspect(resident), EntitySetting.NPC_WARD_REST_SECONDS);

            return false;
        }

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        if (!npcPerceptionBranch.isStanding(resident, suspectEntityInstance)
                || !lawManager.isCharged(suspectEntityInstance, entityInstance)) {
            rest(resident);
            return false;
        }

        npcRoutineBranch.release(resident);
        approach(resident, suspectEntityInstance, deltaTime);

        if (npcTableStruct.isWarded(resident))
            await(resident, suspectEntityInstance);

        return true;
    }

    private void rest(int resident) {
        npcTableStruct.ward(resident, null, EntitySetting.NPC_WARD_REST_SECONDS);
    }

    private EntityInstance findSuspect(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        float sight = npcTableStruct.getNpcHandle(resident).getTemperament().getSightBlocks();

        npcPerceptionBranch.collectPlayers(playerScratch);

        for (int i = 0; i < playerScratch.size(); i++) {

            EntityInstance playerEntityInstance = playerScratch.get(i);

            npcInquestBranch.suspect(resident, playerEntityInstance);

            if (lawManager.isCharged(playerEntityInstance, entityInstance)
                    && isWarden(resident, playerEntityInstance) && !isTakenUp(playerEntityInstance)
                    && npcPerceptionBranch.notices(resident, playerEntityInstance, sight))
                return playerEntityInstance;
        }

        return null;
    }

    private boolean isWarden(int resident, EntityInstance playerEntityInstance) {
        return !npcTableStruct.isYoung(resident)
                && !npcTableStruct.getNpcHandle(resident).getTemperament().isLawless()
                && (npcTableStruct.getNpcHandle(resident).getTemperament().isDefends()
                        || lawManager.isWrongedBy(
                                playerEntityInstance, npcTableStruct.getEntityInstance(resident),
                                npcTableStruct.getHomeIdentity(resident)));
    }

    private boolean isTakenUp(EntityInstance playerEntityInstance) {

        for (int i = 0; i < npcTableStruct.getCount(); i++)
            if (npcTableStruct.getSuspect(npcTableStruct.get(i)) == playerEntityInstance)
                return true;

        return false;
    }

    private void approach(int resident, EntityInstance suspectEntityInstance, float deltaTime) {

        Vector3 position = suspectEntityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = suspectEntityInstance.getSize();

        if (npcSteerBranch.steer(
                resident,
                suspectEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF,
                position.y,
                position.z + size.z * EngineSetting.HALF,
                EntitySetting.NPC_WARD_REACH_BLOCKS,
                deltaTime))
            return;

        npcSteerBranch.face(npcTableStruct.getEntityInstance(resident), suspectEntityInstance);

        if (!npcTableStruct.isWarded(resident))
            warn(resident, suspectEntityInstance);
    }

    private void warn(int resident, EntityInstance suspectEntityInstance) {

        npcSpeechBranch.bark(resident, suspectEntityInstance, intentManager.getChargedIntentID());
        npcTableStruct.warn(
                resident, lawManager.isBanished(suspectEntityInstance, npcTableStruct.getEntityInstance(resident))
                        ? EntitySetting.NPC_WARD_LEAVE_SECONDS : EntitySetting.NPC_WARD_PATIENCE_SECONDS);
    }

    private void await(int resident, EntityInstance suspectEntityInstance) {

        float lose = EntitySetting.NPC_WARD_LOSE_BLOCKS;
        boolean lost = npcPerceptionBranch.resolveDistanceSquared(resident, suspectEntityInstance) > lose * lose;

        if (!lost && !npcTableStruct.isWardOver(resident))
            return;

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        if (!lawManager.isBanished(suspectEntityInstance, entityInstance)) {
            lawManager.defy(suspectEntityInstance, entityInstance);
            warn(resident, suspectEntityInstance);
            return;
        }

        rest(resident);

        if (!lost)
            npcPerceptionBranch.confront(resident, suspectEntityInstance);
    }

    // Talk \\

    void brief(int resident, EntityInstance entityInstance, DialogueMatterStruct dialogueMatterStruct) {

        EntityInstance residentEntityInstance = npcTableStruct.getEntityInstance(resident);

        if (npcTableStruct.getNpcHandle(resident).getTemperament().isLawless()
                || !lawManager.isCharged(entityInstance, residentEntityInstance))
            return;

        int fine = lawManager.getFine(entityInstance, residentEntityInstance);

        dialogueMatterStruct.beginWords(DialogueValue.CHARGE).append(
                lawManager.describeCharge(entityInstance, residentEntityInstance));
        shopManager.appendMoney(fine, dialogueMatterStruct.beginWords(DialogueValue.FINE));

        if (!isWarden(resident, entityInstance)) {
            dialogueMatterStruct.add(DialogueMatter.WANTED);
            return;
        }

        dialogueMatterStruct.add(lawManager.isBanished(entityInstance, residentEntityInstance)
                ? DialogueMatter.BANISHED : DialogueMatter.CHARGED);

        if (!lawManager.isCertain(entityInstance, residentEntityInstance))
            dialogueMatterStruct.add(DialogueMatter.DOUBTED);

        if (lawManager.isBelieved(entityInstance, residentEntityInstance))
            dialogueMatterStruct.add(DialogueMatter.BELIEVED);

        if (shopManager.countMoney(entityInstance) < fine)
            dialogueMatterStruct.add(DialogueMatter.PENNILESS);
    }

    void settle(int resident, EntityInstance entityInstance, DialogueAction dialogueAction) {

        EntityInstance residentEntityInstance = npcTableStruct.getEntityInstance(resident);

        switch (dialogueAction) {
            case ATONE -> {
                lawManager.atone(entityInstance, residentEntityInstance);
                npcPerceptionBranch.relent(entityInstance);
            }
            case DISMISS -> lawManager.dismiss(entityInstance, residentEntityInstance);
            default -> {
                lawManager.defy(entityInstance, residentEntityInstance);
                npcTableStruct.ward(resident, entityInstance, EntitySetting.NPC_WARD_LEAVE_SECONDS);
                npcTableStruct.warn(resident, EntitySetting.NPC_WARD_LEAVE_SECONDS);
            }
        }
    }

    // Harm \\

    void hearBlow(int struck, EntityInstance sourceEntityInstance) {

        if (!playerManager.isPlayer(sourceEntityInstance)
                || npcTableStruct.getNpcHandle(struck).getTemperament().isLawless()
                || npcTableStruct.getFoe(struck) == sourceEntityInstance
                || npcPerceptionBranch.isHostile(struck, sourceEntityInstance))
            return;

        npcTableStruct.setWronger(struck, sourceEntityInstance);
        lawManager.charge(
                sourceEntityInstance, npcTableStruct.getEntityInstance(struck).getConductHandle().getIdentity(),
                crimeManager.getAssaultCrimeID(), 0f, true);
    }

    void hearFall(int fallen) {

        EntityInstance killerEntityInstance = npcTableStruct.getKiller(fallen);

        if (killerEntityInstance == null || npcTableStruct.getWronger(fallen) != killerEntityInstance)
            return;

        long identity = npcTableStruct.getEntityInstance(fallen).getConductHandle().getIdentity();

        lawManager.drop(killerEntityInstance, identity, crimeManager.getAssaultCrimeID());

        npcWitnessBranch.hearCrime(
                killerEntityInstance, identity, crimeManager.getMurderCrimeID(), true,
                npcTableStruct.isCryDue(fallen) ? 0f : EntitySetting.NPC_WITNESS_CRY_BLOCKS);
        npcInquestBranch.hearCry(fallen);
    }

    // Witness \\

    void witness(EntityInstance offenderEntityInstance, long wrongedIdentity, float regard) {
        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);
            EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

            if (!npcTableStruct.isFallen(resident)
                    && !npcTableStruct.getNpcHandle(resident).getTemperament().isLawless()
                    && reputeManager.isPlaced(offenderEntityInstance, entityInstance)
                    && (entityInstance.getConductHandle().getIdentity() == wrongedIdentity
                            || npcTableStruct.getHomeIdentity(resident) == wrongedIdentity
                            || npcPerceptionBranch.notices(
                                    resident, offenderEntityInstance, EntitySetting.NPC_NOTICE_BLOCKS)))
                progressionManager.shiftAffinity(entityInstance, offenderEntityInstance, -regard);
        }
    }

    void catchTaking(int resident, EntityInstance entityInstance) {
        if (!npcTableStruct.isFallen(resident) && !npcTableStruct.isTalking(resident)
                && !npcTableStruct.getNpcHandle(resident).getTemperament().isLawless())
            npcSpeechBranch.bark(resident, entityInstance, intentManager.getCaughtIntentID());
    }
}
