package editor.bootstrap.settlementplannerpipeline.settlementplannermanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.worldpipeline.world.WorldPlacementKind;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.settlementplannerpipeline.SettlementPlannerSetting;
import editor.bootstrap.settlementplannerpipeline.settlementplanner.SettlementPlannerArchitectureStruct;
import editor.bootstrap.settlementplannerpipeline.settlementplanner.SettlementPlannerEntryStruct;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class SettlementPlannerMenuSystem extends SystemPackage {

    /*
     * Opens the Settlement Planner toolbar and its three columns. The
     * catalogue lists every village layout and then every construct, one
     * row each with a swatch in its icon's color and its name, every row
     * taken hold of to drag onto a World Editor; the design column lists the
     * architectures the chosen settlement can be built in, led by the
     * biome's own choice, under its layout or turns; the placed column lists
     * every placement in the pixel last selected, under the edited
     * placement's name, coordinates and what it plans to. The chosen row of
     * each list is highlighted and every row carries its index. The lists
     * are rebuilt only when the planner's rows change, and the labels only
     * when the planner changes.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private SettlementPlannerManager settlementPlannerManager;

    // Menus
    private MenuInstance menuInstance;

    // Rows
    private ObjectArrayList<ElementInstance> entryElements;
    private ObjectArrayList<ElementInstance> architectureElements;
    private ObjectArrayList<ElementInstance> placedElements;
    private MenuColorStruct menuColorStruct;
    private MenuColorStruct constructSwatchMenuColorStruct;
    private int shownRowRevision;

    // Status
    private int shownRevision;

    // Internal \\

    @Override
    protected void create() {

        // Rows
        this.entryElements = new ObjectArrayList<>();
        this.architectureElements = new ObjectArrayList<>();
        this.placedElements = new ObjectArrayList<>();
        this.menuColorStruct = toSwatchColor(WorldEditorSetting.PLACEMENT_ICON_COLOR_SETTLEMENT);
        this.constructSwatchMenuColorStruct = toSwatchColor(WorldEditorSetting.PLACEMENT_ICON_COLOR_CONSTRUCT);
        this.shownRowRevision = EngineSetting.INDEX_NOT_FOUND;

        // Status
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.settlementPlannerManager = get(SettlementPlannerManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(SettlementPlannerSetting.MENU_TOOLBAR, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        refreshStatus();

        if (settlementPlannerManager.getRowRevision() == shownRowRevision)
            return;

        shownRowRevision = settlementPlannerManager.getRowRevision();
        refreshEntries();
        refreshArchitectures();
        refreshPlaced();
    }

    // Status \\

    private void refreshStatus() {

        if (settlementPlannerManager.getRevision() == shownRevision)
            return;

        shownRevision = settlementPlannerManager.getRevision();

        setEntryText(SettlementPlannerSetting.ENTRY_STATUS, settlementPlannerManager.getStatusText());
        setEntryText(SettlementPlannerSetting.ENTRY_DESIGN, settlementPlannerManager.describeValues());
        setEntryText(SettlementPlannerSetting.ENTRY_EDITED, settlementPlannerManager.describeEdited());
    }

    private void setEntryText(int entry, String text) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entry);

        if (elementInstance != null)
            elementInstance.setFontText(text);
    }

    // Rows \\

    private void refreshEntries() {

        ejectRows(SettlementPlannerSetting.ENTRY_ENTRIES, entryElements);

        ObjectArrayList<SettlementPlannerEntryStruct> entries = settlementPlannerManager.getEntries();

        for (int i = 0; i < entries.size(); i++)
            entryElements.add(injectEntry(entries.get(i), i));
    }

    private void refreshArchitectures() {

        ejectRows(SettlementPlannerSetting.ENTRY_ARCHITECTURES, architectureElements);

        ObjectArrayList<SettlementPlannerArchitectureStruct> architectures = settlementPlannerManager
                .getArchitectures();

        for (int i = 0; i < architectures.size(); i++)
            architectureElements.add(injectArchitecture(architectures.get(i), i));
    }

    private void refreshPlaced() {

        ejectRows(SettlementPlannerSetting.ENTRY_PLACED, placedElements);

        ObjectArrayList<WorldPlacementStruct> placements = settlementPlannerManager.getPlacementsHere();

        for (int i = 0; i < placements.size(); i++)
            placedElements.add(injectPlaced(placements.get(i), i));
    }

    private void ejectRows(int entryPoint, ObjectArrayList<ElementInstance> elements) {

        for (int i = 0; i < elements.size(); i++)
            menuManager.eject(menuInstance, entryPoint, elements.get(i));

        elements.clear();
    }

    private ElementInstance injectEntry(SettlementPlannerEntryStruct settlementPlannerEntryStruct, int index) {

        String template = index == settlementPlannerManager.getEntryIndex()
                ? SettlementPlannerSetting.TEMPLATE_ENTRY_ROW_SELECTED
                : SettlementPlannerSetting.TEMPLATE_ENTRY_ROW;
        MenuColorStruct swatchColorMenuColorStruct =
                settlementPlannerEntryStruct.isSettlement() ? menuColorStruct : constructSwatchMenuColorStruct;

        return menuManager.inject(
                menuInstance, SettlementPlannerSetting.ENTRY_ENTRIES, template,
                element -> {
                    element.setOnDragArgOverride(Integer.toString(index));

                    ElementInstance elementInstance =
                            element.findChildById(SettlementPlannerSetting.ELEMENT_ENTRY_SWATCH);
                    ElementInstance labelElementInstance =
                            element.findChildById(SettlementPlannerSetting.ELEMENT_ENTRY_LABEL);

                    if (elementInstance != null)
                        elementInstance.setColorOverride(swatchColorMenuColorStruct);

                    if (labelElementInstance != null)
                        labelElementInstance.setFontText(settlementPlannerEntryStruct.getDisplayName());
                });
    }

    private ElementInstance injectArchitecture(
            SettlementPlannerArchitectureStruct settlementPlannerArchitectureStruct,
            int index) {

        String template = index == settlementPlannerManager.getArchitectureIndex()
                ? SettlementPlannerSetting.TEMPLATE_ARCHITECTURE_ROW_SELECTED
                : SettlementPlannerSetting.TEMPLATE_ARCHITECTURE_ROW;

        return menuManager.inject(
                menuInstance, SettlementPlannerSetting.ENTRY_ARCHITECTURES, template,
                element -> {
                    element.setActionArgOverride(Integer.toString(index));

                    ElementInstance elementInstance = element.findChildById(
                            SettlementPlannerSetting.ELEMENT_ARCHITECTURE_LABEL);

                    if (elementInstance != null)
                        elementInstance.setFontText(settlementPlannerArchitectureStruct.getDisplayName());
                });
    }

    private ElementInstance injectPlaced(WorldPlacementStruct worldPlacementStruct, int index) {

        String template = settlementPlannerManager.isEdited(worldPlacementStruct)
                ? SettlementPlannerSetting.TEMPLATE_PLACED_ROW_SELECTED
                : SettlementPlannerSetting.TEMPLATE_PLACED_ROW;
        MenuColorStruct swatchColorMenuColorStruct = worldPlacementStruct.getKind() == WorldPlacementKind.SETTLEMENT
                ? menuColorStruct
                : constructSwatchMenuColorStruct;
        String text = settlementPlannerManager.describePlacement(worldPlacementStruct);

        return menuManager.inject(
                menuInstance, SettlementPlannerSetting.ENTRY_PLACED, template,
                element -> {
                    element.setActionArgOverride(Integer.toString(index));

                    ElementInstance elementInstance =
                            element.findChildById(SettlementPlannerSetting.ELEMENT_PLACED_SWATCH);
                    ElementInstance labelElementInstance =
                            element.findChildById(SettlementPlannerSetting.ELEMENT_PLACED_LABEL);

                    if (elementInstance != null)
                        elementInstance.setColorOverride(swatchColorMenuColorStruct);

                    if (labelElementInstance != null)
                        labelElementInstance.setFontText(text);
                });
    }

    // Utility \\

    private MenuColorStruct toSwatchColor(float[] channels) {
        return new MenuColorStruct(
                new Color(
                        channels[EngineSetting.RGBA_RED_OFFSET],
                        channels[EngineSetting.RGBA_GREEN_OFFSET],
                        channels[EngineSetting.RGBA_BLUE_OFFSET],
                        channels[EngineSetting.RGBA_ALPHA_OFFSET]));
    }
}
