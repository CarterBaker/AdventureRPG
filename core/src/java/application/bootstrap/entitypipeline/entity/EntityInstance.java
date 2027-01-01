package application.bootstrap.entitypipeline.entity;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.entitypipeline.animationtree.AnimationParameter;
import application.bootstrap.entitypipeline.animationtree.AnimationStateHandle;
import application.bootstrap.entitypipeline.appearance.AppearanceHandle;
import application.bootstrap.entitypipeline.behavior.BehaviorHandle;
import application.bootstrap.entitypipeline.inventory.EquipmentAnchorStruct;
import application.bootstrap.entitypipeline.inventory.EquipmentBoxStruct;
import application.bootstrap.entitypipeline.inventory.InventoryHandle;
import application.bootstrap.entitypipeline.progression.CareerHandle;
import application.bootstrap.entitypipeline.progression.ConductHandle;
import application.bootstrap.entitypipeline.progression.DiscoveryHandle;
import application.bootstrap.entitypipeline.progression.DispositionHandle;
import application.bootstrap.entitypipeline.progression.LifeHandle;
import application.bootstrap.entitypipeline.progression.NourishmentHandle;
import application.bootstrap.entitypipeline.progression.ProficiencyHandle;
import application.bootstrap.entitypipeline.progression.ProgressionHandle;
import application.bootstrap.entitypipeline.race.RaceData;
import application.bootstrap.entitypipeline.race.RaceGenderStruct;
import application.bootstrap.entitypipeline.species.SpeciesHandle;
import application.bootstrap.entitypipeline.statistics.StatisticsHandle;
import application.bootstrap.progressionpipeline.progressionmanager.ProgressionManager;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import application.bootstrap.weatherpipeline.wind.WindHandle;
import application.bootstrap.weatherpipeline.windmanager.WindManager;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.extras.TransformUtility;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector3;

public class EntityInstance extends InstancePackage {

    /*
     * Runtime entity spawned by EntityManager, holding its template and all per-instance state. Its size is held to
     * whole sub-voxels, so every body measures in sixteenths of a block. setWeight() keeps weight and body build in
     * step, updateAnimation() is the one path that advances its animation tree, playing whatever action its hands are
     * in over its movement — a weapon's own clip where the action carries one — getStat() reads a stat's total,
     * resolved through ProgressionManager only once something it is built from has changed, getEyePosition() is the one
     * place its eye — where it aims from — is placed, and getModelPoint() sets a point of its body in the world just
     * where it is drawn; before each update its springs are told how it stands turned and sized and how far it
     * travelled, across chunks as well, so its hair keeps its momentum. Its level, attributes, trades, skills, conduct,
     * professions, nature and life live in their own handles, the same for a player as for any NPC, and it carries one
     * of the genders its race allows, wearing the model that gender requires and moving by its animation tree. Its race
     * is its template's until setRaceData() makes it another, as the creator does for a player choosing among the
     * playable races, and so is its species until setSpeciesHandle() gives it another's.
     */

    // Internal
    private ProgressionManager progressionManager;
    private WindManager windManager;
    private EntityData entityData;
    private WorldHandle worldHandle;
    private BehaviorHandle behaviorHandle;

    // State
    private EntityStateHandle entityStateHandle;
    private EntityActionHandle entityActionHandle;
    private StatisticsHandle statisticsHandle;
    private InventoryHandle inventoryHandle;

    // Progression
    private ProgressionHandle progressionHandle;
    private ProficiencyHandle proficiencyHandle;
    private ConductHandle conductHandle;
    private CareerHandle careerHandle;
    private DispositionHandle dispositionHandle;
    private DiscoveryHandle discoveryHandle;
    private LifeHandle lifeHandle;
    private NourishmentHandle nourishmentHandle;

    // Input
    private EntityInputHandle EntityInputHandle;

    // Animation
    private AnimationStateHandle animationStateHandle;

    // Appearance
    private AppearanceHandle appearanceHandle;

    // Physics
    private WorldPositionStruct worldPositionStruct;

    // Springs
    private long springChunkCoordinate;
    private Vector3 springPosition;
    private Matrix4 springFrame;
    private Vector3 springOrigin;
    private Vector3 springTurn;
    private Vector3 springScale;
    private Matrix4 springScratchA;
    private Matrix4 springScratchB;

    // Runtime
    private Vector3 size;
    private float weight;
    private RaceData raceData;
    private SpeciesHandle speciesHandle;
    private short genderID;
    private RaceGenderStruct raceGenderStruct;

    // Texture
    private int textureUser;
    private TextureTileSetStruct textureTileSetStruct;

    // Internal \\

    @Override
    protected void create() {

        // State
        this.entityStateHandle = create(EntityStateHandle.class);
        this.entityActionHandle = create(EntityActionHandle.class);
        this.statisticsHandle = create(StatisticsHandle.class);
        this.inventoryHandle = create(InventoryHandle.class);

        // Progression
        this.progressionHandle = create(ProgressionHandle.class);
        this.proficiencyHandle = create(ProficiencyHandle.class);
        this.conductHandle = create(ConductHandle.class);
        this.careerHandle = create(CareerHandle.class);
        this.dispositionHandle = create(DispositionHandle.class);
        this.discoveryHandle = create(DiscoveryHandle.class);
        this.lifeHandle = create(LifeHandle.class);
        this.nourishmentHandle = create(NourishmentHandle.class);

        // Input
        this.EntityInputHandle = create(EntityInputHandle.class);

        // Physics
        this.worldPositionStruct = new WorldPositionStruct();

        // Springs
        this.springPosition = new Vector3();
        this.springFrame = new Matrix4();
        this.springOrigin = new Vector3();
        this.springTurn = new Vector3();
        this.springScale = new Vector3();
        this.springScratchA = new Matrix4();
        this.springScratchB = new Matrix4();

        // Texture
        this.textureUser = EngineSetting.INDEX_NOT_FOUND;
        this.textureTileSetStruct = new TextureTileSetStruct();
    }

    @Override
    protected void get() {

        // Internal
        this.progressionManager = get(ProgressionManager.class);
        this.windManager = get(WindManager.class);
    }

    // Constructor \\

    public void constructor(
            EntityData entityData,
            WorldHandle worldHandle,
            BehaviorHandle behaviorHandle,
            Vector3 position,
            long chunkCoordinate,
            Vector3 size,
            float weight) {

        // Internal
        this.entityData = entityData;
        this.worldHandle = worldHandle;
        this.behaviorHandle = behaviorHandle;

        // Physics
        this.worldPositionStruct.setPosition(position);
        this.worldPositionStruct.setChunkCoordinate(chunkCoordinate);

        // Springs
        this.springChunkCoordinate = chunkCoordinate;
        this.springPosition.set(position);

        // Runtime
        this.size = size;
        this.weight = weight;

        snapSize();

        // Animation
        this.animationStateHandle = create(AnimationStateHandle.class);

        applyRace(entityData.getRaceData());
    }

    // Race \\

    public void setRaceData(RaceData raceData) {

        if (raceData == this.raceData)
            return;

        size.multiply(raceData.getModelHeight() / this.raceData.getModelHeight());
        applyRace(raceData);
    }

    private void applyRace(RaceData raceData) {

        this.raceData = raceData;
        this.speciesHandle = raceData.getSpeciesHandle();
        this.genderID = raceData.getDefaultGenderID();
        this.raceGenderStruct = raceData.getGender(genderID);

        // Animation
        animationStateHandle.constructor(
                raceGenderStruct.getAnimationTreeHandle(),
                entityStateHandle.getMovementState());

        // Equipment
        inventoryHandle.assignEquipmentBoxes(raceData.getEquipmentBoxes());

        // Appearance
        if (!raceData.hasAppearance()) {
            this.appearanceHandle = null;
            return;
        }

        if (appearanceHandle == null)
            this.appearanceHandle = create(AppearanceHandle.class);

        appearanceHandle.constructor(
                raceData.getAppearanceData(),
                animationStateHandle,
                entityData.getWeightRatio(weight),
                raceData.getEquipmentBoxes().length);
        appearanceHandle.setGender(genderID);
    }

    public RaceData getRaceData() {
        return raceData;
    }

    public SpeciesHandle getSpeciesHandle() {
        return speciesHandle;
    }

    public void setSpeciesHandle(SpeciesHandle speciesHandle) {
        this.speciesHandle = speciesHandle;
    }

    public float getRaceScale() {
        return raceData.getModelHeight() / entityData.getRaceData().getModelHeight();
    }

    // Animation \\

    public void updateAnimation(float deltaTime) {
        updateAnimation(
                entityActionHandle.getAction(),
                entityActionHandle.getClip(),
                entityActionHandle.getPhase(),
                entityActionHandle.getSequence(),
                deltaTime);
    }

    public void updateAnimation(
            EntityAction action,
            AnimationClipHandle animationClipHandle,
            float phase,
            int sequence,
            float deltaTime) {

        animationStateHandle.setParameter(AnimationParameter.SPEED, entityStateHandle.getHorizontalSpeed());
        animationStateHandle.setParameter(AnimationParameter.VERTICAL_SPEED, entityStateHandle.getVerticalSpeed());
        animationStateHandle.setParameter(AnimationParameter.TURN_RATE, entityStateHandle.getBodyYawRate());
        animationStateHandle.setParameter(AnimationParameter.LOOK_PITCH, entityStateHandle.getLookPitch());
        animationStateHandle.setParameter(AnimationParameter.LOOK_YAW, entityStateHandle.getLookYaw());
        closeHands(action, deltaTime);
        moveSprings();

        if (appearanceHandle != null) {
            appearanceHandle.wear(inventoryHandle);
            appearanceHandle.updateFace(deltaTime);
        }

        animationStateHandle.update(
                entityStateHandle.getMovementState(),
                action,
                animationClipHandle,
                phase,
                sequence,
                deltaTime);

        if (appearanceHandle != null)
            appearanceHandle.followPose(deltaTime);
    }

    private void closeHands(EntityAction action, float deltaTime) {

        boolean fighting = action == EntityAction.ATTACK || action == EntityAction.BLOCK
                || action == EntityAction.RECOIL || action == EntityAction.STAGGER;
        float empty = fighting ? EntitySetting.HAND_GRIP_FIST : EntitySetting.HAND_GRIP_OPEN;
        float step = EntitySetting.HAND_GRIP_PER_SECOND * deltaTime;
        EquipmentBoxStruct[] equipmentBoxes = inventoryHandle.getEquipmentBoxes();

        for (int i = 0; i < equipmentBoxes.length; i++) {

            EquipmentAnchorStruct[] anchors = equipmentBoxes[i].getAnchors();

            for (int j = 0; j < anchors.length; j++) {

                if (!anchors[j].hasGrip())
                    continue;

                float grip = inventoryHandle.isShown(equipmentBoxes[i]) ? EntitySetting.HAND_GRIP_HOLD : empty;

                animationStateHandle.approachParameter(anchors[j].getGripParameter(), grip, step);
            }
        }
    }

    private void moveSprings() {

        Vector3 position = worldPositionStruct.getPosition();
        long chunkCoordinate = worldPositionStruct.getChunkCoordinate();
        long delta = WorldWrapUtility.unwrapToGridCoordinate(worldHandle, springChunkCoordinate, chunkCoordinate);
        float scale = size.y / raceData.getModelHeight();

        springTurn.set(0f, entityStateHandle.getBodyYaw(), 0f);
        springScale.set(scale, scale, scale);
        TransformUtility.composeLocal(springOrigin, springTurn, springScale, springFrame, springScratchA,
                springScratchB);

        float travelX = Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE + position.x - springPosition.x;
        float travelY = position.y - springPosition.y;
        float travelZ = Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE + position.z - springPosition.z;

        animationStateHandle.setSpringFrame(springFrame, travelX, travelY, travelZ);

        if (appearanceHandle != null)
            appearanceHandle.setSpringFrame(springFrame, travelX, travelY, travelZ);

        this.springChunkCoordinate = chunkCoordinate;
        springPosition.set(position);
        blowSprings();
    }

    private void blowSprings() {

        WindHandle windHandle = windManager.getWindHandle();
        Vector3 direction = windHandle.getGlobalWindDirection();
        float time = windManager.getGustTime();
        float swell = EngineSetting.HALF + EngineSetting.HALF
                * (float) (Math.sin(time * EntitySetting.RIG_SPRING_GUST_SPEED)
                * Math.sin(time * EntitySetting.RIG_SPRING_GUST_SWELL + EntitySetting.RIG_SPRING_GUST_PHASE));
        float gust = EntitySetting.RIG_SPRING_GUST_FLOOR + (1f - EntitySetting.RIG_SPRING_GUST_FLOOR) * swell;
        float speed = windHandle.getGlobalWindSpeed() * EntitySetting.RIG_SPRING_WIND_SHARE * gust;

        animationStateHandle.setSpringWind(direction.x * speed, direction.y * speed, direction.z * speed);

        if (appearanceHandle != null)
            appearanceHandle.setSpringWind(direction.x * speed, direction.y * speed, direction.z * speed);
    }

    // Statistics \\

    public float getStat(short statID) {
        return progressionManager.resolveStats(this)[statID];
    }

    public int getLevel() {
        return progressionHandle.getLevel();
    }

    // Accessible \\

    public EntityData getEntityData() {
        return entityData;
    }

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public void setWorldHandle(WorldHandle worldHandle) {
        this.worldHandle = worldHandle;
    }

    public BehaviorHandle getBehaviorHandle() {
        return behaviorHandle;
    }

    public EntityStateHandle getEntityStateHandle() {
        return entityStateHandle;
    }

    public EntityActionHandle getEntityActionHandle() {
        return entityActionHandle;
    }

    public StatisticsHandle getStatisticsHandle() {
        return statisticsHandle;
    }

    public InventoryHandle getInventoryHandle() {
        return inventoryHandle;
    }

    public ProgressionHandle getProgressionHandle() {
        return progressionHandle;
    }

    public ProficiencyHandle getProficiencyHandle() {
        return proficiencyHandle;
    }

    public ConductHandle getConductHandle() {
        return conductHandle;
    }

    public CareerHandle getCareerHandle() {
        return careerHandle;
    }

    public DispositionHandle getDispositionHandle() {
        return dispositionHandle;
    }

    public DiscoveryHandle getDiscoveryHandle() {
        return discoveryHandle;
    }

    public LifeHandle getLifeHandle() {
        return lifeHandle;
    }

    public NourishmentHandle getNourishmentHandle() {
        return nourishmentHandle;
    }

    public EntityInputHandle getEntityInputHandle() {
        return EntityInputHandle;
    }

    public AnimationStateHandle getAnimationStateHandle() {
        return animationStateHandle;
    }

    public boolean hasAppearance() {
        return appearanceHandle != null;
    }

    public AppearanceHandle getAppearanceHandle() {
        return appearanceHandle;
    }

    public WorldPositionStruct getWorldPositionStruct() {
        return worldPositionStruct;
    }

    public int getTextureUser() {
        return textureUser;
    }

    public void setTextureUser(int textureUser) {
        this.textureUser = textureUser;
    }

    public TextureTileSetStruct getTextureTiles() {
        return textureTileSetStruct;
    }

    public void setLocation(Vector3 position, long chunkCoordinate) {

        worldPositionStruct.setPosition(position);
        worldPositionStruct.setChunkCoordinate(chunkCoordinate);
    }

    public Vector3 getSize() {
        return size;
    }

    public void setSize(Vector3 size) {

        this.size = size;

        snapSize();
    }

    private void snapSize() {
        size.set(snapLength(size.x), snapLength(size.y), snapLength(size.z));
    }

    private static float snapLength(float length) {
        return Math.max(1, Math.round(length * EngineSetting.SUB_VOXEL_RESOLUTION))
                / (float) EngineSetting.SUB_VOXEL_RESOLUTION;
    }

    public float getWeight() {
        return weight;
    }

    public void setWeight(float weight) {

        this.weight = weight;

        if (appearanceHandle != null)
            appearanceHandle.setWeightRatio(entityData.getWeightRatio(weight));
    }

    public short getGenderID() {
        return genderID;
    }

    public void setGenderID(short genderID) {

        if (!raceData.allowsGender(genderID))
            throwException("Race \"" + raceData.getRaceName() + "\" does not allow gender ID " + genderID + ".");

        RaceGenderStruct previousRaceGenderStruct = raceGenderStruct;

        this.genderID = genderID;
        this.raceGenderStruct = raceData.getGender(genderID);

        if (raceGenderStruct.getAnimationTreeHandle() != previousRaceGenderStruct.getAnimationTreeHandle())
            animationStateHandle.constructor(
                    raceGenderStruct.getAnimationTreeHandle(),
                    entityStateHandle.getMovementState());

        if (appearanceHandle != null)
            appearanceHandle.setGender(genderID);
    }

    public RaceGenderStruct getRaceGender() {
        return raceGenderStruct;
    }

    public float getEyeHeight() {
        return size.y * entityData.getEyeLevel();
    }

    public Vector3 getEyePosition(Vector3 out) {

        Vector3 position = worldPositionStruct.getPosition();

        return out.set(
                position.x + size.x * EngineSetting.HALF,
                position.y + entityStateHandle.getGroundOffset() + getEyeHeight(),
                position.z + size.z * EngineSetting.HALF);
    }

    public Vector3 getModelPoint(float modelX, float modelY, float modelZ, Vector3 out) {

        Vector3 position = worldPositionStruct.getPosition();
        float scale = size.y / raceData.getModelHeight();
        double yaw = Math.toRadians(entityStateHandle.getBodyYaw());
        float cos = (float) Math.cos(yaw);
        float sin = (float) Math.sin(yaw);

        return out.set(
                position.x + size.x * EngineSetting.HALF + (modelX * cos + modelZ * sin) * scale,
                position.y + entityStateHandle.getGroundOffset() + modelY * scale,
                position.z + size.z * EngineSetting.HALF + (modelZ * cos - modelX * sin) * scale);
    }
}
