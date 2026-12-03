package application.bootstrap.entitypipeline.entitymanager;

import application.bootstrap.combatpipeline.combatmanager.CombatManager;
import application.bootstrap.entitypipeline.behavior.BehaviorHandle;
import application.bootstrap.entitypipeline.behaviormanager.BehaviorManager;
import application.bootstrap.entitypipeline.entity.EntityData;
import application.bootstrap.entitypipeline.entity.EntityHandle;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.geometrypipeline.rig.RigHandle;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.bootstrap.vehiclepipeline.vehiclemanager.VehicleManager;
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
     * Owns the entity template palette and drives the entity bootstrap
     * pipeline. Handles on-demand template loading and provides the
     * spawnEntity() factory for creating runtime EntityInstances from
     * template handles, in a random chunk of the world given or at a place
     * given, each one entering combat and progression as it spawns, starting
     * at the first level, and despawnEntity(), its mirror, which takes the
     * entity out of both and off every vehicle. rerollEntity() rolls an
     * existing instance again in place — a new random chunk, size, weight,
     * progression started over, an empty inventory, and its template's race
     * in its default gender and appearance — for anything that holds the
     * instance by reference and cannot swap in a new one. createPuppet() makes an entity
     * that is only ever drawn — a recording's actor — and never enters combat
     * or progression. Owns EntityRenderSystem, the one way characters are
     * drawn, so rendering itself never reaches into entities or items.
     */

    // Internal
    private BehaviorManager behaviorManager;
    private CombatManager combatManager;
    private VehicleManager vehicleManager;
    private ProgressionManager progressionManager;
    private TextureManager textureManager;

    // Palette
    private Object2IntOpenHashMap<String> templateName2TemplateID;
    private ObjectArrayList<EntityHandle> templateID2EntityHandle;

    // Base \\

    @Override
    protected void create() {

        // Palette
        this.templateName2TemplateID = RegistryUtility.createNameIndex();
        this.templateID2EntityHandle = RegistryUtility.createPalette();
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

        EntityHandle handle = RegistryUtility.getHandle(templateID2EntityHandle, templateID);

        if (handle == null)
            throwException("Entity template ID not found: " + templateID);

        return handle;
    }

    public EntityHandle getEntityHandleFromTemplateName(String templateName) {
        return getEntityHandleFromTemplateID(getTemplateIDFromTemplateName(templateName));
    }

    // The name the template was registered under, null for one built only as a preview
    public String getTemplateName(EntityData entityData) {

        for (Object2IntMap.Entry<String> entry : templateName2TemplateID.object2IntEntrySet())
            if (templateID2EntityHandle.get(entry.getIntValue()).getEntityData() == entityData)
                return entry.getKey();

        return null;
    }

    // Every registered template whose race is posed on a rig, by name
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

    // Every registered template, by name
    public ObjectArrayList<String> getTemplateNames() {

        ObjectArrayList<String> templateNames = new ObjectArrayList<>(templateName2TemplateID.keySet());

        templateNames.sort(String.CASE_INSENSITIVE_ORDER);
        return templateNames;
    }

    // An entity standing in a random chunk of the world given
    public EntityInstance spawnEntity(String templateName, WorldHandle worldHandle) {
        return spawnEntity(
                getEntityHandleFromTemplateName(templateName),
                worldHandle,
                WorldPositionUtility.getRandomChunk(worldHandle),
                new Vector3());
    }

    // The one way an entity enters the world — standing at a chunk-local position in the chunk given
    public EntityInstance spawnEntity(
            EntityHandle entityHandle,
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position) {

        EntityData entityData = entityHandle.getEntityData();
        BehaviorHandle behavior = behaviorManager.getBehaviorHandleFromBehaviorName(
                entityData.getBehaviorName());

        EntityInstance entityInstance = create(EntityInstance.class);
        entityInstance.constructor(
                entityData,
                worldHandle,
                behavior,
                position,
                chunkCoordinate,
                entityData.getRandomSize(),
                entityData.getRandomWeight());

        combatManager.addCombatant(entityInstance);
        progressionManager.addBeing(entityInstance);
        progressionManager.resetBeing(entityInstance, EngineSetting.IDENTITY_NONE);

        float x = Coordinate2Long.unpackX(chunkCoordinate) * (float) EngineSetting.CHUNK_SIZE + position.x;
        float z = Coordinate2Long.unpackY(chunkCoordinate) * (float) EngineSetting.CHUNK_SIZE + position.z;
        entityInstance.setTextureUser(
                textureManager.registerTextureUser(entityInstance.getTextureTiles().getTileIDs(), x, z, x, z));

        return entityInstance;
    }

    // An entity standing at a chunk-local position to be drawn only — it never fights, levels or acts on the world
    public EntityInstance createPuppet(
            EntityHandle entityHandle,
            WorldHandle worldHandle,
            long chunkCoordinate,
            Vector3 position) {

        EntityData entityData = entityHandle.getEntityData();
        EntityInstance puppet = create(EntityInstance.class);

        puppet.constructor(
                entityData,
                worldHandle,
                behaviorManager.getBehaviorHandleFromBehaviorName(entityData.getBehaviorName()),
                position,
                chunkCoordinate,
                entityData.getRandomSize(),
                entityData.getRandomWeight());

        return puppet;
    }

    public void despawnEntity(EntityInstance entityInstance) {
        combatManager.removeCombatant(entityInstance);
        progressionManager.removeBeing(entityInstance);
        vehicleManager.releaseEntity(entityInstance);
        textureManager.removeTextureUser(entityInstance.getTextureUser());
        entityInstance.setTextureUser(EngineSetting.INDEX_NOT_FOUND);
    }

    public void rerollEntity(EntityInstance entityInstance) {

        EntityData entityData = entityInstance.getEntityData();
        long randomChunk = WorldPositionUtility.getRandomChunk(entityInstance.getWorldHandle());

        entityInstance.setLocation(new Vector3(), randomChunk);
        entityInstance.setRaceData(entityData.getRaceData());
        entityInstance.setSize(entityData.getRandomSize());
        entityInstance.setWeight(entityData.getRandomWeight());

        entityInstance.setGenderID(entityData.getRaceData().getDefaultGenderID());
        entityInstance.getInventoryHandle().clear();
        entityInstance.getEntityActionHandle().release();
        progressionManager.resetBeing(entityInstance, EngineSetting.IDENTITY_NONE);

        if (entityInstance.hasAppearance())
            entityInstance.getAppearanceHandle().resetToDefaults();
    }
}