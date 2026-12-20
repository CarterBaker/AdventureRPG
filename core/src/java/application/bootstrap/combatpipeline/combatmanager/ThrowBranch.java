package application.bootstrap.combatpipeline.combatmanager;

import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.combatpipeline.projectilemanager.ProjectileManager;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.EquipmentSlot;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.placementmanager.PlacementManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.quaternions.Quaternion;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;

class ThrowBranch extends BranchPackage {

    /*
     * Lets a held item fly for CombatManager at the moment a throw releases. A
     * stack throws one at a time, split off through the inventory. The throw
     * is an impulse: the item leaves at the speed CombatManager's one drive
     * rule gives the thrower's throw power over the item's mass plus the
     * arm's own — the same rule a swing is driven by — adds the thrower's
     * running speed, turns end over end about the throw's horizontal axis —
     * slower the heavier it is — and is handed to ProjectileManager just in
     * front of the eye, short of any block in the way.
     */

    // Internal
    private CombatManager combatManager;
    private PlacementManager placementManager;
    private ProjectileManager projectileManager;
    private StatManager statManager;
    private SoundCueManager soundCueManager;

    // Cues
    private int throwCueID;

    // Scratch
    private Vector3 eyeScratch;
    private Vector3 direction;
    private Vector3 velocity;
    private Vector3 spinAxis;
    private Quaternion orientation;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.eyeScratch = new Vector3();
        this.direction = new Vector3();
        this.velocity = new Vector3();
        this.spinAxis = new Vector3();
        this.orientation = new Quaternion();
    }

    @Override
    protected void get() {

        // Internal
        this.combatManager = get(CombatManager.class);
        this.placementManager = get(PlacementManager.class);
        this.projectileManager = get(ProjectileManager.class);
        this.statManager = get(StatManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void awake() {

        // Cues
        this.throwCueID = soundCueManager.getCueIDFromCueName(EngineSetting.SOUND_CUE_THROW);
    }

    // Release \\

    void release(EntityInstance entityInstance) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();

        if (!inventoryHandle.hasMainHand())
            return;

        ItemInstance itemInstance = inventoryHandle.takeOne(EquipmentSlot.MAIN_HAND);
        Vector3 eye = entityInstance.getEyePosition(eyeScratch);

        direction.set(entityInstance.getEntityInputHandle().getFacingDirection()).normalize();

        resolveVelocity(entityInstance, itemInstance);
        resolveSpinAxis();
        orientation.setFromAxisAngle(0f, 1f, 0f, (float) Math.atan2(direction.x, direction.z));

        float clearance = placementManager.findBlockDistance(entityInstance, eye, direction)
                - CombatSetting.THROW_RELEASE_MARGIN;
        float releaseDistance = Math.max(0f, Math.min(CombatSetting.THROW_RELEASE_DISTANCE, clearance));

        eye.add(direction.x * releaseDistance, direction.y * releaseDistance, direction.z * releaseDistance);

        projectileManager.launch(
                entityInstance,
                itemInstance,
                entityInstance.getWorldPositionStruct().getChunkCoordinate(),
                eye,
                velocity,
                spinAxis,
                CombatSetting.THROW_SPIN_RATE / (1f + itemInstance.getTotalWeight()),
                orientation);

        soundCueManager.playCueAt(throwCueID, entityInstance.getWorldHandle(), entityInstance.getWorldPositionStruct());
    }

    private void resolveVelocity(EntityInstance entityInstance, ItemInstance itemInstance) {

        float speed = combatManager.resolveDriveSpeed(
                itemInstance.getTotalWeight(),
                CombatSetting.THROW_IMPULSE,
                entityInstance.getStat(statManager.getThrowPowerStatID()));
        Vector2 run = entityInstance.getEntityStateHandle().getHorizontalVelocity();

        velocity.set(direction.x * speed + run.x, direction.y * speed, direction.z * speed + run.y);
    }

    private void resolveSpinAxis() {

        float length = (float) Math.sqrt(direction.x * direction.x + direction.z * direction.z);

        if (length <= 0f) {
            spinAxis.set(1f, 0f, 0f);
            return;
        }

        spinAxis.set(direction.z / length, 0f, -direction.x / length);
    }
}
