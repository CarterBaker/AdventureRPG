package application.bootstrap.progressionpipeline.progressionmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.CareerHandle;
import application.bootstrap.entitypipeline.progression.ProficiencyHandle;
import application.bootstrap.entitypipeline.progression.ProgressionHandle;
import application.bootstrap.entitypipeline.statistics.StatisticsHandle;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.progressionpipeline.stat.StatHandle;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.progressionpipeline.util.ProficiencyUtility;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class StatBranch extends BranchPackage {

    /*
     * Resolves every stat of a being for ProgressionManager, the one place a total is built. A stat starts from its
     * base plus everything the being's wielded gear, read at the being's level, and what it ate and drank lend it; each
     * attribute point above the starting value then adds its fraction of that, and every bonus — each whole step of
     * every trade, the active profession, and each whole step of the effective skill of whatever either hand wields,
     * bare hands counting as the unarmed skill — adds its fraction on top. The total is held between the stat's min and
     * max. resolve() keeps the totals on the being and rebuilds them only once its inventory, level or attributes,
     * trade or skill steps, profession or food have moved since; preview() builds them as they would stand with the
     * staged attribute points confirmed, for the character page to show before they are spent.
     */

    // Internal
    private StatManager statManager;
    private TradeManager tradeManager;
    private SkillManager skillManager;
    private ProfessionManager professionManager;
    private GearBranch gearBranch;
    private ProficiencyBranch proficiencyBranch;
    private NourishmentBranch nourishmentBranch;

    // Scratch
    private float[] gearScratch;
    private float[] bonusScratch;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.statManager = get(StatManager.class);
        this.tradeManager = get(TradeManager.class);
        this.skillManager = get(SkillManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.gearBranch = get(GearBranch.class);
        this.proficiencyBranch = get(ProficiencyBranch.class);
        this.nourishmentBranch = get(NourishmentBranch.class);
    }

    @Override
    protected void awake() {

        // Scratch
        this.gearScratch = new float[statManager.getStatIDCount()];
        this.bonusScratch = new float[statManager.getStatIDCount()];
    }

    // Resolve \\

    float[] resolve(EntityInstance entityInstance) {

        StatisticsHandle statisticsHandle = entityInstance.getStatisticsHandle();
        int inventoryRevision = entityInstance.getInventoryHandle().getRevision();
        int progressionRevision = entityInstance.getProgressionHandle().getRevision();
        int proficiencyRevision = entityInstance.getProficiencyHandle().getRevision();
        int careerRevision = entityInstance.getCareerHandle().getRevision();
        int nourishmentRevision = entityInstance.getNourishmentHandle().getRevision();

        if (statisticsHandle.isResolved(inventoryRevision, progressionRevision, proficiencyRevision, careerRevision,
                nourishmentRevision))
            return statisticsHandle.getStats();

        statisticsHandle.markResolved(inventoryRevision, progressionRevision, proficiencyRevision, careerRevision,
                nourishmentRevision);
        build(entityInstance, statisticsHandle.getStats(), false);

        return statisticsHandle.getStats();
    }

    void preview(EntityInstance entityInstance, float[] totals) {
        build(entityInstance, totals, true);
    }

    // Totals \\

    private void build(EntityInstance entityInstance, float[] totals, boolean staged) {

        for (int statID = 0; statID < gearScratch.length; statID++) {
            gearScratch[statID] = 0f;
            bonusScratch[statID] = 0f;
        }

        gearBranch.accumulate(entityInstance, gearScratch);
        nourishmentBranch.accumulate(entityInstance, gearScratch);
        accumulateTrades(entityInstance.getProficiencyHandle());
        accumulateProfession(entityInstance.getCareerHandle());
        accumulateHeldSkills(entityInstance);

        ProgressionHandle progressionHandle = entityInstance.getProgressionHandle();

        for (short statID = EngineSetting.REGISTRY_RESERVED_ID + 1; statID < gearScratch.length; statID++) {

            StatHandle statHandle = statManager.getStatHandleFromStatID(statID);
            float total = (statHandle.getBase() + gearScratch[statID])
                    * resolveAttributeFactor(statHandle, progressionHandle, staged)
                    * (1f + bonusScratch[statID]);

            totals[statID] = Math.max(statHandle.getMin(), Math.min(statHandle.getMax(), total));
        }
    }

    private float resolveAttributeFactor(StatHandle statHandle, ProgressionHandle progressionHandle, boolean staged) {

        ValueMapStruct valueMapStruct = statHandle.getAttributeFeeds();
        float factor = 1f;

        for (int i = 0; i < valueMapStruct.size(); i++) {

            short attributeID = valueMapStruct.getID(i);
            int value = progressionHandle.getAttribute(attributeID)
                    + (staged ? progressionHandle.getStaged(attributeID) : 0);

            factor += valueMapStruct.getValue(i) * (value - ProgressionSetting.ATTRIBUTE_START);
        }

        return factor;
    }

    private void accumulateTrades(ProficiencyHandle proficiencyHandle) {
        for (short tradeID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                tradeID < proficiencyHandle.getTradeCount();
                tradeID++) {

            int step = ProficiencyUtility.step(proficiencyHandle.getTrade(tradeID).getValue());

            if (step != 0)
                accumulateBonuses(tradeManager.getTradeHandleFromTradeID(tradeID).getStatBonuses(), step);
        }
    }

    private void accumulateProfession(CareerHandle careerHandle) {

        if (!careerHandle.hasActiveProfession())
            return;

        accumulateBonuses(
                professionManager.getProfessionHandleFromProfessionID(careerHandle.getActiveProfessionID())
                        .getStatBonuses(),
                1f);
    }

    private void accumulateHeldSkills(EntityInstance entityInstance) {

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getOffHand();
        short mainSkillID = proficiencyBranch.resolveHeldSkillID(entityInstance);

        accumulateSkill(entityInstance, entityInstance.getInventoryHandle().getMainHand(), mainSkillID);

        if (itemInstance != null && itemInstance.getItemDefinitionHandle().getSkillID() != mainSkillID)
            accumulateSkill(entityInstance, itemInstance, itemInstance.getItemDefinitionHandle().getSkillID());
    }

    private void accumulateSkill(EntityInstance entityInstance, ItemInstance itemInstance, short skillID) {

        if (skillID == ProgressionSetting.SKILL_NONE || itemInstance != null
                && !gearBranch.canWield(entityInstance, itemInstance))
            return;

        int step = ProficiencyUtility.step(proficiencyBranch.resolveEffectiveSkill(entityInstance, skillID));

        if (step != 0)
            accumulateBonuses(skillManager.getSkillHandleFromSkillID(skillID).getStatBonuses(), step);
    }

    private void accumulateBonuses(ValueMapStruct valueMapStruct, float scale) {
        for (int i = 0; i < valueMapStruct.size(); i++)
            bonusScratch[valueMapStruct.getID(i)] += valueMapStruct.getValue(i) * scale;
    }
}
