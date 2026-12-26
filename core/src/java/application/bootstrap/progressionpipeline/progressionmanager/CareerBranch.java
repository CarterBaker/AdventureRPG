package application.bootstrap.progressionpipeline.progressionmanager;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.CareerHandle;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.profession.ProfessionHandle;
import application.bootstrap.progressionpipeline.profession.RequirementGroupStruct;
import application.bootstrap.progressionpipeline.profession.RequirementStruct;
import application.bootstrap.progressionpipeline.professionmanager.ProfessionManager;
import application.bootstrap.progressionpipeline.skillmanager.SkillManager;
import application.bootstrap.progressionpipeline.trademanager.TradeManager;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

class CareerBranch extends BranchPackage {

    /*
     * Professions for ProgressionManager. markPending() flags a being whose requirements may have moved; evaluate()
     * then checks each profession it has not unlocked, once, and unlocks any whose groups it now meets in full. A
     * profession once unlocked stays unlocked. choose() is how a being starts out — the profession is unlocked and
     * taken up, and the trades it starts newcomers with are seeded. switchTo() takes up any unlocked profession;
     * grant() records that the world itself handed a profession over, as a captain recruits a guard, for the
     * requirements that ask for it. resolveRequirementValue() is the one reading of what a requirement compares, so the
     * character page shows the same progress the check uses, and describeRequirement() the one wording of what it asks.
     * meetsAny() answers requirements that unlock something other than a profession, such as a recipe. restore()
     * unlocks what a save kept, and takes up the one that was active, seeding nothing.
     */

    // Internal
    private ProfessionManager professionManager;
    private TradeManager tradeManager;
    private SkillManager skillManager;
    private DeedManager deedManager;
    private ProficiencyBranch proficiencyBranch;
    private DiscoveryBranch discoveryBranch;
    private ProgressionSoundBranch progressionSoundBranch;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.professionManager = get(ProfessionManager.class);
        this.tradeManager = get(TradeManager.class);
        this.skillManager = get(SkillManager.class);
        this.deedManager = get(DeedManager.class);
        this.proficiencyBranch = get(ProficiencyBranch.class);
        this.discoveryBranch = get(DiscoveryBranch.class);
        this.progressionSoundBranch = get(ProgressionSoundBranch.class);
    }

    // Evaluate \\

    void markPending(EntityInstance entityInstance) {
        entityInstance.getCareerHandle().setPending(true);
    }

    void evaluate(EntityInstance entityInstance) {

        CareerHandle careerHandle = entityInstance.getCareerHandle();

        careerHandle.setPending(false);

        for (short professionID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                professionID < careerHandle.getProfessionCount();
                professionID++)
            if (!careerHandle.isUnlocked(professionID) && meetsAnyGroup(entityInstance, professionID)) {
                careerHandle.setUnlocked(professionID, true);
                progressionSoundBranch.profession(entityInstance);
            }
    }

    private boolean meetsAnyGroup(EntityInstance entityInstance, short professionID) {

        ProfessionHandle professionHandle = professionManager.getProfessionHandleFromProfessionID(professionID);

        for (int i = 0; i < professionHandle.getRequirementGroupCount(); i++)
            if (meetsGroup(entityInstance, professionID, professionHandle.getRequirementGroup(i)))
                return true;

        return false;
    }

    boolean meetsAny(EntityInstance entityInstance, RequirementGroupStruct[] groups) {

        if (groups.length == 0)
            return true;

        for (int i = 0; i < groups.length; i++)
            if (meetsGroup(entityInstance, EngineSetting.REGISTRY_RESERVED_ID, groups[i]))
                return true;

        return false;
    }

    private boolean meetsGroup(
            EntityInstance entityInstance,
            short professionID,
            RequirementGroupStruct requirementGroupStruct) {

        for (int i = 0; i < requirementGroupStruct.size(); i++)
            if (!isMet(entityInstance, professionID, requirementGroupStruct.get(i)))
                return false;

        return true;
    }

    boolean isMet(EntityInstance entityInstance, short professionID, RequirementStruct requirementStruct) {
        return switch (requirementStruct.getKind()) {
            case PROFESSION -> entityInstance.getCareerHandle().isUnlocked(requirementStruct.getTargetID());
            case GRANTED -> professionID != EngineSetting.REGISTRY_RESERVED_ID
                    && entityInstance.getCareerHandle().isGranted(professionID);
            default -> requirementStruct.accepts(resolveRequirementValue(entityInstance, requirementStruct));
        };
    }

    float resolveRequirementValue(EntityInstance entityInstance, RequirementStruct requirementStruct) {
        return switch (requirementStruct.getKind()) {
            case LEVEL -> entityInstance.getLevel();
            case MORALITY -> entityInstance.getConductHandle().getMorality().getValue();
            case TRADE -> entityInstance.getProficiencyHandle().getTrade(requirementStruct.getTargetID()).getValue();
            case SKILL -> entityInstance.getProficiencyHandle().getSkill(requirementStruct.getTargetID()).getValue();
            case DEED -> entityInstance.getConductHandle().getDeedCount(requirementStruct.getTargetID());
            case PROFESSION -> entityInstance.getCareerHandle().isUnlocked(requirementStruct.getTargetID()) ? 1f : 0f;
            case GRANTED -> 0f;
            case DISCOVERED -> discoveryBranch.countUnder(entityInstance, requirementStruct.getTargetName());
        };
    }

    // Words \\

    String describeRequirement(RequirementStruct requirementStruct) {
        return switch (requirementStruct.getKind()) {
            case LEVEL -> String.format(CraftingSetting.REQUIREMENT_FORMAT_LEVEL, (int) requirementStruct.getMin());
            case MORALITY -> describeMorality(requirementStruct);
            case TRADE -> String.format(
                    CraftingSetting.REQUIREMENT_FORMAT_PROFICIENCY,
                    tradeManager.getTradeHandleFromTradeID(requirementStruct.getTargetID()).getDisplayName(),
                    (int) requirementStruct.getMin());
            case SKILL -> String.format(
                    CraftingSetting.REQUIREMENT_FORMAT_PROFICIENCY,
                    skillManager.getSkillHandleFromSkillID(requirementStruct.getTargetID()).getDisplayName(),
                    (int) requirementStruct.getMin());
            case DEED -> String.format(
                    CraftingSetting.REQUIREMENT_FORMAT_DEED,
                    deedManager.getDeedHandleFromDeedID(requirementStruct.getTargetID()).getDisplayName(),
                    (int) requirementStruct.getMin());
            case PROFESSION -> String.format(
                    CraftingSetting.REQUIREMENT_FORMAT_PROFESSION,
                    professionManager.getProfessionHandleFromProfessionID(requirementStruct.getTargetID())
                            .getDisplayName());
            case GRANTED -> CraftingSetting.REQUIREMENT_TEXT_GRANTED;
            case DISCOVERED -> discoveryBranch.describe(requirementStruct);
        };
    }

    private String describeMorality(RequirementStruct requirementStruct) {

        boolean hasMin = requirementStruct.getMin() > ProgressionSetting.STAT_DEFAULT_MIN;
        boolean hasMax = requirementStruct.getMax() < ProgressionSetting.STAT_DEFAULT_MAX;

        if (hasMin && hasMax)
            return String.format(
                    CraftingSetting.REQUIREMENT_FORMAT_MORALITY_RANGE,
                    (int) requirementStruct.getMin(), (int) requirementStruct.getMax());

        return hasMin
                ? String.format(CraftingSetting.REQUIREMENT_FORMAT_MORALITY_MIN, (int) requirementStruct.getMin())
                : String.format(CraftingSetting.REQUIREMENT_FORMAT_MORALITY_MAX, (int) requirementStruct.getMax());
    }

    String describeRequirements(RequirementGroupStruct[] groups) {

        StringBuilder stringBuilder = new StringBuilder();

        for (int i = 0; i < groups.length; i++) {

            if (i > 0)
                stringBuilder.append(CraftingSetting.REQUIREMENT_TEXT_OR);

            for (int j = 0; j < groups[i].size(); j++) {

                if (j > 0)
                    stringBuilder.append(CraftingSetting.REQUIREMENT_SEPARATOR);

                stringBuilder.append(describeRequirement(groups[i].get(j)));
            }
        }

        return stringBuilder.toString();
    }

    // Choose \\

    void choose(EntityInstance entityInstance, short professionID) {

        CareerHandle careerHandle = entityInstance.getCareerHandle();
        ValueMapStruct valueMapStruct = professionManager.getProfessionHandleFromProfessionID(professionID)
                .getStartingTrades();

        careerHandle.setUnlocked(professionID, true);
        activate(careerHandle, professionID);

        for (int i = 0; i < valueMapStruct.size(); i++)
            proficiencyBranch.seedTrade(entityInstance, valueMapStruct.getID(i), valueMapStruct.getValue(i));
    }

    boolean switchTo(EntityInstance entityInstance, short professionID) {

        CareerHandle careerHandle = entityInstance.getCareerHandle();

        if (!careerHandle.isUnlocked(professionID))
            return false;

        activate(careerHandle, professionID);

        return true;
    }

    void restore(EntityInstance entityInstance, short professionID, boolean active) {

        CareerHandle careerHandle = entityInstance.getCareerHandle();

        careerHandle.setUnlocked(professionID, true);

        if (active)
            activate(careerHandle, professionID);
    }

    void grant(EntityInstance entityInstance, short professionID) {

        entityInstance.getCareerHandle().setGranted(professionID, true);
        markPending(entityInstance);
    }

    private void activate(CareerHandle careerHandle, short professionID) {

        if (careerHandle.getActiveProfessionID() == professionID)
            return;

        careerHandle.setActiveProfessionID(professionID);
        careerHandle.markChanged();
    }
}
