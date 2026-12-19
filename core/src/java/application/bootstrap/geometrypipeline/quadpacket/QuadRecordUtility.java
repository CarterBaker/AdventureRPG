package application.bootstrap.geometrypipeline.quadpacket;

import application.bootstrap.geometrypipeline.GeometrySetting;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public final class QuadRecordUtility extends EngineUtility {

    /*
     * Packing for the quad record layouts terrain and water draw from (see
     * the Quad Records group in EngineSetting). Stateless, so every builder
     * thread packs through it at once. A record's position word is the one
     * place merges touch, so its packing and a merge's shift share one
     * definition.
     */

    // Settings

    // Position \\

    public static int packPosition(int subX, int subY, int subZ) {
        return subX | (subZ << GeometrySetting.QUAD_RECORD_POSITION_Z_SHIFT)
                | (subY << GeometrySetting.QUAD_RECORD_POSITION_Y_SHIFT);
    }

    // Stream \\

    public static void addWords(IntArrayList records, int first, int second, int third, int fourth) {

        records.add(first | (second << GeometrySetting.QUAD_RECORD_STREAM_WORD_BITS));
        records.add((second >>> GeometrySetting.QUAD_RECORD_STREAM_SECOND_LOW_SHIFT)
                | (third << GeometrySetting.QUAD_RECORD_STREAM_SECOND_HIGH_SHIFT));
        records.add((third >>> GeometrySetting.QUAD_RECORD_STREAM_THIRD_LOW_SHIFT)
                | (fourth << GeometrySetting.QUAD_RECORD_STREAM_THIRD_HIGH_SHIFT));
    }

    // Liquid \\

    public static int packLiquid(
            int face,
            int sizeA,
            int sizeB,
            int level,
            boolean tidalSurface,
            byte flow,
            int fall) {
        return face
                | ((sizeA - 1) << GeometrySetting.QUAD_RECORD_LIQUID_SIZE_A_SHIFT)
                | ((sizeB - 1) << GeometrySetting.QUAD_RECORD_LIQUID_SIZE_B_SHIFT)
                | (level << GeometrySetting.QUAD_RECORD_LIQUID_LEVEL_SHIFT)
                | ((tidalSurface ? 1 : 0) << GeometrySetting.QUAD_RECORD_LIQUID_TIDAL_SHIFT)
                | (flow << GeometrySetting.QUAD_RECORD_LIQUID_FLOW_SHIFT)
                | (fall << GeometrySetting.QUAD_RECORD_LIQUID_FALL_SHIFT);
    }
}
