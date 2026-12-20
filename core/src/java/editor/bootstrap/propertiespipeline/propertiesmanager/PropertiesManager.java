package editor.bootstrap.propertiespipeline.propertiesmanager;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.propertiespipeline.properties.PaletteProvider;
import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

public class PropertiesManager extends ManagerPackage {

    /*
     * Resolves which window the Properties tab shows: the window
     * ActiveWindowManager names worked in last among those that provide
     * properties, so activating one that provides none, the Properties tab
     * itself among them, keeps the target and a value can be set there for
     * the window it belongs to.
     * Every window that provides properties opens itself here for as long as
     * it lives, through openWindow() and closeWindow(), the one pair that
     * owns them; a closed target leaves the tab with none until another is
     * focused. The Palette tab follows the same way the window worked in last
     * among those that have a palette.
     */

    // Internal
    private ActiveWindowManager activeWindowManager;

    // Windows
    private Object2ObjectOpenHashMap<WindowInstance, PropertiesProvider> window2Provider;
    private Object2ObjectOpenHashMap<WindowInstance, PaletteProvider> window2Palette;

    // Internal \\

    @Override
    protected void create() {

        // Windows
        this.window2Provider = new Object2ObjectOpenHashMap<>();
        this.window2Palette = new Object2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {
        this.activeWindowManager = get(ActiveWindowManager.class);
    }

    // Windows \\

    public void openWindow(WindowInstance windowInstance, PropertiesProvider provider) {

        window2Provider.put(windowInstance, provider);

        if (provider instanceof PaletteProvider palette)
            window2Palette.put(windowInstance, palette);
    }

    public void closeWindow(WindowInstance windowInstance) {

        window2Provider.remove(windowInstance);
        window2Palette.remove(windowInstance);
    }

    // Accessible \\

    public PropertiesProvider getProvider() {

        WindowInstance targetWindowInstance = getProviderWindow();

        return targetWindowInstance != null ? window2Provider.get(targetWindowInstance) : null;
    }

    public WindowInstance getProviderWindow() {
        return activeWindowManager.findRecent(window2Provider);
    }

    public PaletteProvider getPalette() {

        WindowInstance targetWindowInstance = getPaletteWindow();

        return targetWindowInstance != null ? window2Palette.get(targetWindowInstance) : null;
    }

    public WindowInstance getPaletteWindow() {
        return activeWindowManager.findRecent(window2Palette);
    }
}
