package application.bootstrap.worldpipeline.layout;

import java.util.Comparator;

import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.architecture.ArchitectureHandle;
import application.bootstrap.worldpipeline.passage.PassagePathStruct;
import application.bootstrap.worldpipeline.road.RoadPathStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LayoutDraftStruct extends StructPackage {

    /*
     * A layout while it is being planned: the world and reference column it is measured around, the layout it follows,
     * null for the roads between settlements, the architecture its constructs are built in, null to build each as
     * authored, the roads, passages, walls and lots laid so far, and the ground no lot may take. Every centreline a lot
     * must keep clear of marks the blocks beside it once, in tiles of eight by eight blocks a long each, so a city's
     * hundreds of lots are tried against a few longs rather than against every street. Once every step has run its lots
     * are put in the order a town was founded in, the ones nearest its heart first. LayoutManager fits lots against it
     * and seals it into an immutable LayoutPlanStruct once planning ends.
     */

    // World
    private final long planKey;
    private final WorldHandle worldHandle;
    private final double referenceX;
    private final double referenceZ;

    // Style
    private final LayoutHandle layoutHandle;
    private final ArchitectureHandle architectureHandle;

    // Contents
    private final ObjectArrayList<RoadPathStruct> paths;
    private final ObjectArrayList<PassagePathStruct> passages;
    private final ObjectArrayList<LayoutWallStruct> walls;
    private final ObjectArrayList<LayoutLotStruct> lots;

    // Kept Ground
    private final Long2LongOpenHashMap tile2KeptMask;

    // Constructor \\

    public LayoutDraftStruct(
            long planKey,
            WorldHandle worldHandle,
            double referenceX,
            double referenceZ,
            LayoutHandle layoutHandle,
            ArchitectureHandle architectureHandle) {

        // World
        this.planKey = planKey;
        this.worldHandle = worldHandle;
        this.referenceX = referenceX;
        this.referenceZ = referenceZ;

        // Style
        this.layoutHandle = layoutHandle;
        this.architectureHandle = architectureHandle;

        // Contents
        this.paths = new ObjectArrayList<>();
        this.passages = new ObjectArrayList<>();
        this.walls = new ObjectArrayList<>();
        this.lots = new ObjectArrayList<>();

        // Kept Ground
        this.tile2KeptMask = new Long2LongOpenHashMap();
    }

    // Management \\

    public void addPath(RoadPathStruct roadPathStruct) {
        paths.add(roadPathStruct);
    }

    public void addPassage(PassagePathStruct passagePathStruct) {
        passages.add(passagePathStruct);
    }

    public void addWall(LayoutWallStruct layoutWallStruct) {
        walls.add(layoutWallStruct);
    }

    public void addLot(LayoutLotStruct layoutLotStruct) {
        lots.add(layoutLotStruct);
    }

    public void orderLots() {
        lots.sort(Comparator.comparingDouble(this::measureFromReference));
    }

    private double measureFromReference(LayoutLotStruct layoutLotStruct) {

        double deltaX = (layoutLotStruct.getMinX() + layoutLotStruct.getMaxX()) * EngineSetting.HALF_DOUBLE
                - referenceX;
        double deltaZ = (layoutLotStruct.getMinZ() + layoutLotStruct.getMaxZ()) * EngineSetting.HALF_DOUBLE
                - referenceZ;

        return deltaX * deltaX + deltaZ * deltaZ;
    }

    // Kept Ground \\

    public void keepClearOf(RoadPathStruct roadPathStruct, double clearanceBlocks) {

        double reach = clearanceBlocks + EngineSetting.HALF_DOUBLE;
        int last = Math.max(1, roadPathStruct.getPointCount() - 1);

        for (int i = 0; i < last; i++) {

            int next = Math.min(i + 1, roadPathStruct.getPointCount() - 1);

            keepSegment(roadPathStruct.getPointX(i), roadPathStruct.getPointZ(i), roadPathStruct.getPointX(next),
                    roadPathStruct.getPointZ(next), reach);
        }
    }

    private void keepSegment(double startX, double startZ, double endX, double endZ, double reach) {

        double segmentX = endX - startX;
        double segmentZ = endZ - startZ;
        double lengthSq = segmentX * segmentX + segmentZ * segmentZ;
        int maxX = (int) Math.floor(Math.max(startX, endX) + reach);
        int maxZ = (int) Math.floor(Math.max(startZ, endZ) + reach);

        for (int z = (int) Math.floor(Math.min(startZ, endZ) - reach); z <= maxZ; z++)
            for (int x = (int) Math.floor(Math.min(startX, endX) - reach); x <= maxX; x++) {

                double fromX = x + EngineSetting.HALF_DOUBLE - startX;
                double fromZ = z + EngineSetting.HALF_DOUBLE - startZ;
                double along = lengthSq > 0.0
                        ? Math.clamp((fromX * segmentX + fromZ * segmentZ) / lengthSq, 0.0, 1.0)
                        : 0.0;
                double deltaX = fromX - segmentX * along;
                double deltaZ = fromZ - segmentZ * along;

                if (deltaX * deltaX + deltaZ * deltaZ < reach * reach)
                    keepBlock(x, z);
            }
    }

    private void keepBlock(int x, int z) {

        long tile = toTile(x, z);

        tile2KeptMask.put(tile, tile2KeptMask.get(tile) | 1L << toBit(x, z));
    }

    public boolean touchesKeptGround(int minX, int minZ, int endX, int endZ) {

        int tileBlocks = WorldSetting.LAYOUT_TILE_BLOCKS;

        for (int z = minZ; z < endZ; z = (z & -tileBlocks) + tileBlocks)
            for (int x = minX; x < endX; x = (x & -tileBlocks) + tileBlocks)
                if ((tile2KeptMask.get(toTile(x, z)) & toMask(x, z, endX, endZ)) != 0L)
                    return true;

        return false;
    }

    private long toMask(int x, int z, int endX, int endZ) {

        int tileBlocks = WorldSetting.LAYOUT_TILE_BLOCKS;
        int firstColumn = x & tileBlocks - 1;
        int columns = Math.min(endX - x, tileBlocks - firstColumn);
        int rows = Math.min(endZ - z, tileBlocks - (z & tileBlocks - 1));
        long rowMask = (1L << columns) - 1L << firstColumn;
        long mask = 0L;

        for (int row = 0; row < rows; row++)
            mask |= rowMask << (row + (z & tileBlocks - 1)) * tileBlocks;

        return mask;
    }

    private long toTile(int x, int z) {
        return Coordinate2Long.pack(x >> WorldSetting.LAYOUT_TILE_SHIFT, z >> WorldSetting.LAYOUT_TILE_SHIFT);
    }

    private int toBit(int x, int z) {
        return (z & WorldSetting.LAYOUT_TILE_BLOCKS - 1) * WorldSetting.LAYOUT_TILE_BLOCKS
                + (x & WorldSetting.LAYOUT_TILE_BLOCKS - 1);
    }

    // Accessible \\

    public long getPlanKey() {
        return planKey;
    }

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public double getReferenceX() {
        return referenceX;
    }

    public double getReferenceZ() {
        return referenceZ;
    }

    public LayoutHandle getLayoutHandle() {
        return layoutHandle;
    }

    public ArchitectureHandle getArchitectureHandle() {
        return architectureHandle;
    }

    public ObjectArrayList<RoadPathStruct> getPaths() {
        return paths;
    }

    public ObjectArrayList<PassagePathStruct> getPassages() {
        return passages;
    }

    public ObjectArrayList<LayoutWallStruct> getWalls() {
        return walls;
    }

    public ObjectArrayList<LayoutLotStruct> getLots() {
        return lots;
    }
}
