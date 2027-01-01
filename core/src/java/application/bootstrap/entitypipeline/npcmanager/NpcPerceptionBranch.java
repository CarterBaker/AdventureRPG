package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.activitymanager.ActivityManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.entity.EntityState;
import application.bootstrap.entitypipeline.npc.NpcBondStruct;
import application.bootstrap.entitypipeline.npc.NpcJourneyStruct;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTemperamentStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class NpcPerceptionBranch extends BranchPackage {

    /*
     * The senses and temper of an NPC for NpcManager, settling each frame what it is minded to do. A foe is a being
     * that provokes it — whatever last struck it, or struck one it defends and likes no less than whatever struck it —
     * or one it thinks so little of that its opinion, through ProgressionManager, has fallen to its hostility; one
     * still too young to fight always runs from its foe. It looks about only when its perception comes due, every
     * NPC_PERCEPTION_SECONDS jittered so residents spread across frames, for the nearest such being in its world, still
     * standing, within its sight and seen, a ray from eye to eye meeting no solid block first; a provoker comes before
     * every other. A foe is kept while it stays hostile and within NPC_SIGHT_KEEP_SCALE of its sight, and let go the
     * moment it falls or leaves the world. A resident led further than its leash from where its day has it gives the
     * fight up, forgets its provocation and walks back, heeding nothing on the way but a fresh blow. With a foe it
     * fights, unless its health has fallen to its flee share, when it runs instead. confront() turns a resident on a
     * being its own words set it against, and frighten() sets it running from one instead, for as long as that being
     * stays its foe. relent() has everybody after a being give it up, once it has paid for what it did. bond() binds
     * two residents as either's definition binds the other's kind, through DialogueManager, when their homes stand
     * within the bond's reach and a draw for the pair, by both identities and the personality seed, falls within its
     * chance — never by where either has wandered or which came into the world first, so the same two are bound alike
     * every time and a new generation makes bonds of its own — and overhear() moves a resident's regard for a speaker
     * by what it heard said to one it thinks well of. findPlayer() finds the nearest player a resident sees within a
     * reach, whom it greets or catches listening in, isPlayerWithin() whether any player stands within a reach of it,
     * isWatched() and isWatchedAt() whether any player could see it, or someone at a point — near enough to turn to it,
     * or drawn, looked toward and not hidden behind the world's blocks — so beings come, go and are stood where their
     * formula has them only out of every player's sight, and collectPlayers() every player there is, for whatever looks
     * about them. notices() is what a resident makes out unprompted: awake, it sees what lies before it and nothing
     * hides, nearer for one who walks softly and is good at it, and hears what moves close by behind its back;
     * findNoticing() finds the nearest who notices a being and isSomeoneAbout() whether anybody awake is near enough to
     * have, and seesAt() is whether something lying at a point is before its eyes. One on an errand, running to tell
     * what it saw or going to look at a body, keeps to it whatever else it perceives.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private CombatManager combatManager;
    private ProgressionManager progressionManager;
    private RaycastManager raycastManager;
    private NpcSteerBranch npcSteerBranch;
    private DialogueManager dialogueManager;
    private PlayerManager playerManager;
    private RelationManager relationManager;
    private TradeManager tradeManager;
    private ActivityManager activityManager;

    // Trades
    private short stealthTradeID;

    // Scratch
    private Vector3 offsetScratch;
    private Vector3 eyeScratch;
    private Vector3 otherEyeScratch;
    private Vector3 directionScratch;
    private BlockCastStruct blockCastStruct;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.offsetScratch = new Vector3();
        this.eyeScratch = new Vector3();
        this.otherEyeScratch = new Vector3();
        this.directionScratch = new Vector3();
        this.blockCastStruct = new BlockCastStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.combatManager = get(CombatManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.raycastManager = get(RaycastManager.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.dialogueManager = get(DialogueManager.class);
        this.playerManager = get(PlayerManager.class);
        this.relationManager = get(RelationManager.class);
        this.tradeManager = get(TradeManager.class);
        this.activityManager = get(ActivityManager.class);
    }

    @Override
    protected void awake() {

        // Trades
        this.stealthTradeID = tradeManager.getTradeIDFromTradeName(EntitySetting.NPC_STEALTH_TRADE);
    }

    // Perceive \\

    boolean perceive(int resident, float deltaTime) {

        npcTableStruct.advanceSenses(resident, deltaTime);

        if (npcTableStruct.hasFoe(resident) && !isStanding(resident, npcTableStruct.getFoe(resident)))
            npcTableStruct.setFoe(resident, null);

        if (npcTableStruct.hasFoe(resident) && isBeyondLeash(resident))
            giveUp(resident);

        boolean looked = npcTableStruct.isPerceptionDue(resident);

        if (looked) {
            npcTableStruct.restPerception(resident, resolvePerceptionSeconds(resident));
            look(resident);
        }

        settleMind(resident);

        return looked;
    }

    private void look(int resident) {

        EntityInstance entityInstance = npcTableStruct.getFoe(resident);
        float sight = npcTableStruct.getNpcHandle(resident).getTemperament().getSightBlocks();
        float keep = sight * EntitySetting.NPC_SIGHT_KEEP_SCALE;

        if (entityInstance != null && isHostile(resident, entityInstance)
                && resolveDistanceSquared(resident, entityInstance) <= keep * keep)
            return;

        npcTableStruct.setFoe(resident, npcTableStruct.getMind(resident) == NpcMind.RETURN ? null
                : findFoe(resident, sight));
    }

    private EntityInstance findFoe(int resident, float sight) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        ObjectArrayList<EntityInstance> combatants = combatManager.getCombatants();
        EntityInstance nearestEntityInstance = null;
        float nearestDistance = sight * sight;
        boolean nearestProvoker = false;

        for (int i = 0; i < combatants.size(); i++) {

            EntityInstance otherEntityInstance = combatants.get(i);

            boolean provoker = npcTableStruct.isProvokedBy(resident, otherEntityInstance);

            if (otherEntityInstance == entityInstance || (!provoker && !playerManager.isPlayer(otherEntityInstance))
                    || otherEntityInstance.getWorldHandle() != entityInstance.getWorldHandle()
                    || isDefeated(otherEntityInstance))
                continue;

            float distance = resolveDistanceSquared(resident, otherEntityInstance);

            if (distance > sight * sight || (nearestProvoker && !provoker))
                continue;

            if (distance >= nearestDistance && provoker == nearestProvoker)
                continue;

            if (!isHostile(resident, otherEntityInstance)
                    || (!provoker && !notices(resident, otherEntityInstance, sight)))
                continue;

            nearestEntityInstance = otherEntityInstance;
            nearestDistance = distance;
            nearestProvoker = provoker;
        }

        return nearestEntityInstance;
    }

    EntityInstance findPlayer(int resident, float reach) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        ObjectArrayList<EntityInstance> combatants = combatManager.getCombatants();
        EntityInstance nearestEntityInstance = null;
        float nearestDistance = reach * reach;

        for (int i = 0; i < combatants.size(); i++) {

            EntityInstance otherEntityInstance = combatants.get(i);

            if (!playerManager.isPlayer(otherEntityInstance)
                    || otherEntityInstance.getWorldHandle() != entityInstance.getWorldHandle()
                    || isDefeated(otherEntityInstance))
                continue;

            float distance = resolveDistanceSquared(resident, otherEntityInstance);

            if (distance > nearestDistance || !isSeen(entityInstance, otherEntityInstance))
                continue;

            nearestEntityInstance = otherEntityInstance;
            nearestDistance = distance;
        }

        return nearestEntityInstance;
    }

    boolean isPlayerWithin(int resident, float reach) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        ObjectArrayList<EntityInstance> combatants = combatManager.getCombatants();

        for (int i = 0; i < combatants.size(); i++) {

            EntityInstance otherEntityInstance = combatants.get(i);

            if (playerManager.isPlayer(otherEntityInstance)
                    && otherEntityInstance.getWorldHandle() == entityInstance.getWorldHandle()
                    && resolveDistanceSquared(resident, otherEntityInstance) <= reach * reach)
                return true;
        }

        return false;
    }

    void collectPlayers(ObjectArrayList<EntityInstance> out) {

        ObjectArrayList<EntityInstance> combatants = combatManager.getCombatants();

        out.clear();

        for (int i = 0; i < combatants.size(); i++)
            if (playerManager.isPlayer(combatants.get(i)))
                out.add(combatants.get(i));
    }

    boolean isWatched(int resident) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        Vector3 eye = entityInstance.getEyePosition(otherEyeScratch);

        return isWatchedAt(
                entityInstance.getWorldHandle(), entityInstance.getWorldPositionStruct().getChunkCoordinate(), eye.x,
                eye.y, eye.z);
    }

    boolean isWatchedAt(WorldHandle worldHandle, long chunkCoordinate, float x, float y, float z) {

        ObjectArrayList<EntityInstance> combatants = combatManager.getCombatants();

        for (int i = 0; i < combatants.size(); i++) {

            EntityInstance entityInstance = combatants.get(i);

            if (playerManager.isPlayer(entityInstance) && entityInstance.getWorldHandle() == worldHandle
                    && isWatchedBy(entityInstance, chunkCoordinate, x, y, z))
                return true;
        }

        return false;
    }

    private boolean isWatchedBy(EntityInstance entityInstance, long chunkCoordinate, float x, float y, float z) {

        Vector3 eye = entityInstance.getEyePosition(eyeScratch);
        Vector3 offset = npcSteerBranch.resolveOffset(entityInstance, chunkCoordinate, x, y, z, offsetScratch);
        float rise = y - eye.y;
        float near = EntitySetting.NPC_LIFE_UNSEEN_BLOCKS;
        float drawn = EntitySetting.NPC_SEEN_REACH_BLOCKS;
        float flat = offset.x * offset.x + offset.z * offset.z;

        if (flat <= near * near)
            return true;

        if (Math.abs(offset.x) > drawn || Math.abs(offset.z) > drawn)
            return false;

        float distance = (float) Math.sqrt(flat + rise * rise);
        Vector3 look = entityInstance.getEntityInputHandle().getFacingDirection();

        directionScratch.set(offset.x / distance, rise / distance, offset.z / distance);

        if (directionScratch.dot(look) < EntitySetting.NPC_SEEN_VIEW_COSINE * look.length())
            return false;

        return isClear(entityInstance, eye, distance);
    }

    boolean isHostile(int resident, EntityInstance entityInstance) {
        return npcTableStruct.isProvokedBy(resident, entityInstance)
                || progressionManager.getOpinion(npcTableStruct.getEntityInstance(resident), entityInstance)
                        <= npcTableStruct.getNpcHandle(resident).getTemperament().getHostility();
    }

    boolean isSeen(EntityInstance entityInstance, EntityInstance otherEntityInstance) {

        Vector3 eye = entityInstance.getEyePosition(eyeScratch);
        Vector3 otherEye = otherEntityInstance.getEyePosition(otherEyeScratch);
        Vector3 offset = npcSteerBranch.resolveOffset(
                entityInstance,
                otherEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                otherEye.x,
                otherEye.y,
                otherEye.z,
                offsetScratch);
        float rise = otherEye.y - eye.y;
        float distance = (float) Math.sqrt(offset.x * offset.x + rise * rise + offset.z * offset.z);

        if (distance <= EngineSetting.DIVISION_EPSILON)
            return true;

        directionScratch.set(offset.x / distance, rise / distance, offset.z / distance);

        return isClear(entityInstance, eye, distance);
    }

    boolean seesAt(int resident, long chunkCoordinate, Vector3 position, float sight) {

        if (!npcTableStruct.isPlaced(resident) || isAsleep(resident))
            return false;

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        Vector3 eye = entityInstance.getEyePosition(eyeScratch);
        Vector3 offset = npcSteerBranch.resolveOffset(
                entityInstance, chunkCoordinate, position.x, position.y, position.z, offsetScratch);
        float rise = position.y - eye.y;
        float distance = (float) Math.sqrt(offset.x * offset.x + rise * rise + offset.z * offset.z);

        if (distance > sight || distance <= EngineSetting.DIVISION_EPSILON || !isBefore(entityInstance, distance))
            return false;

        directionScratch.set(offset.x / distance, rise / distance, offset.z / distance);

        return isClear(entityInstance, eye, distance - EntitySetting.NPC_SIGHT_CLEARANCE_BLOCKS);
    }

    private boolean isClear(EntityInstance entityInstance, Vector3 eye, float distance) {

        raycastManager.castSolidBlock(
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                eye,
                directionScratch,
                distance,
                blockCastStruct);

        return !blockCastStruct.isHit() || blockCastStruct.getDistance() >= distance;
    }

    // Notice \\

    boolean notices(int resident, EntityInstance otherEntityInstance, float sight) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        if (otherEntityInstance == entityInstance || !npcTableStruct.isPlaced(resident) || isAsleep(resident)
                || otherEntityInstance.getWorldHandle() != entityInstance.getWorldHandle())
            return false;

        float distance = (float) Math.sqrt(resolveDistanceSquared(resident, otherEntityInstance));
        EntityState entityState = otherEntityInstance.getEntityStateHandle().getMovementState();
        boolean quiet = entityState == EntityState.WALKING || entityState == EntityState.IDLE;
        float stealth = 1f - resolveStealth(otherEntityInstance) * EntitySetting.NPC_NOTICE_STEALTH_SHARE;
        float seen = quiet ? sight * EntitySetting.NPC_NOTICE_QUIET_SCALE * stealth : sight;

        if (distance > seen || (distance > resolveHearing(entityState) * stealth
                && !isBefore(entityInstance, distance)))
            return false;

        return isSeen(entityInstance, otherEntityInstance);
    }

    boolean looksRound(int resident, EntityInstance otherEntityInstance, float cryBlocks) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        return npcTableStruct.isPlaced(resident)
                && !isAsleep(resident)
                && otherEntityInstance.getWorldHandle() == entityInstance.getWorldHandle()
                && resolveDistanceSquared(resident, otherEntityInstance) < cryBlocks * cryBlocks
                && isSeen(entityInstance, otherEntityInstance);
    }

    private boolean isBefore(EntityInstance entityInstance, float distance) {

        Vector3 facing = entityInstance.getEntityInputHandle().getFacingDirection();
        float span = (float) Math.sqrt(facing.x * facing.x + facing.z * facing.z);

        return offsetScratch.x * facing.x + offsetScratch.z * facing.z
                >= EntitySetting.NPC_NOTICE_COSINE * span * distance;
    }

    private static float resolveHearing(EntityState entityState) {
        return EntitySetting.NPC_HEAR_BLOCKS * switch (entityState) {
            case IDLE -> EntitySetting.NPC_HEAR_STILL_SCALE;
            case WALKING -> EntitySetting.NPC_HEAR_QUIET_SCALE;
            default -> 1f;
        };
    }

    private float resolveStealth(EntityInstance entityInstance) {
        return entityInstance.getProficiencyHandle().getTrade(stealthTradeID).getValue()
                / tradeManager.getTradeHandleFromTradeID(stealthTradeID).getMax();
    }

    boolean isAsleep(int resident) {

        short activityID = npcTableStruct.getActivityID(resident);

        return activityID != EngineSetting.REGISTRY_RESERVED_ID && !npcTableStruct.isWalking(resident)
                && npcTableStruct.getMind(resident) == NpcMind.CALM
                && activityManager.getActivityHandleFromActivityID(activityID).isAsleep();
    }

    int findNoticing(EntityInstance entityInstance) {

        int nearest = EntitySetting.NPC_TABLE_SLOT_NONE;
        float nearestDistance = Float.POSITIVE_INFINITY;

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);
            float distance = resolveDistanceSquared(resident, entityInstance);

            if (distance >= nearestDistance || npcTableStruct.isFallen(resident)
                    || !notices(resident, entityInstance, EntitySetting.NPC_NOTICE_BLOCKS))
                continue;

            nearest = resident;
            nearestDistance = distance;
        }

        return nearest;
    }

    boolean isSomeoneAbout(EntityInstance entityInstance) {

        float reach = EntitySetting.NPC_HEAR_BLOCKS;

        for (int i = 0; i < npcTableStruct.getCount(); i++) {

            int resident = npcTableStruct.get(i);

            if (!npcTableStruct.isFallen(resident) && npcTableStruct.isPlaced(resident) && !isAsleep(resident)
                    && npcTableStruct.getEntityInstance(resident).getWorldHandle() == entityInstance.getWorldHandle()
                    && resolveDistanceSquared(resident, entityInstance) <= reach * reach)
                return true;
        }

        return false;
    }

    // Standing \\

    boolean isStanding(int resident, EntityInstance entityInstance) {
        return entityInstance.getWorldHandle() == npcTableStruct.getEntityInstance(resident).getWorldHandle()
                && combatManager.isCombatant(entityInstance)
                && !isDefeated(entityInstance);
    }

    private boolean isDefeated(EntityInstance entityInstance) {
        return entityInstance.getStatisticsHandle().isDefeated()
                || entityInstance.getStatisticsHandle().getHealth() <= 0f;
    }

    // Leash \\

    private boolean isBeyondLeash(int resident) {

        NpcJourneyStruct npcJourneyStruct = npcTableStruct.getJourney(resident);
        Vector3 goal = npcJourneyStruct.getGoal();
        Vector3 offset = npcSteerBranch.resolveOffset(
                npcTableStruct.getEntityInstance(resident), npcJourneyStruct.getFrameChunkCoordinate(), goal.x, goal.y,
                goal.z, offsetScratch);
        float leash = npcTableStruct.getNpcHandle(resident).getTemperament().getLeashBlocks();

        return offset.x * offset.x + offset.z * offset.z > leash * leash;
    }

    private void giveUp(int resident) {

        npcTableStruct.forgetProvocation(resident);
        npcTableStruct.setFoe(resident, null);
        npcTableStruct.setMind(resident, NpcMind.RETURN);
    }

    // Mind \\

    private void settleMind(int resident) {

        if (npcTableStruct.hasErrand(resident)) {
            npcTableStruct.setMind(resident, npcTableStruct.getErrand(resident));
            return;
        }

        if (!npcTableStruct.hasFoe(resident)) {

            if (npcTableStruct.getMind(resident) == NpcMind.FIGHT || npcTableStruct.getMind(resident) == NpcMind.FLEE)
                npcTableStruct.setMind(resident, NpcMind.RETURN);

            return;
        }

        NpcTemperamentStruct npcTemperamentStruct = npcTableStruct.getNpcHandle(resident).getTemperament();
        float health = npcTableStruct.getEntityInstance(resident).getStatisticsHandle().getHealth();

        npcTableStruct.setMind(
                resident,
                npcTableStruct.isFrightened(resident) || npcTableStruct.isYoung(resident)
                || health <= npcTemperamentStruct.getFleeHealth()
                        ? NpcMind.FLEE
                        : NpcMind.FIGHT);
    }

    // Provocation \\

    void provoke(int resident, EntityInstance entityInstance, int sourceResident) {

        if (sourceResident != EntitySetting.NPC_TABLE_SLOT_NONE
                && npcTableStruct.getFoe(sourceResident) != npcTableStruct.getEntityInstance(resident)
                && !isHostile(resident, entityInstance))
            return;

        take(resident, entityInstance);
    }

    void defend(int resident, EntityInstance sourceEntityInstance, EntityInstance victimEntityInstance, float share) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);

        if (entityInstance == sourceEntityInstance || entityInstance == victimEntityInstance
                || !npcTableStruct.isPlaced(resident)
                || !npcTableStruct.getNpcHandle(resident).getTemperament().isDefends())
            return;

        float alarm = EntitySetting.NPC_ALARM_BLOCKS;

        if (resolveDistanceSquared(resident, victimEntityInstance) > alarm * alarm)
            return;

        if (progressionManager.getOpinion(entityInstance,
                victimEntityInstance) < progressionManager.getOpinion(entityInstance, sourceEntityInstance))
            return;

        progressionManager.shiftAffinity(
                entityInstance, sourceEntityInstance, -share * ProgressionSetting.AFFINITY_PER_WOUND
                * EntitySetting.NPC_DEFEND_AFFINITY_SHARE);
        take(resident, sourceEntityInstance);
    }

    void relent(EntityInstance entityInstance) {
        for (int i = 0; i < npcTableStruct.getCount(); i++)
            if (npcTableStruct.getFoe(npcTableStruct.get(i)) == entityInstance)
                giveUp(npcTableStruct.get(i));
    }

    // Talk \\

    void confront(int resident, EntityInstance entityInstance) {
        take(resident, entityInstance);
    }

    void frighten(int resident, EntityInstance entityInstance) {

        take(resident, entityInstance);
        npcTableStruct.setFrightened(resident, npcTableStruct.getFoe(resident) == entityInstance);
        settleMind(resident);
    }

    // Bonds \\

    void bond(int resident, int other) {

        bind(resident, other);
        bind(other, resident);
    }

    private void bind(int resident, int other) {

        NpcBondStruct[] bonds = npcTableStruct.getNpcHandle(resident).getBonds();

        for (int i = 0; i < bonds.length; i++) {

            float blocks = bonds[i].getBlocks();

            if (bonds[i].getNpcID() != npcTableStruct.getNpcHandle(other).getNpcID()
                    || resolveHomeDistanceSquared(resident, other) > blocks * blocks
                    || drawPair(resident, other, bonds[i].getRelationID()) >= bonds[i].getChance())
                continue;

            dialogueManager.relateBeings(
                    npcTableStruct.getEntityInstance(resident), npcTableStruct.getEntityInstance(other),
                    bonds[i].getRelationID());
            return;
        }
    }

    private float resolveHomeDistanceSquared(int resident, int other) {

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                npcTableStruct.getEntityInstance(resident).getWorldHandle(),
                npcTableStruct.getHomeChunkCoordinate(other),
                npcTableStruct.getHomeChunkCoordinate(resident));
        float x = npcTableStruct.getHomeX(other)
                - (Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + npcTableStruct.getHomeX(resident));
        float z = npcTableStruct.getHomeZ(other)
                - (Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + npcTableStruct.getHomeZ(resident));

        return x * x + z * z;
    }

    private float drawPair(int resident, int other, short relationID) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        long identity = entityInstance.getConductHandle().getIdentity();
        long otherIdentity = npcTableStruct.getEntityInstance(other).getConductHandle().getIdentity();
        long low = Math.min(identity, otherIdentity);
        long high = Math.max(identity, otherIdentity);

        return BiomeFieldUtility.hash01(((low ^ EntitySetting.NPC_BOND_SALT) * EngineSetting.FNV64_PRIME)
                ^ high
                ^ entityInstance.getWorldHandle().getPersonalitySeed()
                ^ relationManager.getRelationHandleFromRelationID(relationID).getSeed());
    }

    void overhear(
            int resident,
            EntityInstance speakerEntityInstance,
            EntityInstance listenerEntityInstance,
            float amount) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        float earshot = EntitySetting.NPC_EARSHOT_BLOCKS;

        if (entityInstance == speakerEntityInstance || entityInstance == listenerEntityInstance
                || !npcTableStruct.isPlaced(resident)
                || resolveDistanceSquared(resident, listenerEntityInstance) > earshot * earshot)
            return;

        float regard = progressionManager.getOpinion(entityInstance, listenerEntityInstance);

        if (regard <= 0f)
            return;

        progressionManager.shiftAffinity(
                entityInstance, speakerEntityInstance, amount * EntitySetting.NPC_OVERHEAR_SHARE
                * regard / ProgressionSetting.AFFINITY_MAX);
    }

    private void take(int resident, EntityInstance entityInstance) {

        boolean engaged = npcTableStruct.hasFoe(resident)
                && npcTableStruct.isProvokedBy(resident, npcTableStruct.getFoe(resident));

        npcTableStruct.provoke(resident, entityInstance, EntitySetting.NPC_PROVOKED_SECONDS);

        if (engaged)
            return;

        npcTableStruct.setFoe(resident, entityInstance);
        settleMind(resident);
    }

    // Utility \\

    float resolveDistanceSquared(int resident, EntityInstance entityInstance) {

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();
        Vector3 offset = npcSteerBranch.resolveOffset(
                npcTableStruct.getEntityInstance(resident),
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF,
                position.y,
                position.z + size.z * EngineSetting.HALF,
                offsetScratch);

        return offset.x * offset.x + offset.z * offset.z;
    }

    float resolveAnimationSeconds(int resident, ObjectArrayList<EntityInstance> players) {

        if (npcTableStruct.getMind(resident) != NpcMind.CALM)
            return 0f;

        float seconds = EntitySetting.NPC_ANIMATION_SECONDS_MAX;

        for (int i = 0; i < players.size(); i++) {

            EntityInstance entityInstance = players.get(i);

            if (entityInstance.getWorldHandle() != npcTableStruct.getEntityInstance(resident).getWorldHandle())
                continue;

            float distance = (float) Math.sqrt(resolveDistanceSquared(resident, entityInstance));
            Vector3 look = entityInstance.getEntityInputHandle().getFacingDirection();
            boolean behind = distance > EntitySetting.NPC_ANIMATION_NEAR_BLOCKS
                    && -(offsetScratch.x * look.x + offsetScratch.z * look.z) < 0f;

            if (!behind)
                seconds = Math.min(seconds, Math.max(0f, distance - EntitySetting.NPC_ANIMATION_NEAR_BLOCKS)
                        * EntitySetting.NPC_ANIMATION_SECONDS_PER_BLOCK);
        }

        return seconds;
    }

    private float resolvePerceptionSeconds(int resident) {
        return EntitySetting.NPC_PERCEPTION_SECONDS * (EntitySetting.NPC_PERCEPTION_JITTER_MIN
                + BiomeFieldUtility.hash01(npcTableStruct.getEntityInstance(resident).getConductHandle().getIdentity()
                        ^ EntitySetting.NPC_PERCEPTION_SALT)
                        * (EntitySetting.NPC_PERCEPTION_JITTER_MAX - EntitySetting.NPC_PERCEPTION_JITTER_MIN));
    }
}
