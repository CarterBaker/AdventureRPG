package application.bootstrap.musicpipeline.util;

import application.bootstrap.musicpipeline.MusicSetting;
import application.bootstrap.musicpipeline.noteset.NoteEnvelopeStruct;
import engine.root.EngineUtility;

public class NoteEnvelopeUtility extends EngineUtility {

    /*
     * The one envelope curve every note follows, live and offline alike. A held note rises in a straight line over the
     * attack, holds at full, then decays along a curve to its sustain level, where it stays; once let go it falls along
     * the same curve from wherever it stood to silence over the release. The curve eases as decaying sound does,
     * falling fast at first and gently near its end. Never held — all methods static.
     */

    // Held \\

    public static float gainAt(NoteEnvelopeStruct noteEnvelopeStruct, float secondsSinceOn) {

        float time = secondsSinceOn;

        if (time < noteEnvelopeStruct.getAttack())
            return time / noteEnvelopeStruct.getAttack();

        time -= noteEnvelopeStruct.getAttack();

        if (time < noteEnvelopeStruct.getHold())
            return 1f;

        time -= noteEnvelopeStruct.getHold();

        if (time >= noteEnvelopeStruct.getDecay())
            return noteEnvelopeStruct.getSustain();

        return noteEnvelopeStruct.getSustain()
                + (1f - noteEnvelopeStruct.getSustain()) * fall(time / noteEnvelopeStruct.getDecay());
    }

    // Released \\

    public static float releaseGainAt(
            NoteEnvelopeStruct noteEnvelopeStruct,
            float levelAtRelease,
            float secondsSinceRelease) {

        if (secondsSinceRelease >= noteEnvelopeStruct.getRelease())
            return 0f;

        return levelAtRelease * fall(secondsSinceRelease / noteEnvelopeStruct.getRelease());
    }

    public static boolean isReleased(NoteEnvelopeStruct noteEnvelopeStruct, float secondsSinceRelease) {
        return secondsSinceRelease >= noteEnvelopeStruct.getRelease();
    }

    // Curve \\

    private static float fall(float progress) {

        float remaining = 1f - progress;

        return (float) Math.pow(remaining, MusicSetting.NOTE_ENVELOPE_CURVE);
    }
}
