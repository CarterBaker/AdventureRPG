package application.bootstrap.universepipeline.starmanager;

import java.nio.FloatBuffer;

import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.star.StarGridStruct;
import application.bootstrap.universepipeline.universe.StarSystemStruct;
import application.bootstrap.universepipeline.universemanager.UniverseManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.mathematics.curves.CurveUtility;
import engine.util.mathematics.extras.RandomUtility;
import engine.util.mathematics.vectors.Vector3Double;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class StarDealBranch extends BranchPackage {

    /*
     * Deals the stars of the universe as they stand from one place. Space is
     * laid out in cubes, one star to a cube, whose place, light and tone are
     * drawn from the universe's seed and the cube's own place, so a star is
     * always found again where it was and the sky never ends. It is laid out
     * on several levels, each twice as wide as the one before with stars four
     * times as bright: dim stars stand close together and are only seen from
     * near by, great ones are rare and seen from afar, and every level gives
     * the sky about as many. A star is as bright as its light over the square
     * of its distance, so a flight to another star system slides the near ones
     * across the sky and hardly moves the far. The star systems of the
     * universe are among them at their true places, never too faint to steer
     * by, all but the one flown in, whose star is the sun. The sky is written
     * as a cube of cells round the eye, which the shaders read at the cell
     * they look into: a fine one of points, a cell holding the brightest star
     * in it, and a coarse one of the few brightest, drawn as pictures, a cell
     * holding several. A star at the edge of its cell is written into every
     * cell its light reaches.
     */

    // Internal
    private UniverseManager universeManager;

    // Grids
    private StarGridStruct fieldStarGridStruct;
    private StarGridStruct brightStarGridStruct;

    // Sky
    private FloatBuffer pixels;
    private double eyeX;
    private double eyeY;
    private double eyeZ;
    private double nearest;

    // Scratch
    private int[] writtenCells;

    // Internal \\

    @Override
    protected void create() {

        // Grids
        this.fieldStarGridStruct = new StarGridStruct(
                UniverseSetting.STAR_FIELD_CELLS, 0, 1, UniverseSetting.STAR_FIELD_EDGE);
        this.brightStarGridStruct = new StarGridStruct(
                UniverseSetting.STAR_BRIGHT_CELLS, UniverseSetting.STAR_FIELD_CELLS,
                UniverseSetting.STAR_BRIGHT_SLOTS, UniverseSetting.STAR_BRIGHT_EDGE);

        // Scratch
        this.writtenCells = new int[UniverseSetting.STAR_CELL_CORNERS];
    }

    @Override
    protected void get() {
        this.universeManager = get(UniverseManager.class);
    }

    // Deal \\

    double deal(Vector3Double place, FloatBuffer pixels) {

        this.pixels = pixels;
        this.eyeX = place.x;
        this.eyeY = place.y;
        this.eyeZ = place.z;
        this.nearest = Double.MAX_VALUE;

        for (int i = 0; i < UniverseSetting.STAR_SKY_FLOATS; i++)
            pixels.put(i, 0f);

        ObjectArrayList<StarSystemStruct> starSystemStructs = universeManager.getStarSystems();

        for (int i = 0; i < starSystemStructs.size(); i++)
            dealSystem(starSystemStructs.get(i));

        for (int level = 0; level < UniverseSetting.STAR_LEVELS; level++)
            dealLevel(level);

        return nearest;
    }

    private void dealSystem(StarSystemStruct starSystemStruct) {

        Vector3Double place = starSystemStruct.getPlace();
        double x = place.x - eyeX;
        double y = place.y - eyeY;
        double z = place.z - eyeZ;
        double distance = Math.sqrt(x * x + y * y + z * z);

        if (distance <= UniverseSetting.STAR_SIGHT_FIRST_LIGHT_YEARS) {
            nearest = Math.min(
                    nearest,
                    Math.max(
                            UniverseSetting.STAR_SIGHT_FIRST_LIGHT_YEARS - distance,
                            UniverseSetting.STAR_SIGHT_FIRST_LIGHT_YEARS * UniverseSetting.STAR_DRIFT_ANGLE)
                            / UniverseSetting.STAR_DRIFT_ANGLE);
            return;
        }

        double shown = CurveUtility.smoothstep(
                UniverseSetting.STAR_SIGHT_FIRST_LIGHT_YEARS, UniverseSetting.STAR_SIGHT_LAST_LIGHT_YEARS,
                (float) distance);
        double share = resolveShare(starSystemStruct.getLuminosity() / (distance * distance));
        double rank = Math.max(
                UniverseSetting.STAR_SYSTEM_LEAST_RANK, 1.0 - share / UniverseSetting.STAR_BRIGHT_SHARE);

        nearest = Math.min(nearest, distance);
        writeStar(
                brightStarGridStruct, x / distance, y / distance, z / distance, rank * shown,
                starSystemStruct.getTone());
    }

    private void dealLevel(int level) {

        long width = 1L << level;
        double cellSize = UniverseSetting.STAR_CELL_LIGHT_YEARS * width;
        double light = width * width;
        long seed = RandomUtility.mix64(
                universeManager.getWorldSeed() ^ (level + 1L) * UniverseSetting.STAR_LEVEL_SALT);
        int cellX = (int) Math.floor(eyeX / cellSize);
        int cellY = (int) Math.floor(eyeY / cellSize);
        int cellZ = (int) Math.floor(eyeZ / cellSize);
        int reach = UniverseSetting.STAR_LEVEL_REACH_CELLS;

        for (int x = -reach; x <= reach; x++)
            for (int y = -reach; y <= reach; y++) {

                int rest = UniverseSetting.STAR_LEVEL_REACH_SQUARED - x * x - y * y;

                if (rest < 0)
                    continue;

                int depth = (int) Math.sqrt(rest);

                for (int z = -depth; z <= depth; z++)
                    dealStar(seed, cellSize, light, cellX + x, cellY + y, cellZ + z);
            }
    }

    private void dealStar(long seed, double cellSize, double light, int cellX, int cellY, int cellZ) {

        long draw = RandomUtility.mix64(seed
                ^ cellX * EngineSetting.HASH_FINALIZER_MULTIPLIER_1
                ^ cellY * EngineSetting.HASH_FINALIZER_MULTIPLIER_2
                ^ cellZ * UniverseSetting.STAR_DEPTH_SALT);
        double x = (cellX + drawShare(draw, 0)) * cellSize - eyeX;
        double y = (cellY + drawShare(draw, 1)) * cellSize - eyeY;
        double z = (cellZ + drawShare(draw, UniverseSetting.STAR_DEPTH_DRAW)) * cellSize - eyeZ;
        double spread = 1.0 + drawShare(draw, UniverseSetting.STAR_LIGHT_DRAW) * UniverseSetting.STAR_LEVEL_LIGHT_SPAN;
        double square = x * x + y * y + z * z;
        double seen = light * spread;

        if (square * UniverseSetting.STAR_FAINTEST_LIGHT >= seen)
            return;

        double share = resolveShare(seen / square);
        double distance = Math.sqrt(square);
        double tone = drawShare(draw, UniverseSetting.STAR_TONE_DRAW);

        nearest = Math.min(nearest, distance);

        double rank = 1.0 - Math.max(0.0, share - UniverseSetting.STAR_BRIGHT_SHARE)
                / (1.0 - UniverseSetting.STAR_BRIGHT_SHARE);

        writeStar(fieldStarGridStruct, x / distance, y / distance, z / distance, rank, tone);

        if (share < UniverseSetting.STAR_BRIGHT_SHARE)
            writeStar(
                    brightStarGridStruct, x / distance, y / distance, z / distance,
                    1.0 - share / UniverseSetting.STAR_BRIGHT_SHARE, tone);
    }

    private double drawShare(long draw, int index) {
        return (draw >>> index * UniverseSetting.STAR_DRAW_BITS & UniverseSetting.STAR_DRAW_MASK)
                / (double) UniverseSetting.STAR_DRAW_VALUES;
    }

    private double resolveShare(double light) {

        double fainter = UniverseSetting.STAR_FAINTEST_LIGHT / light;

        return fainter * Math.sqrt(fainter);
    }

    // Write \\

    private void writeStar(StarGridStruct starGridStruct, double x, double y, double z, double rank, double tone) {

        int cells = starGridStruct.getCells();
        double edge = starGridStruct.getEdge() / cells;
        int face = resolveFace(x, y, z);
        double across = resolveAcross(face, x, y, z);
        double up = resolveUp(face, x, y, z);

        for (int corner = 0; corner < UniverseSetting.STAR_CELL_CORNERS; corner++) {

            double cornerAcross = across + ((corner & 1) == 0 ? -edge : edge);
            double cornerUp = up + (corner >> 1 == 0 ? -edge : edge);
            boolean overSeam = Math.min(cornerAcross, cornerUp) < 0.0 || Math.max(cornerAcross, cornerUp) >= 1.0;
            int cell = overSeam
                    ? resolveSeamCell(face, cornerAcross, cornerUp, cells)
                    : packCell(face, cornerAcross, cornerUp, cells);

            writtenCells[corner] = cell;

            if (isWritten(cell, corner))
                continue;

            int cellFace = cell / (cells * cells);

            writeCell(
                    starGridStruct, cell,
                    cellFace == face ? across : resolveAcross(cellFace, x, y, z),
                    cellFace == face ? up : resolveUp(cellFace, x, y, z),
                    rank, tone);
        }
    }

    private boolean isWritten(int cell, int corner) {

        for (int i = 0; i < corner; i++)
            if (writtenCells[i] == cell)
                return true;

        return false;
    }

    private void writeCell(
            StarGridStruct starGridStruct,
            int cell,
            double across,
            double up,
            double rank,
            double tone) {

        int cells = starGridStruct.getCells();
        int row = cell % cells;
        int column = cell / cells;
        int faintest = 0;
        float faintestRank = Float.MAX_VALUE;

        for (int slot = 0; slot < starGridStruct.getSlots(); slot++) {

            int texel = resolveTexel(starGridStruct, slot, column, row);
            float slotRank = pixels.get(texel + UniverseSetting.STAR_RANK_CHANNEL);

            if (slotRank >= faintestRank)
                continue;

            faintest = texel;
            faintestRank = slotRank;
        }

        if (rank <= faintestRank)
            return;

        pixels.put(faintest, (float) (across * cells - column % cells));
        pixels.put(faintest + 1, (float) (up * cells - row));
        pixels.put(faintest + UniverseSetting.STAR_RANK_CHANNEL, (float) rank);
        pixels.put(faintest + UniverseSetting.STAR_TONE_CHANNEL, (float) tone);
    }

    private int resolveTexel(StarGridStruct starGridStruct, int slot, int column, int row) {
        return ((starGridStruct.getFirstRow() + row) * UniverseSetting.STAR_SKY_WIDTH
                + slot * starGridStruct.getCells() * UniverseSetting.STAR_FACE_COUNT + column)
                * UniverseSetting.STAR_SKY_CHANNELS;
    }

    // Cells \\

    private int packCell(int face, double across, double up, int cells) {
        return (face * cells + (int) (across * cells)) * cells + (int) (up * cells);
    }

    private int resolveSeamCell(int face, double across, double up, int cells) {

        double q = Math.tan((across + across - 1.0) * EngineSetting.EIGHTH_TURN_RADIANS_DOUBLE);
        double r = Math.tan((up + up - 1.0) * EngineSetting.EIGHTH_TURN_RADIANS_DOUBLE);
        double side = (face & 1) == 0 ? 1.0 : -1.0;
        int axis = face >> 1;
        double x = axis == EngineSetting.AXIS_X ? side : q;
        double y = axis == EngineSetting.AXIS_Y ? side : axis == EngineSetting.AXIS_X ? q : r;
        double z = axis == EngineSetting.AXIS_Z ? side : r;
        int cornerFace = resolveFace(x, y, z);

        return packCell(cornerFace, resolveAcross(cornerFace, x, y, z), resolveUp(cornerFace, x, y, z), cells);
    }

    private int resolveFace(double x, double y, double z) {

        double alongX = Math.abs(x);
        double alongY = Math.abs(y);
        double alongZ = Math.abs(z);

        if (alongX >= alongY && alongX >= alongZ)
            return resolveSide(EngineSetting.AXIS_X, x);

        return alongY >= alongZ ? resolveSide(EngineSetting.AXIS_Y, y) : resolveSide(EngineSetting.AXIS_Z, z);
    }

    private int resolveSide(int axis, double along) {
        return axis + axis + (along > 0.0 ? 0 : 1);
    }

    private double resolveAcross(int face, double x, double y, double z) {

        int axis = face >> 1;

        return axis == EngineSetting.AXIS_X ? resolveShareAcross(y, x)
                : resolveShareAcross(x, axis == EngineSetting.AXIS_Y ? y : z);
    }

    private double resolveUp(int face, double x, double y, double z) {

        int axis = face >> 1;

        return axis == EngineSetting.AXIS_Z ? resolveShareAcross(y, z)
                : resolveShareAcross(z, axis == EngineSetting.AXIS_X ? x : y);
    }

    private double resolveShareAcross(double offset, double along) {
        return Math.atan(offset / Math.abs(along)) / EngineSetting.QUARTER_TURN_RADIANS_DOUBLE
                + EngineSetting.HALF_DOUBLE;
    }
}
