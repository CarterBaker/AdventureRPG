package application.bootstrap.entitypipeline.statistics;

import application.bootstrap.entitypipeline.EntitySetting;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import engine.root.HandlePackage;

public class StatisticsHandle extends HandlePackage {

    /*
     * Per-entity runtime statistics. Holds movement speeds, jump height and reach; every stat's resolved total, indexed
     * by stat ID — a scaled stat relative to the entity's own level — with the revisions of everything it was resolved
     * from, so it is rebuilt only once one of them moves; and the entity's vitality: the share of its health it has
     * left, how freshly it bleeds, how long until it regenerates again, how far cold or heat has got into it, below
     * zero for cold and hurting from one either way, and whether it has been defeated. Health is kept as a share so a
     * change in its maximum neither heals nor wounds. Only ProgressionManager resolves the stats and CombatManager and
     * ProgressionManager move the vitality. Lives on EntityInstance.
     */

    // Internal
    private StatManager statManager;

    // Movement
    private float walkSpeed;
    private float movementSpeed;
    private float sprintSpeed;
    private float swimSpeed;

    // Physics
    private float jumpHeight;

    // Interaction
    private float reach;

    // Stats
    private float[] stats;
    private boolean resolved;
    private int inventoryRevision;
    private int progressionRevision;
    private int proficiencyRevision;
    private int careerRevision;
    private int nourishmentRevision;

    // Vitality
    private float health;
    private float bleed;
    private float thermalStress;
    private float regenerationDelay;
    private boolean defeated;

    // Internal \\

    @Override
    protected void create() {

        // Movement
        this.walkSpeed = EntitySetting.DEFAULT_WALK_SPEED;
        this.movementSpeed = EntitySetting.DEFAULT_MOVEMENT_SPEED;
        this.sprintSpeed = EntitySetting.DEFAULT_SPRINT_SPEED;
        this.swimSpeed = EntitySetting.DEFAULT_SWIM_SPEED;

        // Physics
        this.jumpHeight = EntitySetting.DEFAULT_JUMP_HEIGHT;

        // Interaction
        this.reach = EntitySetting.DEFAULT_REACH;

        resetVitality();
    }

    @Override
    protected void get() {

        // Internal
        this.statManager = get(StatManager.class);
    }

    @Override
    protected void awake() {

        // Stats
        this.stats = new float[statManager.getStatIDCount()];
    }

    // Stats \\

    public boolean isResolved(
            int inventoryRevision,
            int progressionRevision,
            int proficiencyRevision,
            int careerRevision,
            int nourishmentRevision) {
        return resolved
                && this.inventoryRevision == inventoryRevision
                && this.progressionRevision == progressionRevision
                && this.proficiencyRevision == proficiencyRevision
                && this.careerRevision == careerRevision
                && this.nourishmentRevision == nourishmentRevision;
    }

    public void markResolved(
            int inventoryRevision,
            int progressionRevision,
            int proficiencyRevision,
            int careerRevision,
            int nourishmentRevision) {

        this.resolved = true;
        this.inventoryRevision = inventoryRevision;
        this.progressionRevision = progressionRevision;
        this.proficiencyRevision = proficiencyRevision;
        this.careerRevision = careerRevision;
        this.nourishmentRevision = nourishmentRevision;
    }

    public float[] getStats() {
        return stats;
    }

    // Vitality \\

    public void resetVitality() {

        this.health = ProgressionSetting.VITALITY_FULL;
        this.bleed = 0f;
        this.thermalStress = 0f;
        this.regenerationDelay = 0f;
        this.defeated = false;
    }

    public float getHealth() {
        return health;
    }

    public void setHealth(float health) {
        this.health = health;
    }

    public float getBleed() {
        return bleed;
    }

    public void setBleed(float bleed) {
        this.bleed = bleed;
    }

    public float getThermalStress() {
        return thermalStress;
    }

    public void setThermalStress(float thermalStress) {
        this.thermalStress = thermalStress;
    }

    public float getRegenerationDelay() {
        return regenerationDelay;
    }

    public void setRegenerationDelay(float regenerationDelay) {
        this.regenerationDelay = regenerationDelay;
    }

    public boolean isDefeated() {
        return defeated;
    }

    public void setDefeated(boolean defeated) {
        this.defeated = defeated;
    }

    // Accessible \\

    public float getWalkSpeed() {
        return walkSpeed;
    }

    public float getMovementSpeed() {
        return movementSpeed;
    }

    public float getSprintSpeed() {
        return sprintSpeed;
    }

    public float getJumpHeight() {
        return jumpHeight;
    }

    public float getSwimSpeed() {
        return swimSpeed;
    }

    public float getReach() {
        return reach;
    }
}
