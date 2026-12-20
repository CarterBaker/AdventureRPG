package application.bootstrap.menupipeline.menu;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.canvas.CanvasInstance;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MenuInstance extends InstancePackage {

    /*
     * Runtime menu opened by MenuManager. Holds the shared MenuData, the live element tree, its window, an optional
     * canvas, and a capped clock that drives element animation. The clock starts over each time a hidden menu is shown
     * again, so its animations replay as on opening. Entry points resolve anywhere in the tree, including hover overlay
     * roots.
     */

    // Internal
    private MenuData dataMenuData;
    private ObjectArrayList<ElementInstance> elements;

    // Identity
    private WindowInstance windowWindowInstance;

    // Canvas
    private CanvasInstance canvasInstance;

    // State
    private boolean visible;

    // Clock
    private float elapsed;

    // Constructor \\

    public void constructor(
            MenuData menuData,
            ObjectArrayList<ElementInstance> elements,
            WindowInstance windowInstance) {

        this.dataMenuData = menuData;
        this.elements = elements;
        this.windowWindowInstance = windowInstance;
        this.canvasInstance = menuData.hasCanvasArea() ? create(CanvasInstance.class) : null;
        this.visible = true;
    }

    // Entry Points \\

    public ElementInstance getEntryPoint(int index) {

        ObjectArrayList<String> eps = dataMenuData.getEntryPoints();

        if (eps == null || index >= eps.size())
            return null;

        return findById(elements, eps.get(index));
    }

    public void addToEntryPoint(int index, ElementInstance elementInstance) {

        ElementInstance containerElementInstance = getEntryPoint(index);

        if (containerElementInstance != null)
            containerElementInstance.addChild(elementInstance);
    }

    public void removeFromEntryPoint(int index, ElementInstance elementInstance) {

        ElementInstance containerElementInstance = getEntryPoint(index);

        if (containerElementInstance != null)
            containerElementInstance.removeChild(elementInstance);
    }

    private ElementInstance findById(ObjectArrayList<ElementInstance> list, String id) {

        for (int i = 0; i < list.size(); i++) {
            ElementInstance foundElementInstance = findById(list.get(i), id);

            if (foundElementInstance != null)
                return foundElementInstance;
        }

        return null;
    }

    private ElementInstance findById(ElementInstance elementInstance, String id) {

        if (elementInstance == null)
            return null;

        if (elementInstance.getElementData().getId().equals(id))
            return elementInstance;

        ElementInstance foundElementInstance = findById(elementInstance.getChildren(), id);

        if (foundElementInstance == null)
            foundElementInstance = findById(elementInstance.getHoverEnterStateRoot(), id);

        if (foundElementInstance == null)
            foundElementInstance = findById(elementInstance.getHoverStateRoot(), id);

        if (foundElementInstance == null)
            foundElementInstance = findById(elementInstance.getHoverExitStateRoot(), id);

        return foundElementInstance;
    }

    // Clock \\

    public void advance(float deltaTime) {
        this.elapsed += Math.min(deltaTime, MenuSetting.MENU_ANIMATION_MAX_STEP_SECONDS);
    }

    private void restart() {
        this.elapsed = 0f;
    }

    public float getElapsed() {
        return elapsed;
    }

    // Visibility \\

    public void show() {

        if (!visible)
            restart();

        this.visible = true;
    }

    public void hide() {
        this.visible = false;
    }

    public boolean containsPoint(float x, float y) {

        if (!visible)
            return false;

        for (int i = 0; i < elements.size(); i++)
            if (elements.get(i).containsPoint(x, y))
                return true;

        return false;
    }

    // Accessible \\

    public MenuData getMenuData() {
        return dataMenuData;
    }

    public ObjectArrayList<ElementInstance> getElements() {
        return elements;
    }

    public WindowInstance getWindow() {
        return windowWindowInstance;
    }

    public int getWindowID() {
        return windowWindowInstance.getWindowID();
    }

    public boolean isVisible() {
        return visible;
    }

    public CanvasInstance getCanvas() {
        return canvasInstance;
    }
}