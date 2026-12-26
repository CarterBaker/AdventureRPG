package application.bootstrap.mappipeline.mapmanager;

import application.bootstrap.mappipeline.MapSetting;
import application.bootstrap.mappipeline.map.MapTileInstance;
import application.bootstrap.mappipeline.util.MapShadeUtility;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.layout.LayoutPlanStruct;
import application.bootstrap.worldpipeline.layout.LayoutSurfaceKind;
import application.bootstrap.worldpipeline.layout.LayoutSurfaceStruct;
import application.bootstrap.worldpipeline.layoutmanager.LayoutManager;
import application.bootstrap.worldpipeline.settlementmanager.SettlementManager;
import application.bootstrap.worldpipeline.util.GlobeUtility;
import application.bootstrap.worldpipeline.util.WorldWrapUtility;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldgenerationmanager.TerrainSurfaceSampleStruct;
import application.bootstrap.worldpipeline.worldgenerationmanager.WorldGenerationManager;
import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.graphics.color.PackedColorUtility;
import engine.root.BranchPackage;
import engine.root.EngineSetting;

public class MapGenerationBranch extends BranchPackage {

    /*
     * Async — generates a map tile on the WorldMap pool, straight from the
     * terrain through WorldGenerationManager.sampleSurface(), the same sample
     * the macro terrain is built from, so the map and the distant world agree.
     * The terrain is sampled on a lattice at most MAP_TILE_SAMPLES_PER_SIDE on
     * a side, one sample beyond the tile all round, and spread to every texel,
     * one texel beyond the tile all round, so each texel finds its slope; then
     * each texel is shaded as land or water, land lit from the same side of
     * true north wherever it lies, so a globe's faces meet without a seam, the sea and still water alike
     * deepening below their own surfaces. Once the lattice is fine enough to
     * show a building, the settlements and roads reaching the tile, and the
     * layout the editor previews, are gathered and laid over it: roads recolor the ground and constructs,
     * walls and bridges stand at their own heights in their own colors, so
     * the map shades them like the land. The tile raises its generated flag
     * only once its pixels are whole.
     */

    // Internal
    private ThreadHandle threadHandle;
    private WorldGenerationManager worldGenerationManager;
    private SettlementManager settlementManager;
    private LayoutManager layoutManager;
    private MapManager mapManager;
    private MapTileAsyncContainer mapTileAsyncContainer;

    // Internal \\

    @Override
    protected void create() {
        this.mapTileAsyncContainer = create(MapTileAsyncContainer.class);
    }

    @Override
    protected void get() {

        this.threadHandle = getThreadHandleFromThreadName(MapSetting.MAP_THREAD_NAME);
        this.worldGenerationManager = get(WorldGenerationManager.class);
        this.settlementManager = get(SettlementManager.class);
        this.layoutManager = get(LayoutManager.class);
        this.mapManager = get(MapManager.class);
    }

    // Generation \\

    boolean hasCapacity() {
        return threadHandle.hasCapacity();
    }

    void generateTile(MapTileInstance mapTileInstance, WorldHandle worldHandle, double tileBlocks) {

        mapTileInstance.beginGeneration();

        executeAsync(threadHandle, () -> {

            MapTileAsyncContainer scratch = mapTileAsyncContainer.getInstance();

            try {
                sampleLattice(scratch, worldHandle, mapTileInstance, tileBlocks);
                resolveTexels(scratch, tileBlocks);
                shadeTexels(scratch, mapTileInstance, tileBlocks);
            } finally {
                scratch.reset();
                mapTileInstance.finishGeneration();
            }
        });
    }

    // Lattice \\

    private void sampleLattice(
            MapTileAsyncContainer scratch,
            WorldHandle worldHandle,
            MapTileInstance mapTileInstance,
            double tileBlocks) {

        double spacing = resolveSpacing(tileBlocks);
        double latticeX = mapTileInstance.getMinBlockX() - spacing;
        double latticeZ = mapTileInstance.getMinBlockZ() - spacing;
        double lastX = mapTileInstance.getEndBlockX() + spacing;
        double lastZ = mapTileInstance.getEndBlockZ() + spacing;

        scratch.samplesPerSide = (int) Math.round(tileBlocks / spacing) + MapSetting.MAP_TILE_EXTRA_SAMPLES;

        gatherLayouts(scratch, worldHandle, latticeX, latticeZ, lastX, lastZ, spacing);

        for (int z = 0; z < scratch.samplesPerSide; z++)
            for (int x = 0; x < scratch.samplesPerSide; x++)
                samplePoint(
                        scratch, worldHandle, z * scratch.samplesPerSide + x,
                        Math.min(lastX, latticeX + x * spacing), Math.min(lastZ, latticeZ + z * spacing), spacing);
    }

    private void samplePoint(
            MapTileAsyncContainer scratch,
            WorldHandle worldHandle,
            int index,
            double x,
            double z,
            double spacing) {

        TerrainSurfaceSampleStruct terrainSurfaceSampleStruct = scratch.terrainSurfaceSampleStruct;

        worldGenerationManager.sampleSurface(
                worldHandle,
                WorldWrapUtility.wrapBlockX(worldHandle, x),
                WorldWrapUtility.wrapBlockZ(worldHandle, z),
                spacing,
                terrainSurfaceSampleStruct);

        scratch.sampleHeights[index] = terrainSurfaceSampleStruct.getGroundHeightBlocks();
        scratch.sampleWater[index] = terrainSurfaceSampleStruct.isOpenWater()
                || terrainSurfaceSampleStruct.isLakeWater() ? 1f : 0f;
        scratch.sampleWaterSurfaces[index] = terrainSurfaceSampleStruct.getWaterSurfaceBlocks();
        scratch.sampleTopColors[index] = terrainSurfaceSampleStruct.getTopColor();
        scratch.sampleSideColors[index] = terrainSurfaceSampleStruct.getSideColor();

        double northHeading = resolveNorthHeading(scratch, worldHandle, x, z);

        scratch.sampleLightX[index] = MapShadeUtility.resolveLightX(northHeading);
        scratch.sampleLightZ[index] = MapShadeUtility.resolveLightZ(northHeading);

        overlayLayouts(scratch, worldHandle, index, x, z, spacing);
    }

    private double resolveNorthHeading(MapTileAsyncContainer scratch, WorldHandle worldHandle, double x, double z) {

        if (!worldHandle.isGlobe())
            return 0.0;

        return GlobeUtility.resolveBlockNorthHeading(worldHandle, x, z, scratch.direction);
    }

    // Layouts \\

    private void gatherLayouts(
            MapTileAsyncContainer scratch,
            WorldHandle worldHandle,
            double latticeX,
            double latticeZ,
            double lastX,
            double lastZ,
            double spacing) {

        scratch.layouts.clear();

        if (spacing > WorldSetting.SETTLEMENT_MAP_MAX_SPACING_BLOCKS)
            return;

        double span = (scratch.samplesPerSide - 1) * spacing;

        settlementManager.collectLayouts(
                worldHandle, latticeX - spacing, latticeZ - spacing,
                Math.min(lastX, latticeX + span) + spacing, Math.min(lastZ, latticeZ + span) + spacing,
                scratch.layouts);

        LayoutPlanStruct previewLayoutPlanStruct = mapManager.getPreviewLayout(worldHandle);

        if (previewLayoutPlanStruct != null)
            scratch.layouts.add(previewLayoutPlanStruct);
    }

    private void overlayLayouts(
            MapTileAsyncContainer scratch,
            WorldHandle worldHandle,
            int index,
            double x,
            double z,
            double spacing) {

        if (scratch.layouts.isEmpty())
            return;

        LayoutSurfaceStruct layoutSurfaceStruct = scratch.layoutSurfaceStruct;

        layoutManager.sampleSurface(worldHandle, scratch.layouts, x, z, spacing * EngineSetting.HALF_DOUBLE,
                layoutSurfaceStruct);

        if (!layoutSurfaceStruct.isFound())
            return;

        if (layoutSurfaceStruct.getKind() == LayoutSurfaceKind.SUNKEN) {
            scratch.sampleHeights[index] =
                    Math.min(scratch.sampleHeights[index], layoutSurfaceStruct.getHeightBlocks());
            scratch.sampleTopColors[index] = scratch.sampleSideColors[index];
            return;
        }

        if (layoutSurfaceStruct.getKind() == LayoutSurfaceKind.GROUND && scratch.sampleWater[index] > 0f)
            return;

        if (layoutSurfaceStruct.getKind() == LayoutSurfaceKind.RAISED) {
            scratch.sampleHeights[index] =
                    Math.max(scratch.sampleHeights[index], layoutSurfaceStruct.getHeightBlocks());
            scratch.sampleWater[index] = 0f;
            scratch.sampleSideColors[index] = layoutSurfaceStruct.getSideColor();
        }

        scratch.sampleTopColors[index] = layoutSurfaceStruct.getTopColor();
    }

    double resolveSpacing(double tileBlocks) {
        return Math.max(
                tileBlocks / MapSetting.MAP_TILE_SAMPLES_PER_SIDE,
                MapSetting.MAP_TILE_SAMPLE_SPACING_MIN_BLOCKS);
    }

    // Texels \\

    private void resolveTexels(MapTileAsyncContainer scratch, double tileBlocks) {

        double spacing = resolveSpacing(tileBlocks);
        double texelBlocks = tileBlocks / MapSetting.MAP_TILE_TEXELS;
        int texelsPerSide = MapSetting.MAP_TILE_TEXELS_PER_SIDE;
        int samplesPerSide = scratch.samplesPerSide;

        for (int z = 0; z < texelsPerSide; z++) {

            double sampleZ = ((z - EngineSetting.HALF_DOUBLE) * texelBlocks + spacing) / spacing;
            int cellZ = (int) Math.floor(sampleZ);
            float tz = (float) (sampleZ - cellZ);

            for (int x = 0; x < texelsPerSide; x++) {

                double sampleX = ((x - EngineSetting.HALF_DOUBLE) * texelBlocks + spacing) / spacing;
                int cellX = (int) Math.floor(sampleX);
                float tx = (float) (sampleX - cellX);

                int corner = cellZ * samplesPerSide + cellX;
                int below = corner + samplesPerSide;
                int texel = z * texelsPerSide + x;

                scratch.texelHeights[texel] = bilinear(scratch.sampleHeights, corner, below, tx, tz);
                scratch.texelWater[texel] = bilinear(scratch.sampleWater, corner, below, tx, tz);
                scratch.texelWaterSurfaces[texel] = bilinear(scratch.sampleWaterSurfaces, corner, below, tx, tz);
                scratch.texelTopColors[texel] = bilinear(scratch.sampleTopColors, corner, below, tx, tz);
                scratch.texelSideColors[texel] = bilinear(scratch.sampleSideColors, corner, below, tx, tz);
                scratch.texelLightX[texel] = bilinear(scratch.sampleLightX, corner, below, tx, tz);
                scratch.texelLightZ[texel] = bilinear(scratch.sampleLightZ, corner, below, tx, tz);
            }
        }
    }

    private float bilinear(float[] values, int corner, int below, float tx, float tz) {

        float top = values[corner] + (values[corner + 1] - values[corner]) * tx;
        float bottom = values[below] + (values[below + 1] - values[below]) * tx;

        return top + (bottom - top) * tz;
    }

    private int bilinear(int[] colors, int corner, int below, float tx, float tz) {
        return PackedColorUtility.mix(
                PackedColorUtility.mix(colors[corner], colors[corner + 1], tx),
                PackedColorUtility.mix(colors[below], colors[below + 1], tx),
                tz);
    }

    // Shading \\

    private void shadeTexels(MapTileAsyncContainer scratch, MapTileInstance mapTileInstance, double tileBlocks) {

        float texelBlocks = (float) (tileBlocks / MapSetting.MAP_TILE_TEXELS);
        int texelsPerSide = MapSetting.MAP_TILE_TEXELS_PER_SIDE;
        byte[] pixels = mapTileInstance.getPixels();

        for (int z = 0; z < MapSetting.MAP_TILE_TEXELS; z++) {
            for (int x = 0; x < MapSetting.MAP_TILE_TEXELS; x++) {

                int texel = (z + 1) * texelsPerSide + x + 1;
                int color;

                if (scratch.texelWater[texel] >= EngineSetting.HALF)
                    color = MapShadeUtility.shadeWater(
                            scratch.texelTopColors[texel],
                            scratch.texelWaterSurfaces[texel] - scratch.texelHeights[texel]);
                else
                    color = MapShadeUtility.shadeLand(
                            scratch.texelTopColors[texel],
                            scratch.texelSideColors[texel],
                            (scratch.texelHeights[texel + 1] - scratch.texelHeights[texel - 1])
                            / (EngineSetting.HALVES_PER_WHOLE_FLOAT * texelBlocks),
                            (scratch.texelHeights[texel + texelsPerSide] - scratch.texelHeights[texel - texelsPerSide])
                                    / (EngineSetting.HALVES_PER_WHOLE_FLOAT * texelBlocks),
                            scratch.texelLightX[texel],
                            scratch.texelLightZ[texel],
                            texelBlocks);

                MapShadeUtility.writeTexel(pixels, z * MapSetting.MAP_TILE_TEXELS + x, color);
            }
        }
    }
}
