package editor.bootstrap.biomeplannerpipeline.util;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import editor.bootstrap.biomeplannerpipeline.BiomePlannerSetting;
import editor.bootstrap.biomeplannerpipeline.biomeplannermanager.BiomePlannerManager;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
import engine.graphics.color.PackedColorUtility;
import engine.root.EngineSetting;
import engine.root.EngineUtility;

public final class BiomeGridUtility extends EngineUtility {

    /*
     * The one way a planner tab shows the biome planner's grid, the Biome
     * Planner and the Road Planner alike: every cell in its biome's color,
     * named by its biome and whatever the tab marks it with.
     */

    // Cells \\

    public static void refreshCell(
            ElementInstance elementElementInstance,
            int cell,
            String suffix,
            BiomePlannerManager biomePlannerManager,
            WorldEditorManager worldEditorManager) {

        if (elementElementInstance == null)
            return;

        ElementInstance elementInstance =
                elementElementInstance.findChildById(BiomePlannerSetting.BIOME_GRID_ELEMENT_CELL_SWATCH);
        ElementInstance labelElementInstance =
                elementElementInstance.findChildById(BiomePlannerSetting.BIOME_GRID_ELEMENT_CELL_LABEL);
        int mapColor = biomePlannerManager.getCellMapColor(cell);

        if (elementInstance != null && mapColor != EngineSetting.INDEX_NOT_FOUND)
            elementInstance.setColorOverride(new MenuColorStruct(PackedColorUtility.toColor(mapColor)));

        if (labelElementInstance != null)
            labelElementInstance.setFontText(
            worldEditorManager.getBiomeDisplayName(biomePlannerManager.getCellBiomeName(cell))
                    + suffix);
    }
}
