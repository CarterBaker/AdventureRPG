package engine.util.mathematics.extras;

import engine.root.EngineUtility;

public class NormalUtility extends EngineUtility {

    /*
     * The flat unit normal of a quad, from the cross product of its two diagonals, which holds for a quad bent out of
     * its plane as well as a flat one and for a triangle whose fourth corner repeats its third. The corners are four
     * points of three floats each, first to fourth in winding order; a quad with no area gives the zero vector. It
     * holds no state and allocates nothing.
     */

    // Corner
    private static final int FIRST_CORNER = 0;
    private static final int SECOND_CORNER = 3;
    private static final int THIRD_CORNER = 6;
    private static final int FOURTH_CORNER = 9;
    private static final int Y = 1;
    private static final int Z = 2;

    // Quad \\

    public static void resolveQuadNormal(float[] corners, float[] normal) {

        float firstX = corners[THIRD_CORNER] - corners[FIRST_CORNER];
        float firstY = corners[THIRD_CORNER + Y] - corners[FIRST_CORNER + Y];
        float firstZ = corners[THIRD_CORNER + Z] - corners[FIRST_CORNER + Z];
        float secondX = corners[FOURTH_CORNER] - corners[SECOND_CORNER];
        float secondY = corners[FOURTH_CORNER + Y] - corners[SECOND_CORNER + Y];
        float secondZ = corners[FOURTH_CORNER + Z] - corners[SECOND_CORNER + Z];
        float normalX = firstY * secondZ - firstZ * secondY;
        float normalY = firstZ * secondX - firstX * secondZ;
        float normalZ = firstX * secondY - firstY * secondX;
        float length = (float) Math.sqrt(normalX * normalX + normalY * normalY + normalZ * normalZ);
        float scale = length > 0f ? 1f / length : 0f;

        normal[0] = normalX * scale;
        normal[Y] = normalY * scale;
        normal[Z] = normalZ * scale;
    }
}
