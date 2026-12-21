package application.bootstrap.worldpipeline.util;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.GlobeChartStruct;
import application.bootstrap.worldpipeline.world.GlobeFrameStruct;
import application.bootstrap.worldpipeline.world.GlobeTexelStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Double;

public final class GlobeUtility extends EngineUtility {

    /*
     * The geometry of a globe world. Its block grid is a cube of six square
     * faces in the standard cube map order (+X, -X, +Y, -Y, +Z, -Z), each a
     * flat grid whose x runs along the face's s axis, whose z runs along its
     * t axis and whose up is its outward normal, so every face is right handed
     * as the engine's own axes are. A chunk or block coordinate packs its face
     * into x, the faces laid a stride of spans apart with a span of margin
     * around each, so a place measured a little past a face's edge still names
     * the face it was measured from and folds onto the face it truly lies on.
     * A place on a face is bent onto the ball by the equal-angle
     * mapping, which keeps cells close to the same size across the face, and
     * turned by the world's cube rotation into the globe's own frame, whose +Y
     * is the north pole and whose longitude runs from +Z toward +X; its
     * latitude, longitude and the heading of true north against the grid all
     * read from that direction. A grid works in a flat chart of the cube laid
     * out from an anchor cell: a step from the anchor is laid on the anchor's
     * face and folded over each edge it crosses onto the face beyond, the
     * step's axes turning by whole quarter turns as they fold. Beyond a face's
     * corner, where only three faces meet, the fold crosses first the edge on
     * the near side of the ray from the anchor through that corner, so the one
     * cut through the chart runs straight away from the anchor. The world's
     * images are a cube map of the globe in its own frame, laid on the same
     * face basis unturned, read where a direction falls by the standard cube
     * map rule; a texel past an image face's edge is the one its centre's
     * direction falls on, so filtering runs across image faces seamlessly.
     */

    // Face Basis

    // Span \\

    public static int getFaceBlocks(WorldHandle worldHandle) {
        return worldHandle.getWorldScale().y;
    }

    public static int getFaceChunks(WorldHandle worldHandle) {
        return worldHandle.getWorldScale().y / EngineSetting.CHUNK_SIZE;
    }

    // Layout \\

    public static int faceOf(long canonicalX, int span) {
        return (int) Math.floorDiv(
                canonicalX + (long) span * WorldSetting.GLOBE_FACE_MARGIN_SPANS,
                (long) span * WorldSetting.GLOBE_FACE_STRIDE_SPANS);
    }

    public static int faceOf(double canonicalX, int span) {
        return (int) Math.floor((canonicalX + (double) span * WorldSetting.GLOBE_FACE_MARGIN_SPANS)
                / ((double) span * WorldSetting.GLOBE_FACE_STRIDE_SPANS));
    }

    public static long faceOriginX(int face, int span) {
        return (long) face * span * WorldSetting.GLOBE_FACE_STRIDE_SPANS;
    }

    // Chart \\

    // The frame of one chart cell
    public static void resolveChartCell(
            int span,
            GlobeChartStruct globeChartStruct,
            long chartCell,
            GlobeFrameStruct globeFrameStruct) {

        long anchorCanonical = globeChartStruct.getAnchorCanonical();
        int anchorTurns = globeChartStruct.getAnchorTurns();
        int deltaX = Coordinate2Long.unpackX(chartCell) - Coordinate2Long.unpackX(globeChartStruct.getAnchorChunk());
        int deltaZ = Coordinate2Long.unpackY(chartCell) - Coordinate2Long.unpackY(globeChartStruct.getAnchorChunk());

        int face = faceOf(Coordinate2Long.unpackX(anchorCanonical), span);
        int anchorU = (int) (Coordinate2Long.unpackX(anchorCanonical) - faceOriginX(face, span));
        int anchorV = Coordinate2Long.unpackY(anchorCanonical);
        int stepU = turnX(deltaX, deltaZ, anchorTurns);
        int stepV = turnZ(deltaX, deltaZ, anchorTurns);

        foldPoint(
                span,
                face,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * (anchorU + stepU) + 1.0 - span,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * (anchorV + stepV) + 1.0 - span,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * anchorU + 1.0 - span,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * anchorV + 1.0 - span,
                anchorTurns,
                globeFrameStruct);

        int u = (int) Math.round((globeFrameStruct.getFoldA() - 1.0 + span) * EngineSetting.HALF_DOUBLE);
        int v = (int) Math.round((globeFrameStruct.getFoldB() - 1.0 + span) * EngineSetting.HALF_DOUBLE);

        globeFrameStruct.set(
                Coordinate2Long.pack((int) (faceOriginX(globeFrameStruct.getFace(), span) + u), v),
                globeFrameStruct.getTurns());
    }

    public static void foldPoint(
            int span,
            int face,
            double a,
            double b,
            double referenceA,
            double referenceB,
            int turns,
            GlobeFrameStruct globeFrameStruct) {

        if (Math.abs(a) <= span && Math.abs(b) <= span) {
            globeFrameStruct.setFold(face, a, b, turns & EngineSetting.QUARTER_TURN_MASK);
            return;
        }

        int axisU = turnX(1, 0, turns);
        int axisV = turnZ(1, 0, turns);
        int[] normal = WorldSetting.GLOBE_FACE_NORMAL[face];
        int[] axisS = WorldSetting.GLOBE_FACE_S[face];
        int[] axisT = WorldSetting.GLOBE_FACE_T[face];
        int carriedX = axisU * axisS[0] + axisV * axisT[0];
        int carriedY = axisU * axisS[1] + axisV * axisT[1];
        int carriedZ = axisU * axisS[EngineSetting.AXIS_Z] + axisV * axisT[EngineSetting.AXIS_Z];
        boolean first = true;

        while (Math.abs(a) > span || Math.abs(b) > span) {

            boolean foldS = Math.abs(a) > span
                    && (Math.abs(b) <= span || !first || prefersFoldS(span, referenceA, referenceB, a, b));
            int sign = foldS ? (a > 0.0 ? 1 : -1) : (b > 0.0 ? 1 : -1);
            double remainder = EngineSetting.HALVES_PER_WHOLE_DOUBLE * span - Math.abs(foldS ? a : b);
            int[] crossed = foldS ? axisS : axisT;
            int[] kept = foldS ? axisT : axisS;
            double keptOffset = foldS ? b : a;
            int nextFace = findFace(sign * crossed[EngineSetting.AXIS_X], sign * crossed[EngineSetting.AXIS_Y],
                    sign * crossed[EngineSetting.AXIS_Z]);

            double pointX = remainder * normal[0] + keptOffset * kept[0];
            double pointY = remainder * normal[1] + keptOffset * kept[1];
            double pointZ = remainder * normal[EngineSetting.AXIS_Z] + keptOffset * kept[EngineSetting.AXIS_Z];

            int carriedKept = carriedX * kept[EngineSetting.AXIS_X] + carriedY * kept[EngineSetting.AXIS_Y]
                    + carriedZ * kept[EngineSetting.AXIS_Z];
            int carriedCrossed = sign
                    * (carriedX * crossed[EngineSetting.AXIS_X] + carriedY * crossed[EngineSetting.AXIS_Y]
                    + carriedZ * crossed[EngineSetting.AXIS_Z]);
            int nextCarriedX = carriedKept * kept[0] - carriedCrossed * normal[0];
            int nextCarriedY = carriedKept * kept[1] - carriedCrossed * normal[1];
            int nextCarriedZ = carriedKept * kept[EngineSetting.AXIS_Z] - carriedCrossed * normal[EngineSetting.AXIS_Z];

            face = nextFace;
            normal = WorldSetting.GLOBE_FACE_NORMAL[face];
            axisS = WorldSetting.GLOBE_FACE_S[face];
            axisT = WorldSetting.GLOBE_FACE_T[face];
            a = pointX * axisS[EngineSetting.AXIS_X] + pointY * axisS[EngineSetting.AXIS_Y]
                    + pointZ * axisS[EngineSetting.AXIS_Z];
            b = pointX * axisT[EngineSetting.AXIS_X] + pointY * axisT[EngineSetting.AXIS_Y]
                    + pointZ * axisT[EngineSetting.AXIS_Z];
            carriedX = nextCarriedX;
            carriedY = nextCarriedY;
            carriedZ = nextCarriedZ;
            first = false;
        }

        globeFrameStruct.setFold(
                face,
                a,
                b,
                toTurns(
                        carriedX * axisS[EngineSetting.AXIS_X] + carriedY * axisS[EngineSetting.AXIS_Y]
                        + carriedZ * axisS[EngineSetting.AXIS_Z],
                        carriedX * axisT[EngineSetting.AXIS_X] + carriedY * axisT[EngineSetting.AXIS_Y]
                        + carriedZ * axisT[EngineSetting.AXIS_Z]));
    }

    // Places \\

    public static void foldBlock(
            WorldHandle worldHandle,
            double blockX,
            double blockZ,
            GlobeFrameStruct globeFrameStruct) {

        int span = getFaceBlocks(worldHandle);
        int face = faceOf(blockX, span);

        foldPoint(span, face, EngineSetting.HALVES_PER_WHOLE_DOUBLE * (blockX - faceOriginX(face, span)) - span,
                EngineSetting.HALVES_PER_WHOLE_DOUBLE * blockZ - span, 0.0, 0.0, 0, globeFrameStruct);
    }

    public static double toFoldedX(WorldHandle worldHandle, GlobeFrameStruct foldGlobeFrameStruct) {

        int span = getFaceBlocks(worldHandle);

        return faceOriginX(foldGlobeFrameStruct.getFace(), span)
                + (foldGlobeFrameStruct.getFoldA() + span) * EngineSetting.HALF_DOUBLE;
    }

    public static double toFoldedZ(WorldHandle worldHandle, GlobeFrameStruct foldGlobeFrameStruct) {
        return (foldGlobeFrameStruct.getFoldB() + getFaceBlocks(worldHandle)) * EngineSetting.HALF_DOUBLE;
    }

    public static void unfoldBlock(
            WorldHandle worldHandle,
            int referenceFace,
            double blockX,
            double blockZ,
            GlobeFrameStruct globeFrameStruct) {

        int span = getFaceBlocks(worldHandle);
        int face = faceOf(blockX, span);
        double a = EngineSetting.HALVES_PER_WHOLE_DOUBLE * (blockX - faceOriginX(face, span)) - span;
        double b = EngineSetting.HALVES_PER_WHOLE_DOUBLE * blockZ - span;

        int[] normal = WorldSetting.GLOBE_FACE_NORMAL[face];
        int[] reference = WorldSetting.GLOBE_FACE_NORMAL[referenceFace];
        int facing = normal[EngineSetting.AXIS_X] * reference[EngineSetting.AXIS_X]
                + normal[EngineSetting.AXIS_Y] * reference[EngineSetting.AXIS_Y]
                + normal[EngineSetting.AXIS_Z] * reference[EngineSetting.AXIS_Z];

        if (face == referenceFace || facing != 0) {
            globeFrameStruct.setFold(face, a, b, 0);
            return;
        }

        int[] axisS = WorldSetting.GLOBE_FACE_S[face];
        int[] axisT = WorldSetting.GLOBE_FACE_T[face];
        double pointX = a * axisS[0] + b * axisT[0];
        double pointY = a * axisS[1] + b * axisT[1];
        double pointZ = a * axisS[EngineSetting.AXIS_Z] + b * axisT[EngineSetting.AXIS_Z];
        double along = pointX * reference[EngineSetting.AXIS_X] + pointY * reference[EngineSetting.AXIS_Y]
                + pointZ * reference[EngineSetting.AXIS_Z];
        double outward = EngineSetting.HALVES_PER_WHOLE_DOUBLE * span - along;
        double unfoldedX = pointX - along * reference[0] + outward * normal[0];
        double unfoldedY = pointY - along * reference[1] + outward * normal[1];
        double unfoldedZ = pointZ - along * reference[EngineSetting.AXIS_Z] + outward * normal[EngineSetting.AXIS_Z];
        int[] referenceS = WorldSetting.GLOBE_FACE_S[referenceFace];
        int[] referenceT = WorldSetting.GLOBE_FACE_T[referenceFace];

        globeFrameStruct.setFold(
                referenceFace,
                unfoldedX * referenceS[EngineSetting.AXIS_X] + unfoldedY * referenceS[EngineSetting.AXIS_Y]
                + unfoldedZ * referenceS[EngineSetting.AXIS_Z],
                unfoldedX * referenceT[EngineSetting.AXIS_X] + unfoldedY * referenceT[EngineSetting.AXIS_Y]
                + unfoldedZ * referenceT[EngineSetting.AXIS_Z],
                0);
    }

    public static boolean isNearCorner(int span, long canonicalCell, int reach) {

        int face = faceOf(Coordinate2Long.unpackX(canonicalCell), span);
        int u = (int) (Coordinate2Long.unpackX(canonicalCell) - faceOriginX(face, span));
        int v = Coordinate2Long.unpackY(canonicalCell);

        return Math.min(u, span - 1 - u) <= reach && Math.min(v, span - 1 - v) <= reach;
    }

    private static boolean prefersFoldS(int span, double referenceA, double referenceB, double a, double b) {

        double signA = a > 0.0 ? 1.0 : -1.0;
        double signB = b > 0.0 ? 1.0 : -1.0;
        double towardA = signA * span - referenceA;
        double towardB = signB * span - referenceB;
        double side = towardA * (b - signB * span) - towardB * (a - signA * span);

        return side == 0.0 || Math.signum(side) == Math.signum(-towardB * signA);
    }

    private static int findFace(int normalX, int normalY, int normalZ) {

        for (int face = 0; face < WorldSetting.GLOBE_FACE_COUNT; face++) {

            int[] normal = WorldSetting.GLOBE_FACE_NORMAL[face];

            if (normal[EngineSetting.AXIS_X] == normalX && normal[EngineSetting.AXIS_Y] == normalY
                    && normal[EngineSetting.AXIS_Z] == normalZ)
                return face;
        }

        return throwException("No globe face has the normal (" + normalX + ", " + normalY + ", " + normalZ + ").");
    }

    // Turns \\

    public static int turnCellX(int x, int z, int turns, int size) {
        return (turnX(EngineSetting.HALVES_PER_WHOLE * x + 1 - size, EngineSetting.HALVES_PER_WHOLE * z + 1 - size,
                turns) + size - 1) / EngineSetting.HALVES_PER_WHOLE;
    }

    public static int turnCellZ(int x, int z, int turns, int size) {
        return (turnZ(EngineSetting.HALVES_PER_WHOLE * x + 1 - size, EngineSetting.HALVES_PER_WHOLE * z + 1 - size,
                turns) + size - 1) / EngineSetting.HALVES_PER_WHOLE;
    }

    public static int turnX(int x, int z, int turns) {

        int quarter = turns & EngineSetting.QUARTER_TURN_MASK;

        return x * EngineSetting.QUARTER_TURN_COSINES[quarter] - z * EngineSetting.QUARTER_TURN_SINES[quarter];
    }

    public static int turnZ(int x, int z, int turns) {

        int quarter = turns & EngineSetting.QUARTER_TURN_MASK;

        return x * EngineSetting.QUARTER_TURN_SINES[quarter] + z * EngineSetting.QUARTER_TURN_COSINES[quarter];
    }

    public static double turnX(double x, double z, int turns) {

        int quarter = turns & EngineSetting.QUARTER_TURN_MASK;

        return x * EngineSetting.QUARTER_TURN_COSINES[quarter] - z * EngineSetting.QUARTER_TURN_SINES[quarter];
    }

    public static double turnZ(double x, double z, int turns) {

        int quarter = turns & EngineSetting.QUARTER_TURN_MASK;

        return x * EngineSetting.QUARTER_TURN_SINES[quarter] + z * EngineSetting.QUARTER_TURN_COSINES[quarter];
    }

    private static int toTurns(int carriedS, int carriedT) {

        if (carriedS > 0)
            return 0;

        if (carriedT > 0)
            return 1;

        return carriedS < 0 ? EngineSetting.HALF_TURN_QUARTERS : EngineSetting.THREE_QUARTER_TURN_QUARTERS;
    }

    // Cube Rotation \\

    public static void resolveGlobeFromCube(Vector3 degrees, Matrix3Double out) {

        double cx = Math.cos(Math.toRadians(degrees.x));
        double sx = Math.sin(Math.toRadians(degrees.x));
        double cy = Math.cos(Math.toRadians(degrees.y));
        double sy = Math.sin(Math.toRadians(degrees.y));
        double cz = Math.cos(Math.toRadians(degrees.z));
        double sz = Math.sin(Math.toRadians(degrees.z));

        out.set(
                cy * cz + sy * sx * sz, -cy * sz + sy * sx * cz, sy * cx,
                cx * sz, cx * cz, -sx,
                -sy * cz + cy * sx * sz, sy * sz + cy * sx * cz, cy * cx);
    }

    // Direction \\

    public static void resolveDirection(WorldHandle worldHandle, double blockX, double blockZ, Vector3Double out) {

        int faceBlocks = getFaceBlocks(worldHandle);
        int face = faceOf(blockX, faceBlocks);

        resolveFaceDirection(worldHandle, face, blockX - faceOriginX(face, faceBlocks), blockZ, out);
    }

    public static void resolveFaceDirection(WorldHandle worldHandle, int face, double u, double v, Vector3Double out) {

        int faceBlocks = getFaceBlocks(worldHandle);

        resolveTangentDirection(
                worldHandle, face, toFaceTangent(faceBlocks, u), toFaceTangent(faceBlocks, v), out);
    }

    public static double toFaceTangent(int faceBlocks, double faceCoordinate) {
        return Math.tan(WorldSetting.GLOBE_QUARTER_PI
                * (EngineSetting.SIGNED_UNIT_SPAN_DOUBLE * faceCoordinate / faceBlocks - 1.0));
    }

    public static void resolveTangentDirection(
            WorldHandle worldHandle,
            int face,
            double s,
            double t,
            Vector3Double out) {

        int[] normal = WorldSetting.GLOBE_FACE_NORMAL[face];
        int[] axisS = WorldSetting.GLOBE_FACE_S[face];
        int[] axisT = WorldSetting.GLOBE_FACE_T[face];

        rotate(
                worldHandle.getGlobeFromCube(),
                normal[0] + s * axisS[0] + t * axisT[0],
                normal[1] + s * axisS[1] + t * axisT[1],
                normal[EngineSetting.AXIS_Z] + s * axisS[EngineSetting.AXIS_Z] + t * axisT[EngineSetting.AXIS_Z],
                out);
        out.normalize();
    }

    public static double getRadiusBlocks(WorldHandle worldHandle) {
        return EngineSetting.HALVES_PER_WHOLE_DOUBLE * getFaceBlocks(worldHandle) / Math.PI;
    }

    public static double resolvePlanetRadiusBlocks(WorldHandle worldHandle) {

        if (worldHandle.isGlobe())
            return getRadiusBlocks(worldHandle);

        return worldHandle.getWorldScale().x / EngineSetting.FULL_TURN_RADIANS_DOUBLE;
    }

    public static void resolveChunkDirection(WorldHandle worldHandle, long chunkCoordinate, Vector3Double out) {
        resolveDirection(
                worldHandle,
                (Coordinate2Long.unpackX(chunkCoordinate) + EngineSetting.CELL_CENTER_OFFSET_DOUBLE)
                * EngineSetting.CHUNK_SIZE,
                (Coordinate2Long.unpackY(chunkCoordinate) + EngineSetting.CELL_CENTER_OFFSET_DOUBLE)
                * EngineSetting.CHUNK_SIZE,
                out);
    }

    // Image \\

    public static void locateTexel(double x, double y, double z, int faceTexels, GlobeTexelStruct globeTexelStruct) {

        double absoluteX = Math.abs(x);
        double absoluteY = Math.abs(y);
        double absoluteZ = Math.abs(z);
        int face;

        if (absoluteX >= absoluteY && absoluteX >= absoluteZ)
            face = x > 0.0 ? WorldSetting.GLOBE_FACE_POSITIVE_X : WorldSetting.GLOBE_FACE_NEGATIVE_X;
        else if (absoluteY >= absoluteZ)
            face = y > 0.0 ? WorldSetting.GLOBE_FACE_POSITIVE_Y : WorldSetting.GLOBE_FACE_NEGATIVE_Y;
        else
            face = z > 0.0 ? WorldSetting.GLOBE_FACE_POSITIVE_Z : WorldSetting.GLOBE_FACE_NEGATIVE_Z;

        int[] normal = WorldSetting.GLOBE_FACE_NORMAL[face];
        int[] axisS = WorldSetting.GLOBE_FACE_S[face];
        int[] axisT = WorldSetting.GLOBE_FACE_T[face];
        double major = normal[EngineSetting.AXIS_X] * x + normal[EngineSetting.AXIS_Y] * y
                + normal[EngineSetting.AXIS_Z] * z;
        double s = (axisS[EngineSetting.AXIS_X] * x + axisS[EngineSetting.AXIS_Y] * y + axisS[EngineSetting.AXIS_Z] * z)
                / major;
        double t = (axisT[EngineSetting.AXIS_X] * x + axisT[EngineSetting.AXIS_Y] * y + axisT[EngineSetting.AXIS_Z] * z)
                / major;

        globeTexelStruct.set(face, (s + 1.0) * EngineSetting.HALF_DOUBLE * faceTexels,
                (t + 1.0) * EngineSetting.HALF_DOUBLE * faceTexels);
    }

    public static long resolveImagePixel(
            int faceTexels,
            int face,
            int texelX,
            int texelY,
            GlobeTexelStruct globeTexelStruct) {

        if (texelX >= 0 && texelX < faceTexels && texelY >= 0 && texelY < faceTexels)
            return Coordinate2Long.pack(face * faceTexels + texelX, texelY);

        double s = EngineSetting.SIGNED_UNIT_SPAN_DOUBLE * (texelX + EngineSetting.CELL_CENTER_OFFSET_DOUBLE)
                / faceTexels - 1.0;
        double t = EngineSetting.SIGNED_UNIT_SPAN_DOUBLE * (texelY + EngineSetting.CELL_CENTER_OFFSET_DOUBLE)
                / faceTexels - 1.0;
        int[] normal = WorldSetting.GLOBE_FACE_NORMAL[face];
        int[] axisS = WorldSetting.GLOBE_FACE_S[face];
        int[] axisT = WorldSetting.GLOBE_FACE_T[face];

        locateTexel(
                normal[0] + s * axisS[0] + t * axisT[0],
                normal[1] + s * axisS[1] + t * axisT[1],
                normal[EngineSetting.AXIS_Z] + s * axisS[EngineSetting.AXIS_Z] + t * axisT[EngineSetting.AXIS_Z],
                faceTexels,
                globeTexelStruct);

        int x = Math.max(0, Math.min(faceTexels - 1, (int) Math.floor(globeTexelStruct.getX())));
        int y = Math.max(0, Math.min(faceTexels - 1, (int) Math.floor(globeTexelStruct.getY())));

        return Coordinate2Long.pack(globeTexelStruct.getFace() * faceTexels + x, y);
    }

    public static void locateBlock(
            WorldHandle worldHandle,
            double x,
            double y,
            double z,
            GlobeTexelStruct globeTexelStruct) {

        Matrix3Double globeFromCube = worldHandle.getGlobeFromCube();
        double cubeX = globeFromCube.getM00() * x + globeFromCube.getM10() * y + globeFromCube.getM20() * z;
        double cubeY = globeFromCube.getM01() * x + globeFromCube.getM11() * y + globeFromCube.getM21() * z;
        double cubeZ = globeFromCube.getM02() * x + globeFromCube.getM12() * y + globeFromCube.getM22() * z;
        int faceBlocks = getFaceBlocks(worldHandle);

        locateTexel(cubeX, cubeY, cubeZ, faceBlocks, globeTexelStruct);

        double s = Math.atan(EngineSetting.SIGNED_UNIT_SPAN_DOUBLE * globeTexelStruct.getX() / faceBlocks - 1.0)
                / WorldSetting.GLOBE_QUARTER_PI;
        double t = Math.atan(EngineSetting.SIGNED_UNIT_SPAN_DOUBLE * globeTexelStruct.getY() / faceBlocks - 1.0)
                / WorldSetting.GLOBE_QUARTER_PI;

        globeTexelStruct.set(globeTexelStruct.getFace(), (s + 1.0) * EngineSetting.HALF_DOUBLE * faceBlocks,
                (t + 1.0) * EngineSetting.HALF_DOUBLE * faceBlocks);
    }

    public static void resolveImageDirection(int faceTexels, double imageX, double imageY, Vector3Double out) {

        int face = Math.max(0, Math.min(WorldSetting.GLOBE_FACE_COUNT - 1, (int) Math.floor(imageX / faceTexels)));
        double s = EngineSetting.SIGNED_UNIT_SPAN_DOUBLE * (imageX - face * faceTexels) / faceTexels - 1.0;
        double t = EngineSetting.SIGNED_UNIT_SPAN_DOUBLE * imageY / faceTexels - 1.0;
        int[] normal = WorldSetting.GLOBE_FACE_NORMAL[face];
        int[] axisS = WorldSetting.GLOBE_FACE_S[face];
        int[] axisT = WorldSetting.GLOBE_FACE_T[face];

        out.set(
                normal[0] + s * axisS[0] + t * axisT[0],
                normal[1] + s * axisS[1] + t * axisT[1],
                normal[EngineSetting.AXIS_Z] + s * axisS[EngineSetting.AXIS_Z] + t * axisT[EngineSetting.AXIS_Z]);
    }

    public static boolean unfoldImageTexel(
            int faceTexels,
            int face,
            double imageX,
            double imageY,
            Vector3Double scratch,
            GlobeTexelStruct globeTexelStruct) {

        resolveImageDirection(faceTexels, imageX, imageY, scratch);

        int[] normal = WorldSetting.GLOBE_FACE_NORMAL[face];
        int[] axisS = WorldSetting.GLOBE_FACE_S[face];
        int[] axisT = WorldSetting.GLOBE_FACE_T[face];
        double major = normal[EngineSetting.AXIS_X] * scratch.x + normal[EngineSetting.AXIS_Y] * scratch.y
                + normal[EngineSetting.AXIS_Z] * scratch.z;

        if (major <= 0.0)
            return false;

        double s = (axisS[EngineSetting.AXIS_X] * scratch.x + axisS[EngineSetting.AXIS_Y] * scratch.y
                + axisS[EngineSetting.AXIS_Z] * scratch.z) / major;
        double t = (axisT[EngineSetting.AXIS_X] * scratch.x + axisT[EngineSetting.AXIS_Y] * scratch.y
                + axisT[EngineSetting.AXIS_Z] * scratch.z) / major;

        globeTexelStruct.set(face, (s + 1.0) * EngineSetting.HALF_DOUBLE * faceTexels,
                (t + 1.0) * EngineSetting.HALF_DOUBLE * faceTexels);

        return true;
    }

    // Location \\

    public static double resolveLatitudeFactor(Vector3Double direction) {
        return Math.asin(Math.max(-1.0, Math.min(1.0, direction.y))) / EngineSetting.QUARTER_TURN_RADIANS_DOUBLE;
    }

    public static double resolveLongitudeFraction(Vector3Double direction) {

        double fraction = Math.atan2(direction.x, direction.z) / EngineSetting.FULL_TURN_RADIANS_DOUBLE;

        return fraction < 0.0 ? fraction + 1.0 : fraction;
    }

    public static double resolveNorthHeading(WorldHandle worldHandle, long chunkCoordinate, Vector3Double direction) {
        return resolveFaceNorthHeading(
                worldHandle, faceOf(Coordinate2Long.unpackX(chunkCoordinate), getFaceChunks(worldHandle)), direction);
    }

    public static double resolveBlockNorthHeading(
            WorldHandle worldHandle,
            double blockX,
            double blockZ,
            Vector3Double scratch) {

        resolveDirection(worldHandle, blockX, blockZ, scratch);

        return resolveFaceNorthHeading(worldHandle, faceOf(blockX, getFaceBlocks(worldHandle)), scratch);
    }

    private static double resolveFaceNorthHeading(WorldHandle worldHandle, int face, Vector3Double direction) {

        int[] axisT = WorldSetting.GLOBE_FACE_T[face];
        Matrix3Double globeFromCube = worldHandle.getGlobeFromCube();

        double tx = globeFromCube.getM00() * axisT[0] + globeFromCube.getM01() * axisT[1]
                + globeFromCube.getM02() * axisT[EngineSetting.AXIS_Z];
        double ty = globeFromCube.getM10() * axisT[0] + globeFromCube.getM11() * axisT[1]
                + globeFromCube.getM12() * axisT[EngineSetting.AXIS_Z];
        double tz = globeFromCube.getM20() * axisT[0] + globeFromCube.getM21() * axisT[1]
                + globeFromCube.getM22() * axisT[EngineSetting.AXIS_Z];
        double along = tx * direction.x + ty * direction.y + tz * direction.z;

        tx -= along * direction.x;
        ty -= along * direction.y;
        tz -= along * direction.z;

        double xx = direction.y * tz - direction.z * ty;
        double xy = direction.z * tx - direction.x * tz;
        double xz = direction.x * ty - direction.y * tx;

        double northX = -direction.y * direction.x;
        double northY = 1.0 - direction.y * direction.y;
        double northZ = -direction.y * direction.z;

        return Math.atan2(
                northX * xx + northY * xy + northZ * xz,
                northX * tx + northY * ty + northZ * tz);
    }

    // Math \\

    private static void rotate(Matrix3Double matrix, double x, double y, double z, Vector3Double out) {
        out.set(
                matrix.getM00() * x + matrix.getM01() * y + matrix.getM02() * z,
                matrix.getM10() * x + matrix.getM11() * y + matrix.getM12() * z,
                matrix.getM20() * x + matrix.getM21() * y + matrix.getM22() * z);
    }
}
