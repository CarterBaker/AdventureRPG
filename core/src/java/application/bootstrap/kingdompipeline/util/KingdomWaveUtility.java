package application.bootstrap.kingdompipeline.util;

import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.UtilityPackage;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.RandomUtility;

public class KingdomWaveUtility extends UtilityPackage {

    /*
     * Any thread — the slow waves of luck that carry kingdoms and harvests up and down. sample() reads one at a year:
     * it glides between values drawn for every step of so many years, so any year can be read without the ones before.
     */

    // Sample \\

    public static double sample(long seed, double year, double stepYears) {

        long waveSeed = RandomUtility.mix64(seed);
        double phase = year / stepYears + RandomUtility.toUnitFloat(waveSeed) * KingdomSetting.WAVE_PHASE;
        long step = (long) Math.floor(phase);
        float from = BiomeFieldUtility.hash01(waveSeed + step);
        float to = BiomeFieldUtility.hash01(waveSeed + step + 1L);

        return from + (to - from) * CurveUtility.smootherstep((float) (phase - step)) - KingdomSetting.WAVE_MEAN;
    }
}
