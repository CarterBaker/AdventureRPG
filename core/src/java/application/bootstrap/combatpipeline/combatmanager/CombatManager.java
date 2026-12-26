package application.bootstrap.combatpipeline.combatmanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.combatpipeline.CombatSetting;
import application.bootstrap.combatpipeline.combat.BlowOutcome;
import application.bootstrap.combatpipeline.combat.BlowStruct;
import application.bootstrap.combatpipeline.weapon.WeaponHandle;
import application.bootstrap.combatpipeline.weaponmanager.WeaponManager;
import application.bootstrap.entitypipeline.entity.CombatDirection;
import application.bootstrap.entitypipeline.entity.EntityAction;
import application.bootstrap.entitypipeline.entity.EntityActionHandle;
import application.bootstrap.entitypipeline.entity.EntityInputHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.placementmanager.PlacementManager;
import application.bootstrap.entitypipeline.remains.RemainsCastStruct;
import application.bootstrap.entitypipeline.remainsmanager.RemainsManager;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.physicspipeline.PhysicsSetting;
import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.physicspipeline.util.RayBoxUtility;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.worldpipeline.tree.TreeCastStruct;
import application.bootstrap.worldpipeline.treemanager.TreeManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CombatManager extends ManagerPackage {

    /*
     * Entity-agnostic combat. Every spawned entity is a combatant, and each frame CombatManager advances every
     * combatant's action — none while the game is paused — and resolves it the moment its effect lands: AttackBranch
     * lands a weapon's attack through StrikeBranch, and ThrowBranch lets one held item fly. Everything fights as a
     * weapon: a held item by the weapon it names, or the default item weapon when it names none, and empty hands by the
     * entity's own; a held weapon not made for the entity's rig falls back to the entity's own as well, and
     * resolveWeapon() is the one place that decides which. control() reads an entity's input each frame it is driven,
     * starting the attack its weapon makes from the side the input asks for and raising a guard toward the side it
     * holds it, which GuardBranch swings from side to side for as long as it stays up; a side the weapon lacks plays
     * the one it falls back to. A guard catches only a blow from the side it is held toward — the attack's mirror — and
     * turns the attacker back into recoil. Every attack is quickened by the entity's attack speed; any item can be
     * thrown from a raised aim. gesture() and control() are the only ways an action begins, and only while the hands
     * are free. Every blow, swung or thrown, is a BlowStruct its deliverer fills and lands through land() on whatever
     * it met first — an entity through DamageBranch, one of the dead through RemainsManager, a tree through
     * TreeManager, a block through PlacementManager — so mining and felling are blows like any other, telling only for
     * the right tool; damage() is the path for anything that hurts without a blow. resolveDriveSpeed() is the one rule
     * for how fast an arm drives a mass, the swing and the throw alike. findTarget() is the one place that decides
     * which entity a ray meets, and getAttackReach() the one measure of how far a blow reaches. The player passes mouse
     * input and an NPC the input its mind writes; the code path is the same.
     */

    // Internal
    private ClockManager clockManager;
    private WeaponManager weaponManager;
    private StatManager statManager;
    private PlacementManager placementManager;
    private TreeManager treeManager;
    private RemainsManager remainsManager;

    // Branches
    private AttackBranch attackBranch;
    private GuardBranch guardBranch;
    private ThrowBranch throwBranch;
    private DamageBranch damageBranch;

    // Combatants
    private ObjectArrayList<EntityInstance> combatants;

    // Weapons
    private short defaultItemWeaponID;

    // Targeting
    private float targetDistance;

    // Scratch
    private Vector3 still;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.still = new Vector3();

        // Branches
        create(StrikeBranch.class);
        this.attackBranch = create(AttackBranch.class);
        this.guardBranch = create(GuardBranch.class);
        this.throwBranch = create(ThrowBranch.class);
        this.damageBranch = create(DamageBranch.class);

        // Combatants
        this.combatants = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.clockManager = get(ClockManager.class);
        this.weaponManager = get(WeaponManager.class);
        this.statManager = get(StatManager.class);
        this.placementManager = get(PlacementManager.class);
        this.treeManager = get(TreeManager.class);
        this.remainsManager = get(RemainsManager.class);
    }

    @Override
    protected void awake() {
        this.defaultItemWeaponID = weaponManager.getWeaponIDFromWeaponName(CombatSetting.DEFAULT_ITEM_WEAPON);
    }

    // Management \\

    public void addCombatant(EntityInstance entityInstance) {
        if (!combatants.contains(entityInstance))
            combatants.add(entityInstance);
    }

    public void removeCombatant(EntityInstance entityInstance) {
        combatants.remove(entityInstance);
    }

    public boolean isCombatant(EntityInstance entityInstance) {
        return combatants.contains(entityInstance);
    }

    public ObjectArrayList<EntityInstance> getCombatants() {
        return combatants;
    }

    // Update \\

    @Override
    protected void update() {

        if (clockManager.isPaused())
            return;

        float deltaTime = internal.getDeltaTime();

        for (int i = 0; i < combatants.size(); i++) {

            EntityInstance entityInstance = combatants.get(i);
            EntityActionHandle entityActionHandle = entityInstance.getEntityActionHandle();
            EntityAction action = entityActionHandle.getAction();

            if (entityActionHandle.advance(deltaTime))
                resolve(entityInstance, action);
        }
    }

    private void resolve(EntityInstance entityInstance, EntityAction action) {
        switch (action) {
            case ATTACK -> attackBranch.strike(entityInstance);
            case THROW -> throwBranch.release(entityInstance);
            default -> {
            }
        }
    }

    // Actions \\

    public boolean gesture(EntityInstance entityInstance, EntityAction action) {

        float duration = switch (action) {
            case PLACE -> CombatSetting.PLACE_GESTURE_SECONDS;
            case PICK_UP -> CombatSetting.PICK_UP_GESTURE_SECONDS;
            default -> throwException("Action " + action + " is not a gesture.");
        };

        if (!isReady(entityInstance))
            return false;

        entityInstance.getEntityActionHandle().begin(action, duration, CombatSetting.GESTURE_IMPACT);

        return true;
    }

    private boolean isReady(EntityInstance entityInstance) {
        return !entityInstance.getEntityActionHandle().isActing();
    }

    // Control \\

    public void control(EntityInstance entityInstance) {

        EntityInputHandle entityInputHandle = entityInstance.getEntityInputHandle();
        EntityActionHandle entityActionHandle = entityInstance.getEntityActionHandle();

        switch (entityActionHandle.getAction()) {
            case NONE -> raiseStance(entityInstance, entityInputHandle, entityActionHandle);
            case AIM -> controlAim(entityInstance, entityInputHandle, entityActionHandle);
            case BLOCK -> guardBranch.control(entityInstance, entityInputHandle);
            case ATTACK -> attackBranch.control(entityInstance, entityInputHandle);
            case RECOIL, STAGGER -> attackBranch.queue(entityInstance, entityInputHandle);
            default -> {
            }
        }
    }

    private void raiseStance(
            EntityInstance entityInstance,
            EntityInputHandle entityInputHandle,
            EntityActionHandle entityActionHandle) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();

        if (entityInputHandle.isBlockAction())
            guardBranch.raise(entityInstance, entityInputHandle.getGuardDirection());
        else if (entityInputHandle.isAttackAction())
            attackBranch.attack(entityInstance, entityInputHandle.getAttackDirection());
        else if (entityActionHandle.isQueued())
            attackBranch.attack(entityInstance, entityActionHandle.getQueuedDirection());
        else if (entityInputHandle.isAimAction() && inventoryHandle.hasMainHand())
            entityActionHandle.hold(EntityAction.AIM, CombatSetting.AIM_RAISE_SECONDS);
    }

    private void controlAim(
            EntityInstance entityInstance,
            EntityInputHandle entityInputHandle,
            EntityActionHandle entityActionHandle) {

        if (!entityInputHandle.isSprint() || entityInputHandle.hasHorizontalInput()
                || !entityInstance.getInventoryHandle().hasMainHand()) {
            entityActionHandle.release();
            return;
        }

        if (entityInputHandle.isThrowAction())
            entityActionHandle.begin(EntityAction.THROW, CombatSetting.THROW_SECONDS, CombatSetting.THROW_RELEASE);
    }

    // Weapons \\

    short resolveWeapon(EntityInstance entityInstance) {
        return isWielding(entityInstance)
                ? resolveItemWeapon(entityInstance.getInventoryHandle().getMainHand())
                : entityInstance.getEntityData().getWeaponID();
    }

    ItemInstance resolveWielded(EntityInstance entityInstance) {
        return isWielding(entityInstance) ? entityInstance.getInventoryHandle().getMainHand() : null;
    }

    private boolean isWielding(EntityInstance entityInstance) {

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();

        return itemInstance != null && weaponManager.getWeaponHandleFromWeaponID(resolveItemWeapon(itemInstance))
                .hasRig(entityInstance.getRaceData().getRigHandle());
    }

    private short resolveItemWeapon(ItemInstance itemInstance) {

        short weaponID = itemInstance.getItemDefinitionHandle().getWeaponID();

        return weaponID != CombatSetting.WEAPON_NONE ? weaponID : defaultItemWeaponID;
    }

    float resolveBlowMass(EntityInstance entityInstance) {

        ItemInstance itemInstance = resolveWielded(entityInstance);

        return itemInstance != null
                ? itemInstance.getTotalWeight()
                : weaponManager.getWeaponHandleFromWeaponID(resolveWeapon(entityInstance)).getMass();
    }

    float resolveDriveSpeed(float mass, float impulse, float power) {
        return impulse * Math.max(0f, power) / (mass + CombatSetting.ARM_MASS);
    }

    ItemInstance resolveGuardItem(EntityInstance entityInstance) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();

        return inventoryHandle.hasOffHand() ? inventoryHandle.getOffHand() : inventoryHandle.getMainHand();
    }

    float resolveAttackSpeed(EntityInstance entityInstance) {
        return Math.max(EngineSetting.DIVISION_EPSILON, entityInstance.getStat(statManager.getAttackSpeedStatID()));
    }

    public float getAttackReach(EntityInstance entityInstance, CombatDirection side) {

        WeaponHandle weaponHandle = weaponManager.getWeaponHandleFromWeaponID(resolveWeapon(entityInstance));

        return resolvePlainReach(entityInstance)
                * weaponHandle.getAttack(weaponHandle.resolveAttackSide(side)).getReach();
    }

    float resolvePlainReach(EntityInstance entityInstance) {
        return entityInstance.getStatisticsHandle().getReach() * PhysicsSetting.REACH_SCALE;
    }

    // State \\

    public boolean isEngaged(EntityInstance entityInstance) {

        EntityActionHandle entityActionHandle = entityInstance.getEntityActionHandle();

        return entityActionHandle.isHolding() || switch (entityActionHandle.getAction()) {
            case ATTACK, RECOIL, STAGGER -> true;
            default -> false;
        };
    }

    public boolean isSlowed(EntityInstance entityInstance) {
        return switch (entityInstance.getEntityActionHandle().getAction()) {
            case BLOCK, RECOIL, STAGGER -> true;
            default -> false;
        };
    }

    public boolean isAttacking(EntityInstance entityInstance) {
        return entityInstance.getEntityActionHandle().getAction() == EntityAction.ATTACK;
    }

    public boolean isGuarding(EntityInstance entityInstance) {
        return entityInstance.getEntityActionHandle().getAction() == EntityAction.BLOCK;
    }

    // Targeting \\

    public EntityInstance findTarget(
            EntityInstance sourceEntityInstance,
            long chunkCoordinate,
            Vector3 origin,
            Vector3 direction,
            float maxDistance) {

        EntityInstance nearestEntityInstance = null;
        float nearestDistance = maxDistance;

        for (int i = 0; i < combatants.size(); i++) {

            EntityInstance combatantEntityInstance = combatants.get(i);

            if (combatantEntityInstance == sourceEntityInstance
                    || combatantEntityInstance.getWorldHandle() != sourceEntityInstance.getWorldHandle())
                continue;

            float distance = intersectEntity(combatantEntityInstance, chunkCoordinate, origin, direction);

            if (distance >= nearestDistance)
                continue;

            nearestEntityInstance = combatantEntityInstance;
            nearestDistance = distance;
        }

        targetDistance = nearestDistance;

        return nearestEntityInstance;
    }

    private float intersectEntity(
            EntityInstance entityInstance,
            long chunkCoordinate,
            Vector3 origin,
            Vector3 direction) {

        long delta = WorldWrapUtility.unwrapToGridCoordinate(
                entityInstance.getWorldHandle(),
                chunkCoordinate,
                entityInstance.getWorldPositionStruct().getChunkCoordinate());
        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        Vector3 size = entityInstance.getSize();

        float minX = Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + position.x;
        float minY = position.y;
        float minZ = Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + position.z;

        return RayBoxUtility.intersect(
                origin,
                direction,
                minX, minY, minZ,
                minX + size.x, minY + size.y, minZ + size.z);
    }

    public float getTargetDistance() {
        return targetDistance;
    }

    // Landing \\

    public void land(BlowStruct blowStruct, EntityInstance entityInstance) {
        damageBranch.apply(
                blowStruct.getSource(),
                entityInstance,
                blowStruct.getDamage(),
                blowStruct.getDamageTypeID(),
                blowStruct.getDirection(),
                blowStruct.getSide());
    }

    public void land(BlowStruct blowStruct, RemainsCastStruct remainsCastStruct) {
        remainsManager.strike(blowStruct, remainsCastStruct);
    }

    public BlowOutcome land(BlowStruct blowStruct, TreeCastStruct treeCastStruct) {
        return treeManager.strikeTree(blowStruct, treeCastStruct);
    }

    public BlowOutcome land(BlowStruct blowStruct, BlockCastStruct blockCastStruct) {
        return placementManager.strikeBlock(blowStruct, blockCastStruct);
    }

    // Damage \\

    public void damage(
            EntityInstance sourceEntityInstance,
            EntityInstance targetEntityInstance,
            float amount,
            short damageTypeID,
            Vector3 direction) {
        damageBranch.apply(sourceEntityInstance, targetEntityInstance, amount, damageTypeID, direction, null);
    }

    public void damageShare(EntityInstance entityInstance, float share, short damageTypeID) {
        damage(
                null,
                entityInstance,
                share * entityInstance.getStat(statManager.getHealthStatID()),
                damageTypeID,
                still);
    }
}
