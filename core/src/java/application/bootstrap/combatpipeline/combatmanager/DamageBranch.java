package application.bootstrap.combatpipeline.combatmanager;

import java.util.concurrent.ThreadLocalRandom;

import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.entitypipeline.entity.CombatDirection;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.npcmanager.NpcManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.damagetype.DamageTypeHandle;
import application.bootstrap.progressionpipeline.damagetypemanager.DamageTypeManager;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.util.PowerUtility;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;

class DamageBranch extends BranchPackage {

    /*
     * Applies a hit to an entity for CombatManager. A blow's amount is measured
     * at its source's level and its type decides how it lands. A raised guard
     * facing a blow whose type can be guarded catches part of it — its weapon's
     * share, more with whatever it is held up with, heavier or better-armored
     * things adding more — and softens the shove. A hit from no side in
     * particular, as a thrown item lands, meets any such guard; a blow from a
     * side meets only a guard held toward that side's mirror, and one caught
     * that way throws its attacker into recoil. A blow that gets past every
     * guard staggers a target still winding up its own attack, and a guard that
     * catches part of one trains and wears whatever it was held up with. The
     * amount then becomes a share of the target's health: raised by the growth
     * of every level the source stands above the target and lowered by every
     * level below, and, for a type armor meets, turned partly aside by the
     * target's armor — read against the source's level too, so a much lower foe
     * can barely break it. A source may land it critically. The share wears the
     * target's armor, alarms the NPCs about it through NpcManager and then
     * sours the target on its source, shoves it along the blow's horizontal
     * direction, less the more poise it has, and comes off its health through
     * ProgressionManager, bleeding when its type bleeds. An entity brought to
     * no health is defeated, which cuts its action short and earns its source
     * the kill: an NPC falls through NpcManager, its body lying where it fell
     * and the blow telling on it, and anything else is marked defeated for its
     * own context to settle.
     */

    // Internal
    private CombatManager combatManager;
    private AttackBranch attackBranch;
    private GuardBranch guardBranch;
    private NpcManager npcManager;
    private ProgressionManager progressionManager;
    private StatManager statManager;
    private DamageTypeManager damageTypeManager;
    private SoundCueManager soundCueManager;

    // Cues
    private int hitCueID;
    private int guardCueID;
    private int defeatCueID;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.combatManager = get(CombatManager.class);
        this.attackBranch = get(AttackBranch.class);
        this.guardBranch = get(GuardBranch.class);
        this.npcManager = get(NpcManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.statManager = get(StatManager.class);
        this.damageTypeManager = get(DamageTypeManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.hitCueID = soundCueManager.getCueIDFromCueName(CombatSetting.SOUND_CUE_HIT);
        this.guardCueID = soundCueManager.getCueIDFromCueName(CombatSetting.SOUND_CUE_GUARD);
        this.defeatCueID = soundCueManager.getCueIDFromCueName(CombatSetting.SOUND_CUE_DEFEAT);
    }

    // Damage \\

    void apply(
            EntityInstance sourceEntityInstance,
            EntityInstance targetEntityInstance,
            float amount,
            short damageTypeID,
            Vector3 direction,
            CombatDirection side) {

        DamageTypeHandle damageTypeHandle = damageTypeManager.getDamageTypeHandleFromDamageTypeID(damageTypeID);

        if (targetEntityInstance.getStatisticsHandle().isDefeated())
            return;

        boolean caught = damageTypeHandle.isGuardable()
                && isGuarding(targetEntityInstance, direction)
                && (side == null || guardBranch.catches(targetEntityInstance, side));

        if (caught && side != null)
            attackBranch.deflect(sourceEntityInstance);

        if (amount <= 0f)
            return;

        land(sourceEntityInstance, targetEntityInstance, amount, damageTypeHandle, direction, caught
                ? resolveGuard(targetEntityInstance) : 0f);
    }

    private void land(
            EntityInstance sourceEntityInstance,
            EntityInstance targetEntityInstance,
            float amount,
            DamageTypeHandle damageTypeHandle,
            Vector3 direction,
            float guarded) {

        int sourceLevel = sourceEntityInstance != null ? sourceEntityInstance.getLevel()
                : targetEntityInstance.getLevel();
        float passed = 1f - guarded;
        float share = amount * PowerUtility.toFactor(sourceLevel - targetEntityInstance.getLevel())
                / Math.max(EngineSetting.DIVISION_EPSILON, targetEntityInstance.getStat(statManager.getHealthStatID()))
                * passed;

        if (damageTypeHandle.isArmored()) {
            share *= resolveMitigation(targetEntityInstance, sourceLevel);
            progressionManager.wearArmor(targetEntityInstance, share * ProgressionSetting.ARMOR_WEAR_PER_WOUND);
        }

        if (sourceEntityInstance != null && isCritical(sourceEntityInstance))
            share *= CombatSetting.CRIT_DAMAGE_MULTIPLIER;

        knockBack(targetEntityInstance, direction, passed);
        soundCueManager.playCueAt(
                guarded > 0f ? guardCueID : hitCueID,
                Math.min(1f, CombatSetting.SOUND_HIT_VOLUME_MIN + share),
                targetEntityInstance.getWorldHandle(),
                targetEntityInstance.getWorldPositionStruct());

        if (guarded > 0f)
            practiceGuard(targetEntityInstance);
        else
            attackBranch.interrupt(targetEntityInstance);

        if (sourceEntityInstance != null) {
            npcManager.alarm(sourceEntityInstance, targetEntityInstance, share);
            progressionManager.shiftAffinity(targetEntityInstance, sourceEntityInstance, -share
                    * ProgressionSetting.AFFINITY_PER_WOUND);
        }

        if (progressionManager.wound(targetEntityInstance, share, damageTypeHandle.isBleeding()))
            defeat(sourceEntityInstance, targetEntityInstance, direction, share * damageTypeHandle.getSevering());
    }

    private float resolveMitigation(EntityInstance entityInstance, int sourceLevel) {

        float armor = Math.max(0f, entityInstance.getStat(statManager.getArmorStatID()))
                * PowerUtility.toFactor(entityInstance.getLevel() - sourceLevel);

        return CombatSetting.ARMOR_MITIGATION_SCALE / (CombatSetting.ARMOR_MITIGATION_SCALE + armor);
    }

    private boolean isCritical(EntityInstance entityInstance) {
        return ThreadLocalRandom.current().nextFloat() < entityInstance.getStat(statManager.getCritChanceStatID());
    }

    // Block \\

    private boolean isGuarding(EntityInstance entityInstance, Vector3 direction) {

        if (entityInstance.getEntityActionHandle().getAction() != EntityAction.BLOCK
                || !entityInstance.getEntityActionHandle().isRaised())
            return false;

        return isFacing(entityInstance, direction);
    }

    private float resolveGuard(EntityInstance entityInstance) {

        ItemInstance itemInstance = combatManager.resolveGuardItem(entityInstance);
        float guard = guardBranch.resolveCatch(entityInstance);

        if (itemInstance != null)
            guard += itemInstance.getTotalWeight() * CombatSetting.BLOCK_MITIGATION_PER_WEIGHT
                    + progressionManager.getItemStat(itemInstance, statManager.getArmorStatID(),
                    entityInstance.getLevel())
                            * CombatSetting.BLOCK_MITIGATION_PER_ARMOR;

        return Math.min(CombatSetting.BLOCK_MITIGATION_MAX, guard);
    }

    private void practiceGuard(EntityInstance entityInstance) {

        ItemInstance itemInstance = combatManager.resolveGuardItem(entityInstance);

        if (itemInstance == null) {
            progressionManager.practiceHeldSkill(entityInstance, ProgressionSetting.SKILL_PRACTICE_PER_GUARD);
            return;
        }

        progressionManager.practiceSkill(
                entityInstance, itemInstance.getItemDefinitionHandle().getSkillID(),
                ProgressionSetting.SKILL_PRACTICE_PER_GUARD);
        progressionManager.wearGear(entityInstance, itemInstance, ProgressionSetting.WEAPON_WEAR_PER_STRIKE);
    }

    private boolean isFacing(EntityInstance entityInstance, Vector3 direction) {

        Vector3 facing = entityInstance.getEntityInputHandle().getFacingDirection();
        float facingLength = (float) Math.sqrt(facing.x * facing.x + facing.z * facing.z);
        float blowLength = (float) Math.sqrt(direction.x * direction.x + direction.z * direction.z);

        if (facingLength <= 0f || blowLength <= 0f)
            return true;

        float alignment = -(facing.x * direction.x + facing.z * direction.z) / (facingLength * blowLength);

        return alignment >= CombatSetting.BLOCK_ARC_COSINE;
    }

    // Knock Back \\

    private void knockBack(EntityInstance entityInstance, Vector3 direction, float passed) {

        float length = (float) Math.sqrt(direction.x * direction.x + direction.z * direction.z);

        if (length <= 0f)
            return;

        Vector2 velocity = entityInstance.getEntityStateHandle().getHorizontalVelocity();
        float poise = Math.max(EngineSetting.DIVISION_EPSILON, entityInstance.getStat(statManager.getPoiseStatID()));
        float speed = CombatSetting.KNOCKBACK_SPEED * passed / (poise * length);

        velocity.x += direction.x * speed;
        velocity.y += direction.z * speed;
    }

    // Defeat \\

    private void defeat(
            EntityInstance sourceEntityInstance,
            EntityInstance targetEntityInstance,
            Vector3 direction,
            float severing) {

        targetEntityInstance.getEntityActionHandle().release();
        soundCueManager.playCueAt(defeatCueID, targetEntityInstance.getWorldHandle(),
                targetEntityInstance.getWorldPositionStruct());

        if (sourceEntityInstance != null)
            progressionManager.recordKill(sourceEntityInstance, targetEntityInstance);

        if (npcManager.defeat(targetEntityInstance, sourceEntityInstance, direction, severing))
            return;

        targetEntityInstance.getStatisticsHandle().setDefeated(true);
    }
}
