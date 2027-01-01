package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.dialoguepipeline.intentmanager.IntentManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.npc.NpcInquestStruct;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.remains.RemainsInstance;
import application.bootstrap.entitypipeline.remainsmanager.RemainsManager;
import application.bootstrap.lawpipeline.crimemanager.CrimeManager;
import application.bootstrap.lawpipeline.lawmanager.LawManager;
import application.bootstrap.physicspipeline.movementmanager.MovementManager;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.reputepipeline.reputemanager.ReputeManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.BranchPackage;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcInquestBranch extends BranchPackage {

    /*
     * What becomes of a body somebody finds, for NpcManager. look() has a resident at peace see any body before its
     * eyes that nobody has found yet: it cries out, and whoever is caught with their hands on the body is seen for the
     * killer. Otherwise it runs, through NpcWitnessBranch, to tell somebody, naming whoever did it as no more than
     * suspected when they are still about, and one who keeps the peace sees to it at once. hearReport() has whoever was
     * told go to the body, hearCry() whoever is nearest when somebody cried out as they died, and inspect() is that
     * errand: it walks there, stands over the body and concludes. Whoever killed them and is still close by a fresh
     * body is suspected; with nobody to suspect, the killing is kept unsolved, and suspect() has one who keeps the
     * peace later suspect whoever wears what was the dead one's. The body is carried off once nobody watches. A body
     * hidden from everybody is never looked into; advance() has one left in the open near people found by itself some
     * days on, and hearButchery() has whoever sees a body cut up see its killer.
     */

    // Internal
    private NpcManager npcManager;
    private NpcTableStruct npcTableStruct;
    private ClockManager clockManager;
    private LawManager lawManager;
    private ReputeManager reputeManager;
    private CrimeManager crimeManager;
    private RemainsManager remainsManager;
    private MovementManager movementManager;
    private RaycastManager raycastManager;
    private IntentManager intentManager;
    private NpcPerceptionBranch npcPerceptionBranch;
    private NpcSteerBranch npcSteerBranch;
    private NpcSpeechBranch npcSpeechBranch;
    private NpcWitnessBranch npcWitnessBranch;

    // Inquests
    private ObjectArrayList<NpcInquestStruct> inquests;
    private float checkSeconds;

    // Scratch
    private ObjectArrayList<EntityInstance> playerScratch;
    private Vector3 positionScratch;
    private Vector3 upScratch;
    private BlockCastStruct blockCastStruct;

    // Internal \\

    @Override
    protected void create() {

        // Inquests
        this.inquests = new ObjectArrayList<>();

        // Scratch
        this.playerScratch = new ObjectArrayList<>();
        this.positionScratch = new Vector3();
        this.upScratch = new Vector3(0f, 1f, 0f);
        this.blockCastStruct = new BlockCastStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.npcManager = get(NpcManager.class);
        this.npcTableStruct = npcManager.getResidents();
        this.clockManager = get(ClockManager.class);
        this.lawManager = get(LawManager.class);
        this.reputeManager = get(ReputeManager.class);
        this.crimeManager = get(CrimeManager.class);
        this.remainsManager = get(RemainsManager.class);
        this.movementManager = get(MovementManager.class);
        this.raycastManager = get(RaycastManager.class);
        this.intentManager = get(IntentManager.class);
        this.npcPerceptionBranch = get(NpcPerceptionBranch.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.npcSpeechBranch = get(NpcSpeechBranch.class);
        this.npcWitnessBranch = get(NpcWitnessBranch.class);
    }

    // Find \\

    void look(int resident) {

        ObjectArrayList<RemainsInstance> remains = remainsManager.getRemains();

        if (remains.isEmpty() || npcWitnessBranch.isLawless(resident) || !isFree(resident)
                && npcTableStruct.getMind(resident) != NpcMind.INSPECT)
            return;

        for (int i = 0; i < remains.size(); i++)
            if (isUnfound(remains.get(i)) && !npcWitnessBranch.isHushedOf(resident, remains.get(i).getIdentity())
                    && isBefore(resident, remains.get(i))) {
                discover(resident, remains.get(i));
                return;
            }
    }

    boolean isBeforeDead(int resident) {

        ObjectArrayList<RemainsInstance> remains = remainsManager.getRemains();

        for (int i = 0; i < remains.size(); i++)
            if (remains.get(i).isLawful() && isBefore(resident, remains.get(i)))
                return true;

        return false;
    }

    boolean isFree(int resident) {
        return !npcTableStruct.isFallen(resident) && npcTableStruct.isPlaced(resident)
                && (npcTableStruct.getMind(resident).isPeaceful()
                        || npcTableStruct.getMind(resident) == NpcMind.RETURN);
    }

    private static boolean isUnfound(RemainsInstance remainsInstance) {
        return remainsInstance.isLawful() && !remainsInstance.isFound();
    }

    private boolean isBefore(int resident, RemainsInstance remainsInstance) {
        return remainsInstance.getFigure().getWorldHandle() == npcTableStruct.getEntityInstance(resident)
                .getWorldHandle()
                && npcPerceptionBranch.seesAt(
                        resident, remainsInstance.getChunkCoordinate(), resolvePosition(remainsInstance),
                        EntitySetting.NPC_INQUEST_SIGHT_BLOCKS);
    }

    private Vector3 resolvePosition(RemainsInstance remainsInstance) {
        return remainsInstance.getRagdoll().getPosition(remainsInstance.getRagdoll().getRootPart(), positionScratch);
    }

    private void discover(int resident, RemainsInstance remainsInstance) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        EntityInstance holderEntityInstance = remainsManager.getHolder(remainsInstance);
        EntityInstance killerEntityInstance = findKiller(remainsInstance);
        long identity = remainsInstance.getIdentity();

        if (killerEntityInstance != null
                && lawManager.isKnown(killerEntityInstance, identity, crimeManager.getMurderCrimeID())) {
            setFound(remainsInstance, clockManager.getCalendarDay() + EntitySetting.NPC_INQUEST_CLEAR_DAYS);
            return;
        }

        setFound(remainsInstance, clockManager.getCalendarDay() + EntitySetting.NPC_INQUEST_LEFT_DAYS);
        npcSpeechBranch.bark(resident, entityInstance, intentManager.getFoundBodyIntentID());

        if (holderEntityInstance != null) {
            leave(resident);
            npcTableStruct.setErrand(resident, null);
            npcWitnessBranch.hearCrime(
                    holderEntityInstance, identity, crimeManager.getMurderCrimeID(),
                    holderEntityInstance == killerEntityInstance, 0f);
            return;
        }

        if (killerEntityInstance != null && (!isFresh(remainsInstance) || !npcPerceptionBranch.notices(
                resident, killerEntityInstance, EntitySetting.NPC_WITNESS_SIGHT_BLOCKS)))
            killerEntityInstance = null;

        if (npcWitnessBranch.isPeacekeeper(resident)) {

            if (killerEntityInstance != null)
                accuse(killerEntityInstance, remainsInstance);

            send(resident, identity);
            return;
        }

        leave(resident);
        npcWitnessBranch.see(
                resident, killerEntityInstance, identity, crimeManager.getMurderCrimeID(),
                remainsInstance.getFigure(), false);
    }

    private EntityInstance findKiller(RemainsInstance remainsInstance) {

        npcPerceptionBranch.collectPlayers(playerScratch);

        for (int i = 0; i < playerScratch.size(); i++)
            if (playerScratch.get(i).getConductHandle().getIdentity() == remainsInstance.getKillerIdentity()
                    && playerScratch.get(i).getWorldHandle() == remainsInstance.getFigure().getWorldHandle())
                return playerScratch.get(i);

        return null;
    }

    private boolean isFresh(RemainsInstance remainsInstance) {
        return clockManager.getCalendarDay() - remainsInstance.getDay() <= EntitySetting.NPC_INQUEST_FRESH_DAYS;
    }

    private void setFound(RemainsInstance foundRemainsInstance, double clearDay) {

        ObjectArrayList<RemainsInstance> remains = remainsManager.getRemains();

        for (int i = 0; i < remains.size(); i++)
            if (remains.get(i).getIdentity() == foundRemainsInstance.getIdentity())
                remains.get(i).setFound(true, isTogether(remains.get(i), foundRemainsInstance)
                        ? clearDay : remains.get(i).getClearDay());
    }

    private static boolean isTogether(RemainsInstance remainsInstance, RemainsInstance otherRemainsInstance) {

        WorldHandle worldHandle = remainsInstance.getFigure().getWorldHandle();
        WorldPositionStruct worldPositionStruct = remainsInstance.getFigure().getWorldPositionStruct();
        WorldPositionStruct otherWorldPositionStruct = otherRemainsInstance.getFigure().getWorldPositionStruct();

        return Math.hypot(
                WorldWrapUtility.wrappedBlockDeltaX(
                        worldHandle, WorldPositionUtility.resolveWorldX(worldPositionStruct),
                        WorldPositionUtility.resolveWorldX(otherWorldPositionStruct)),
                WorldWrapUtility.wrappedBlockDeltaZ(
                        worldHandle, WorldPositionUtility.resolveWorldZ(worldPositionStruct),
                        WorldPositionUtility.resolveWorldZ(otherWorldPositionStruct)))
                <= EntitySetting.NPC_INQUEST_SIGHT_BLOCKS;
    }

    // Send \\

    void hearReport(int listener, long identity) {

        if (isLookedInto(identity))
            return;

        if (listener != EntitySetting.NPC_TABLE_SLOT_NONE && isFree(listener)) {
            send(listener, identity);
            return;
        }

        for (int i = 0; i < remainsManager.getRemains().size(); i++)
            if (remainsManager.getRemains().get(i).getIdentity() == identity) {
                missDead(remainsManager.getRemains().get(i));
                return;
            }
    }

    private boolean isLookedInto(long identity) {

        for (int i = 0; i < inquests.size(); i++)
            if (inquests.get(i).getDeadIdentity() == identity)
                return true;

        return false;
    }

    private void send(int resident, long identity) {

        if (isLookedInto(identity) || !isFree(resident))
            return;

        inquests.add(new NpcInquestStruct(npcTableStruct.getEntityInstance(resident), identity));
        npcTableStruct.getPathStruct(resident).clear();
        npcTableStruct.setErrand(resident, NpcMind.INSPECT);
    }

    void hearCry(int fallen) {

        if (npcTableStruct.isCryDue(fallen))
            return;

        EntityInstance fallenEntityInstance = npcTableStruct.getEntityInstance(fallen);
        int nearest = EntitySetting.NPC_TABLE_SLOT_NONE;
        float nearestDistance = EntitySetting.NPC_INQUEST_CRY_BLOCKS * EntitySetting.NPC_INQUEST_CRY_BLOCKS;

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);

            if (!isFree(resident) || npcTableStruct.hasErrand(resident) || npcTableStruct.isYoung(resident)
                    || npcWitnessBranch.isLawless(resident) || npcPerceptionBranch.isAsleep(resident)
                    || npcTableStruct.getEntityInstance(resident).getWorldHandle()
                            != fallenEntityInstance.getWorldHandle())
                continue;

            float distance = npcPerceptionBranch.resolveDistanceSquared(resident, fallenEntityInstance);

            if (distance >= nearestDistance)
                continue;

            nearest = resident;
            nearestDistance = distance;
        }

        if (nearest != EntitySetting.NPC_TABLE_SLOT_NONE)
            send(nearest, fallenEntityInstance.getConductHandle().getIdentity());
    }

    // Inspect \\

    void inspect(int resident, float deltaTime) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        if (npcTableStruct.isTalking(resident)) {
            npcSteerBranch.face(entityInstance, npcTableStruct.getTalker(resident));
            return;
        }

        NpcInquestStruct npcInquestStruct = find(entityInstance);
        RemainsInstance remainsInstance = npcInquestStruct != null
                ? findRemains(resident, npcInquestStruct.getDeadIdentity()) : null;

        if (remainsInstance == null) {
            release(resident);
            return;
        }

        if (npcInquestStruct.getSeconds() >= EntitySetting.NPC_INQUEST_GIVE_UP_SECONDS) {
            missDead(remainsInstance);
            release(resident);
            return;
        }

        npcInquestStruct.advance(deltaTime);

        Vector3 position = resolvePosition(remainsInstance);

        if (npcSteerBranch.steer(
                resident,
                remainsInstance.getChunkCoordinate(),
                position.x,
                position.y,
                position.z,
                EntitySetting.NPC_INQUEST_REACH_BLOCKS,
                deltaTime))
            return;

        npcSteerBranch.face(
                entityInstance, remainsInstance.getChunkCoordinate(), position.x, position.y, position.z);
        npcInquestStruct.examine(deltaTime);

        if (npcInquestStruct.getExaminedSeconds() >= EntitySetting.NPC_INQUEST_EXAMINE_SECONDS)
            conclude(resident, remainsInstance);
    }

    private NpcInquestStruct find(EntityInstance entityInstance) {

        for (int i = 0; i < inquests.size(); i++)
            if (inquests.get(i).getInspector() == entityInstance)
                return inquests.get(i);

        return null;
    }

    boolean isInspecting(int resident) {
        return find(npcTableStruct.getEntityInstance(resident)) != null;
    }

    private RemainsInstance findRemains(int resident, long identity) {

        ObjectArrayList<RemainsInstance> remains = remainsManager.getRemains();
        RemainsInstance nearestRemainsInstance = null;
        float nearestDistance = Float.POSITIVE_INFINITY;

        for (int i = 0; i < remains.size(); i++) {

            if (remains.get(i).getIdentity() != identity)
                continue;

            float distance = npcPerceptionBranch.resolveDistanceSquared(resident, remains.get(i).getFigure());

            if (distance >= nearestDistance)
                continue;

            nearestRemainsInstance = remains.get(i);
            nearestDistance = distance;
        }

        return nearestRemainsInstance;
    }

    private void conclude(int resident, RemainsInstance remainsInstance) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        EntityInstance killerEntityInstance = findKiller(remainsInstance);
        float reach = EntitySetting.NPC_INQUEST_SUSPECT_BLOCKS;

        setFound(remainsInstance, clockManager.getCalendarDay() + EntitySetting.NPC_INQUEST_CLEAR_DAYS);

        if (killerEntityInstance != null && isFresh(remainsInstance)
                && npcPerceptionBranch.resolveDistanceSquared(resident, killerEntityInstance) <= reach * reach)
            accuse(killerEntityInstance, remainsInstance);
        else
            missDead(remainsInstance);

        npcSpeechBranch.bark(resident, entityInstance, intentManager.getExaminedIntentID());
        release(resident);
    }

    private void accuse(EntityInstance suspectEntityInstance, RemainsInstance remainsInstance) {

        lawManager.report(
                suspectEntityInstance, remainsInstance.getIdentity(), crimeManager.getMurderCrimeID(),
                WorldPositionUtility.resolveWorldX(remainsInstance.getFigure().getWorldPositionStruct()),
                WorldPositionUtility.resolveWorldZ(remainsInstance.getFigure().getWorldPositionStruct()),
                clockManager.getCalendarDay(), false, reputeManager.resolveOutfit(suspectEntityInstance));
        lawManager.solve(
                suspectEntityInstance.getWorldHandle(), remainsInstance.getIdentity(),
                crimeManager.getMurderCrimeID());
    }

    private void missDead(RemainsInstance remainsInstance) {
        lawManager.miss(
                remainsInstance.getFigure().getWorldHandle(), remainsInstance.getIdentity(),
                crimeManager.getMurderCrimeID(),
                WorldPositionUtility.resolveWorldX(remainsInstance.getFigure().getWorldPositionStruct()),
                WorldPositionUtility.resolveWorldZ(remainsInstance.getFigure().getWorldPositionStruct()));
    }

    private void release(int resident) {

        leave(resident);

        if (npcTableStruct.getErrand(resident) != NpcMind.INSPECT)
            return;

        npcTableStruct.getPathStruct(resident).clear();
        npcTableStruct.setErrand(resident, null);
        npcTableStruct.setMind(resident, NpcMind.RETURN);
    }

    void leave(int resident) {
        inquests.remove(find(npcTableStruct.getEntityInstance(resident)));
    }

    // Suspect \\

    void suspect(int resident, EntityInstance playerEntityInstance) {

        if (!npcWitnessBranch.isPeacekeeper(resident))
            return;

        InventoryHandle inventoryHandle = playerEntityInstance.getInventoryHandle();

        for (EquipmentBoxStruct equipmentBoxStruct : inventoryHandle.getEquipmentBoxes())
            if (inventoryHandle.hasItem(equipmentBoxStruct) && inventoryHandle.getItem(equipmentBoxStruct).isStolen())
                suspectWearer(
                        resident, playerEntityInstance,
                        inventoryHandle.getItem(equipmentBoxStruct).getOwnerIdentity());
    }

    private void suspectWearer(int resident, EntityInstance playerEntityInstance, long identity) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        if (!lawManager.isUnsolved(identity, crimeManager.getMurderCrimeID(), entityInstance)
                || !npcPerceptionBranch.notices(
                        resident, playerEntityInstance, EntitySetting.NPC_NOTICE_BLOCKS))
            return;

        lawManager.report(
                playerEntityInstance, identity, crimeManager.getMurderCrimeID(),
                WorldPositionUtility.resolveWorldX(playerEntityInstance.getWorldPositionStruct()),
                WorldPositionUtility.resolveWorldZ(playerEntityInstance.getWorldPositionStruct()),
                clockManager.getCalendarDay(), false, reputeManager.resolveOutfit(playerEntityInstance));
        lawManager.solve(playerEntityInstance.getWorldHandle(), identity, crimeManager.getMurderCrimeID());
    }

    void hearButchery(EntityInstance offenderEntityInstance, RemainsInstance remainsInstance) {
        if (remainsInstance.isLawful() && findKiller(remainsInstance) == offenderEntityInstance)
            npcWitnessBranch.hearCrime(
                    offenderEntityInstance, remainsInstance.getIdentity(), crimeManager.getMurderCrimeID(), true, 0f);
    }

    // Update \\

    void advance(float deltaTime) {

        this.checkSeconds -= deltaTime;

        if (checkSeconds > 0f)
            return;

        this.checkSeconds = EntitySetting.NPC_INQUEST_CHECK_SECONDS;

        ObjectArrayList<RemainsInstance> remains = remainsManager.getRemains();

        for (int i = 0; i < remains.size(); i++)
            if (isUnfound(remains.get(i)) && isLongDead(remains.get(i)) && isInTheOpen(remains.get(i))
                    && isNearPeople(remains.get(i))) {
                setFound(remains.get(i), clockManager.getCalendarDay());
                missDead(remains.get(i));
            }
    }

    private boolean isLongDead(RemainsInstance remainsInstance) {
        return clockManager.getCalendarDay() - remainsInstance.getDay() >= EntitySetting.NPC_INQUEST_STUMBLE_DAYS_MIN
                + EntitySetting.NPC_INQUEST_STUMBLE_DAYS_SPAN * BiomeFieldUtility.hash01(
                        remainsInstance.getIdentity() ^ EntitySetting.NPC_INQUEST_STUMBLE_SALT);
    }

    private boolean isInTheOpen(RemainsInstance remainsInstance) {

        if (movementManager.isUnderwater(remainsInstance.getFigure()))
            return false;

        raycastManager.castSolidBlock(
                remainsInstance.getChunkCoordinate(), resolvePosition(remainsInstance), upScratch,
                EntitySetting.NPC_INQUEST_COVER_BLOCKS, blockCastStruct);

        return !blockCastStruct.isHit();
    }

    private boolean isNearPeople(RemainsInstance remainsInstance) {

        float reach = EntitySetting.NPC_INQUEST_PEOPLE_BLOCKS;

        for (int i = 0; i < npcTableStruct.getCount(); i++)
            if (!npcWitnessBranch.isLawless(npcTableStruct.get(i))
                    && npcTableStruct.getEntityInstance(npcTableStruct.get(i)).getWorldHandle()
                            == remainsInstance.getFigure().getWorldHandle()
                    && npcPerceptionBranch.resolveDistanceSquared(
                            npcTableStruct.get(i), remainsInstance.getFigure()) <= reach * reach)
                return true;

        return false;
    }
}
