package application.bootstrap.progressionpipeline.progressionmanager;

import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.ProgressionHandle;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.profession.ProfessionHandle;
import application.bootstrap.progressionpipeline.profession.RequirementGroupStruct;
import application.bootstrap.progressionpipeline.profession.RequirementStruct;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.worldpipeline.construct.ConstructHandle;
import application.bootstrap.worldpipeline.layout.LayoutHandle;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ProgressionManager extends ManagerPackage {

    /*
     * Runs the progression of every being — player and NPC alike, by the same code — and is the one door to it. Beings
     * enter and leave with the world through addBeing() and removeBeing(); resetBeing() starts one over at the first
     * level with its creation points to spend, and raiseBeing() grows one straight to a level in a profession, its
     * points spent by the profession's weights, as an NPC is made. Each frame every being regenerates and digests, any
     * whose profession requirements may have moved is checked once, and a few beings in turn have their trades and
     * skills settled against the clock, so decay costs the same however many beings there are. Stats, experience,
     * attributes, trades and skills, deeds and regard, professions, discoveries, vitality, nourishment and gear each
     * run in their own branch; this manager only routes to them. Time is game seconds from the world clock, which keeps
     * running while a player is away; nothing regenerates or settles while the game is paused.
     */

    // Internal
    private ClockManager clockManager;
    private ProfessionManager professionManager;

    // Branches
    private StatBranch statBranch;
    private ExperienceBranch experienceBranch;
    private AttributeBranch attributeBranch;
    private ProficiencyBranch proficiencyBranch;
    private ConductBranch conductBranch;
    private CareerBranch careerBranch;
    private DiscoveryBranch discoveryBranch;
    private VitalityBranch vitalityBranch;
    private NourishmentBranch nourishmentBranch;
    private GearBranch gearBranch;

    // Beings
    private ObjectArrayList<EntityInstance> beings;
    private int settleCursor;

    // Internal \\

    @Override
    protected void create() {

        // Branches
        this.statBranch = create(StatBranch.class);
        this.experienceBranch = create(ExperienceBranch.class);
        this.attributeBranch = create(AttributeBranch.class);
        this.proficiencyBranch = create(ProficiencyBranch.class);
        this.conductBranch = create(ConductBranch.class);
        this.careerBranch = create(CareerBranch.class);
        this.discoveryBranch = create(DiscoveryBranch.class);
        this.vitalityBranch = create(VitalityBranch.class);
        this.nourishmentBranch = create(NourishmentBranch.class);
        this.gearBranch = create(GearBranch.class);
        create(ProgressionSoundBranch.class);

        // Beings
        this.beings = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        // Internal
        this.clockManager = get(ClockManager.class);
        this.professionManager = get(ProfessionManager.class);
    }

    // Management \\

    public void addBeing(EntityInstance entityInstance) {
        if (!beings.contains(entityInstance))
            beings.add(entityInstance);
    }

    public void removeBeing(EntityInstance entityInstance) {
        beings.remove(entityInstance);
    }

    public void resetBeing(EntityInstance entityInstance, long identity) {

        double time = getTime();
        ProgressionHandle progressionHandle = entityInstance.getProgressionHandle();

        progressionHandle.reset();
        entityInstance.getProficiencyHandle().reset(time);
        entityInstance.getConductHandle().reset(identity, time);
        entityInstance.getCareerHandle().reset();
        entityInstance.getDispositionHandle().reset(time);
        entityInstance.getLifeHandle().reset();
        entityInstance.getNourishmentHandle().reset();
        discoveryBranch.clear(entityInstance);
        entityInstance.getStatisticsHandle().resetVitality();

        experienceBranch.setLevel(entityInstance, ProgressionSetting.LEVEL_START);
        progressionHandle.setUnspentPoints(ProgressionSetting.ATTRIBUTE_CREATION_POINTS);
    }

    public void identify(EntityInstance entityInstance, long identity) {
        entityInstance.getConductHandle().setIdentity(identity);
    }

    public void restoreLevel(EntityInstance entityInstance, int level, double progress, int unspentPoints) {
        experienceBranch.restore(entityInstance, level, progress, unspentPoints);
    }

    public void restoreAttribute(EntityInstance entityInstance, short attributeID, int value) {
        attributeBranch.restore(entityInstance, attributeID, value);
    }

    public void restoreTrade(
            EntityInstance entityInstance,
            short tradeID,
            float value,
            float peak,
            double lastUsedTime,
            double settledTime) {
        proficiencyBranch.restoreTrade(entityInstance, tradeID, value, peak, lastUsedTime, settledTime);
    }

    public void restoreSkill(
            EntityInstance entityInstance,
            short skillID,
            float value,
            float peak,
            double lastUsedTime,
            double settledTime) {
        proficiencyBranch.restoreSkill(entityInstance, skillID, value, peak, lastUsedTime, settledTime);
    }

    public void restoreMorality(EntityInstance entityInstance, float morality) {
        conductBranch.restoreMorality(entityInstance, morality, getTime());
    }

    public void restoreDeed(EntityInstance entityInstance, short deedID, int count) {
        conductBranch.restoreDeed(entityInstance, deedID, count);
    }

    public void restoreProfession(EntityInstance entityInstance, short professionID, boolean active) {
        careerBranch.restore(entityInstance, professionID, active);
    }

    public void raiseBeing(EntityInstance entityInstance, int level, short professionID) {

        ProgressionHandle progressionHandle = entityInstance.getProgressionHandle();
        ProfessionHandle professionHandle = professionManager.getProfessionHandleFromProfessionID(professionID);
        ValueMapStruct valueMapStruct = professionHandle.getStartingTrades();
        int raisedLevel = Math.max(ProgressionSetting.LEVEL_START, level);

        experienceBranch.setLevel(entityInstance, raisedLevel);
        progressionHandle.setUnspentPoints(ProgressionSetting.ATTRIBUTE_CREATION_POINTS
                + (raisedLevel - ProgressionSetting.LEVEL_START) * ProgressionSetting.ATTRIBUTE_POINTS_PER_LEVEL);
        attributeBranch.spendByWeights(entityInstance, professionHandle.getAttributeWeights());
        careerBranch.choose(entityInstance, professionID);

        for (int i = 0; i < valueMapStruct.size(); i++)
            proficiencyBranch.seedTrade(
                    entityInstance,
                    valueMapStruct.getID(i),
                    valueMapStruct.getValue(i) * (1f + raisedLevel * CraftingSetting.NPC_TRADE_GROWTH_PER_LEVEL));

        careerBranch.evaluate(entityInstance);
    }

    // Update \\

    @Override
    protected void update() {

        if (clockManager.isPaused())
            return;

        float deltaTime = internal.getDeltaTime();

        for (int i = 0; i < beings.size(); i++) {

            EntityInstance entityInstance = beings.get(i);

            vitalityBranch.regenerate(entityInstance, deltaTime);
            nourishmentBranch.digest(entityInstance, deltaTime);

            if (entityInstance.getCareerHandle().isPending())
                careerBranch.evaluate(entityInstance);
        }

        settleTurn();
    }

    private void settleTurn() {

        if (beings.isEmpty())
            return;

        double time = getTime();
        int count = Math.min(beings.size(), ProgressionSetting.PROFICIENCY_SETTLE_BEINGS_PER_FRAME);

        for (int i = 0; i < count; i++) {

            settleCursor = (settleCursor + 1) % beings.size();
            proficiencyBranch.settle(beings.get(settleCursor), time);
        }
    }

    // Stats \\

    public float[] resolveStats(EntityInstance entityInstance) {
        return statBranch.resolve(entityInstance);
    }

    public void previewStats(EntityInstance entityInstance, float[] totals) {
        statBranch.preview(entityInstance, totals);
    }

    // Experience \\

    public int getWindow(int level) {
        return experienceBranch.toWindow(level);
    }

    public int getRequiredLevel(int itemLevel) {
        return experienceBranch.toRequiredLevel(itemLevel);
    }

    public double getLevelExperience(int level) {
        return experienceBranch.toLevelExperience(level);
    }

    public double getExperienceIntoLevel(EntityInstance entityInstance) {

        ProgressionHandle progressionHandle = entityInstance.getProgressionHandle();

        return progressionHandle.getProgress() * experienceBranch.toLevelExperience(progressionHandle.getLevel());
    }

    public void recordKill(EntityInstance killerEntityInstance, EntityInstance victimEntityInstance) {
        conductBranch.recordKill(killerEntityInstance, victimEntityInstance);
    }

    public void perform(EntityInstance entityInstance, short deedID, float magnitude) {
        conductBranch.perform(entityInstance, deedID, magnitude, entityInstance.getLevel());
    }

    // Attributes \\

    public boolean stageAttribute(EntityInstance entityInstance, short attributeID, int points) {
        return attributeBranch.stage(entityInstance, attributeID, points, Integer.MAX_VALUE);
    }

    public boolean stageCreationAttribute(EntityInstance entityInstance, short attributeID, int points) {
        return attributeBranch.stage(entityInstance, attributeID, points, ProgressionSetting.ATTRIBUTE_CREATION_MAX);
    }

    public void clearStagedAttributes(EntityInstance entityInstance) {
        attributeBranch.clear(entityInstance);
    }

    public boolean confirmAttributes(EntityInstance entityInstance) {
        return attributeBranch.confirm(entityInstance);
    }

    // Proficiency \\

    public void practiceSkill(EntityInstance entityInstance, short skillID, float amount) {
        proficiencyBranch.practiceSkill(entityInstance, skillID, amount);
    }

    public void practiceTrade(EntityInstance entityInstance, short tradeID, float amount) {
        proficiencyBranch.learnTrade(entityInstance, tradeID, amount, true);
    }

    public void practiceHeldSkill(EntityInstance entityInstance, float amount) {
        proficiencyBranch.practiceSkill(entityInstance, proficiencyBranch.resolveHeldSkillID(entityInstance), amount);
    }

    public float getEffectiveSkill(EntityInstance entityInstance, short skillID) {
        return proficiencyBranch.resolveEffectiveSkill(entityInstance, skillID);
    }

    // Conduct \\

    public void shiftAffinity(EntityInstance entityInstance, EntityInstance otherEntityInstance, float amount) {
        conductBranch.shiftAffinity(entityInstance, otherEntityInstance, amount);
    }

    public void recallAffinity(EntityInstance entityInstance, long otherIdentity, float affinity) {
        entityInstance.getConductHandle().setAffinity(otherIdentity, affinity);
    }

    public float getOpinion(EntityInstance entityInstance, EntityInstance otherEntityInstance) {
        return conductBranch.resolveOpinion(entityInstance, otherEntityInstance);
    }

    public float getMoralityShade(EntityInstance entityInstance) {
        return conductBranch.resolveMoralityShade(entityInstance);
    }

    // Career \\

    public void chooseProfession(EntityInstance entityInstance, short professionID) {
        careerBranch.choose(entityInstance, professionID);
    }

    public boolean switchProfession(EntityInstance entityInstance, short professionID) {
        return careerBranch.switchTo(entityInstance, professionID);
    }

    public void grantProfession(EntityInstance entityInstance, short professionID) {
        careerBranch.grant(entityInstance, professionID);
    }

    public boolean isRequirementMet(
            EntityInstance entityInstance,
            short professionID,
            RequirementStruct requirementStruct) {
        return careerBranch.isMet(entityInstance, professionID, requirementStruct);
    }

    public float getRequirementValue(EntityInstance entityInstance, RequirementStruct requirementStruct) {
        return careerBranch.resolveRequirementValue(entityInstance, requirementStruct);
    }

    public boolean meetsRequirements(EntityInstance entityInstance, RequirementGroupStruct[] groups) {
        return careerBranch.meetsAny(entityInstance, groups);
    }

    public String describeRequirement(RequirementStruct requirementStruct) {
        return careerBranch.describeRequirement(requirementStruct);
    }

    public String describeRequirements(RequirementGroupStruct[] groups) {
        return careerBranch.describeRequirements(groups);
    }

    // Discovery \\

    public boolean discover(EntityInstance entityInstance, String name) {
        return discoveryBranch.discover(entityInstance, name);
    }

    public void discoverSite(
            EntityInstance entityInstance,
            LayoutHandle layoutHandle,
            ConstructHandle constructHandle) {
        discoveryBranch.discoverSite(entityInstance, layoutHandle, constructHandle);
    }

    public void clearDiscoveries(EntityInstance entityInstance) {
        discoveryBranch.clear(entityInstance);
    }

    public boolean hasDiscovered(EntityInstance entityInstance, String name) {
        return entityInstance.getDiscoveryHandle().hasDiscovered(name);
    }

    public int getDiscoveryCount(EntityInstance entityInstance, String path) {
        return discoveryBranch.countUnder(entityInstance, path);
    }

    public String describeDiscovery(String path) {
        return discoveryBranch.describe(path, CraftingSetting.DISCOVERY_DEFAULT_COUNT);
    }

    // Vitality \\

    public boolean wound(EntityInstance entityInstance, float share, boolean bleeding) {
        return vitalityBranch.wound(entityInstance, share, bleeding);
    }

    public void restore(EntityInstance entityInstance) {
        vitalityBranch.restore(entityInstance);
    }

    // Nourishment \\

    public boolean consume(EntityInstance entityInstance, ItemDefinitionHandle itemDefinitionHandle) {
        return nourishmentBranch.consume(entityInstance, itemDefinitionHandle, 0f);
    }

    public void restoreServing(EntityInstance entityInstance, ItemDefinitionHandle itemDefinitionHandle, float age) {
        nourishmentBranch.consume(entityInstance, itemDefinitionHandle, age);
    }

    // Gear \\

    public void forgeGear(ItemInstance itemInstance, int level, float luck, float bias, long seed) {
        gearBranch.forge(itemInstance, level, luck, bias, seed);
    }

    public float getItemStat(ItemInstance itemInstance, short statID, int level) {
        return gearBranch.resolveItemStat(itemInstance, statID, level);
    }

    public boolean canWield(EntityInstance entityInstance, ItemInstance itemInstance) {
        return gearBranch.canWield(entityInstance, itemInstance);
    }

    public void wearGear(EntityInstance entityInstance, ItemInstance itemInstance, float amount) {
        gearBranch.wear(entityInstance, itemInstance, amount);
    }

    public void wearArmor(EntityInstance entityInstance, float amount) {
        gearBranch.wearArmor(entityInstance, amount);
    }

    // Time \\

    public double getTime() {

        ClockHandle clockHandle = clockManager.getClockHandle();

        return clockHandle.getClockData() != null ? clockHandle.getGameSecondsElapsed() : 0.0;
    }
}
