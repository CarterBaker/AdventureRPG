package application.bootstrap.combatpipeline.combatmanager;

import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.combatpipeline.combat.BlowOutcome;
import application.bootstrap.combatpipeline.combat.BlowStruct;
import application.bootstrap.combatpipeline.weapon.AttackStruct;
import application.bootstrap.craftingpipeline.workshop.StationStruct;
import application.bootstrap.craftingpipeline.workshopmanager.WorkshopManager;
import application.bootstrap.entitypipeline.entity.CombatDirection;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.placementmanager.PlacementManager;
import application.bootstrap.entitypipeline.remains.RemainsCastStruct;
import application.bootstrap.entitypipeline.remainsmanager.RemainsManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.shipwrightpipeline.shipyardmanager.ShipyardManager;
import application.bootstrap.worldpipeline.tree.TreeCastStruct;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.vectors.Vector3;

class StrikeBranch extends BranchPackage {

    /*
     * Lands a weapon's attack for CombatManager at the moment it strikes — a sword, a pickaxe, a block or bare hands
     * alike. The blow drives the mass of what is wielded, or of the entity's own weapon, at the speed the entity's work
     * power drives it, so a heavier thing hits and works harder; it opens with the entity's own damage stat, gear and
     * skill included, and the attack scales it and names its type. It reaches from the entity's eye along where it
     * faces and lands through CombatManager.land() on whatever it meets first: the attack's blade sweeps an arc as it
     * comes in — across for a blow from either side or straight ahead, up and down for one from above or below — so it
     * meets any entity within the arc, while one of the dead, a tree or a block is struck straight ahead, the last two
     * giving only to the right tool. A blow that meets none of these and lands on a workshop station is a stroke of the
     * work there, which WorkshopManager does, and one of a hammer on a building yard a stroke of ShipyardManager's.
     * Landing on an entity practices the skill of whatever was swung and wears it, and a stroke that tells on a tree or
     * a block does the same for the tool.
     */

    // Internal
    private CombatManager combatManager;
    private PlacementManager placementManager;
    private TreeManager treeManager;
    private RemainsManager remainsManager;
    private ProgressionManager progressionManager;
    private StatManager statManager;
    private WorkshopManager workshopManager;
    private ShipyardManager shipyardManager;

    // Scratch
    private BlowStruct blowStruct;
    private Vector3 eyeScratch;
    private Vector3 direction;
    private Vector3 velocity;
    private Vector3 sweepAxis;
    private Vector3 sweepDirection;
    private TreeCastStruct treeCastStruct;
    private BlockCastStruct blockCastStruct;
    private RemainsCastStruct remainsCastStruct;
    private StationStruct stationStruct;

    // Sweep
    private float sweepDistance;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.blowStruct = new BlowStruct();
        this.eyeScratch = new Vector3();
        this.direction = new Vector3();
        this.velocity = new Vector3();
        this.sweepAxis = new Vector3();
        this.sweepDirection = new Vector3();
        this.treeCastStruct = new TreeCastStruct();
        this.blockCastStruct = new BlockCastStruct();
        this.remainsCastStruct = new RemainsCastStruct();
        this.stationStruct = new StationStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.combatManager = get(CombatManager.class);
        this.placementManager = get(PlacementManager.class);
        this.treeManager = get(TreeManager.class);
        this.remainsManager = get(RemainsManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.statManager = get(StatManager.class);
        this.workshopManager = get(WorkshopManager.class);
        this.shipyardManager = get(ShipyardManager.class);
    }

    // Strike \\

    void strike(EntityInstance entityInstance, AttackStruct attackStruct, CombatDirection side) {

        Vector3 eye = entityInstance.getEyePosition(eyeScratch);
        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();
        float reach = combatManager.resolvePlainReach(entityInstance) * attackStruct.getReach();

        direction.set(entityInstance.getEntityInputHandle().getFacingDirection()).normalize();
        fill(entityInstance, attackStruct, side);

        EntityInstance targetEntityInstance = sweep(entityInstance, chunkCoordinate, eye, reach, attackStruct.getArc(),
                side);
        float blockDistance = placementManager.castBlock(entityInstance, eye, direction, blockCastStruct)
                ? blockCastStruct.getDistance()
                : Float.MAX_VALUE;

        treeManager.castTree(entityInstance.getWorldHandle(), chunkCoordinate, eye, direction, reach, treeCastStruct);

        float treeDistance = treeCastStruct.isHit() ? treeCastStruct.getDistance() : Float.MAX_VALUE;

        if (targetEntityInstance != null && sweepDistance < Math.min(blockDistance, treeDistance)) {
            combatManager.land(blowStruct, targetEntityInstance);
            practice(entityInstance, ProgressionSetting.SKILL_PRACTICE_PER_STRIKE,
                    ProgressionSetting.WEAPON_WEAR_PER_STRIKE);
            return;
        }

        if (remainsManager.cast(
                entityInstance, eye, direction, Math.min(reach, Math.min(blockDistance, treeDistance)),
                remainsCastStruct)) {
            combatManager.land(blowStruct, remainsCastStruct);
            practice(entityInstance, 0f, ProgressionSetting.WEAPON_WEAR_PER_STRIKE);
            return;
        }

        if (placementManager.findTargetStation(entityInstance, eye, direction, stationStruct)) {
            workshopManager.strike(
                    entityInstance, stationStruct, entityInstance.getInventoryHandle().getMainHand());
            return;
        }

        if (shipyardManager.strike(
                entityInstance, eye, direction, entityInstance.getInventoryHandle().getMainHand()))
            return;

        BlowOutcome outcome = treeDistance < blockDistance
                ? combatManager.land(blowStruct, treeCastStruct)
                : combatManager.land(blowStruct, blockCastStruct);

        if (outcome != BlowOutcome.TURNED)
            practice(entityInstance, ProgressionSetting.SKILL_PRACTICE_PER_WORK, ProgressionSetting.TOOL_WEAR_PER_WORK);
    }

    private void fill(EntityInstance entityInstance, AttackStruct attackStruct, CombatDirection side) {

        float mass = combatManager.resolveBlowMass(entityInstance);
        float speed = combatManager.resolveDriveSpeed(
                mass,
                CombatSetting.SWING_IMPULSE,
                entityInstance.getStat(statManager.getWorkPowerStatID()));

        velocity.set(direction).multiply(speed);
        blowStruct.set(
                entityInstance,
                combatManager.resolveWielded(entityInstance),
                null,
                mass,
                velocity,
                entityInstance.getStat(statManager.getDamageStatID()),
                attackStruct.getDamage(),
                attackStruct.getDamageTypeID(),
                side);
    }

    // Sweep \\

    private EntityInstance sweep(
            EntityInstance entityInstance,
            long chunkCoordinate,
            Vector3 eye,
            float reach,
            float arc,
            CombatDirection side) {

        sweepDistance = reach;

        if (arc <= 0f)
            return sweepRay(entityInstance, chunkCoordinate, eye, direction, null);

        resolveSweepAxis(side);

        EntityInstance nearestEntityInstance = null;
        float step = (float) Math.toRadians(arc) / (CombatSetting.ATTACK_ARC_RAYS - 1);
        float start = -(float) Math.toRadians(arc) * EngineSetting.HALF;

        for (int i = 0; i < CombatSetting.ATTACK_ARC_RAYS; i++) {
            rotateAboutSweepAxis(start + step * i);
            nearestEntityInstance = sweepRay(entityInstance, chunkCoordinate, eye, sweepDirection,
                    nearestEntityInstance);
        }

        return nearestEntityInstance;
    }

    private EntityInstance sweepRay(
            EntityInstance entityInstance,
            long chunkCoordinate,
            Vector3 eye,
            Vector3 rayDirection,
            EntityInstance nearestEntityInstance) {

        EntityInstance targetEntityInstance = combatManager.findTarget(entityInstance, chunkCoordinate, eye,
                rayDirection, sweepDistance);

        if (targetEntityInstance == null)
            return nearestEntityInstance;

        sweepDistance = combatManager.getTargetDistance();

        return targetEntityInstance;
    }

    private void resolveSweepAxis(CombatDirection side) {

        if (side != CombatDirection.UP && side != CombatDirection.DOWN) {
            sweepAxis.set(0f, 1f, 0f);
            return;
        }

        float length = (float) Math.sqrt(direction.x * direction.x + direction.z * direction.z);

        if (length <= 0f) {
            sweepAxis.set(1f, 0f, 0f);
            return;
        }

        sweepAxis.set(direction.z / length, 0f, -direction.x / length);
    }

    private void rotateAboutSweepAxis(float radians) {

        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);
        float dot = sweepAxis.x * direction.x + sweepAxis.y * direction.y + sweepAxis.z * direction.z;
        float crossX = sweepAxis.y * direction.z - sweepAxis.z * direction.y;
        float crossY = sweepAxis.z * direction.x - sweepAxis.x * direction.z;
        float crossZ = sweepAxis.x * direction.y - sweepAxis.y * direction.x;
        float keep = dot * (1f - cos);

        sweepDirection.set(
                direction.x * cos + crossX * sin + sweepAxis.x * keep,
                direction.y * cos + crossY * sin + sweepAxis.y * keep,
                direction.z * cos + crossZ * sin + sweepAxis.z * keep);
    }

    // Practice \\

    private void practice(EntityInstance entityInstance, float practice, float wear) {

        ItemInstance itemInstance = blowStruct.getItem();

        progressionManager.practiceHeldSkill(entityInstance, practice);

        if (itemInstance != null)
            progressionManager.wearGear(entityInstance, itemInstance, wear);
    }
}
