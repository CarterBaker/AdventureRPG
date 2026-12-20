package application.bootstrap.combatpipeline.combatmanager;

import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.combatpipeline.weapon.AttackStruct;
import application.bootstrap.combatpipeline.weapon.WeaponHandle;
import application.bootstrap.combatpipeline.weaponmanager.WeaponManager;
import application.bootstrap.entitypipeline.entity.CombatDirection;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityActionHandle;
import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class AttackBranch extends BranchPackage {

    /*
     * Runs weapon attacks for CombatManager. attack() starts the attack the
     * entity's weapon makes when asked for a side — that side, or the one it
     * falls back to when the weapon lacks it — playing the clip the weapon
     * has for the entity's rig, its blow landing as its windup ends,
     * quickened by the entity's attack speed. While one plays, control() reads
     * the entity's input: raising the guard before the blow is committed
     * feints, dropping the attack for the guard, and an attack asked for
     * meanwhile waits in the queue until the recovery is far enough along to
     * cut in, so attacks flow one into the next without waiting each one out.
     * strike() lands the blow through StrikeBranch with the weapon the attack
     * began with. deflect() throws an attacker whose blow a guard turned aside
     * into recoil, and interrupt() staggers an attacker struck before its own
     * blow could land.
     */

    // Internal
    private WeaponManager weaponManager;
    private CombatManager combatManager;
    private StrikeBranch strikeBranch;
    private GuardBranch guardBranch;
    private SoundCueManager soundCueManager;

    // Cues
    private int swingCueID;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.weaponManager = get(WeaponManager.class);
        this.combatManager = get(CombatManager.class);
        this.strikeBranch = get(StrikeBranch.class);
        this.guardBranch = get(GuardBranch.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.swingCueID = soundCueManager.getCueIDFromCueName(EngineSetting.SOUND_CUE_SWING);
    }

    // Attack \\

    void attack(EntityInstance entityInstance, CombatDirection direction) {

        short weaponID = combatManager.resolveWeapon(entityInstance);
        WeaponHandle weaponHandle = weaponManager.getWeaponHandleFromWeaponID(weaponID);
        CombatDirection side = weaponHandle.resolveAttackSide(direction);
        AttackStruct attackStruct = weaponHandle.getAttack(side);
        RigHandle rigHandle = entityInstance.getRaceData().getRigHandle();

        entityInstance.getEntityActionHandle().beginMove(
                EntityAction.ATTACK,
                side,
                weaponID,
                weaponHandle.getAttackClip(rigHandle, side),
                attackStruct.getDuration() / combatManager.resolveAttackSpeed(entityInstance),
                attackStruct.getImpact(),
                weaponHandle.getAttackStrike(rigHandle, side));

        soundCueManager.playCueAt(swingCueID, entityInstance.getWorldHandle(), entityInstance.getWorldPositionStruct());
    }

    // Control \\

    void control(EntityInstance entityInstance, EntityInputHandle entityInputHandle) {

        EntityActionHandle entityActionHandle = entityInstance.getEntityActionHandle();

        if (entityInputHandle.isBlockAction() && isFeintable(entityActionHandle)) {
            entityActionHandle.release();
            guardBranch.raise(entityInstance, entityInputHandle.getGuardDirection());
            return;
        }

        queue(entityInstance, entityInputHandle);

        if (entityActionHandle.isQueued()
                && entityActionHandle.getRecoveryProgress() >= CombatSetting.ATTACK_CHAIN_FRACTION)
            attack(entityInstance, entityActionHandle.getQueuedDirection());
    }

    void queue(EntityInstance entityInstance, EntityInputHandle entityInputHandle) {
        if (entityInputHandle.isAttackAction())
            entityInstance.getEntityActionHandle().queue(entityInputHandle.getAttackDirection());
    }

    private boolean isFeintable(EntityActionHandle entityActionHandle) {
        return entityActionHandle.isWindingUp()
                && entityActionHandle.getTimeToImpact() > CombatSetting.ATTACK_COMMIT_SECONDS;
    }

    // Strike \\

    void strike(EntityInstance entityInstance) {

        EntityActionHandle entityActionHandle = entityInstance.getEntityActionHandle();
        CombatDirection side = entityActionHandle.getDirection();
        AttackStruct attackStruct =
                weaponManager.getWeaponHandleFromWeaponID(entityActionHandle.getWeaponID()).getAttack(side);

        strikeBranch.strike(entityInstance, attackStruct, side);
    }

    // Reaction \\

    void deflect(EntityInstance entityInstance) {
        entityInstance.getEntityActionHandle().begin(
                EntityAction.RECOIL,
                CombatSetting.RECOIL_SECONDS,
                CombatSetting.REACTION_IMPACT);
    }

    void interrupt(EntityInstance entityInstance) {

        EntityActionHandle entityActionHandle = entityInstance.getEntityActionHandle();

        if (entityActionHandle.getAction() != EntityAction.ATTACK || !entityActionHandle.isWindingUp())
            return;

        entityActionHandle.begin(EntityAction.STAGGER, CombatSetting.STAGGER_SECONDS, CombatSetting.REACTION_IMPACT);
    }
}
