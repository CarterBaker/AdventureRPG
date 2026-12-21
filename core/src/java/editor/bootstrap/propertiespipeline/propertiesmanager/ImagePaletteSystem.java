package editor.bootstrap.propertiespipeline.propertiesmanager;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import editor.bootstrap.propertiespipeline.PropertiesSetting;
import editor.bootstrap.propertiespipeline.properties.PaletteProvider;
import editor.bootstrap.propertiespipeline.properties.PaletteView;
import engine.root.SystemPackage;

public class ImagePaletteSystem extends SystemPackage implements PaletteView {

    /*
     * The Palette tab's view of a window that paints, as a paint program's
     * colour docker sits over its channels: the colour wheel at the top, the
     * paint colour every painting window shares, and under it the window's
     * rows (the maps of the image it paints, and what else its tools pick
     * from) through RowPaletteSystem, the one path every palette's rows take.
     */

    // Internal
    private MenuManager menuManager;
    private PaletteSystem paletteSystem;
    private RowPaletteSystem rowPaletteSystem;
    private ColorWheelSystem colorWheelSystem;

    // Wheel
    private ElementInstance elementInstance;

    // Internal \\

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.paletteSystem = get(PaletteSystem.class);
        this.rowPaletteSystem = get(RowPaletteSystem.class);
        this.colorWheelSystem = get(ColorWheelSystem.class);
    }

    // View \\

    @Override
    public boolean refresh(PaletteProvider paletteProvider, boolean force) {

        if (elementInstance == null)
            showWheel();

        return rowPaletteSystem.fillRows(paletteProvider, force);
    }

    @Override
    public void clear() {

        if (elementInstance != null)
            menuManager.eject(paletteSystem.getMenu(), PropertiesSetting.PALETTE_ENTRY_WHEEL, elementInstance);

        colorWheelSystem.bind(null);
        rowPaletteSystem.clear();
        this.elementInstance = null;
    }

    private void showWheel() {

        this.elementInstance = menuManager.inject(
                paletteSystem.getMenu(),
                PropertiesSetting.PALETTE_ENTRY_WHEEL,
                PropertiesSetting.PALETTE_TEMPLATE_WHEEL);
        colorWheelSystem.bind(elementInstance);
        paletteSystem.placeRows(true);
    }
}
