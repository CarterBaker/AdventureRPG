package application.bootstrap.menupipeline.menumanager;

import java.util.function.Consumer;

import application.bootstrap.menupipeline.element.ElementHandle;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuHandle;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menu.MenuNodeStruct;
import application.bootstrap.menupipeline.menulist.MenuListHandle;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbo.FBOInstance;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MenuManager extends ManagerPackage {

    /*
     * Owns the menu palette and the menu lifecycle. Open menus live per window in its MenuListHandle. Input routes
     * through ElementHitSystem; opening and closing lock_input menus releases and reclaims cursor capture on the
     * focused window. openMenuWindow() and closeMenuWindow() are the single pair for menus that live in their own
     * logical window, and a window leaving the engine closes every menu it still shows through releaseWindow().
     * setMenusWithheld() is the one switch that withholds a window's menus, open but neither drawn nor hit, while
     * something else shows in their place.
     */

    // Internal
    private ElementSystem elementSystem;
    private MenuRenderSystem menuRenderSystem;
    private ElementHitSystem elementHitSystem;
    private WindowManager windowManager;
    private InputManager inputManager;
    private FBOManager fboManager;
    private SoundCueManager soundCueManager;

    // Palette
    private Object2IntOpenHashMap<String> menuName2MenuID;
    private ObjectArrayList<MenuHandle> menuID2MenuHandle;
    private ObjectArrayList<MenuInstance> pendingCloseMenus;

    // FBO routing
    private Object2ObjectOpenHashMap<WindowInstance, FBOInstance> window2MenuTargetFbo;

    // Internal \\

    @Override
    protected void create() {

        this.menuName2MenuID = RegistryUtility.createNameIndex();
        this.menuID2MenuHandle = RegistryUtility.createPalette();
        this.pendingCloseMenus = new ObjectArrayList<>();
        this.window2MenuTargetFbo = new Object2ObjectOpenHashMap<>();
        create(MenuLoader.class);
    }

    @Override
    protected void get() {

        this.elementSystem = get(ElementSystem.class);
        this.menuRenderSystem = get(MenuRenderSystem.class);
        this.elementHitSystem = get(ElementHitSystem.class);
        this.windowManager = get(WindowManager.class);
        this.inputManager = get(InputManager.class);
        this.fboManager = get(FBOManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    @Override
    protected void update() {

        flushPendingClosedMenus();

        ObjectArrayList<WindowInstance> windows = windowManager.getWindows();
        int windowCount = windows.size();

        for (int i = 0; i < windowCount; i++) {
            WindowInstance windowInstance = windows.get(i);
            MenuListHandle menuListHandle = windowInstance.getMenuListHandle();

            if (menuListHandle.isEmpty() || menuListHandle.isWithheld())
                continue;

            FBOInstance menuTargetFboFBOInstance = window2MenuTargetFbo.get(windowInstance);

            if (menuTargetFboFBOInstance == null)
                continue;

            ObjectArrayList<MenuInstance> menus = menuListHandle.getMenus();
            int menuCount = menus.size();

            for (int j = 0; j < menuCount; j++) {
                MenuInstance menuInstance = menus.get(j);

                menuInstance.advance(internal.getDeltaTime());
                menuRenderSystem.renderMenu(menuInstance, menuTargetFboFBOInstance, RenderSetting.LAYER_UI);
            }
        }

        ObjectArrayList<WindowInstance> hoveredWindows = windowManager.getHoveredWindows();

        elementHitSystem.clearHoverIfWindowChanged(hoveredWindows);
        elementHitSystem.updateRaycast(hoveredWindows);
    }

    // Management \\

    void addMenu(String menuName, MenuHandle menuHandle) {
        RegistryUtility.registerHandle(
                menuName2MenuID, menuID2MenuHandle, menuName, menuHandle, EngineSetting.REGISTRY_INT_ID_COUNT);
    }

    // Deferred Menu Close \\

    private void flushPendingClosedMenus() {

        if (pendingCloseMenus.isEmpty())
            return;

        for (int i = 0; i < pendingCloseMenus.size(); i++) {
            MenuInstance menuInstance = pendingCloseMenus.get(i);
            WindowInstance windowInstance = menuInstance.getWindow();

            elementSystem.releaseInstances(menuInstance.getElements());
            windowInstance.getMenuListHandle().remove(menuInstance);

            if (!windowInstance.getMenuListHandle().isInputLocked()
                    && windowInstance == windowManager.getFocusedWindow())
                inputManager.captureCursor(true, windowInstance);
        }

        pendingCloseMenus.clear();
    }

    // Runtime Injection \\

    public ElementInstance inject(
            MenuInstance menuInstance,
            int entryPoint,
            String masterKey,
            Consumer<ElementInstance> customizer) {

        ElementInstance elementInstance = createInjected(masterKey, customizer);

        menuInstance.addToEntryPoint(entryPoint, elementInstance);

        return elementInstance;
    }

    public ElementInstance inject(MenuInstance menuInstance, int entryPoint, String masterKey) {
        return inject(menuInstance, entryPoint, masterKey, null);
    }

    public ElementInstance inject(
            ElementInstance containerElementInstance,
            String masterKey,
            Consumer<ElementInstance> customizer) {

        ElementInstance elementInstance = createInjected(masterKey, customizer);

        containerElementInstance.addChild(elementInstance);

        return elementInstance;
    }

    private ElementInstance createInjected(String masterKey, Consumer<ElementInstance> customizer) {

        ElementHandle masterElementHandle = elementSystem.getMaster(masterKey);

        if (masterElementHandle == null && internalLoader != null) {
            request(masterKey);
            masterElementHandle = elementSystem.getMaster(masterKey);
        }

        if (masterElementHandle == null)
            throwException("inject failed — master not found: '" + masterKey + "'");

        ElementInstance elementInstance = elementSystem.createDetachedInstance(
                new MenuNodeStruct(masterElementHandle, masterElementHandle.getChildren()));

        if (customizer != null)
            customizer.accept(elementInstance);

        return elementInstance;
    }

    public void eject(MenuInstance menuInstance, int entryPoint, ElementInstance elementInstance) {

        elementSystem.releaseInstance(elementInstance);
        menuInstance.removeFromEntryPoint(entryPoint, elementInstance);
    }

    public void eject(ElementInstance containerElementInstance, ElementInstance elementInstance) {

        elementSystem.releaseInstance(elementInstance);
        containerElementInstance.removeChild(elementInstance);
    }

    public void ejectAll(MenuInstance menuInstance, int entryPoint) {

        ElementInstance containerElementInstance = menuInstance.getEntryPoint(entryPoint);

        if (containerElementInstance == null)
            return;

        while (!containerElementInstance.getChildren().isEmpty())
            eject(menuInstance, entryPoint, containerElementInstance.getChildren().get(0));
    }

    // Menu Windows \\

    public MenuInstance openMenuWindow(String menuName, WindowInstance osWindowInstance) {

        WindowInstance windowInstance = windowManager.createLogicalWindow(menuName, osWindowInstance);

        windowInstance.setCaptureEligible(false);
        windowInstance.setFocusIndependent(true);
        windowManager.bringToFront(windowInstance);

        setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        windowInstance.place(0, 0, osWindowInstance.getWidth(), osWindowInstance.getHeight());

        return openMenu(menuName, windowInstance);
    }

    public void closeMenuWindow(MenuInstance menuInstance) {

        if (menuInstance == null)
            return;

        menuInstance.getWindow().dispose();
    }

    public void releaseWindow(WindowInstance windowInstance) {

        ObjectArrayList<MenuInstance> menus = windowInstance.getMenuListHandle().getMenus();

        for (int i = 0; i < menus.size(); i++)
            closeMenu(menus.get(i));

        menuRenderSystem.releaseWindow(windowInstance);
        setMenuTargetFbo(windowInstance, null);
    }

    public void request(String menuName) {
        ((MenuLoader) internalLoader).request(menuName);
    }

    public void setMenuTargetFbo(WindowInstance windowInstance, FBOInstance menuTargetFboFBOInstance) {

        if (windowInstance == null)
            return;

        if (menuTargetFboFBOInstance == null) {
            window2MenuTargetFbo.remove(windowInstance);
            return;
        }

        window2MenuTargetFbo.put(windowInstance, menuTargetFboFBOInstance);
    }

    // Accessible \\

    public boolean hasMenu(String menuName) {
        return RegistryUtility.getHandle(menuName2MenuID, menuID2MenuHandle, menuName) != null;
    }

    public int getMenuIDFromMenuName(String menuName) {

        if (!hasMenu(menuName))
            request(menuName);

        return menuName2MenuID.getInt(menuName);
    }

    public MenuHandle getMenuHandleFromMenuID(int menuID) {

        MenuHandle menuHandle = RegistryUtility.getHandle(menuID2MenuHandle, menuID);

        if (menuHandle == null)
            throwException("Menu ID not found: " + menuID);

        return menuHandle;
    }

    public MenuHandle getMenuHandleFromMenuName(String menuName) {
        return getMenuHandleFromMenuID(getMenuIDFromMenuName(menuName));
    }

    public MenuInstance openMenu(String menuName, WindowInstance windowInstance) {

        MenuHandle menuHandle = getMenuHandleFromMenuName(menuName);
        MenuInstance[] holder = { null };

        ObjectArrayList<ElementInstance> liveElements = elementSystem.createInstances(
                menuHandle.getNodes(), () -> holder[0]);

        MenuInstance menuInstance = create(MenuInstance.class);

        menuInstance.constructor(menuHandle.getMenuData(), liveElements, windowInstance);
        holder[0] = menuInstance;

        windowInstance.getMenuListHandle().add(menuInstance);
        soundCueManager.playCue(menuHandle.getMenuData().getOpenCueID());

        if (windowInstance.getMenuListHandle().isInputLocked()
                && windowInstance == windowManager.getFocusedWindow())
            inputManager.captureCursor(false, windowInstance);

        return menuInstance;
    }

    public MenuInstance closeMenu(MenuInstance menuInstance) {

        if (menuInstance == null)
            return null;

        menuInstance.hide();
        soundCueManager.playCue(menuInstance.getMenuData().getCloseCueID());

        if (!pendingCloseMenus.contains(menuInstance))
            pendingCloseMenus.add(menuInstance);

        if (!menuInstance.getWindow().getMenuListHandle().isRaycastLocked())
            elementHitSystem.resetPressed();

        return null;
    }

}