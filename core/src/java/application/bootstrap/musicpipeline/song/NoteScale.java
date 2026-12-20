package application.bootstrap.musicpipeline.song;

import application.bootstrap.musicpipeline.MusicSetting;

public enum NoteScale {

    /*
     * The scales a key can be in, each the steps above its root that sound right together: the major and minor keys
     * every song tool offers, their pentatonic and blues cousins, the church modes and, for music that keeps to no key,
     * all twelve. Scale Lock keeps drawn and typed notes on them. A song names its scale by the lower-case constant
     * name.
     */

    MAJOR(MusicSetting.NOTE_SCALE_MAJOR),
    MINOR(MusicSetting.NOTE_SCALE_MINOR),
    HARMONIC_MINOR(MusicSetting.NOTE_SCALE_HARMONIC_MINOR),
    MELODIC_MINOR(MusicSetting.NOTE_SCALE_MELODIC_MINOR),
    MAJOR_PENTATONIC(MusicSetting.NOTE_SCALE_MAJOR_PENTATONIC),
    MINOR_PENTATONIC(MusicSetting.NOTE_SCALE_MINOR_PENTATONIC),
    BLUES(MusicSetting.NOTE_SCALE_BLUES),
    DORIAN(MusicSetting.NOTE_SCALE_DORIAN),
    PHRYGIAN(MusicSetting.NOTE_SCALE_PHRYGIAN),
    LYDIAN(MusicSetting.NOTE_SCALE_LYDIAN),
    MIXOLYDIAN(MusicSetting.NOTE_SCALE_MIXOLYDIAN),
    LOCRIAN(MusicSetting.NOTE_SCALE_LOCRIAN),
    CHROMATIC(MusicSetting.NOTE_SCALE_CHROMATIC);

    // Values
    public static final NoteScale[] VALUES = values();

    // Constructor \\

    NoteScale(int[] steps) {

        int mask = 0;

        for (int i = 0; i < steps.length; i++)
            mask |= 1 << steps[i];
    }
}
