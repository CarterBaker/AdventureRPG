package application.bootstrap.entitypipeline.npcmanager;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.entity.CombatDirection;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityActionHandle;
import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npc.NpcCombatStruct;
import application.bootstrap.entitypipeline.npc.NpcTableStruct;
import application.bootstrap.entitypipeline.npc.NpcTemperamentStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;

class NpcCombatBranch extends BranchPackage {

    /*
     * The fighting mind of an NPC for NpcManager. It writes what the NPC wants
     * into its EntityInputHandle exactly as the player's keys and mouse would
     * — an attack from a side with whatever it holds, a guard toward one — and
     * leaves every blow to CombatManager. Beyond reach it chases its foe along
     * a path, running while the gap is wide. Within reach it faces the foe and
     * strafes about it, stepping in when too far for a blow and back when
     * crowded, circling toward a side drawn anew every little while. It
     * watches the foe's hands: an attack it sees coming is answered after its
     * reaction time by a guard raised toward the side it reads the blow from —
     * the attack's mirror, read right at its guard chance — and held a moment
     * past the blow, unless its own attack will land first, which it lets fly
     * instead, since a blow landing on a foe still winding up staggers it. It
     * presses attacks at a pace set by its aggression, each from a side the
     * foe's raised guard does not cover, and at once while the foe reels from
     * a guarded blow or a stagger; an attack may carry into others, each
     * pressed once the last has recovered far enough to chain, or be feinted
     * into a guard just before it commits. Flight runs from the foe for a
     * point NPC_FLEE_BLOCKS beyond, drawing another once there or stuck.
     */

    // Internal
    private NpcTableStruct npcTableStruct;
    private CombatManager combatManager;
    private NpcSteerBranch npcSteerBranch;

    // Scratch
    private Vector3 offsetScratch;
    private Vector3 eyeScratch;
    private CombatDirection[] sideScratch;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.offsetScratch = new Vector3();
        this.eyeScratch = new Vector3();
        this.sideScratch = new CombatDirection[CombatDirection.VALUES.length];
    }

    @Override
    protected void get() {

        // Internal
        this.npcTableStruct = get(NpcManager.class).getResidents();
        this.combatManager = get(CombatManager.class);
        this.npcSteerBranch = get(NpcSteerBranch.class);
    }

    // Fight \\

    void fight(int resident, float deltaTime) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        EntityInstance foeEntityInstance = npcTableStruct.getFoe(resident);
        NpcCombatStruct npcCombatStruct = npcTableStruct.getNpcCombatStruct(resident);
        NpcTemperamentStruct npcTemperamentStruct = npcTableStruct.getNpcHandle(resident).getTemperament();
        Vector3 offset = resolveAim(entityInstance, foeEntityInstance);
        float gap = (float) Math.sqrt(offset.x * offset.x + offset.z * offset.z)
                - Math.min(foeEntityInstance.getSize().x, foeEntityInstance.getSize().z) * EngineSetting.HALF;
        float reach = resolveReach(entityInstance);

        npcCombatStruct.advance(deltaTime);

        if (gap > reach * EntitySetting.NPC_ENGAGE_REACH_SHARE) {
            chase(resident, foeEntityInstance, gap, reach, deltaTime);
            return;
        }

        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();

        entityInputHandle.setFacingDirection(offset.x, offset.y, offset.z);
        entityInputHandle.setStrafe(true);

        footwork(entityInputHandle, npcCombatStruct, gap, reach);

        if (!defend(entityInstance, foeEntityInstance, npcCombatStruct, npcTemperamentStruct, gap))
            attack(entityInstance, foeEntityInstance, npcCombatStruct, npcTemperamentStruct, gap, reach);
    }

    private Vector3 resolveAim(EntityInstance entityInstance, EntityInstance foeEntityInstance) {

        Vector3 position = foeEntityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = foeEntityInstance.getSize();
        Vector3 offset = npcSteerBranch.resolveOffset(
                entityInstance,
                foeEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF,
                position.y + size.y * EntitySetting.NPC_AIM_HEIGHT_SHARE,
                position.z + size.z * EngineSetting.HALF,
                offsetScratch);

        offset.y += entityInstance.getWorldPositionStruct().getPosition().y
                - entityInstance.getEyePosition(eyeScratch).y;

        return offset;
    }

    private float resolveReach(EntityInstance entityInstance) {

        float reach = Float.MAX_VALUE;

        for (CombatDirection side : CombatDirection.VALUES)
            reach = Math.min(reach, combatManager.getAttackReach(entityInstance, side));

        return reach;
    }

    // Chase \\

    private void chase(int resident, EntityInstance entityInstance, float gap, float reach, float deltaTime) {

        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();
        boolean walking = npcSteerBranch.steer(
                resident,
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF,
                position.y,
                position.z + size.z * EngineSetting.HALF,
                reach * EntitySetting.NPC_STRIKE_REACH_SHARE,
                deltaTime);

        npcTableStruct.getEntityInstance(resident).getEntityInputHandle().setSprint(
                walking && gap > EntitySetting.NPC_SPRINT_GAP_BLOCKS);
    }

    // Footwork \\

    private void footwork(
            EntityInputHandle entityInputHandle,
            NpcCombatStruct npcCombatStruct,
            float gap,
            float reach) {

        if (gap < reach * EntitySetting.NPC_CROWD_REACH_SHARE)
            entityInputHandle.setBack(true);
        else if (gap > reach * EntitySetting.NPC_STRIKE_REACH_SHARE)
            entityInputHandle.setForward(true);

        if (npcCombatStruct.isStrafeDue())
            npcCombatStruct.strafe(drawStrafeSide(), drawBetween(
                    EntitySetting.NPC_STRAFE_MIN_SECONDS,
                    EntitySetting.NPC_STRAFE_MAX_SECONDS));

        switch (npcCombatStruct.getStrafeSide()) {
            case LEFT -> entityInputHandle.setLeft(true);
            case RIGHT -> entityInputHandle.setRight(true);
            default -> {
            }
        }
    }

    private CombatDirection drawStrafeSide() {

        float draw = ThreadLocalRandom.current().nextFloat();
        float still = EntitySetting.NPC_STRAFE_STILL_CHANCE;

        if (draw < still)
            return CombatDirection.NEUTRAL;

        return draw < still + (1f - still) * EngineSetting.HALF ? CombatDirection.LEFT : CombatDirection.RIGHT;
    }

    // Defense \\

    private boolean defend(
            EntityInstance entityInstance,
            EntityInstance foeEntityInstance,
            NpcCombatStruct npcCombatStruct,
            NpcTemperamentStruct npcTemperamentStruct,
            float gap) {

        EntityActionHandle entityActionHandle = foeEntityInstance.getEntityActionHandle();

        if (isReeling(entityActionHandle)) {
            npcCombatStruct.dropGuard();
            return false;
        }

        boolean threatened = entityActionHandle.getAction() == EntityAction.ATTACK
                && entityActionHandle.isWindingUp()
                && gap <= combatManager.getAttackReach(foeEntityInstance, entityActionHandle.getDirection())
                        * EntitySetting.NPC_THREAT_REACH_SCALE;

        if (threatened && entityActionHandle.getSequence() != npcCombatStruct.getWatchedSequence())
            npcCombatStruct.watch(
                    entityActionHandle.getSequence(),
                    drawReaction(npcTemperamentStruct),
                    readGuard(npcTemperamentStruct, entityActionHandle.getDirection()));

        if (threatened && npcCombatStruct.isReactionDue()
                && !isTradeWon(entityInstance.getEntityActionHandle(), entityActionHandle))
            npcCombatStruct.linger(EntitySetting.NPC_GUARD_LINGER_SECONDS);

        if (!npcCombatStruct.isLingering())
            return false;

        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();

        entityInputHandle.setBlockAction(true);
        entityInputHandle.setGuardDirection(npcCombatStruct.getGuardDirection());

        return true;
    }

    private CombatDirection readGuard(NpcTemperamentStruct npcTemperamentStruct, CombatDirection attackSide) {

        CombatDirection guard = attackSide.mirror();

        if (ThreadLocalRandom.current().nextFloat() < npcTemperamentStruct.getGuardChance())
            return guard;

        return drawSide(guard, null);
    }

    private boolean isTradeWon(EntityActionHandle ownEntityActionHandle, EntityActionHandle foeEntityActionHandle) {
        return ownEntityActionHandle.getAction() == EntityAction.ATTACK
                && ownEntityActionHandle.isWindingUp()
                && ownEntityActionHandle.getTimeToImpact()
                + EntitySetting.NPC_TRADE_MARGIN_SECONDS < foeEntityActionHandle.getTimeToImpact();
    }

    private boolean isReeling(EntityActionHandle entityActionHandle) {
        return entityActionHandle.getAction() == EntityAction.RECOIL
                || entityActionHandle.getAction() == EntityAction.STAGGER;
    }

    // Offense \\

    private void attack(
            EntityInstance entityInstance,
            EntityInstance foeEntityInstance,
            NpcCombatStruct npcCombatStruct,
            NpcTemperamentStruct npcTemperamentStruct,
            float gap,
            float reach) {

        EntityActionHandle entityActionHandle = entityInstance.getEntityActionHandle();

        if (entityActionHandle.getAction() == EntityAction.ATTACK) {
            press(entityInstance, foeEntityInstance, npcCombatStruct, gap, reach);
            return;
        }

        boolean opening = isReeling(foeEntityInstance.getEntityActionHandle());

        if (entityActionHandle.isActing() || gap > reach * EntitySetting.NPC_STRIKE_REACH_SHARE)
            return;

        if (npcCombatStruct.isPaused() && !opening)
            return;

        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();
        float pause = drawPause(npcTemperamentStruct);

        entityInputHandle.setAttackAction(true);
        entityInputHandle.setAttackDirection(chooseSide(foeEntityInstance, null));
        npcCombatStruct.beginExchange(
                pause,
                drawCombo(npcTemperamentStruct),
                !opening && ThreadLocalRandom.current().nextFloat() < npcTemperamentStruct.getFeintChance());
    }

    private void press(
            EntityInstance entityInstance,
            EntityInstance foeEntityInstance,
            NpcCombatStruct npcCombatStruct,
            float gap,
            float reach) {

        EntityActionHandle entityActionHandle = entityInstance.getEntityActionHandle();
        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();

        if (npcCombatStruct.isFeintPlanned()) {

            float timeToImpact = entityActionHandle.getTimeToImpact();

            if (timeToImpact > CombatSetting.ATTACK_COMMIT_SECONDS
                    && timeToImpact <= EntitySetting.NPC_FEINT_LEAD_SECONDS) {
                entityInputHandle.setBlockAction(true);
                entityInputHandle.setGuardDirection(CombatDirection.NEUTRAL);
                npcCombatStruct.feint(EntitySetting.NPC_FEINT_FOLLOW_SECONDS);
            }

            return;
        }

        if (npcCombatStruct.getComboLeft() <= 0 || entityActionHandle.isWindingUp() || entityActionHandle.isQueued())
            return;

        if (entityActionHandle.getRecoveryProgress() < CombatSetting.ATTACK_CHAIN_FRACTION
                || gap > reach * EntitySetting.NPC_STRIKE_REACH_SHARE)
            return;

        entityInputHandle.setAttackAction(true);
        entityInputHandle.setAttackDirection(chooseSide(foeEntityInstance, entityActionHandle.getDirection()));
        npcCombatStruct.spendCombo();
    }

    private CombatDirection chooseSide(EntityInstance entityInstance, CombatDirection last) {

        EntityActionHandle entityActionHandle = entityInstance.getEntityActionHandle();
        CombatDirection covered = entityActionHandle.getAction() == EntityAction.BLOCK
                ? entityActionHandle.getDirection().mirror()
                : null;

        return drawSide(covered, last);
    }

    private CombatDirection drawSide(CombatDirection first, CombatDirection second) {

        int count = 0;

        for (CombatDirection side : CombatDirection.VALUES)
            if (side != first && side != second)
                sideScratch[count++] = side;

        return sideScratch[ThreadLocalRandom.current().nextInt(count)];
    }

    // Flight \\

    void flee(int resident, EntityInstance fromEntityInstance, float deltaTime) {

        NpcCombatStruct npcCombatStruct = npcTableStruct.getNpcCombatStruct(resident);

        npcCombatStruct.advance(deltaTime);

        if (!npcCombatStruct.isFleeing() || npcTableStruct.getPathStruct(resident).isStuck())
            beginFlight(resident, fromEntityInstance);

        Vector3 target = npcCombatStruct.getFleeTarget();
        boolean running = npcSteerBranch.steer(
                resident,
                npcCombatStruct.getFleeChunkCoordinate(),
                target.x,
                target.y,
                target.z,
                EntitySetting.NPC_ARRIVE_DISTANCE_BLOCKS,
                deltaTime);

        if (!running) {
            npcCombatStruct.endFlight();
            return;
        }

        npcTableStruct.getEntityInstance(resident).getEntityInputHandle().setSprint(true);
    }

    private void beginFlight(int resident, EntityInstance fromEntityInstance) {

        EntityInstance entityInstance = npcTableStruct.getEntityInstance(resident);
        Vector3 away = resolveAim(entityInstance, fromEntityInstance);
        double angle = Math.atan2(-away.z, -away.x) + Math.toRadians(drawBetween(
                -EntitySetting.NPC_FLEE_SPREAD_DEGREES,
                EntitySetting.NPC_FLEE_SPREAD_DEGREES));
        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();
        float distance = EntitySetting.NPC_FLEE_BLOCKS;

        npcTableStruct.getPathStruct(resident).clear();
        npcTableStruct.getNpcCombatStruct(resident).beginFlight(
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                position.x + size.x * EngineSetting.HALF + (float) Math.cos(angle) * distance,
                position.y,
                position.z + size.z * EngineSetting.HALF + (float) Math.sin(angle) * distance);
    }

    // Draws \\

    private float drawReaction(NpcTemperamentStruct npcTemperamentStruct) {
        return npcTemperamentStruct.getReactionSeconds() * drawBetween(
                EntitySetting.NPC_REACTION_JITTER_MIN,
                EntitySetting.NPC_REACTION_JITTER_MAX);
    }

    private float drawPause(NpcTemperamentStruct npcTemperamentStruct) {
        return drawBetween(EntitySetting.NPC_ATTACK_PAUSE_MIN_SECONDS, EntitySetting.NPC_ATTACK_PAUSE_MAX_SECONDS)
                / npcTemperamentStruct.getAggression();
    }

    private int drawCombo(NpcTemperamentStruct npcTemperamentStruct) {

        ThreadLocalRandom random = ThreadLocalRandom.current();
        int combo = 0;

        while (combo < EntitySetting.NPC_COMBO_MAX && random.nextFloat() < npcTemperamentStruct.getComboChance())
            combo++;

        return combo;
    }

    private float drawBetween(float min, float max) {
        return min + ThreadLocalRandom.current().nextFloat() * (max - min);
    }
}
