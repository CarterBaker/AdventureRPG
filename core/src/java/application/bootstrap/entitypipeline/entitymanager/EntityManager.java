package application.bootstrap.entitypipeline.entitymanager;

import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.calendarpipeline.util.CelestialUtility;
import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.behavior.BehaviorHandle;
import application.bootstrap.entitypipeline.behaviormanager.BehaviorManager;
import application.bootstrap.entitypipeline.entity.EntityData;
import application.bootstrap.entitypipeline.entity.EntityHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.kingdompipeline.heraldry.ArmsStruct;
import application.bootstrap.lootpipeline.loottablemanager.LootTableManager;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector3;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class EntityManager extends ManagerPackage {

    /*
     * Owns the entity template palette and drives the entity bootstrap pipeline. Handles on-demand template loading and
     * provides the spawnEntity() factory for creating runtime EntityInstances from template handles, in a random chunk
     * of the world given or at a place given, each one entering combat and progression as it spawns, starting at the
     * first level, and despawnEntity(), its mirror, which takes the entity out of both and off every vehicle.
     * rerollEntity() rolls an existing instance again in place — a new random chunk where people could live and the sun
     * is up, size, weight, progression started over, nothing carried but its template's outfit, its template's race in
     * its default gender and appearance — for anything that holds the instance by reference and cannot swap in a new
     * one. dressEntity() puts on whatever its loot tables draw, in the arms it serves under where it is given any.
     * createPuppet() makes an entity that is only ever drawn — a recording's actor — and never enters combat or
     * progression, and createLikeness() one that looks just like another, as each piece of a body that has come apart
     * does. Owns EntityRenderSystem, the one way characters are drawn, so rendering itself never reaches into entities
     * or items.
     */

    // Internal
    private BehaviorManager behaviorManager;
    private CombatManager combatManager;
    private VehicleManager vehicleManager;
    private ProgressionManager progressionManager;
    private TextureManager textureManager;
    private LootTableManager lootTableManager;
    private StatManager statManager;
    private ClockManager clockManager;
    private BiomeManager biomeManager;

    // Palette
    private Object2IntOpenHashMap<String> templateName2TemplateID;
    private ObjectArrayList<EntityHandle> templateID2EntityHandle;

    // Scratch
    private ObjectArrayList<ItemInstance> itemScratch;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.templateName2TemplateID = RegistryUtility.createNameIndex();
        this.templateID2EntityHandle = RegistryUtility.createPalette();

        // Scratch
        this.itemScratch = new ObjectArrayList<>();

        create(EntityLoader.class);
        create(EntityRenderSystem.class);
    }

    @Override
    protected void get() {

        // Internal
        this.behaviorManager = get(BehaviorManager.class);
        this.combatManager = get(CombatManager.class);
        this.vehicleManager = get(VehicleManager.class);
        this.progressionManager = get(ProgressionManager.class);
        this.textureManager = get(TextureManager.class);
        this.lootTableManager = get(LootTableManager.class);
        this.statManager = get(StatManager.class);
        this.clockManager = get(ClockManager.class);
        this.biomeManager = get(BiomeManager.class);
    }

    // Management \\

    void addEntityTemplate(String templateName, EntityHandle entityHandle) {
        RegistryUtility.registerHandle(
                templateName2TemplateID, templateID2EntityHandle, templateName, entityHandle,
                EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    // Accessible \\

    public boolean hasTemplate(String templateName) {
        return RegistryUtility.getHandle(templateName2TemplateID, templateID2EntityHandle, templateName) != null;
    }

    public int getTemplateIDFromTemplateName(String templateName) {

        if (!hasTemplate(templateName))
            ((EntityLoader) internalLoader).request(templateName);

        return templateName2TemplateID.getInt(templateName);
    }

    public EntityHandle getEntityHandleFromTemplateID(int templateID) {

        EntityHandle entityHandle = RegistryUtility.getHandle(templateID2EntityHandle, templateID);

        if (entityHandle == null)
            throwException("Entity template ID not found: " + templateID);

        return entityHandle;
    }

    public EntityHandle getEntityHandleFromTemplateName(String templateName) {
        return getEntityHandleFromTemplateID(getTemplateIDFromTemplateName(templateName));
    }

    public String getTemplateName(EntityData entityData) {

        for (Object2IntMap.Entry<String> entry : templateName2TemplateID.object2IntEntrySet())
            if (templateID2EntityHandle.get(entry.getIntValue()).getEntityData() == entityData)
                return entry.getKey();

        return null;
    }

    public ObjectArrayList<String> getTemplateNamesForRig(RigHandle rigHandle) {

        ObjectArrayList<String> templateNames = new ObjectArrayList<>();

        for (String templateName : templateName2TemplateID.keySet()) {

            EntityData entityData = getEntityHandleFromTemplateName(templateName).getEntityData();

            if (entityData.getRaceData().getRigHandle() == rigHandle)
                templateNames.add(templateName);
        }

        templateNames.sort(String.CASE_INSENSITIVE_ORDER);

        return templateNames;
    }

    public ObjectArrayList<String> getTemplateNames() {

        ObjectArrayList<String> templateNames = new ObjectArrayList<>(templateName2TemplateID.keySet());

        templateNames.sort(String.CASE_INSENSITIVE_ORDER);

        return templateNames;
    }

    public EntityInstance spawnEntity(String templateName, WorldHandle worldHandle) {
        return spawnEntity(
                getEntityHandleFromTemplateName(templateName),
                worldHandle,
                WorldPositionUtility.getRandomChunk(worldHandle),
                new Vector3());
    }

    public EntityInstance spawnEntity(
            EntityHandle entityHandle,
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position) {

        EntityData entityData = entityHandle.getEntityData();
        BehaviorHandle behaviorHandle = behaviorManager.getBehaviorHandleFromBehaviorName(
                entityData.getBehaviorName());

        EntityInstance entityInstance = create(EntityInstance.class);

        entityInstance.constructor(
                entityData,
                worldHandle,
                behaviorHandle,
                position,
                chunkCoordinate,
                entityData.getRandomSize(),
                entityData.getRandomWeight());

        combatManager.addCombatant(entityInstance);
        progressionManager.addBeing(entityInstance);
        progressionManager.resetBeing(entityInstance, ProgressionSetting.IDENTITY_NONE);

        registerTextures(entityInstance);

        return entityInstance;
    }

    public void registerTextures(EntityInstance entityInstance) {

        long chunkCoordinate = entityInstance.getWorldPositionStruct().getChunkCoordinate();
        Vector3 position = entityInstance.getWorldPositionStruct().getPosition();
        float x = Coordinate2Long.unpackX(chunkCoordinate) * (float) EngineSetting.CHUNK_SIZE + position.x;
        float z = Coordinate2Long.unpackY(chunkCoordinate) * (float) EngineSetting.CHUNK_SIZE + position.z;

        entityInstance.setTextureUser(
                textureManager.registerTextureUser(entityInstance.getTextureTiles().getTileIDs(), x, z, x, z));
    }

    public void releaseTextures(EntityInstance entityInstance) {

        textureManager.removeTextureUser(entityInstance.getTextureUser());
        entityInstance.getTextureTiles().clear();
        entityInstance.setTextureUser(EngineSetting.INDEX_NOT_FOUND);
    }

    public EntityInstance createPuppet(
            EntityHandle entityHandle,
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position) {
        return createPuppet(entityHandle.getEntityData(), worldHandle, chunkCoordinate, position);
    }

    public EntityInstance createPuppet(
            EntityData entityData,
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position) {

        EntityInstance entityInstance = create(EntityInstance.class);

        entityInstance.constructor(
                entityData,
                worldHandle,
                behaviorManager.getBehaviorHandleFromBehaviorName(entityData.getBehaviorName()),
                position,
                chunkCoordinate,
                entityData.getRandomSize(),
                entityData.getRandomWeight());

        return entityInstance;
    }

    public EntityInstance createLikeness(EntityInstance sourceEntityInstance) {

        EntityInstance entityInstance = createPuppet(
                sourceEntityInstance.getEntityData(),
                sourceEntityInstance.getWorldHandle(),
                sourceEntityInstance.getWorldPositionStruct().getChunkCoordinate(),
                new Vector3(sourceEntityInstance.getWorldPositionStruct().getPosition()));

        entityInstance.setRaceData(sourceEntityInstance.getRaceData());
        entityInstance.setSize(new Vector3(sourceEntityInstance.getSize()));
        entityInstance.setWeight(sourceEntityInstance.getWeight());
        entityInstance.setGenderID(sourceEntityInstance.getGenderID());

        if (entityInstance.hasAppearance())
            entityInstance.getAppearanceHandle().copyLook(sourceEntityInstance.getAppearanceHandle());

        return entityInstance;
    }

    public void despawnEntity(EntityInstance entityInstance) {

        combatManager.removeCombatant(entityInstance);
        progressionManager.removeBeing(entityInstance);
        vehicleManager.releaseEntity(entityInstance);
        releaseTextures(entityInstance);
    }

    public void rerollEntity(EntityInstance entityInstance) {

        EntityData entityData = entityInstance.getEntityData();
        long randomChunk = resolveStartChunk(entityInstance.getWorldHandle());

        entityInstance.setLocation(new Vector3(), randomChunk);
        entityInstance.setRaceData(entityData.getRaceData());
        entityInstance.setSize(entityData.getRandomSize());
        entityInstance.setWeight(entityData.getRandomWeight());

        entityInstance.setGenderID(entityData.getRaceData().getDefaultGenderID());
        entityInstance.getInventoryHandle().clear();
        entityInstance.getEntityActionHandle().release();
        progressionManager.resetBeing(entityInstance, ProgressionSetting.IDENTITY_NONE);

        if (entityInstance.hasAppearance())
            entityInstance.getAppearanceHandle().resetToDefaults();

        dressEntity(entityInstance, entityData.getOutfitTableIDs(), randomChunk, null);
    }

    private long resolveStartChunk(WorldHandle worldHandle) {

        long chunkCoordinate = WorldPositionUtility.getRandomChunk(worldHandle);

        for (int i = 0; i < EntitySetting.NEW_CHARACTER_PLACE_TRIES && !isWelcoming(worldHandle, chunkCoordinate); i++)
            chunkCoordinate = WorldPositionUtility.getRandomChunk(worldHandle);

        return chunkCoordinate;
    }

    private boolean isWelcoming(WorldHandle worldHandle, long chunkCoordinate) {
        return isDaylit(worldHandle, chunkCoordinate)
                && biomeManager.getBiome(worldHandle, chunkCoordinate).getHabitability()
                >= EntitySetting.NEW_CHARACTER_HABITABILITY;
    }

    public boolean isDaylit(WorldHandle worldHandle, long chunkCoordinate) {
        return CelestialUtility.resolveSolarElevation(clockManager.computeVisualTimeOfDay(
                worldHandle, chunkCoordinate)) > EntitySetting.NEW_CHARACTER_SUN_ELEVATION;
    }

    public void dressEntity(EntityInstance entityInstance, short[] lootTableIDs, long seed, ArmsStruct armsStruct) {

        InventoryHandle inventoryHandle = entityInstance.getInventoryHandle();
        float luck = entityInstance.getStat(statManager.getLuckStatID());

        for (int i = 0; i < lootTableIDs.length; i++) {

            itemScratch.clear();
            lootTableManager.drawLoot(
                    lootTableIDs[i], seed ^ (EntitySetting.GEAR_SALT + i), entityInstance.getLevel(), luck,
                    itemScratch);

            for (int j = 0; j < itemScratch.size(); j++) {

                if (armsStruct != null)
                    itemScratch.get(j).showArms(armsStruct);

                inventoryHandle.wear(itemScratch.get(j));
            }
        }

        itemScratch.clear();
    }
}