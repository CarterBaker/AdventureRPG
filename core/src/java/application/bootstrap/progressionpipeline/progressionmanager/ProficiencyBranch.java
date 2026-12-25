package application.bootstrap.progressionpipeline.progressionmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.CareerHandle;
import application.bootstrap.entitypipeline.progression.ProficiencyHandle;
import application.bootstrap.itempipeline.item.ItemInstance;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.skill.SkillHandle;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.trade.TradeHandle;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.progressionpipeline.util.ProficiencyStruct;
import application.bootstrap.progressionpipeline.util.ProficiencyUtility;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class ProficiencyBranch extends BranchPackage {

    /*
     * Trades and skills for ProgressionManager. practiceSkill() trains the one
     * skill an item names and feeds every trade that skill belongs to by its
     * share, each of those a practice of the trade; learnTrade() grows a trade
     * on its own, by practice or by a deed. A trade learns at its own rate,
     * times the being's learning stat and whatever its active profession
     * multiplies that trade by. Every practice first settles the neglect owed
     * since last time, so a value is always current when it grows. Each whole
     * step gained is a deed of advancement, and practicing a trade is a deed
     * of its own, so using a craft earns experience a little at a time and
     * advancing it earns more. A skill's effective value is its own plus a
     * share of the trades it feeds, so a veteran of a trade is never a
     * beginner at a new skill of it. settle() catches every trade and skill of
     * a being up with the clock, slowed by its retention stat, and only when a
     * whole step moves do its stats or profession requirements need another
     * look. restoreTrade() and restoreSkill() put one back as a save kept it,
     * times and all, so what was neglected while away is settled next.
     */

    // Internal
    private ProgressionManager progressionManager;
    private TradeManager tradeManager;
    private SkillManager skillManager;
    private StatManager statManager;
    private DeedManager deedManager;
    private ProfessionManager professionManager;
    private ConductBranch conductBranch;
    private CareerBranch careerBranch;
    private ProgressionSoundBranch progressionSoundBranch;

    // Skills
    private short unarmedSkillID;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.progressionManager = get(ProgressionManager.class);
        this.tradeManager = get(TradeManager.class);
        this.skillManager = get(SkillManager.class);
        this.statManager = get(StatManager.class);
        this.deedManager = get(DeedManager.class);
        this.professionManager = get(ProfessionManager.class);
        this.conductBranch = get(ConductBranch.class);
        this.careerBranch = get(CareerBranch.class);
        this.progressionSoundBranch = get(ProgressionSoundBranch.class);
    }

    @Override
    protected void awake() {

        // Skills
        this.unarmedSkillID = skillManager.getSkillIDFromSkillName(ProgressionSetting.SKILL_UNARMED);
    }

    // Practice \\

    void practiceSkill(EntityInstance entityInstance, short skillID, float amount) {

        if (amount <= 0f || skillID == ProgressionSetting.SKILL_NONE)
            return;

        SkillHandle skillHandle = skillManager.getSkillHandleFromSkillID(skillID);
        ProficiencyStruct proficiencyStruct = entityInstance.getProficiencyHandle().getSkill(skillID);
        double time = progressionManager.getTime();

        settle(entityInstance, proficiencyStruct, skillHandle.isDecaying(), time);

        int before = ProficiencyUtility.step(proficiencyStruct.getValue());

        ProficiencyUtility.learn(
                proficiencyStruct,
                amount,
                skillHandle.getLearnRate() * entityInstance.getStat(statManager.getLearningStatID()),
                skillHandle.getMin(),
                skillHandle.getMax(),
                time);

        advance(entityInstance, ProficiencyUtility.step(proficiencyStruct.getValue()) - before,
                deedManager.getSkillAdvanceDeedID());

        ValueMapStruct valueMapStruct = skillHandle.getTradeShares();

        for (int i = 0; i < valueMapStruct.size(); i++)
            learnTrade(entityInstance, valueMapStruct.getID(i), amount * valueMapStruct.getValue(i), true);
    }

    void learnTrade(EntityInstance entityInstance, short tradeID, float amount, boolean practiced) {

        if (amount == 0f)
            return;

        TradeHandle tradeHandle = tradeManager.getTradeHandleFromTradeID(tradeID);
        ProficiencyStruct proficiencyStruct = entityInstance.getProficiencyHandle().getTrade(tradeID);
        double time = progressionManager.getTime();

        settle(entityInstance, proficiencyStruct, tradeHandle.isDecaying(), time);

        int before = ProficiencyUtility.step(proficiencyStruct.getValue());

        if (amount > 0f)
            ProficiencyUtility.learn(
                    proficiencyStruct,
                    amount,
                    tradeHandle.getLearnRate()
                            * entityInstance.getStat(statManager.getLearningStatID())
                            * resolveProfessionLearning(entityInstance, tradeID),
                    tradeHandle.getMin(),
                    tradeHandle.getMax(),
                    time);
        else
            ProficiencyUtility.shift(proficiencyStruct, amount, tradeHandle.getMin(), tradeHandle.getMax());

        if (practiced && amount > 0f)
            conductBranch.perform(entityInstance, deedManager.getTradePracticeDeedID(), amount,
                    entityInstance.getLevel());

        advance(entityInstance, ProficiencyUtility.step(proficiencyStruct.getValue()) - before,
                deedManager.getTradeAdvanceDeedID());
    }

    private float resolveProfessionLearning(EntityInstance entityInstance, short tradeID) {

        CareerHandle careerHandle = entityInstance.getCareerHandle();

        if (!careerHandle.hasActiveProfession())
            return 1f;

        return professionManager.getProfessionHandleFromProfessionID(careerHandle.getActiveProfessionID())
                .getTradeLearning()
                .find(tradeID, 1f);
    }

    private void advance(EntityInstance entityInstance, int steps, short advanceDeedID) {

        if (steps == 0)
            return;

        markChanged(entityInstance);

        if (steps <= 0)
            return;

        conductBranch.perform(entityInstance, advanceDeedID, steps, entityInstance.getLevel());
        progressionSoundBranch.skill(entityInstance);
    }

    short resolveHeldSkillID(EntityInstance entityInstance) {

        ItemInstance itemInstance = entityInstance.getInventoryHandle().getMainHand();

        return itemInstance != null ? itemInstance.getItemDefinitionHandle().getSkillID() : unarmedSkillID;
    }

    // Seed \\

    void seedTrade(EntityInstance entityInstance, short tradeID, float value) {

        TradeHandle tradeHandle = tradeManager.getTradeHandleFromTradeID(tradeID);
        ProficiencyStruct proficiencyStruct = entityInstance.getProficiencyHandle().getTrade(tradeID);
        float seeded = Math.max(tradeHandle.getMin(), Math.min(tradeHandle.getMax(), value));

        if (seeded >= 0f ? proficiencyStruct.getValue() >= seeded : proficiencyStruct.getValue() <= seeded)
            return;

        double time = progressionManager.getTime();

        proficiencyStruct.setValue(seeded);
        proficiencyStruct.setPeak(Math.max(proficiencyStruct.getPeak(), seeded));
        proficiencyStruct.setLastUsedTime(time);
        proficiencyStruct.setSettledTime(time);
        markChanged(entityInstance);
    }

    // Restore \\

    void restoreTrade(
            EntityInstance entityInstance,
            short tradeID,
            float value,
            float peak,
            double lastUsedTime,
            double settledTime) {

        TradeHandle tradeHandle = tradeManager.getTradeHandleFromTradeID(tradeID);

        restore(entityInstance, entityInstance.getProficiencyHandle().getTrade(tradeID),
                Math.clamp(value, tradeHandle.getMin(), tradeHandle.getMax()), peak, lastUsedTime, settledTime);
    }

    void restoreSkill(
            EntityInstance entityInstance,
            short skillID,
            float value,
            float peak,
            double lastUsedTime,
            double settledTime) {

        SkillHandle skillHandle = skillManager.getSkillHandleFromSkillID(skillID);

        restore(entityInstance, entityInstance.getProficiencyHandle().getSkill(skillID),
                Math.clamp(value, skillHandle.getMin(), skillHandle.getMax()), peak, lastUsedTime, settledTime);
    }

    private void restore(
            EntityInstance entityInstance,
            ProficiencyStruct proficiencyStruct,
            float value,
            float peak,
            double lastUsedTime,
            double settledTime) {

        proficiencyStruct.setValue(value);
        proficiencyStruct.setPeak(Math.max(value, peak));
        proficiencyStruct.setLastUsedTime(lastUsedTime);
        proficiencyStruct.setSettledTime(settledTime);
        markChanged(entityInstance);
    }

    // Effective \\

    float resolveEffectiveSkill(EntityInstance entityInstance, short skillID) {

        SkillHandle skillHandle = skillManager.getSkillHandleFromSkillID(skillID);
        ProficiencyHandle proficiencyHandle = entityInstance.getProficiencyHandle();
        ValueMapStruct valueMapStruct = skillHandle.getTradeShares();
        float totalShare = valueMapStruct.getTotal();
        float carried = 0f;

        if (totalShare > 0f)
            for (int i = 0; i < valueMapStruct.size(); i++)
                carried += ProficiencyUtility.step(proficiencyHandle.getTrade(valueMapStruct.getID(i)).getValue())
                        * valueMapStruct.getValue(i) / totalShare;

        float effective = ProficiencyUtility.step(proficiencyHandle.getSkill(skillID).getValue())
                + carried * ProgressionSetting.SKILL_TRADE_CARRY;

        return Math.max(skillHandle.getMin(), Math.min(skillHandle.getMax(), effective));
    }

    // Decay \\

    void settle(EntityInstance entityInstance, double time) {

        ProficiencyHandle proficiencyHandle = entityInstance.getProficiencyHandle();
        boolean stepped = false;

        for (short tradeID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                tradeID < proficiencyHandle.getTradeCount();
                tradeID++)
            stepped |= settle(
                    entityInstance,
                    proficiencyHandle.getTrade(tradeID),
                    tradeManager.getTradeHandleFromTradeID(tradeID).isDecaying(),
                    time);

        for (short skillID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                skillID < proficiencyHandle.getSkillCount();
                skillID++)
            stepped |= settle(
                    entityInstance,
                    proficiencyHandle.getSkill(skillID),
                    skillManager.getSkillHandleFromSkillID(skillID).isDecaying(),
                    time);

        if (stepped)
            markChanged(entityInstance);
    }

    private boolean settle(
            EntityInstance entityInstance,
            ProficiencyStruct proficiencyStruct,
            boolean decaying,
            double time) {

        if (!decaying) {
            proficiencyStruct.setSettledTime(Math.max(proficiencyStruct.getSettledTime(), time));
            return false;
        }

        int before = ProficiencyUtility.step(proficiencyStruct.getValue());

        ProficiencyUtility.decay(proficiencyStruct, time, entityInstance.getStat(statManager.getRetentionStatID()));

        return ProficiencyUtility.step(proficiencyStruct.getValue()) != before;
    }

    private void markChanged(EntityInstance entityInstance) {

        entityInstance.getProficiencyHandle().markChanged();
        careerBranch.markPending(entityInstance);
    }
}
