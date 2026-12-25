package application.bootstrap.menupipeline.menumanager;

import java.lang.reflect.Method;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.ElementHandle;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.ElementStateStruct;
import application.bootstrap.menupipeline.element.StackDirection;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menulist.MenuListHandle;
import application.bootstrap.soundpipeline.soundcuemanager.SoundCueManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import engine.input.Buttons;
import engine.input.Input;
import engine.input.Keys;
import engine.root.ContextPackage;
import engine.root.SystemPackage;
import engine.settings.KeyBindings;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ElementHitSystem extends SystemPackage {

    /*
     * Hover, click, drag and scroll dispatch across the hovered windows in priority order; the first hit wins.
     * Callbacks name a class and method in menu ARPG and are resolved once, then invoked on the instance registered
     * in the clicked window's context, inside that context's crash boundary. A method receives whichever of String,
     * MenuInstance, WindowInstance and ElementInstance it declares. Actions run from outside a menu, such as a
     * shortcut, take the same path with no menu or element to hand over. A click on a menu that names a click cue
     * plays it. A dropdown opens under the pointer, and closes on a choice made in it or on Escape; it then stays
     * closed until its button is left or clicked. A click an element took stays taken for the whole frame, so a
     * dialog that closes on it does not let it through to what lies underneath.
     */

    // Internal
    private InputManager inputManager;
    private SoundCueManager soundCueManager;

    // Interaction
    private ElementInstance hoveredElementInstance;
    private ElementInstance pointedElementInstance;
    private ElementInstance draggedElementInstance;
    private ElementInstance openClickStateElementInstance;
    private ElementInstance dismissedElementInstance;
    private ElementInstance clickedElementInstance;
    private MenuInstance hoveredElementMenuInstance;
    private WindowInstance hoveredElementWindowInstance;
    private WindowInstance draggedElementWindowInstance;
    private WindowInstance openClickStateWindowInstance;
    private float collapseTolerance;
    private boolean clickTaken;

    // Callbacks
    private Object2ObjectOpenHashMap<String, Object2ObjectOpenHashMap<String,
            ResolvedCallbackStruct>> actionClass2Callbacks;

    // Internal \\

    @Override
    protected void create() {

        this.collapseTolerance = MenuSetting.DROPDOWN_COLLAPSE_TOLERANCE;
        this.actionClass2Callbacks = new Object2ObjectOpenHashMap<>();
    }

    @Override
    protected void get() {

        this.inputManager = get(InputManager.class);
        this.soundCueManager = get(SoundCueManager.class);
    }

    // Raycast \\

    public void updateRaycast(ObjectArrayList<WindowInstance> hoveredWindows) {

        this.clickTaken = false;

        if (draggedElementInstance != null) {

            Input rawInput = inputManager.getRawInput(draggedElementWindowInstance);

            if (rawInput != null && rawInput.isMouseDown(Buttons.LEFT)) {
                executeCallback(
                        draggedElementInstance.getEffectiveOnDragClass(),
                        draggedElementInstance.getEffectiveOnDragMethod(),
                        draggedElementInstance.getEffectiveOnDragArg(),
                        null, draggedElementWindowInstance, draggedElementInstance);
                return;
            }

            draggedElementInstance = null;
            draggedElementWindowInstance = null;
        }

        if (hoveredWindows.isEmpty()) {
            pointElement(null);
            return;
        }

        updateHover(hoveredWindows);
        dismissOnEscape();
        fireOnHoverPerFrame();
        checkClickStateCollapse(hoveredWindows);
        updateScroll(hoveredWindows);

        if (!inputManager.bindingClicked(KeyBindings.PRIMARY, hoveredWindows.get(0)))
            return;

        if (hoveredElementInstance != null && hoveredElementInstance.hasOnDrag()) {
            draggedElementInstance = hoveredElementInstance;
            draggedElementWindowInstance = hoveredElementWindowInstance;
            return;
        }

        for (int i = 0; i < hoveredWindows.size(); i++) {

            WindowInstance windowInstance = hoveredWindows.get(i);
            MenuListHandle menuListHandle = windowInstance.getMenuListHandle();

            if (!menuListHandle.isRaycastLocked())
                continue;

            float mx = inputManager.getHoverMouseX(windowInstance);
            float my = inputManager.getHoverMouseY(windowInstance);

            ObjectArrayList<MenuInstance> menus = menuListHandle.getMenus();

            for (int j = menus.size() - 1; j >= 0; j--) {
                MenuInstance menuInstance = menus.get(j);

                if (!menuInstance.isVisible())
                    continue;

                if (hitTestElements(menuInstance.getElements(), mx, my,
                        0, 0, windowInstance.getWidth(), windowInstance.getHeight(), menuInstance)) {
                    this.clickTaken = true;
                    dismissOnChoice();
                    return;
                }
            }
        }
    }

    public void resetPressed() {

        this.openClickStateElementInstance = null;
        this.openClickStateWindowInstance = null;
        this.dismissedElementInstance = null;
        this.clickedElementInstance = null;
        this.draggedElementInstance = null;
        this.draggedElementWindowInstance = null;
        clearHover();
    }

    // Hover \\

    private void updateHover(ObjectArrayList<WindowInstance> hoveredWindows) {

        ElementInstance nextElementInstance = null;
        ElementInstance nextPointedElementInstance = null;
        MenuInstance nextMenuInstance = null;
        WindowInstance nextWindowInstance = null;

        outer: for (int i = 0; i < hoveredWindows.size(); i++) {

            WindowInstance windowInstance = hoveredWindows.get(i);
            MenuListHandle menuListHandle = windowInstance.getMenuListHandle();

            if (!menuListHandle.isRaycastLocked())
                continue;

            float mx = inputManager.getHoverMouseX(windowInstance);
            float my = inputManager.getHoverMouseY(windowInstance);

            ObjectArrayList<MenuInstance> menus = menuListHandle.getMenus();

            for (int j = menus.size() - 1; j >= 0; j--) {
                MenuInstance menuInstance = menus.get(j);

                if (!menuInstance.isVisible())
                    continue;

                ElementInstance hitElementInstance = hoverTestElements(
                        menuInstance.getElements(), mx, my, 0, 0, windowInstance.getWidth(),
                        windowInstance.getHeight());

                if (hitElementInstance != null) {
                    nextElementInstance = hitElementInstance;
                    nextPointedElementInstance = pointTestElements(
                            menuInstance.getElements(), mx, my, 0, 0, windowInstance.getWidth(),
                            windowInstance.getHeight());
                    nextMenuInstance = menuInstance;
                    nextWindowInstance = windowInstance;
                    break outer;
                }
            }
        }

        pointElement(nextPointedElementInstance);

        if (nextElementInstance != dismissedElementInstance
                || nextElementInstance != null
                && inputManager.bindingClicked(KeyBindings.PRIMARY, hoveredWindows.get(0)))
            dismissedElementInstance = null;

        if (dismissedElementInstance != null)
            nextElementInstance = null;

        if (nextElementInstance == hoveredElementInstance)
            return;

        if (hoveredElementInstance != null)
            fireHoverExit();

        if (nextElementInstance == null)
            return;

        hoveredElementInstance = nextElementInstance;
        hoveredElementMenuInstance = nextMenuInstance;
        hoveredElementWindowInstance = nextWindowInstance;
        hoveredElementInstance.setHovered(true);

        ElementStateStruct enterElementStateStruct = hoveredElementInstance.getHandle().getHoverEnterState();

        if (enterElementStateStruct != null) {
            hoveredElementInstance.setActiveHoverState(enterElementStateStruct);

            if (enterElementStateStruct.hasAction())
                executeCallback(enterElementStateStruct.getActionClass(), enterElementStateStruct.getActionMethod(),
                        enterElementStateStruct.getActionArg(), hoveredElementMenuInstance,
                        hoveredElementWindowInstance, hoveredElementInstance);
        }

        // Immediately transition to hoverState if defined
        ElementStateStruct hoverElementStateStruct = hoveredElementInstance.getHandle().getHoverState();

        if (hoverElementStateStruct != null)
            hoveredElementInstance.setActiveHoverState(hoverElementStateStruct);
    }

    private void fireHoverExit() {

        ElementStateStruct exitElementStateStruct = hoveredElementInstance.getHandle().getHoverExitState();

        if (exitElementStateStruct != null) {
            hoveredElementInstance.setActiveHoverState(exitElementStateStruct);

            if (exitElementStateStruct.hasAction())
                executeCallback(exitElementStateStruct.getActionClass(), exitElementStateStruct.getActionMethod(),
                        exitElementStateStruct.getActionArg(), hoveredElementMenuInstance, hoveredElementWindowInstance,
                        hoveredElementInstance);
        }

        hoveredElementInstance.setHovered(false);
        hoveredElementInstance = null;
        hoveredElementMenuInstance = null;
        hoveredElementWindowInstance = null;
    }

    private void fireOnHoverPerFrame() {

        if (hoveredElementInstance == null)
            return;

        ElementStateStruct hoverElementStateStruct = hoveredElementInstance.getHandle().getHoverState();

        if (hoverElementStateStruct == null)
            return;

        hoveredElementInstance.setActiveHoverState(hoverElementStateStruct);

        if (hoverElementStateStruct.hasAction())
            executeCallback(hoverElementStateStruct.getActionClass(), hoverElementStateStruct.getActionMethod(),
                    hoverElementStateStruct.getActionArg(), hoveredElementMenuInstance, hoveredElementWindowInstance,
                    hoveredElementInstance);
    }

    private void clearHover() {

        pointElement(null);

        if (hoveredElementInstance == null)
            return;

        hoveredElementInstance.clearActiveHoverState();
        hoveredElementInstance.setHovered(false);
        hoveredElementInstance = null;
        hoveredElementMenuInstance = null;
        hoveredElementWindowInstance = null;
    }

    public void clearHoverIfWindowChanged(ObjectArrayList<WindowInstance> hoveredWindows) {

        if (hoveredElementInstance == null)
            return;

        if (draggedElementInstance != null)
            return;

        if (hoveredWindows.contains(hoveredElementWindowInstance))
            return;

        pointElement(null);
        fireHoverExit();
    }

    // Dismiss \\

    private void dismissOnEscape() {
        if (isDropdownOpen() && inputManager.getRawInput(hoveredElementWindowInstance).isKeyClicked(Keys.ESCAPE))
            dismissDropdown();
    }

    private void dismissOnChoice() {

        if (isDropdownOpen() && clickedElementInstance != null && clickedElementInstance != hoveredElementInstance)
            dismissDropdown();

        clickedElementInstance = null;
    }

    private void dismissDropdown() {

        dismissedElementInstance = hoveredElementInstance;
        clearHover();
    }

    private boolean isDropdownOpen() {
        return hoveredElementInstance != null && resolveActiveHoverRoot(hoveredElementInstance) != null;
    }

    // Scroll \\

    private void updateScroll(ObjectArrayList<WindowInstance> hoveredWindows) {
        for (int i = 0; i < hoveredWindows.size(); i++) {

            WindowInstance windowInstance = hoveredWindows.get(i);
            MenuListHandle menuListHandle = windowInstance.getMenuListHandle();

            if (!menuListHandle.isRaycastLocked())
                continue;

            float wheel = inputManager.getRawInput(windowInstance).getScrollY();

            if (wheel == 0f)
                continue;

            float mx = inputManager.getHoverMouseX(windowInstance);
            float my = inputManager.getHoverMouseY(windowInstance);

            ObjectArrayList<MenuInstance> menus = menuListHandle.getMenus();

            for (int j = menus.size() - 1; j >= 0; j--) {

                MenuInstance menuInstance = menus.get(j);

                if (!menuInstance.isVisible())
                    continue;

                ElementInstance scrollableElementInstance = scrollTestElements(
                        menuInstance.getElements(), mx, my, 0, 0, windowInstance.getWidth(),
                        windowInstance.getHeight());

                if (scrollableElementInstance != null) {
                    scrollElement(scrollableElementInstance, wheel * MenuSetting.MENU_SCROLL_PIXELS);
                    return;
                }
            }
        }
    }

    private ElementInstance scrollTestElements(
            ObjectArrayList<ElementInstance> elements,
            float mouseX, float mouseY,
            float clipLeft, float clipTop,
            float clipRight, float clipBottom) {

        for (int i = elements.size() - 1; i >= 0; i--) {

            ElementInstance elementInstance = elements.get(i);

            if (elementInstance.hasChildren()) {
                float cl = clipLeft, ct = clipTop, cr = clipRight, cb = clipBottom;

                if (elementInstance.getElementData().isMask()) {
                    cl = Math.max(cl, elementInstance.getComputedLeft());
                    ct = Math.max(ct, elementInstance.getComputedTop());
                    cr = Math.min(cr, elementInstance.getComputedLeft() + elementInstance.getComputedW());
                    cb = Math.min(cb, elementInstance.getComputedTop() + elementInstance.getComputedH());
                }

                ElementInstance childHitElementInstance = scrollTestElements(
                        elementInstance.getChildren(), mouseX, mouseY, cl, ct, cr, cb);

                if (childHitElementInstance != null)
                    return childHitElementInstance;
            }

            if (!elementInstance.getElementData().isScrollable())
                continue;

            if (mouseX < clipLeft || mouseX > clipRight || mouseY < clipTop || mouseY > clipBottom)
                continue;

            if (isHit(elementInstance, mouseX, mouseY))
                return elementInstance;
        }

        return null;
    }

    private void scrollElement(ElementInstance elementInstance, float distance) {
        if (elementInstance.getElementData().getStackDirection() == StackDirection.VERTICAL)
            elementInstance.setScrollY(elementInstance.getScrollY() - distance);
        else
            elementInstance.setScrollX(elementInstance.getScrollX() - distance);
    }

    // Point \\

    private void pointElement(ElementInstance elementInstance) {

        if (elementInstance == pointedElementInstance)
            return;

        if (pointedElementInstance != null)
            pointedElementInstance.setPointed(false);

        pointedElementInstance = elementInstance;

        if (pointedElementInstance != null)
            pointedElementInstance.setPointed(true);
    }

    private ElementInstance pointTestElements(
            ObjectArrayList<ElementInstance> elements,
            float mouseX, float mouseY,
            float clipLeft, float clipTop,
            float clipRight, float clipBottom) {

        for (int i = elements.size() - 1; i >= 0; i--) {

            ElementInstance elementInstance = elements.get(i);

            if (elementInstance.hasChildren()) {
                float cl = clipLeft, ct = clipTop, cr = clipRight, cb = clipBottom;

                if (elementInstance.getElementData().isMask()) {
                    cl = Math.max(cl, elementInstance.getComputedLeft());
                    ct = Math.max(ct, elementInstance.getComputedTop());
                    cr = Math.min(cr, elementInstance.getComputedLeft() + elementInstance.getComputedW());
                    cb = Math.min(cb, elementInstance.getComputedTop() + elementInstance.getComputedH());
                }

                ElementInstance childHitElementInstance = pointTestElements(
                        elementInstance.getChildren(), mouseX, mouseY, cl, ct, cr, cb);

                if (childHitElementInstance != null)
                    return childHitElementInstance;
            }

            if (elementInstance.isClickExpanded() && elementInstance.hasClickStateChildren()) {
                ElementInstance childHitElementInstance = pointTestElements(
                        elementInstance.getClickStateChildren(), mouseX, mouseY,
                        clipLeft, clipTop, clipRight, clipBottom);

                if (childHitElementInstance != null)
                    return childHitElementInstance;
            }

            if (elementInstance.hasActiveHoverState()) {
                ElementInstance activeRootElementInstance = resolveActiveHoverRoot(elementInstance);

                if (activeRootElementInstance != null) {
                    ElementInstance childHitElementInstance = pointTestElements(
                            activeRootElementInstance.getChildren(), mouseX, mouseY,
                            clipLeft, clipTop, clipRight, clipBottom);

                    if (childHitElementInstance != null)
                        return childHitElementInstance;
                }

                ObjectArrayList<ElementInstance> activeChildren = resolveActiveHoverChildren(elementInstance);

                if (activeChildren != null && !activeChildren.isEmpty()) {
                    ElementInstance childHitElementInstance = pointTestElements(
                            activeChildren, mouseX, mouseY,
                            clipLeft, clipTop, clipRight, clipBottom);

                    if (childHitElementInstance != null)
                        return childHitElementInstance;
                }
            }

            if (!elementInstance.getElementData().hasHoverColor())
                continue;

            if (mouseX < clipLeft || mouseX > clipRight || mouseY < clipTop || mouseY > clipBottom)
                continue;

            if (isHit(elementInstance, mouseX, mouseY))
                return elementInstance;
        }

        return null;
    }

    // Hover Test \\

    private ElementInstance hoverTestElements(
            ObjectArrayList<ElementInstance> elements,
            float mouseX, float mouseY,
            float clipLeft, float clipTop,
            float clipRight, float clipBottom) {

        for (int i = elements.size() - 1; i >= 0; i--) {

            ElementInstance elementInstance = elements.get(i);

            if (elementInstance.hasChildren()) {
                float cl = clipLeft, ct = clipTop, cr = clipRight, cb = clipBottom;

                if (elementInstance.getElementData().isMask()) {
                    cl = Math.max(cl, elementInstance.getComputedLeft());
                    ct = Math.max(ct, elementInstance.getComputedTop());
                    cr = Math.min(cr, elementInstance.getComputedLeft() + elementInstance.getComputedW());
                    cb = Math.min(cb, elementInstance.getComputedTop() + elementInstance.getComputedH());
                }

                ElementInstance childHitElementInstance = hoverTestElements(
                        elementInstance.getChildren(), mouseX, mouseY, cl, ct, cr, cb);

                if (childHitElementInstance != null)
                    return childHitElementInstance;
            }

            if (elementInstance.isClickExpanded() && elementInstance.hasClickStateChildren()) {
                ElementInstance childHitElementInstance = hoverTestElements(
                        elementInstance.getClickStateChildren(), mouseX, mouseY,
                        clipLeft, clipTop, clipRight, clipBottom);

                if (childHitElementInstance != null)
                    return childHitElementInstance;
            }

            if (elementInstance.hasActiveHoverState()) {
                ElementInstance activeRootElementInstance = resolveActiveHoverRoot(elementInstance);

                if (activeRootElementInstance != null) {
                    if (isHit(activeRootElementInstance, mouseX, mouseY)
                            && mouseX >= clipLeft && mouseX <= clipRight
                            && mouseY >= clipTop && mouseY <= clipBottom)
                        return elementInstance;

                    ElementInstance childHitElementInstance = hoverTestElements(
                            activeRootElementInstance.getChildren(), mouseX, mouseY,
                            clipLeft, clipTop, clipRight, clipBottom);

                    if (childHitElementInstance != null)
                        return elementInstance;
                }

                ObjectArrayList<ElementInstance> activeChildren = resolveActiveHoverChildren(elementInstance);

                if (activeChildren != null && !activeChildren.isEmpty()) {
                    ElementInstance childHitElementInstance = hoverTestElements(
                            activeChildren, mouseX, mouseY,
                            clipLeft, clipTop, clipRight, clipBottom);

                    if (childHitElementInstance != null)
                        return elementInstance;
                }
            }

            if (!elementInstance.isHoverable())
                continue;

            if (mouseX < clipLeft || mouseX > clipRight || mouseY < clipTop || mouseY > clipBottom)
                continue;

            if (isHit(elementInstance, mouseX, mouseY))
                return elementInstance;
        }

        return null;
    }

    // Click Test \\

    private boolean hitTestElements(
            ObjectArrayList<ElementInstance> elements,
            float mouseX, float mouseY,
            float clipLeft, float clipTop,
            float clipRight, float clipBottom,
            MenuInstance menuInstance) {

        for (int i = elements.size() - 1; i >= 0; i--) {

            ElementInstance elementInstance = elements.get(i);

            if (elementInstance.hasChildren()) {
                float cl = clipLeft, ct = clipTop, cr = clipRight, cb = clipBottom;

                if (elementInstance.getElementData().isMask()) {
                    cl = Math.max(cl, elementInstance.getComputedLeft());
                    ct = Math.max(ct, elementInstance.getComputedTop());
                    cr = Math.min(cr, elementInstance.getComputedLeft() + elementInstance.getComputedW());
                    cb = Math.min(cb, elementInstance.getComputedTop() + elementInstance.getComputedH());
                }

                if (hitTestElements(elementInstance.getChildren(), mouseX, mouseY,
                        cl, ct, cr, cb, menuInstance))
                    return true;
            }

            if (elementInstance.isClickExpanded() && elementInstance.hasClickStateChildren()) {
                if (hitTestElements(elementInstance.getClickStateChildren(), mouseX, mouseY,
                        clipLeft, clipTop, clipRight, clipBottom, menuInstance))
                    return true;
            }

            if (elementInstance.hasActiveHoverState()) {
                ElementInstance activeRootElementInstance = resolveActiveHoverRoot(elementInstance);

                if (activeRootElementInstance != null) {
                    if (hitTestElements(activeRootElementInstance.getChildren(), mouseX, mouseY,
                            clipLeft, clipTop, clipRight, clipBottom, menuInstance))
                        return true;
                }

                ObjectArrayList<ElementInstance> activeChildren = resolveActiveHoverChildren(elementInstance);

                if (activeChildren != null && !activeChildren.isEmpty()) {
                    if (hitTestElements(activeChildren, mouseX, mouseY,
                            clipLeft, clipTop, clipRight, clipBottom, menuInstance))
                        return true;
                }
            }

            if (!elementInstance.hasClickState() && !elementInstance.hasAction())
                continue;

            if (mouseX < clipLeft || mouseX > clipRight || mouseY < clipTop || mouseY > clipBottom)
                continue;

            if (!isHit(elementInstance, mouseX, mouseY))
                continue;

            playClick(menuInstance);

            if (elementInstance.hasClickState() && elementInstance.hasClickStateChildren()) {
                toggleClickState(elementInstance, menuInstance.getWindow());
                return true;
            }

            clickedElementInstance = elementInstance;
            executeCallback(
                    elementInstance.getEffectiveActionClass(),
                    elementInstance.getEffectiveActionMethod(),
                    elementInstance.getEffectiveActionArg(),
                    menuInstance, menuInstance.getWindow(), elementInstance);
            return true;
        }

        return false;
    }

    // Hover State \\

    private ElementInstance resolveActiveHoverRoot(ElementInstance elementInstance) {

        ElementStateStruct activeElementStateStruct = elementInstance.getActiveHoverState();

        if (activeElementStateStruct == null || !activeElementStateStruct.hasMaster())
            return null;

        ElementHandle elementHandle = elementInstance.getHandle();

        if (activeElementStateStruct == elementHandle.getHoverEnterState())
            return elementInstance.getHoverEnterStateRoot();

        if (activeElementStateStruct == elementHandle.getHoverState())
            return elementInstance.getHoverStateRoot();

        if (activeElementStateStruct == elementHandle.getHoverExitState())
            return elementInstance.getHoverExitStateRoot();

        return null;
    }

    private ObjectArrayList<ElementInstance> resolveActiveHoverChildren(ElementInstance elementInstance) {

        ElementStateStruct activeElementStateStruct = elementInstance.getActiveHoverState();

        if (activeElementStateStruct == null)
            return null;

        ElementHandle elementHandle = elementInstance.getHandle();

        if (activeElementStateStruct == elementHandle.getHoverEnterState())
            return elementInstance.getHoverEnterStateChildren();

        if (activeElementStateStruct == elementHandle.getHoverState())
            return elementInstance.getHoverStateChildren();

        if (activeElementStateStruct == elementHandle.getHoverExitState())
            return elementInstance.getHoverExitStateChildren();

        return null;
    }

    // Sound \\

    private void playClick(MenuInstance menuInstance) {
        soundCueManager.playCue(menuInstance.getMenuData().getClickCueID());
    }

    // Toggle \\

    private void toggleClickState(ElementInstance elementInstance, WindowInstance windowInstance) {

        if (openClickStateElementInstance != null && openClickStateElementInstance != elementInstance)
            collapseClickState();

        boolean expanding = !elementInstance.isClickExpanded();

        elementInstance.setClickExpanded(expanding);
        openClickStateElementInstance = expanding ? elementInstance : null;
        openClickStateWindowInstance = expanding ? windowInstance : null;
    }

    private void collapseClickState() {

        openClickStateElementInstance.setClickExpanded(false);
        openClickStateElementInstance = null;
        openClickStateWindowInstance = null;
    }

    // Collapse \\

    private void checkClickStateCollapse(ObjectArrayList<WindowInstance> hoveredWindows) {

        if (openClickStateElementInstance == null)
            return;

        if (!hoveredWindows.contains(openClickStateWindowInstance)) {
            collapseClickState();
            return;
        }

        float mouseX = inputManager.getHoverMouseX(openClickStateWindowInstance);
        float mouseY = inputManager.getHoverMouseY(openClickStateWindowInstance);

        float left = openClickStateElementInstance.getComputedLeft() - collapseTolerance;
        float right =
                openClickStateElementInstance.getComputedLeft() + openClickStateElementInstance.getComputedW()
                + collapseTolerance;
        float top =
                openClickStateElementInstance.getComputedTop() - openClickStateElementInstance.getClickStateContentH()
                - collapseTolerance;
        float bottom =
                openClickStateElementInstance.getComputedTop() + openClickStateElementInstance.getComputedH()
                + collapseTolerance;

        if (mouseX < left || mouseX > right || mouseY < top || mouseY > bottom)
            collapseClickState();
    }

    // Callbacks \\

    public void executeAction(
            String actionClass,
            String actionMethod,
            String actionArg,
            WindowInstance windowInstance) {
        executeCallback(actionClass, actionMethod, actionArg, null, windowInstance, null);
    }

    public void verifyAction(String actionClass, String actionMethod) {
        getResolvedCallbackStruct(actionClass, actionMethod);
    }

    private void executeCallback(
            String actionClass, String actionMethod, String actionArg,
            MenuInstance menuInstance, WindowInstance windowInstance, ElementInstance elementInstance) {

        if (actionClass == null || actionMethod == null)
            return;

        ResolvedCallbackStruct resolvedCallbackStruct = getResolvedCallbackStruct(actionClass, actionMethod);
        ContextPackage context = windowInstance != null ? windowInstance.getContext() : null;
        Object target = internal.getUnchecked(context, resolvedCallbackStruct.type);

        fillArguments(resolvedCallbackStruct, actionArg, menuInstance, windowInstance, elementInstance);
        internal.isolate(context, () -> invokeMethod(target, resolvedCallbackStruct));
    }

    private ResolvedCallbackStruct getResolvedCallbackStruct(String actionClass, String actionMethod) {

        Object2ObjectOpenHashMap<String, ResolvedCallbackStruct> method2Callback =
                actionClass2Callbacks.get(actionClass);

        if (method2Callback == null) {
            method2Callback = new Object2ObjectOpenHashMap<>();
            actionClass2Callbacks.put(actionClass, method2Callback);
        }

        ResolvedCallbackStruct resolvedCallbackStruct = method2Callback.get(actionMethod);

        if (resolvedCallbackStruct == null) {
            resolvedCallbackStruct = resolveCallback(actionClass, actionMethod);
            method2Callback.put(actionMethod, resolvedCallbackStruct);
        }

        return resolvedCallbackStruct;
    }

    private ResolvedCallbackStruct resolveCallback(String actionClass, String actionMethod) {
        try {
            Class<?> type = Class.forName(actionClass);
            Method method = findCallbackMethod(type, actionMethod);

            if (method == null)
                return throwException("No compatible method '" + actionMethod + "' on '" + actionClass
                        + "' — every parameter must be String, MenuInstance, WindowInstance or ElementInstance.");

            return new ResolvedCallbackStruct(type, method);
        } catch (ClassNotFoundException e) {
            return throwException("Callback class not found: " + actionClass, e);
        }
    }

    private Method findCallbackMethod(Class<?> targetClass, String methodName) {

        for (Method method : targetClass.getMethods()) {

            if (!method.getName().equals(methodName))
                continue;

            if (isFullySupported(method.getParameterTypes()))
                return method;
        }

        return null;
    }

    private boolean isFullySupported(Class<?>[] paramTypes) {

        for (Class<?> type : paramTypes)
            if (type != String.class && type != MenuInstance.class
                    && type != WindowInstance.class && type != ElementInstance.class)
                return false;

        return true;
    }

    private void fillArguments(
            ResolvedCallbackStruct resolvedCallbackStruct, String arg,
            MenuInstance menuInstance, WindowInstance windowInstance, ElementInstance elementInstance) {

        Class<?>[] paramTypes = resolvedCallbackStruct.paramTypes;
        Object[] args = resolvedCallbackStruct.args;

        for (int i = 0; i < paramTypes.length; i++) {

            Class<?> type = paramTypes[i];

            if (type == String.class)
                args[i] = arg;
            else if (type == MenuInstance.class)
                args[i] = menuInstance;
            else if (type == WindowInstance.class)
                args[i] = windowInstance;
            else
                args[i] = elementInstance;
        }
    }

    private void invokeMethod(Object target, ResolvedCallbackStruct resolvedCallbackStruct) {
        try {
            resolvedCallbackStruct.method.invoke(target, resolvedCallbackStruct.args);
        } catch (Exception e) {
            throwException("Callback failed: " + resolvedCallbackStruct.method.getName(), e);
        }
    }

    private static final class ResolvedCallbackStruct {

        /*
         * A menu callback's class and method found once by reflection, with its parameter types and the argument array
         * reused on every call.
         */

        // Identity
        private final Class<?> type;
        private final Method method;
        private final Class<?>[] paramTypes;
        private final Object[] args;

        ResolvedCallbackStruct(Class<?> type, Method method) {

            this.type = type;
            this.method = method;
            this.paramTypes = method.getParameterTypes();
            this.args = new Object[paramTypes.length];
        }
    }

    // Utility \\

    private boolean isHit(ElementInstance elementInstance, float mouseX, float mouseY) {
        return elementInstance.containsPoint(mouseX, mouseY);
    }

    // Accessible \\

    public MenuInstance getHoveredMenu() {
        return hoveredElementMenuInstance;
    }

    public boolean isClickTaken() {
        return clickTaken;
    }

}