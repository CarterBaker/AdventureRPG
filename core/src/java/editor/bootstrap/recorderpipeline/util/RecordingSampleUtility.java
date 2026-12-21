package editor.bootstrap.recorderpipeline.util;

import application.bootstrap.worldpipeline.util.WorldPositionUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import editor.bootstrap.recorderpipeline.RecorderSetting;
import editor.bootstrap.recorderpipeline.recording.RecordingTrackStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

public class RecordingSampleUtility extends EngineUtility {

    /*
     * Reads a recording's tracks between their samples. findSample() finds the
     * sample at or before a moment by binary search, resolveBlend() how far the
     * moment stands toward the next, and isPresent() whether the moment lies on
     * the track at all — samples further apart than a gap are never blended, so
     * a thing that left and came back does not slide across the gap. Positions
     * blend in the frame of the earlier sample's chunk, across the world's
     * wrap, and settle into the chunk they land in; angles blend the short way
     * round. None of it allocates.
     */

    // Samples \\

    public static int findSample(FloatArrayList times, float time) {
        return CurveUtility.findAtOrBefore(times, time);
    }

    public static float resolveBlend(FloatArrayList times, int sample, float time) {

        if (sample < 0 || sample >= times.size() - 1)
            return 0f;

        float from = times.getFloat(sample);
        float to = times.getFloat(sample + 1);

        return to > from ? Math.clamp((time - from) / (to - from), 0f, 1f) : 0f;
    }

    public static boolean isPresent(FloatArrayList times, int sample, float time) {

        if (sample < 0)
            return false;

        if (sample < times.size() - 1
                && times.getFloat(sample + 1) - times.getFloat(sample) <= RecorderSetting.RECORDER_GAP_SECONDS)
            return true;

        return time - times.getFloat(sample) <= RecorderSetting.RECORDER_GAP_SECONDS;
    }

    // Values \\

    public static float blend(FloatArrayList values, int sample, float blend) {

        float from = values.getFloat(sample);

        if (sample + 1 >= values.size())
            return from;

        return from + (values.getFloat(sample + 1) - from) * blend;
    }

    public static double blend(DoubleArrayList values, int sample, float blend) {

        double from = values.getDouble(sample);

        if (sample + 1 >= values.size())
            return from;

        return from + (values.getDouble(sample + 1) - from) * blend;
    }

    // Blends degrees the short way round
    public static float blendDegrees(FloatArrayList values, int sample, float blend) {

        float from = values.getFloat(sample);

        if (sample + 1 >= values.size())
            return from;

        float delta = values.getFloat(sample + 1) - from;

        delta -= RecorderSetting.RECORDER_FULL_TURN_DEGREES
                * Math.round(delta / RecorderSetting.RECORDER_FULL_TURN_DEGREES);

        return from + delta * blend;
    }

    // Place \\

    public static void resolvePlace(
            WorldHandle worldHandle,
            RecordingTrackStruct recordingTrackStruct,
            int sample,
            float blend,
            WorldPositionStruct outWorldPositionStruct) {

        long chunkCoordinate = recordingTrackStruct.getChunkCoordinate(sample);
        float x = recordingTrackStruct.getPositionX(sample);
        float y = recordingTrackStruct.getPositionY(sample);
        float z = recordingTrackStruct.getPositionZ(sample);

        if (blend > 0f && sample + 1 < recordingTrackStruct.size()) {

            long delta = WorldWrapUtility.unwrapToGridCoordinate(
                    worldHandle,
                    chunkCoordinate,
                    recordingTrackStruct.getChunkCoordinate(sample + 1));
            float toX =
                    recordingTrackStruct.getPositionX(sample + 1)
                            + Coordinate2Long.unpackX(delta) * EngineSetting.CHUNK_SIZE;
            float toZ =
                    recordingTrackStruct.getPositionZ(sample + 1)
                            + Coordinate2Long.unpackY(delta) * EngineSetting.CHUNK_SIZE;

            x += (toX - x) * blend;
            y += (recordingTrackStruct.getPositionY(sample + 1) - y) * blend;
            z += (toZ - z) * blend;
        }

        outWorldPositionStruct.getPosition().set(x, y, z);
        outWorldPositionStruct.setChunkCoordinate(chunkCoordinate);
        WorldPositionUtility.settleChunk(worldHandle, outWorldPositionStruct);
    }
}
