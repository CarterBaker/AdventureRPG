package application.bootstrap.musicpipeline.util;

import application.bootstrap.musicpipeline.MusicSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class NoteUtility extends EngineUtility {

    /*
     * Stateless note arithmetic shared by every part of the music pipeline: a pitch's name and back (C4 is 60, sharps
     * written with '#'), how fast a sample plays to sound one pitch from the pitch it was recorded at, the gain a
     * decibel level and a velocity stand for, and whether a pitch lies on a key's scale, with the nearest one on it,
     * and how a pitch or a whole part is moved by octaves into an instrument's range. Never held — all methods static.
     */

    // Names \\

    public static String toNoteName(int pitch) {
        return MusicSetting.NOTE_NAMES[Math.floorMod(pitch, MusicSetting.NOTE_SEMITONES_PER_OCTAVE)]
                + (Math.floorDiv(pitch, MusicSetting.NOTE_SEMITONES_PER_OCTAVE) - MusicSetting.NOTE_OCTAVE_OFFSET);
    }

    public static int parseNoteName(String noteName) {

        if (noteName == null || noteName.length() < MusicSetting.NOTE_NAME_MIN_LENGTH)
            return EngineSetting.INDEX_NOT_FOUND;

        int step = MusicSetting.NOTE_LETTERS.indexOf(Character.toUpperCase(noteName.charAt(0)));

        if (step == EngineSetting.INDEX_NOT_FOUND)
            return EngineSetting.INDEX_NOT_FOUND;

        int semitone = MusicSetting.NOTE_LETTER_STEPS[step];
        int at = 1;

        while (at < noteName.length() && MusicSetting.NOTE_ACCIDENTALS.indexOf(noteName.charAt(at)) >= 0) {
            semitone += noteName.charAt(at) == MusicSetting.NOTE_SHARP ? 1 : -1;
            at++;
        }

        try {
            int octave = Integer.parseInt(noteName.substring(at));
            int pitch = (octave + MusicSetting.NOTE_OCTAVE_OFFSET) * MusicSetting.NOTE_SEMITONES_PER_OCTAVE
                    + semitone;

            return pitch >= MusicSetting.NOTE_PITCH_MIN && pitch <= MusicSetting.NOTE_PITCH_MAX
                    ? pitch
                    : EngineSetting.INDEX_NOT_FOUND;
        } catch (NumberFormatException e) {
            return EngineSetting.INDEX_NOT_FOUND;
        }
    }

    // Pitch \\

    public static float toPitchRatio(int pitch, int root, float tuneCents) {
        return (float) Math
                .pow(MusicSetting.NOTE_OCTAVE_FREQUENCY_RATIO,
                (double) (pitch - root) / MusicSetting.NOTE_SEMITONES_PER_OCTAVE
                + tuneCents / MusicSetting.NOTE_CENTS_PER_OCTAVE);
    }

    // Gain \\

    public static float toGain(float decibels) {
        return (float) Math
                .pow(MusicSetting.NOTE_DECIBEL_GAIN_BASE, decibels / MusicSetting.NOTE_DECIBELS_PER_GAIN_DECADE);
    }

    public static float toVelocityGain(int velocity, float tracking) {

        float share = (float) velocity / MusicSetting.NOTE_VELOCITY_MAX;

        return 1f - tracking + tracking * share * share;
    }

    // Range \\

    public static int fitToRange(int pitch, int low, int high) {

        int octave = MusicSetting.NOTE_SEMITONES_PER_OCTAVE;

        if (pitch < low)
            pitch += Math.ceilDiv(low - pitch, octave) * octave;

        if (pitch > high)
            pitch -= Math.ceilDiv(pitch - high, octave) * octave;

        return Math.clamp(pitch, low, high);
    }

    public static int resolveOctaveShift(int lowest, int highest, int low, int high) {

        int octave = MusicSetting.NOTE_SEMITONES_PER_OCTAVE;

        return Math.round((float) ((low + high) - (lowest + highest)) / (EngineSetting.HALVES_PER_WHOLE * octave))
                * octave;
    }
}
