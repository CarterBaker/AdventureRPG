package application.bootstrap.musicpipeline.song;

import application.bootstrap.musicpipeline.MusicSetting;
import engine.root.StructPackage;

public class SongTempoStruct extends StructPackage {

    /*
     * Immutable tempo map of a song: every tempo change in order of its tick, the first at tick 0, each holding its
     * beats a minute until the next. The seconds each change falls at are worked out once, so turning a tick into
     * seconds and back walks no more than a binary search; every tick and second conversion in the music pipeline goes
     * through here. A tick before the song's start, or a second, is timed at the first tempo.
     */

    // Changes
    private final int[] ticks;
    private final float[] bpms;
    private final double[] seconds;

    // Constructor \\

    public SongTempoStruct(int[] ticks, float[] bpms) {

        // Changes
        this.ticks = ticks;
        this.bpms = bpms;
        this.seconds = new double[ticks.length];

        for (int i = 1; i < ticks.length; i++)
            seconds[i] = seconds[i - 1] + toSpanSeconds(ticks[i] - ticks[i - 1], bpms[i - 1]);
    }

    // Conversion \\

    public double toSeconds(double tick) {

        int change = findChangeAtTick(tick);

        return seconds[change] + toSpanSeconds(tick - ticks[change], bpms[change]);
    }

    public double toTicks(double secondsIntoSong) {

        int change = findChangeAtSeconds(secondsIntoSong);

        return ticks[change] + (secondsIntoSong - seconds[change]) * bpms[change] * MusicSetting.SONG_TICKS_PER_BEAT
                / MusicSetting.SONG_SECONDS_PER_MINUTE;
    }

    private static double toSpanSeconds(double tickSpan, float bpm) {
        return tickSpan * MusicSetting.SONG_SECONDS_PER_MINUTE / (bpm * MusicSetting.SONG_TICKS_PER_BEAT);
    }

    // Lookup \\

    private int findChangeAtTick(double tick) {

        int low = 0;
        int high = ticks.length - 1;

        while (low < high) {

            int middle = (low + high + 1) >>> 1;

            if (ticks[middle] <= tick)
                low = middle;
            else
                high = middle - 1;
        }

        return low;
    }

    private int findChangeAtSeconds(double secondsIntoSong) {

        int low = 0;
        int high = seconds.length - 1;

        while (low < high) {

            int middle = (low + high + 1) >>> 1;

            if (seconds[middle] <= secondsIntoSong)
                low = middle;
            else
                high = middle - 1;
        }

        return low;
    }

    // Accessible \\

    public int getChangeCount() {
        return ticks.length;
    }

    public int getTick(int change) {
        return ticks[change];
    }

    public float getBpm(int change) {
        return bpms[change];
    }
}
