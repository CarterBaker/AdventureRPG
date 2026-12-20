package application.bootstrap.progressionpipeline.util;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import engine.root.EngineUtility;

public class ProficiencyUtility extends EngineUtility {

    /*
     * The one rule set every ranged value follows — trades, skills and
     * morality alike. learn() grows a value by practice: gains shrink as the
     * value climbs, and are multiplied while it lies below its past peak, so
     * relearning is quick. shift() moves a value straight by an amount, as
     * deeds move morality. decay() settles neglect since the value was last
     * settled: nothing is lost for a grace period after last use, then the
     * value drifts toward zero more slowly the further from zero it is, slowed
     * again by retention, and never below a share of its peak. The drift has
     * an exact closed form, so a week away costs one call and lands exactly
     * where a week of frames would. step() is the whole step a value stands
     * at, which is all its bonuses and its listing read.
     */

    // Learn \\

    public static float learn(
            ProficiencyStruct proficiencyStruct,
            float amount,
            float rate,
            float min,
            float max,
            double time) {

        proficiencyStruct.setLastUsedTime(Math.max(proficiencyStruct.getLastUsedTime(), time));

        if (amount <= 0f || rate <= 0f)
            return 0f;

        float value = proficiencyStruct.getValue();
        float difficulty = value > 0f ? 1f / (1f + value / ProgressionSetting.PROFICIENCY_LEARN_SOFTNESS) : 1f;
        float relearn = value < proficiencyStruct.getPeak() ? ProgressionSetting.PROFICIENCY_RELEARN_BOOST : 1f;
        float learned = clamp(value + amount * rate * difficulty * relearn, min, max);

        proficiencyStruct.setValue(learned);
        proficiencyStruct.setPeak(Math.max(proficiencyStruct.getPeak(), learned));

        return learned - value;
    }

    // Shift \\

    public static void shift(ProficiencyStruct proficiencyStruct, float amount, float min, float max) {

        float shifted = clamp(proficiencyStruct.getValue() + amount, min, max);

        proficiencyStruct.setValue(shifted);
        proficiencyStruct.setPeak(Math.max(proficiencyStruct.getPeak(), shifted));
    }

    // Decay \\

    public static boolean decay(ProficiencyStruct proficiencyStruct, double time, float retention) {

        double start = Math.max(
                proficiencyStruct.getSettledTime(),
                proficiencyStruct.getLastUsedTime() + ProgressionSetting.PROFICIENCY_DECAY_GRACE_SECONDS);

        proficiencyStruct.setSettledTime(Math.max(proficiencyStruct.getSettledTime(), time));

        float value = proficiencyStruct.getValue();

        if (time <= start || value == 0f)
            return false;

        double days = (time - start) / ProgressionSetting.PROFICIENCY_SECONDS_PER_DAY;
        double budget = days * ProgressionSetting.PROFICIENCY_DECAY_PER_DAY
                / Math.max(retention, ProgressionSetting.PROFICIENCY_RETENTION_MIN);
        float floor = value > 0f ? proficiencyStruct.getPeak() * ProgressionSetting.PROFICIENCY_MEMORY_FLOOR : 0f;
        float magnitude = Math.abs(value);

        if (value > 0f && value <= floor)
            return false;

        float decayed = toMagnitude(toEffort(magnitude) - budget);
        float settled = value > 0f ? Math.max(floor, decayed) : -decayed;

        proficiencyStruct.setValue(settled);

        return settled != value;
    }

    private static double toEffort(float magnitude) {

        double divisor = ProgressionSetting.PROFICIENCY_EFFORT_SQUARE_DIVISOR
                * ProgressionSetting.PROFICIENCY_DECAY_SOFTNESS;

        return magnitude + magnitude * (double) magnitude / divisor;
    }

    private static float toMagnitude(double effort) {

        if (effort <= 0.0)
            return 0f;

        double softness = ProgressionSetting.PROFICIENCY_DECAY_SOFTNESS;

        return (float) (softness
                * (Math.sqrt(1.0 + ProgressionSetting.PROFICIENCY_EFFORT_SQUARE_DIVISOR * effort / softness) - 1.0));
    }

    // Step \\

    public static int step(float value) {
        return (int) Math.floor(value);
    }

    // Utility \\

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
