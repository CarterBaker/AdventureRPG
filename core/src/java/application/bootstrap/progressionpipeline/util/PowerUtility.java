package application.bootstrap.progressionpipeline.util;

import application.bootstrap.progressionpipeline.ProgressionSetting;
import engine.root.EngineUtility;

public class PowerUtility extends EngineUtility {

    /*
     * The exponential half of progression. Every level is worth the same
     * growth factor, but a scaled value is only ever kept relative to its
     * owner's level, so only the gap between two levels is raised to a power
     * and no number overflows however high levels climb. toFactor() is that
     * power for a gap, held to a bounded gap past which nothing could tell the
     * difference anyway. Displayed values are absolute — relative value times
     * growth to the owner's level — and formatAbsolute() writes them through
     * logarithms, so a level-million sword prints as cleanly as a level-one
     * sword: whole numbers, then thousands, millions, billions and trillions,
     * then scientific notation.
     */

    // Constants \\

    // Factor \\

    public static float toFactor(int levelGap) {

        int gap = Math.max(-ProgressionSetting.POWER_LEVEL_GAP_MAX,
                Math.min(ProgressionSetting.POWER_LEVEL_GAP_MAX, levelGap));

        return (float) Math.exp(gap * ProgressionSetting.POWER_LN_GROWTH_PER_LEVEL);
    }

    // Format \\

    public static String formatAbsolute(float relative, int level, String wholeFormat) {

        if (relative == 0f)
            return String.format(wholeFormat, 0f);

        double log10 = Math.log10(Math.abs(relative)) + level * ProgressionSetting.POWER_LOG10_GROWTH_PER_LEVEL;
        String sign = relative < 0f ? ProgressionSetting.POWER_NEGATIVE_SIGN : ProgressionSetting.PROGRESSION_TEXT_NONE;

        if (log10 < ProgressionSetting.POWER_SUFFIX_START_LOG10)
            return String.format(wholeFormat,
                    (float) (Math.signum(relative) * Math.pow(ProgressionSetting.POWER_LOG_BASE, log10)));

        int group = (int) Math.floor(log10 / ProgressionSetting.POWER_SUFFIX_GROUP_LOG10);

        if (group < ProgressionSetting.POWER_SUFFIXES.length)
            return sign + String.format(
                    ProgressionSetting.POWER_SUFFIX_FORMAT,
                    Math.pow(ProgressionSetting.POWER_LOG_BASE, log10 - group
                    * ProgressionSetting.POWER_SUFFIX_GROUP_LOG10),
                    ProgressionSetting.POWER_SUFFIXES[group]);

        int exponent = (int) Math.floor(log10);

        return sign
                + String.format(ProgressionSetting.POWER_SCIENTIFIC_FORMAT,
                Math.pow(ProgressionSetting.POWER_LOG_BASE, log10 - exponent), exponent);
    }
}
