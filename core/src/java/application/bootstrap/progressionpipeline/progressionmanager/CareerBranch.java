package application.bootstrap.progressionpipeline.progressionmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.CareerHandle;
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
     * Professions for ProgressionManager. markPending() flags a being whose
     * requirements may have moved; evaluate() then checks each profession it
     * has not unlocked, once, and unlocks any whose groups it now meets in
     * full. A profession once unlocked stays unlocked. choose() is how a being
     * starts out — the profession is unlocked and taken up, and the trades it
     * starts newcomers with are seeded. switchTo() takes up any unlocked
     * profession; grant() records that the world itself handed a profession
     * over, as a captain recruits a guard, for the requirements that ask for
     * it. resolveRequirementValue() is the one reading of what a requirement
     * compares, so the character page shows the same progress the check uses,
     * and describeRequirement() the one wording of what it asks. meetsAny()
     * answers requirements that unlock something other than a profession,
     * such as a recipe.
     */

    // Internal
    private ProfessionManager professionManager;
    private TradeManager tradeManager;
    private SkillManager skillManager;
    private DeedManager deedManager;
    private ProficiencyBranch proficiencyBranch;
    private DiscoveryBranch discoveryBranch;
    private ProgressionSoundBranch progressionSoundBranch;

    // Base \\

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

    void markPending(EntityInstance entity) {
        entity.getCareerHandle().setPending(true);
    }

    void evaluate(EntityInstance entity) {

        CareerHandle careerHandle = entity.getCareerHandle();

        careerHandle.setPending(false);

        for (short professionID = EngineSetting.REGISTRY_RESERVED_ID + 1;
                professionID < careerHandle.getProfessionCount();
                professionID++)
            if (!careerHandle.isUnlocked(professionID) && meetsAnyGroup(entity, professionID)) {
                careerHandle.setUnlocked(professionID, true);
                progressionSoundBranch.profession(entity);
            }
    }

    private boolean meetsAnyGroup(EntityInstance entity, short professionID) {

        ProfessionHandle professionHandle = professionManager.getProfessionHandleFromProfessionID(professionID);

        for (int i = 0; i < professionHandle.getRequirementGroupCount(); i++)
            if (meetsGroup(entity, professionID, professionHandle.getRequirementGroup(i)))
                return true;

        return false;
    }

    // True when a being meets every requirement of any one of the groups given, or there are none; a requirement
    // asking for a grant is never met outside a profession
    boolean meetsAny(EntityInstance entity, RequirementGroupStruct[] groups) {

        if (groups.length == 0)
            return true;

        for (int i = 0; i < groups.length; i++)
            if (meetsGroup(entity, EngineSetting.REGISTRY_RESERVED_ID, groups[i]))
                return true;

        return false;
    }

    private boolean meetsGroup(EntityInstance entity, short professionID, RequirementGroupStruct group) {

        for (int i = 0; i < group.size(); i++)
            if (!isMet(entity, professionID, group.get(i)))
                return false;

        return true;
    }

    boolean isMet(EntityInstance entity, short professionID, RequirementStruct requirement) {
        return switch (requirement.getKind()) {
            case PROFESSION -> entity.getCareerHandle().isUnlocked(requirement.getTargetID());
            case GRANTED -> professionID != EngineSetting.REGISTRY_RESERVED_ID
                    && entity.getCareerHandle().isGranted(professionID);
            default -> requirement.accepts(resolveRequirementValue(entity, requirement));
        };
    }

    // The value a requirement compares — a level, a morality, a trade or skill, a tally, 1 for a profession held, or
    // how many discoveries lie under a path
    float resolveRequirementValue(EntityInstance entity, RequirementStruct requirement) {
        return switch (requirement.getKind()) {
            case LEVEL -> entity.getLevel();
            case MORALITY -> entity.getConductHandle().getMorality().getValue();
            case TRADE -> entity.getProficiencyHandle().getTrade(requirement.getTargetID()).getValue();
            case SKILL -> entity.getProficiencyHandle().getSkill(requirement.getTargetID()).getValue();
            case DEED -> entity.getConductHandle().getDeedCount(requirement.getTargetID());
            case PROFESSION -> entity.getCareerHandle().isUnlocked(requirement.getTargetID()) ? 1f : 0f;
            case GRANTED -> 0f;
            case DISCOVERED -> discoveryBranch.countUnder(entity, requirement.getTargetName());
        };
    }

    // Words \\

    // What a requirement asks, in words
    String describeRequirement(RequirementStruct requirement) {
        return switch (requirement.getKind()) {
            case LEVEL -> String.format(EngineSetting.REQUIREMENT_FORMAT_LEVEL, (int) requirement.getMin());
            case MORALITY -> describeMorality(requirement);
            case TRADE -> String.format(
                    EngineSetting.REQUIREMENT_FORMAT_PROFICIENCY,
                    tradeManager.getTradeHandleFromTradeID(requirement.getTargetID()).getDisplayName(),
                    (int) requirement.getMin());
            case SKILL -> String.format(
                    EngineSetting.REQUIREMENT_FORMAT_PROFICIENCY,
                    skillManager.getSkillHandleFromSkillID(requirement.getTargetID()).getDisplayName(),
                    (int) requirement.getMin());
            case DEED -> String.format(
                    EngineSetting.REQUIREMENT_FORMAT_DEED,
                    deedManager.getDeedHandleFromDeedID(requirement.getTargetID()).getDisplayName(),
                    (int) requirement.getMin());
            case PROFESSION -> String.format(
                    EngineSetting.REQUIREMENT_FORMAT_PROFESSION,
                    professionManager.getProfessionHandleFromProfessionID(requirement.getTargetID())
                            .getDisplayName());
            case GRANTED -> EngineSetting.REQUIREMENT_TEXT_GRANTED;
            case DISCOVERED -> discoveryBranch.describe(requirement);
        };
    }

    private String describeMorality(RequirementStruct requirement) {

        boolean hasMin = requirement.getMin() > EngineSetting.STAT_DEFAULT_MIN;
        boolean hasMax = requirement.getMax() < EngineSetting.STAT_DEFAULT_MAX;

        if (hasMin && hasMax)
            return String.format(
                    EngineSetting.REQUIREMENT_FORMAT_MORALITY_RANGE,
                    (int) requirement.getMin(), (int) requirement.getMax());

        return hasMin
                ? String.format(EngineSetting.REQUIREMENT_FORMAT_MORALITY_MIN, (int) requirement.getMin())
                : String.format(EngineSetting.REQUIREMENT_FORMAT_MORALITY_MAX, (int) requirement.getMax());
    }

    // Every group of requirements in words, the requirements of a group joined and the groups offered as choices
    String describeRequirements(RequirementGroupStruct[] groups) {

        StringBuilder text = new StringBuilder();

        for (int i = 0; i < groups.length; i++) {

            if (i > 0)
                text.append(EngineSetting.REQUIREMENT_TEXT_OR);

            for (int j = 0; j < groups[i].size(); j++) {

                if (j > 0)
                    text.append(EngineSetting.REQUIREMENT_SEPARATOR);

                text.append(describeRequirement(groups[i].get(j)));
            }
        }

        return text.toString();
    }

    // Choose \\

    void choose(EntityInstance entity, short professionID) {

        CareerHandle careerHandle = entity.getCareerHandle();
        ValueMapStruct startingTrades = professionManager.getProfessionHandleFromProfessionID(professionID)
                .getStartingTrades();

        careerHandle.setUnlocked(professionID, true);
        activate(careerHandle, professionID);

        for (int i = 0; i < startingTrades.size(); i++)
            proficiencyBranch.seedTrade(entity, startingTrades.getID(i), startingTrades.getValue(i));
    }

    // Takes up an unlocked profession — false when it is still locked
    boolean switchTo(EntityInstance entity, short professionID) {

        CareerHandle careerHandle = entity.getCareerHandle();

        if (!careerHandle.isUnlocked(professionID))
            return false;

        activate(careerHandle, professionID);

        return true;
    }

    void grant(EntityInstance entity, short professionID) {
        entity.getCareerHandle().setGranted(professionID, true);
        markPending(entity);
    }

    private void activate(CareerHandle careerHandle, short professionID) {

        if (careerHandle.getActiveProfessionID() == professionID)
            return;

        careerHandle.setActiveProfessionID(professionID);
        careerHandle.markChanged();
    }
}
