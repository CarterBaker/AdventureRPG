package application.bootstrap.progressionpipeline.progressionmanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.statistics.StatisticsHandle;
import application.bootstrap.progressionpipeline.ProgressionSetting;
import application.bootstrap.progressionpipeline.statmanager.StatManager;
import engine.root.BranchPackage;

class VitalityBranch extends BranchPackage {

    /*
     * Health for ProgressionManager, kept as the share of a being's health it has left. wound() is the one path health
     * is lost: a wound that bleeds also freshens the bleeding, and any wound holds regeneration off for a while. Once
     * that while has passed, regenerate() restores health at the being's regeneration stat each second, and bleeding
     * fades with time and faster with every share of health regained. heal() gives back a share whatever holds
     * regeneration off, as food does, and restore() heals in full. A defeated being neither heals nor bleeds.
     */

    // Internal
    private StatManager statManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.statManager = get(StatManager.class);
    }

    // Regenerate \\

    void regenerate(EntityInstance entityInstance, float deltaTime) {

        StatisticsHandle statisticsHandle = entityInstance.getStatisticsHandle();

        if (statisticsHandle.isDefeated())
            return;

        float delay = statisticsHandle.getRegenerationDelay();

        if (delay > 0f) {
            statisticsHandle.setRegenerationDelay(Math.max(0f, delay - deltaTime));
            fadeBleed(statisticsHandle, 0f, deltaTime);
            return;
        }

        fadeBleed(statisticsHandle, 0f, deltaTime);
        heal(entityInstance,
                Math.max(0f, entityInstance.getStat(statManager.getHealthRegenStatID())) * deltaTime);
    }

    void heal(EntityInstance entityInstance, float share) {

        StatisticsHandle statisticsHandle = entityInstance.getStatisticsHandle();

        if (statisticsHandle.isDefeated())
            return;

        float health = statisticsHandle.getHealth();
        float regained = Math.min(ProgressionSetting.VITALITY_FULL - health, share);

        statisticsHandle.setHealth(health + regained);
        fadeBleed(statisticsHandle, regained, 0f);
    }

    private void fadeBleed(StatisticsHandle statisticsHandle, float regained, float deltaTime) {

        float bleed = statisticsHandle.getBleed();

        if (bleed <= 0f)
            return;

        statisticsHandle.setBleed(Math.max(0f, bleed
                - ProgressionSetting.BLEED_FADE_PER_SECOND * deltaTime
                - regained * ProgressionSetting.BLEED_HEAL_SHARE));
    }

    // Wound \\

    boolean wound(EntityInstance entityInstance, float share, boolean bleeding) {

        StatisticsHandle statisticsHandle = entityInstance.getStatisticsHandle();

        if (statisticsHandle.isDefeated() || share <= 0f)
            return false;

        statisticsHandle.setHealth(Math.max(0f, statisticsHandle.getHealth() - share));
        statisticsHandle.setRegenerationDelay(ProgressionSetting.REGENERATION_DELAY_SECONDS);

        if (bleeding)
            statisticsHandle.setBleed(Math.min(
                    ProgressionSetting.VITALITY_FULL,
                    statisticsHandle.getBleed() + share * ProgressionSetting.BLEED_PER_WOUND));

        return statisticsHandle.getHealth() <= 0f;
    }

    // Restore \\

    void restore(EntityInstance entityInstance) {

        StatisticsHandle statisticsHandle = entityInstance.getStatisticsHandle();

        if (statisticsHandle.isDefeated())
            return;

        statisticsHandle.setHealth(ProgressionSetting.VITALITY_FULL);
        statisticsHandle.setBleed(0f);
        statisticsHandle.setRegenerationDelay(0f);
    }
}
