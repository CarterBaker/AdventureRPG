package application.bootstrap.combatpipeline.combatmanager;

import application.bootstrap.combatpipeline.weapon.WeaponHandle;
import application.bootstrap.combatpipeline.weaponmanager.WeaponManager;
import application.bootstrap.entitypipeline.entity.CombatDirection;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityActionHandle;
import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import engine.root.BranchPackage;

class GuardBranch extends BranchPackage {

    /*
     * Holds a weapon's guard for CombatManager. raise() lifts the guard
     * toward a side over the weapon's raise time; control() keeps it up for
     * as long as the entity holds it, swings it over the weapon's shift time
     * to whatever side the entity turns it toward, and lowers it once let
     * go. A guard is held with the weapon the entity fights with, toward the
     * side asked for or the one it falls back to when the weapon cannot
     * guard that side, playing the clip the weapon has for the entity's rig.
     * catches() is the one place that decides whether a guard meets a blow
     * from a side.
     */

    // Internal
    private WeaponManager weaponManager;
    private CombatManager combatManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.weaponManager = get(WeaponManager.class);
        this.combatManager = get(CombatManager.class);
    }

    // Guard \\

    void raise(EntityInstance entityInstance, CombatDirection direction) {

        short weaponID = combatManager.resolveWeapon(entityInstance);
        WeaponHandle weaponHandle = weaponManager.getWeaponHandleFromWeaponID(weaponID);
        CombatDirection side = weaponHandle.resolveGuardSide(direction);

        entityInstance.getEntityActionHandle().holdMove(
                EntityAction.BLOCK,
                side,
                weaponID,
                weaponHandle.getGuardClip(entityInstance.getRaceData().getRigHandle(), side),
                weaponHandle.getGuardRaise());
    }

    void control(EntityInstance entityInstance, EntityInputHandle entityInputHandle) {

        EntityActionHandle entityActionHandle = entityInstance.getEntityActionHandle();

        if (!entityInputHandle.isBlockAction()) {
            entityActionHandle.release();
            return;
        }

        WeaponHandle weaponHandle = weaponManager.getWeaponHandleFromWeaponID(entityActionHandle.getWeaponID());
        CombatDirection side = weaponHandle.resolveGuardSide(entityInputHandle.getGuardDirection());

        if (side == entityActionHandle.getDirection())
            return;

        entityActionHandle.shift(
                side,
                weaponHandle.getGuardClip(entityInstance.getRaceData().getRigHandle(), side),
                weaponHandle.getGuardShift());
    }

    // Catch \\

    boolean catches(EntityInstance entityInstance, CombatDirection side) {
        return entityInstance.getEntityActionHandle().getDirection() == side.mirror();
    }

    float resolveCatch(EntityInstance entityInstance) {
        return weaponManager.getWeaponHandleFromWeaponID(entityInstance.getEntityActionHandle().getWeaponID())
                .getGuardCatch();
    }
}
