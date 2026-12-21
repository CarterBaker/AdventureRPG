package editor.bootstrap.biomeplannerpipeline.biomeplannermanager;

import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.entitypipeline.playermanager.PlayerManager;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.worldpipeline.world.WorldPositionStruct;
import editor.bootstrap.biomeplannerpipeline.BiomePlannerSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Coordinate2Long;
import engine.util.mathematics.vectors.Vector2Int;

public class BiomeViewerMinimapSystem extends SystemPackage {

    /*
     * Draws the minimap in the viewer's corner: a wireframe net of the
     * planner's grid, its lines laid once for however many cells a side the
     * grid has, and a dot where the camera stands over the planner's world,
     * wrapped as the world wraps and laid out as the planner lays its cells,
     * row by row from the top left. The dot's column and row are each picked
     * from positions made once, and moved only when the step it stands on
     * changes, so following the camera makes no garbage.
     */

    // Internal
    private MenuManager menuManager;
    private PlayerManager playerManager;

    // Menus
    private MenuInstance menuInstance;
    private ElementInstance elementInstance;
    private ElementInstance dotElementInstance;

    // Positions
    private DimensionVector2Struct[] columnPositions;
    private DimensionVector2Struct[] rowPositions;
    private int shownColumnStep;
    private int shownRowStep;

    // Internal \\

    @Override
    protected void create() {

        // Positions
        this.columnPositions = new DimensionVector2Struct[BiomePlannerSetting.BIOME_VIEWER_MINIMAP_STEPS + 1];
        this.rowPositions = new DimensionVector2Struct[BiomePlannerSetting.BIOME_VIEWER_MINIMAP_STEPS + 1];

        for (int step = 0; step <= BiomePlannerSetting.BIOME_VIEWER_MINIMAP_STEPS; step++) {
            columnPositions[step] = toColumnPosition(step, BiomePlannerSetting.BIOME_VIEWER_MINIMAP_STEPS);
            rowPositions[step] = toRowPosition(step, BiomePlannerSetting.BIOME_VIEWER_MINIMAP_STEPS);
        }

        this.shownColumnStep = EngineSetting.INDEX_NOT_FOUND;
        this.shownRowStep = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.playerManager = get(PlayerManager.class);
    }

    @Override
    protected void awake() {

        this.menuInstance = menuManager.openMenu(BiomePlannerSetting.BIOME_VIEWER_MENU_MINIMAP, context.getWindow());
        this.elementInstance = menuInstance.getEntryPoint(BiomePlannerSetting.BIOME_VIEWER_ENTRY_MINIMAP_CARRIER);
        this.dotElementInstance =
                elementInstance != null
                ? elementInstance.findChildById(BiomePlannerSetting.BIOME_VIEWER_ELEMENT_MINIMAP_DOT) : null;

        layNet();
    }

    // Net \\

    private void layNet() {

        int side = BiomePlannerSetting.BIOME_PLANNER_GRID_SIDE;

        for (int line = 1; line < side; line++) {

            DimensionVector2Struct dimensionVector2Struct = toColumnPosition(line, side);
            DimensionVector2Struct rowDimensionVector2Struct = toRowPosition(line, side);

            menuManager.inject(
                    menuInstance, BiomePlannerSetting.BIOME_VIEWER_ENTRY_MINIMAP_NET,
                    BiomePlannerSetting.BIOME_VIEWER_TEMPLATE_MINIMAP_COLUMN,
                    element -> element.setPositionOverride(dimensionVector2Struct));
            menuManager.inject(
                    menuInstance, BiomePlannerSetting.BIOME_VIEWER_ENTRY_MINIMAP_NET,
                    BiomePlannerSetting.BIOME_VIEWER_TEMPLATE_MINIMAP_ROW,
                    element -> element.setPositionOverride(rowDimensionVector2Struct));
        }
    }

    // Update \\

    @Override
    protected void update() {

        int windowID = context.getWindow().getWindowID();

        if (dotElementInstance == null || !playerManager.hasPlayerForWindow(windowID))
            return;

        EntityInstance entityInstance = playerManager.getPlayerForWindow(windowID);
        WorldPositionStruct worldPositionStruct = entityInstance.getWorldPositionStruct();
        Vector2Int worldScale = entityInstance.getWorldHandle().getWorldScale();
        long chunkCoordinate = worldPositionStruct.getChunkCoordinate();

        int columnStep = toStep(
                Coordinate2Long.unpackX(chunkCoordinate), worldPositionStruct.getPosition().x, worldScale.x);
        int rowStep = toStep(
                Coordinate2Long.unpackY(chunkCoordinate), worldPositionStruct.getPosition().z, worldScale.y);

        if (columnStep != shownColumnStep) {
            shownColumnStep = columnStep;
            elementInstance.setPositionOverride(columnPositions[columnStep]);
        }

        if (rowStep != shownRowStep) {
            shownRowStep = rowStep;
            dotElementInstance.setPositionOverride(rowPositions[rowStep]);
        }
    }

    // Utility \\

    private int toStep(int chunk, float local, int worldBlocks) {

        double block = (double) chunk * EngineSetting.CHUNK_SIZE + local;
        double fraction = Math.floorMod((long) Math.floor(block), worldBlocks) / (double) worldBlocks;

        return (int) Math.round(fraction * BiomePlannerSetting.BIOME_VIEWER_MINIMAP_STEPS);
    }

    private DimensionVector2Struct toColumnPosition(int step, int steps) {
        return new DimensionVector2Struct(
                DimensionValueStruct.ofPercent(BiomePlannerSetting.BIOME_VIEWER_MINIMAP_PERCENT * step / steps),
                DimensionValueStruct.ofAbsolute(0f));
    }

    private DimensionVector2Struct toRowPosition(int step, int steps) {
        return new DimensionVector2Struct(
                DimensionValueStruct.ofAbsolute(0f),
                DimensionValueStruct.ofPercent(-BiomePlannerSetting.BIOME_VIEWER_MINIMAP_PERCENT * step / steps));
    }
}
