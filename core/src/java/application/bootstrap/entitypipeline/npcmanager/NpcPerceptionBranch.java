package application.bootstrap.entitypipeline.npcmanager;

import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.dialoguepipeline.dialoguemanager.DialogueManager;
import application.bootstrap.dialoguepipeline.relationmanager.RelationManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcBondStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npc.NpcMind;
import application.bootstrap.entitypipeline.npc.NpcTemperamentStruct;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.physicspipeline.raycastmanager.RaycastManager;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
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
     * The senses and temper of an NPC for NpcManager, settling each frame what
     * it is minded to do. A foe is a being that provokes it — whatever last
     * struck it, or struck one it defends and likes no less than whatever
     * struck it — or one it thinks so little of
     * that its opinion, through ProgressionManager, has fallen to its
     * hostility; one still too young to fight always runs from its foe. It
     * looks about only when its perception comes due, every
     * NPC_PERCEPTION_SECONDS jittered so residents spread across frames, for
     * the nearest such being in its world, still standing, within its sight
     * and seen, a ray from eye to eye meeting no solid block first; a
     * provoker comes before every other. A foe is kept while it stays hostile
     * and within NPC_SIGHT_KEEP_SCALE of its sight, and let go the moment it
     * falls or leaves the world. A resident led further from home than its
     * leash gives the fight up, forgets its provocation and walks home,
     * heeding nothing on the way but a fresh blow. With a foe it fights,
     * unless its health has fallen to its flee share, when it runs instead.
     * confront() turns a resident on a being its own words set it against,
     * and frighten() sets it running from one instead, for as long as that
     * being stays its foe. bond() binds two residents as either's definition
     * binds the other's kind, through DialogueManager, when their homes stand
     * within the bond's reach and a draw for the pair, by both identities and
     * the world's seed, falls within its chance — never by where either has
     * wandered or which came into the world first, so the same two are bound
     * alike every time and a new generation makes bonds of its own — and
     * overhear() moves a resident's regard
     * for a speaker by what it heard said to one it thinks well of.
     * findPlayer() finds the nearest player a resident sees within a reach,
     * whom it greets or catches listening in, isPlayerWithin() whether any
     * player stands within a reach of it, isWatched() and isWatchedAt()
     * whether any player could see it, or someone at a point — near enough to
     * turn to it, or drawn, looked toward and not hidden behind the world's
     * blocks — so beings come, go and are stood where their formula has them
     * only out of every player's sight, and collectPlayers() every player
     * there is, for whatever looks about them.
     */

    // Internal
    private NpcTableStruct residents;
    private CombatManager combatManager;
    private ProgressionManager progressionManager;
    private RaycastManager raycastManager;
    private NpcSteerBranch npcSteerBranch;
    private DialogueManager dialogueManager;
    private PlayerManager playerManager;
    private RelationManager relationManager;

    // Scratch
    private Vector3 offsetScratch;
    private Vector3 eyeScratch;
    private Vector3 otherEyeScratch;
    private Vector3 directionScratch;
    private BlockCastStruct blockCast;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.offsetScratch = new Vector3();
        this.eyeScratch = new Vector3();
        this.otherEyeScratch = new Vector3();
        this.directionScratch = new Vector3();
        this.blockCast = new BlockCastStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.residents = get(NpcManager.class).getResidents();
        this.combatManager = get(CombatManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.raycastManager = get(RaycastManager.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
        this.dialogueManager = get(DialogueManager.class);
        this.playerManager = get(PlayerManager.class);
        this.relationManager = get(RelationManager.class);
    }

    // Perceive \\

    void perceive(int resident, float deltaTime) {

        residents.advanceSenses(resident, deltaTime);

        if (residents.hasFoe(resident) && !isStanding(resident, residents.getFoe(resident)))
            residents.setFoe(resident, null);

        if (residents.hasFoe(resident) && isBeyondLeash(resident))
            giveUp(resident);

        if (residents.isPerceptionDue(resident)) {
            residents.restPerception(resident, resolvePerceptionSeconds(resident));
            look(resident);
        }

        settleMind(resident);
    }

    // The foe kept while it stays hostile and in sight, else the nearest hostile being seen — none while walking home
    private void look(int resident) {

        EntityInstance foe = residents.getFoe(resident);
        float sight = residents.getNpcHandle(resident).getTemperament().getSightBlocks();
        float keep = sight * EngineSetting.NPC_SIGHT_KEEP_SCALE;

        if (foe != null && isHostile(resident, foe) && resolveDistanceSquared(resident, foe) <= keep * keep)
            return;

        residents.setFoe(resident, residents.getMind(resident) == NpcMind.RETURN ? null : findFoe(resident, sight));
    }

    private EntityInstance findFoe(int resident, float sight) {

        EntityInstance entity = residents.getEntityInstance(resident);
        ObjectArrayList<EntityInstance> combatants = combatManager.getCombatants();
        EntityInstance nearest = null;
        float nearestDistance = sight * sight;
        boolean nearestProvoker = false;

        for (int i = 0; i < combatants.size(); i++) {

            EntityInstance other = combatants.get(i);

            if (other == entity || other.getWorldHandle() != entity.getWorldHandle() || isDefeated(other))
                continue;

            float distance = resolveDistanceSquared(resident, other);
            boolean provoker = residents.isProvokedBy(resident, other);

            if (distance > sight * sight || (nearestProvoker && !provoker))
                continue;

            if (distance >= nearestDistance && provoker == nearestProvoker)
                continue;

            if (!isHostile(resident, other) || (!provoker && !isSeen(entity, other)))
                continue;

            nearest = other;
            nearestDistance = distance;
            nearestProvoker = provoker;
        }

        return nearest;
    }

    // The nearest player in the resident's world, still standing, within the reach and seen, none when there is none
    EntityInstance findPlayer(int resident, float reach) {

        EntityInstance entity = residents.getEntityInstance(resident);
        ObjectArrayList<EntityInstance> combatants = combatManager.getCombatants();
        EntityInstance nearest = null;
        float nearestDistance = reach * reach;

        for (int i = 0; i < combatants.size(); i++) {

            EntityInstance other = combatants.get(i);

            if (!playerManager.isPlayer(other) || other.getWorldHandle() != entity.getWorldHandle()
                    || isDefeated(other))
                continue;

            float distance = resolveDistanceSquared(resident, other);

            if (distance > nearestDistance || !isSeen(entity, other))
                continue;

            nearest = other;
            nearestDistance = distance;
        }

        return nearest;
    }

    // True when any player in the resident's world stands within a reach of it, seen or not
    boolean isPlayerWithin(int resident, float reach) {

        EntityInstance entity = residents.getEntityInstance(resident);
        ObjectArrayList<EntityInstance> combatants = combatManager.getCombatants();

        for (int i = 0; i < combatants.size(); i++) {

            EntityInstance other = combatants.get(i);

            if (playerManager.isPlayer(other) && other.getWorldHandle() == entity.getWorldHandle()
                    && resolveDistanceSquared(resident, other) <= reach * reach)
                return true;
        }

        return false;
    }

    // Every player in the world, into a list the caller holds
    void collectPlayers(ObjectArrayList<EntityInstance> out) {

        ObjectArrayList<EntityInstance> combatants = combatManager.getCombatants();

        out.clear();

        for (int i = 0; i < combatants.size(); i++)
            if (playerManager.isPlayer(combatants.get(i)))
                out.add(combatants.get(i));
    }

    // True while any player could see the resident: its eye watched as isWatchedAt() watches a point
    boolean isWatched(int resident) {

        EntityInstance entity = residents.getEntityInstance(resident);
        Vector3 eye = entity.getEyePosition(otherEyeScratch);

        return isWatchedAt(
                entity.getWorldHandle(), entity.getWorldPositionStruct().getChunkCoordinate(), eye.x, eye.y, eye.z);
    }

    // True while any player in a world could see a point given in a chunk's frame — a being's eye there: one standing
    // within NPC_LIFE_UNSEEN_BLOCKS, who may turn to it at any moment, or one within the reach NPCs are drawn at
    // that looks toward it, within NPC_SEEN_VIEW_COSINE of where it looks, with no solid block between its eye and the
    // point. Whatever no player could see may come, go or be stood where its formula has it now
    boolean isWatchedAt(WorldHandle worldHandle, long chunkCoordinate, float x, float y, float z) {

        ObjectArrayList<EntityInstance> combatants = combatManager.getCombatants();

        for (int i = 0; i < combatants.size(); i++) {

            EntityInstance other = combatants.get(i);

            if (playerManager.isPlayer(other) && other.getWorldHandle() == worldHandle
                    && isWatchedBy(other, chunkCoordinate, x, y, z))
                return true;
        }

        return false;
    }

    private boolean isWatchedBy(EntityInstance player, long chunkCoordinate, float x, float y, float z) {

        Vector3 eye = player.getEyePosition(eyeScratch);
        Vector3 offset = npcSteerBranch.resolveOffset(player, chunkCoordinate, x, y, z, offsetScratch);
        float rise = y - eye.y;
        float near = EngineSetting.NPC_LIFE_UNSEEN_BLOCKS;
        float drawn = EngineSetting.NPC_SEEN_REACH_BLOCKS;
        float flat = offset.x * offset.x + offset.z * offset.z;

        if (flat <= near * near)
            return true;

        if (Math.abs(offset.x) > drawn || Math.abs(offset.z) > drawn)
            return false;

        float distance = (float) Math.sqrt(flat + rise * rise);
        Vector3 look = player.getEntityInputHandle().getFacingDirection();

        directionScratch.set(offset.x / distance, rise / distance, offset.z / distance);

        if (directionScratch.dot(look) < EngineSetting.NPC_SEEN_VIEW_COSINE * look.length())
            return false;

        raycastManager.castSolidBlock(
                player.getWorldPositionStruct().getChunkCoordinate(),
                eye,
                directionScratch,
                distance,
                blockCast);

        return !blockCast.isHit() || blockCast.getDistance() >= distance;
    }

    // True while the resident is provoked by the other, or thinks no better of it than its hostility
    private boolean isHostile(int resident, EntityInstance other) {
        return residents.isProvokedBy(resident, other)
                || progressionManager.getOpinion(residents.getEntityInstance(resident), other)
                        <= residents.getNpcHandle(resident).getTemperament().getHostility();
    }

    // True when a ray from the resident's eye to the other's meets no solid block on the way
    boolean isSeen(EntityInstance entity, EntityInstance other) {

        Vector3 eye = entity.getEyePosition(eyeScratch);
        Vector3 otherEye = other.getEyePosition(otherEyeScratch);
        Vector3 offset = npcSteerBranch.resolveOffset(
                entity,
                other.getWorldPositionStruct().getChunkCoordinate(),
                otherEye.x,
                otherEye.y,
                otherEye.z,
                offsetScratch);
        float rise = otherEye.y - eye.y;
        float distance = (float) Math.sqrt(offset.x * offset.x + rise * rise + offset.z * offset.z);

        if (distance <= EngineSetting.DIVISION_EPSILON)
            return true;

        directionScratch.set(offset.x / distance, rise / distance, offset.z / distance);
        raycastManager.castSolidBlock(
                entity.getWorldPositionStruct().getChunkCoordinate(),
                eye,
                directionScratch,
                distance,
                blockCast);

        return !blockCast.isHit() || blockCast.getDistance() >= distance;
    }

    // Standing \\

    // True while the being is still in the world, in the resident's own, and not yet brought down
    private boolean isStanding(int resident, EntityInstance other) {
        return other.getWorldHandle() == residents.getEntityInstance(resident).getWorldHandle()
                && combatManager.isCombatant(other)
                && !isDefeated(other);
    }

    private boolean isDefeated(EntityInstance entity) {
        return entity.getStatisticsHandle().isDefeated() || entity.getStatisticsHandle().getHealth() <= 0f;
    }

    // Leash \\

    private boolean isBeyondLeash(int resident) {

        Vector3 offset = npcSteerBranch.resolveOffset(
                residents.getEntityInstance(resident),
                residents.getHomeChunkCoordinate(resident),
                residents.getHomeX(resident),
                residents.getHomeY(resident),
                residents.getHomeZ(resident),
                offsetScratch);
        float leash = residents.getNpcHandle(resident).getTemperament().getLeashBlocks();

        return offset.x * offset.x + offset.z * offset.z > leash * leash;
    }

    private void giveUp(int resident) {
        residents.forgetProvocation(resident);
        residents.setFoe(resident, null);
        residents.setMind(resident, NpcMind.RETURN);
    }

    // Mind \\

    // A foe is fought, or fled once health runs low or by one too young to fight; a fight ended walks the resident
    // home, and home calms it
    private void settleMind(int resident) {

        if (!residents.hasFoe(resident)) {

            if (residents.getMind(resident) == NpcMind.FIGHT || residents.getMind(resident) == NpcMind.FLEE)
                residents.setMind(resident, NpcMind.RETURN);

            return;
        }

        NpcTemperamentStruct temperament = residents.getNpcHandle(resident).getTemperament();
        float health = residents.getEntityInstance(resident).getStatisticsHandle().getHealth();

        residents.setMind(
                resident,
                residents.isFrightened(resident) || residents.isYoung(resident) || health <= temperament.getFleeHealth()
                        ? NpcMind.FLEE
                        : NpcMind.FIGHT);
    }

    // Provocation \\

    // A blow from a source gives the struck resident cause to fight it, unless it came from a resident it still
    // thinks well of whose quarrel lies with another
    void provoke(int resident, EntityInstance source, int sourceResident) {

        if (sourceResident != NpcTableStruct.NONE
                && residents.getFoe(sourceResident) != residents.getEntityInstance(resident)
                && !isHostile(resident, source))
            return;

        take(resident, source);
    }

    // A blow seen struck on a being the resident likes no less than the source — whoever strikes first is to
    // blame — sours it on the source and gives it cause to fight it
    void defend(int resident, EntityInstance source, EntityInstance victim, float share) {

        EntityInstance entity = residents.getEntityInstance(resident);

        if (entity == source || entity == victim || !residents.getNpcHandle(resident).getTemperament().isDefends())
            return;

        float alarm = EngineSetting.NPC_ALARM_BLOCKS;

        if (resolveDistanceSquared(resident, victim) > alarm * alarm)
            return;

        if (progressionManager.getOpinion(entity, victim) < progressionManager.getOpinion(entity, source))
            return;

        progressionManager.shiftAffinity(entity, source, -share * EngineSetting.AFFINITY_PER_WOUND
                * EngineSetting.NPC_DEFEND_AFFINITY_SHARE);
        take(resident, source);
    }

    // Talk \\

    // The resident turns on a being it has cause to fight by its own word
    void confront(int resident, EntityInstance source) {
        take(resident, source);
    }

    // The resident runs from a being for as long as it stays its foe
    void frighten(int resident, EntityInstance source) {
        take(resident, source);
        residents.setFrightened(resident, residents.getFoe(resident) == source);
        settleMind(resident);
    }

    // Bonds \\

    // Each of two residents takes the other as whatever its definition binds that kind of NPC as, when their homes
    // stand within that bond's reach and the pair's draw falls within its chance
    void bond(int resident, int other) {
        bind(resident, other);
        bind(other, resident);
    }

    private void bind(int resident, int other) {

        NpcBondStruct[] bonds = residents.getNpcHandle(resident).getBonds();

        for (int i = 0; i < bonds.length; i++) {

            float blocks = bonds[i].getBlocks();

            if (bonds[i].getNpcID() != residents.getNpcHandle(other).getNpcID()
                    || resolveHomeDistanceSquared(resident, other) > blocks * blocks
                    || drawPair(resident, other, bonds[i].getRelationID()) >= bonds[i].getChance())
                continue;

            dialogueManager.relateBeings(
                    residents.getEntityInstance(resident), residents.getEntityInstance(other),
                    bonds[i].getRelationID());
            return;
        }
    }

    // How far apart two residents' homes stand, across the world's wrap, whatever either is doing
    private float resolveHomeDistanceSquared(int resident, int other) {

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                residents.getEntityInstance(resident).getWorldHandle(),
                residents.getHomeChunkCoordinate(other),
                residents.getHomeChunkCoordinate(resident));
        float x = residents.getHomeX(other)
                - (Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + residents.getHomeX(resident));
        float z = residents.getHomeZ(other)
                - (Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + residents.getHomeZ(resident));

        return x * x + z * z;
    }

    // One draw for a pair and a relation, the same whichever of the two asks, by both identities and the world's seed
    private float drawPair(int resident, int other, short relationID) {

        EntityInstance entity = residents.getEntityInstance(resident);
        long identity = entity.getConductHandle().getIdentity();
        long otherIdentity = residents.getEntityInstance(other).getConductHandle().getIdentity();
        long low = Math.min(identity, otherIdentity);
        long high = Math.max(identity, otherIdentity);

        return BiomeFieldUtility.hash01(((low ^ EngineSetting.NPC_BOND_SALT) * EngineSetting.FNV64_PRIME)
                ^ high
                ^ entity.getWorldHandle().getSeed()
                ^ relationManager.getRelationHandleFromRelationID(relationID).getSeed());
    }

    // Words in earshot that moved the listener's regard for the speaker move the resident's too, by as much as it
    // thinks of the listener
    void overhear(int resident, EntityInstance speaker, EntityInstance listener, float amount) {

        EntityInstance entity = residents.getEntityInstance(resident);
        float earshot = EngineSetting.NPC_EARSHOT_BLOCKS;

        if (entity == speaker || entity == listener || resolveDistanceSquared(resident, listener) > earshot * earshot)
            return;

        float regard = progressionManager.getOpinion(entity, listener);

        if (regard <= 0f)
            return;

        progressionManager.shiftAffinity(
                entity, speaker, amount * EngineSetting.NPC_OVERHEAR_SHARE * regard / EngineSetting.AFFINITY_MAX);
    }

    // The source becomes the provoker, and the foe too unless the resident already fights one that provoked it
    private void take(int resident, EntityInstance source) {

        boolean engaged = residents.hasFoe(resident) && residents.isProvokedBy(resident, residents.getFoe(resident));

        residents.provoke(resident, source, EngineSetting.NPC_PROVOKED_SECONDS);

        if (engaged)
            return;

        residents.setFoe(resident, source);
        settleMind(resident);
    }

    // Utility \\

    float resolveDistanceSquared(int resident, EntityInstance other) {

        Vector3 position = other.getWorldPositionStruct().getPosition();
        Vector3 size = other.getSize();
        Vector3 offset = npcSteerBranch.resolveOffset(
                residents.getEntityInstance(resident),
                other.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * 0.5f,
                position.y,
                position.z + size.z * 0.5f,
                offsetScratch);

        return offset.x * offset.x + offset.z * offset.z;
    }

    // How long a resident waits between looks about it, its own by its identity, so residents look at staggered times
    private float resolvePerceptionSeconds(int resident) {
        return EngineSetting.NPC_PERCEPTION_SECONDS * (EngineSetting.NPC_PERCEPTION_JITTER_MIN
                + BiomeFieldUtility.hash01(residents.getEntityInstance(resident).getConductHandle().getIdentity()
                        ^ EngineSetting.NPC_PERCEPTION_SALT)
                        * (EngineSetting.NPC_PERCEPTION_JITTER_MAX - EngineSetting.NPC_PERCEPTION_JITTER_MIN));
    }
}
