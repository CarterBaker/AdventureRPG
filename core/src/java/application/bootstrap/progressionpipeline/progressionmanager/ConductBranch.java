package application.bootstrap.progressionpipeline.progressionmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.progression.ConductHandle;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.deed.DeedHandle;
import application.bootstrap.progressionpipeline.deedmanager.DeedManager;
import application.bootstrap.progressionpipeline.socialclassmanager.SocialClassManager;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import application.bootstrap.progressionpipeline.util.ProficiencyUtility;
import application.bootstrap.progressionpipeline.util.ValueMapStruct;
import application.bootstrap.reputepipeline.reputemanager.ReputeManager;
import engine.root.BranchPackage;

class ConductBranch extends BranchPackage {

    /*
     * Deeds, morality and regard for ProgressionManager. perform() is the one
     * path a deed counts: its experience is a share of one kill at the level
     * it is reckoned at — the doer's own, or for a kill the level the kill
     * counts at, nothing at all for a victim below the killer — its morality
     * moves the doer's, its trade gains practice those trades, and a counted
     * deed is tallied. A kill also weighs the victim's own morality against
     * the killer: slaying the good darkens, slaying the wicked lightens.
     * Affinity is what one being thinks of another by identity; gains are
     * multiplied by the persuasion of whoever is liked, and an opinion adds a
     * sway toward those whose morality lies near one's own and the bond of
     * whatever the other is to the being — its young, its mate, its fellow —
     * and what people of its class think of those of the other's.
     * restoreMorality() and restoreDeed() put back what a save kept.
     */

    // Internal
    private DeedManager deedManager;
    private StatManager statManager;
    private SocialClassManager socialClassManager;
    private ExperienceBranch experienceBranch;
    private ProficiencyBranch proficiencyBranch;
    private CareerBranch careerBranch;
    private ReputeManager reputeManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.deedManager = get(DeedManager.class);
        this.statManager = get(StatManager.class);
        this.socialClassManager = get(SocialClassManager.class);
        this.experienceBranch = get(ExperienceBranch.class);
        this.proficiencyBranch = get(ProficiencyBranch.class);
        this.careerBranch = get(CareerBranch.class);
        this.reputeManager = get(ReputeManager.class);
    }

    // Deeds \\

    void perform(EntityInstance entityInstance, short deedID, float magnitude, int referenceLevel) {

        DeedHandle deedHandle = deedManager.getDeedHandleFromDeedID(deedID);

        if (referenceLevel > ProgressionSetting.LEVEL_NONE)
            experienceBranch.award(
                    entityInstance,
                    deedHandle.getExperience() * magnitude * experienceBranch.toKillExperience(referenceLevel));

        if (deedHandle.getMorality() != 0f)
            shiftMorality(entityInstance, deedHandle.getMorality() * magnitude);

        ValueMapStruct valueMapStruct = deedHandle.getTradeGains();

        for (int i = 0; i < valueMapStruct.size(); i++)
            proficiencyBranch.learnTrade(entityInstance, valueMapStruct.getID(i), valueMapStruct.getValue(i)
                    * magnitude, false);

        reputeManager.spread(entityInstance, deedHandle.getRenown() * magnitude);

        if (!deedHandle.isCounted())
            return;

        entityInstance.getConductHandle().countDeed(deedID);
        careerBranch.markPending(entityInstance);
    }

    void recordKill(EntityInstance killerEntityInstance, EntityInstance victimEntityInstance) {

        perform(
                killerEntityInstance,
                deedManager.getKillDeedID(),
                1f,
                experienceBranch.toKillLevel(killerEntityInstance.getLevel(), victimEntityInstance.getLevel()));

        shiftMorality(
                killerEntityInstance,
                -victimEntityInstance.getConductHandle().getMorality().getValue()
                * ProgressionSetting.KILL_MORALITY_SHARE);
    }

    // Morality \\

    void shiftMorality(EntityInstance entityInstance, float amount) {

        if (amount == 0f)
            return;

        ProficiencyUtility.shift(
                entityInstance.getConductHandle().getMorality(),
                amount,
                -ProgressionSetting.MORALITY_MAX,
                ProgressionSetting.MORALITY_MAX);
        careerBranch.markPending(entityInstance);
    }

    float resolveMoralityShade(EntityInstance entityInstance) {
        return entityInstance.getConductHandle().getMorality().getValue() / ProgressionSetting.MORALITY_MAX;
    }

    // Restore \\

    void restoreMorality(EntityInstance entityInstance, float morality, double time) {
        entityInstance.getConductHandle().getMorality().reset(
                Math.clamp(morality, -ProgressionSetting.MORALITY_MAX, ProgressionSetting.MORALITY_MAX), time);
    }

    void restoreDeed(EntityInstance entityInstance, short deedID, int count) {
        entityInstance.getConductHandle().setDeedCount(deedID, Math.max(0, count));
    }

    // Affinity \\

    void shiftAffinity(EntityInstance entityInstance, EntityInstance otherEntityInstance, float amount) {

        ConductHandle conductHandle = entityInstance.getConductHandle();
        long identity = otherEntityInstance.getConductHandle().getIdentity();

        if (amount == 0f || identity == ProgressionSetting.IDENTITY_NONE || otherEntityInstance == entityInstance)
            return;

        float scaled = amount > 0f ? amount * otherEntityInstance.getStat(statManager.getPersuasionStatID()) : amount;

        conductHandle.setAffinity(identity, clampAffinity(conductHandle.getAffinity(identity) + scaled));
    }

    float resolveOpinion(EntityInstance entityInstance, EntityInstance otherEntityInstance) {

        long identity = otherEntityInstance.getConductHandle().getIdentity();
        float gap = Math.abs(entityInstance.getConductHandle().getMorality().getValue()
                - otherEntityInstance.getConductHandle().getMorality().getValue()) / ProgressionSetting.MORALITY_MAX;
        float sway = ProgressionSetting.AFFINITY_MORALITY_SWAY * (1f - gap);

        return clampAffinity(entityInstance.getConductHandle().getAffinity(identity) + sway
                + entityInstance.getDispositionHandle().getBond(identity)
                + socialClassManager.getRegard(entityInstance, otherEntityInstance));
    }

    private float clampAffinity(float affinity) {
        return Math.max(-ProgressionSetting.AFFINITY_MAX, Math.min(ProgressionSetting.AFFINITY_MAX, affinity));
    }
}
