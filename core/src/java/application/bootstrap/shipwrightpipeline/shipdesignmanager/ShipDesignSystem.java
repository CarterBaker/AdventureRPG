package application.bootstrap.shipwrightpipeline.shipdesignmanager;

import application.bootstrap.craftingpipeline.drafting.DraftLeave;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.craftingpipeline.util.DraftNameUtility;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackInstance;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.ElementHitSystem;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.util.NameInputUtility;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignSessionInstance;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignTool;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import engine.graphics.color.PackedColorUtility;
import engine.input.Buttons;
import engine.input.Input;
import engine.input.Keys;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.settings.KeyBindings;

public class ShipDesignSystem extends SystemPackage {

    /*
     * The painter's easel in this window, where the designs ships fly are
     * painted, its menu matching the drafting table's. open() lays the easel
     * menu over the window; the session it opens is kept, so an easel opened
     * again shows the design left on it. Everything is worked through a
     * cursor on the canvas so the easel can be driven without a pointer: the
     * movement bindings step it a texel at a time, repeating while held, and
     * the pointer moves it whenever it passes over the canvas. The jump
     * binding or the left button works the tool in hand, a stroke at a time,
     * and the sprint binding or the right button erases; the activate binding
     * takes up the next tool, the cycle bindings the next or last brush and
     * the level bindings or the wheel size it. Undo, redo and save work as
     * everywhere else; the pause binding walks away from the easel, asking
     * first over unsaved work, and while a dialog is open the easel takes no
     * input of its own. While the name is typed the keys type it, Enter keeps
     * it and the pause binding drops it. Every colour of the design palette
     * is a swatch, laid once as the easel opens; the layers are listed again
     * only when they change, and the labels whenever the session does.
     */

    // Internal
    private ShipDesignManager shipDesignManager;
    private MenuManager menuManager;
    private InputManager inputManager;
    private WindowManager windowManager;
    private ElementHitSystem elementHitSystem;
    private ShipDesignDialogSystem shipDesignDialogSystem;

    // Session
    private ShipDesignSessionInstance shipDesignSessionInstance;

    // Menus
    private MenuInstance easelMenuInstance;

    // Input
    private boolean opening;
    private boolean focused;
    private boolean focusedLastFrame;
    private boolean pressing;
    private float pointerX;
    private float pointerY;

    // Cursor
    private float repeatCountdown;
    private boolean stepping;

    // Canvas
    private float canvasLeft;
    private float canvasBottom;
    private float canvasSize;
    private float texelSize;

    // Labels
    private int shownRevision;
    private int shownLayerRevision;
    private int shownActiveLayer;
    private ImageLayerStackInstance shownImageLayerStackInstance;
    private StringBuilder textStringBuilder;

    // Colors
    private MenuColorStruct[] swatchColors;
    private MenuColorStruct pickedToolMenuColorStruct;

    // Internal \\

    @Override
    protected void create() {

        // Labels
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.textStringBuilder = new StringBuilder();

        // Colors
        int[] palette = ShipwrightSetting.SHIP_DESIGN_PALETTE;

        this.swatchColors = new MenuColorStruct[palette.length];

        for (int i = 0; i < palette.length; i++)
            swatchColors[i] = new MenuColorStruct(PackedColorUtility.toColor(palette[i]));

        this.pickedToolMenuColorStruct = new MenuColorStruct(ShipwrightSetting.SHIPWRIGHT_PICKED_TOOL_COLOR);
    }

    @Override
    protected void get() {

        this.shipDesignManager = get(ShipDesignManager.class);
        this.menuManager = get(MenuManager.class);
        this.inputManager = get(InputManager.class);
        this.windowManager = get(WindowManager.class);
        this.elementHitSystem = get(ElementHitSystem.class);
        this.shipDesignDialogSystem = get(ShipDesignDialogSystem.class);
    }

    // Open / Close \\

    public void open(DraftStorage storage) {

        if (isOpen())
            return;

        if (shipDesignSessionInstance == null || shipDesignSessionInstance.getStorage() != storage)
            this.shipDesignSessionInstance = shipDesignManager.openSession(storage);

        this.easelMenuInstance = menuManager.openMenu(ShipwrightSetting.SHIP_DESIGN_MENU_EASEL, context.getWindow());

        layColorSwatches();

        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownImageLayerStackInstance = null;
        this.opening = true;
        this.focused = false;
        this.focusedLastFrame = false;
        this.pressing = false;
        this.stepping = false;
    }

    public void close() {

        if (!isOpen())
            return;

        shipDesignManager.endStroke(shipDesignSessionInstance);
        shipDesignDialogSystem.closeDialog();

        if (shipDesignSessionInstance.isNaming())
            shipDesignSessionInstance.endNaming();

        this.easelMenuInstance = menuManager.closeMenu(easelMenuInstance);
    }

    public void setMenusShown(boolean shown) {

        if (!isOpen())
            return;

        if (shown)
            easelMenuInstance.show();
        else
            easelMenuInstance.hide();
    }

    private void layColorSwatches() {

        int perRow = ShipwrightSetting.SHIP_DESIGN_SWATCHES_PER_ROW;

        for (int start = 0; start < swatchColors.length; start += perRow) {

            ElementInstance rowElementInstance = menuManager.inject(
                    easelMenuInstance, ShipwrightSetting.SHIP_DESIGN_ENTRY_SWATCHES,
                    ShipwrightSetting.SHIP_DESIGN_TEMPLATE_SWATCH_ROW);

            for (int i = start; i < Math.min(start + perRow, swatchColors.length); i++) {

                int colorIndex = i;

                menuManager.inject(rowElementInstance, ShipwrightSetting.SHIP_DESIGN_TEMPLATE_SWATCH, swatch -> {
                    swatch.setActionArgOverride(Integer.toString(colorIndex));
                    swatch.setColorOverride(swatchColors[colorIndex]);
                });
            }
        }
    }

    // Update \\

    @Override
    protected void update() {

        if (!isOpen())
            return;

        WindowInstance windowInstance = context.getWindow();
        Input rawInput = inputManager.getRawInput(windowInstance);

        this.focusedLastFrame = focused;
        this.focused = windowManager.getFocusedWindow() == windowInstance;

        fitCanvas();

        if (opening) {
            this.opening = false;
            this.pointerX = inputManager.getHoverMouseX(windowInstance);
            this.pointerY = inputManager.getHoverMouseY(windowInstance);
        } else if (shipDesignDialogSystem.isOpen())
            letGo();
        else if (shipDesignSessionInstance.isNaming())
            updateNaming(windowInstance, rawInput);
        else if (updateBindings(windowInstance))
            return;
        else
            updateCursor(windowInstance, rawInput);

        refreshLabels();
    }

    private boolean updateBindings(WindowInstance windowInstance) {

        if (isClosable() && inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance)) {
            shipDesignDialogSystem.requestLeave(DraftLeave.CLOSE, ShipwrightSetting.SHIP_NAME_NONE);
            return true;
        }

        if (inputManager.bindingClicked(KeyBindings.ACTIVATE, windowInstance))
            shipDesignManager.setTool(
                    shipDesignSessionInstance,
                    ShipDesignTool.VALUES[
                            (shipDesignSessionInstance.getTool().ordinal() + 1) % ShipDesignTool.VALUES.length]);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_NEXT, windowInstance))
            shipDesignManager.cycleBrush(shipDesignSessionInstance, 1);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_PREVIOUS, windowInstance))
            shipDesignManager.cycleBrush(shipDesignSessionInstance, -1);

        if (inputManager.bindingClicked(KeyBindings.LEVEL_UP, windowInstance))
            shipDesignManager.stepBrushSize(shipDesignSessionInstance, 1);

        if (inputManager.bindingClicked(KeyBindings.LEVEL_DOWN, windowInstance))
            shipDesignManager.stepBrushSize(shipDesignSessionInstance, -1);

        if (inputManager.bindingClicked(KeyBindings.UNDO, windowInstance))
            shipDesignManager.undo(shipDesignSessionInstance);

        if (inputManager.bindingClicked(KeyBindings.REDO, windowInstance))
            shipDesignManager.redo(shipDesignSessionInstance);

        if (inputManager.bindingClicked(KeyBindings.SAVE, windowInstance))
            shipDesignDialogSystem.save();

        return false;
    }

    // Naming \\

    public void beginNaming() {
        if (isOpen() && !shipDesignSessionInstance.isNaming())
            shipDesignSessionInstance.beginNaming();
    }

    private void updateNaming(WindowInstance windowInstance, Input rawInput) {

        if (inputManager.bindingClicked(KeyBindings.PAUSE, windowInstance)) {
            shipDesignSessionInstance.endNaming();
            return;
        }

        if (rawInput.isKeyClicked(Keys.ENTER) || rawInput.isKeyClicked(Keys.NUMPAD_ENTER)) {
            shipDesignManager.confirmName(
                    shipDesignSessionInstance, shipDesignSessionInstance.getNameBuffer().toString().trim());
            return;
        }

        if (NameInputUtility.typeName(
                rawInput, shipDesignSessionInstance.getNameBuffer(), ShipwrightSetting.SHIP_NAME_MAX_LENGTH))
            shipDesignSessionInstance.markChanged();
    }

    // Cursor \\

    private void fitCanvas() {

        ElementInstance areaElementInstance =
                easelMenuInstance.getEntryPoint(ShipwrightSetting.SHIP_DESIGN_ENTRY_CANVAS);
        int size = ShipwrightSetting.SHIP_DESIGN_SIZE;

        this.texelSize =
                Math.max(0f, Math.min(areaElementInstance.getComputedW(), areaElementInstance.getComputedH()) / size);
        this.canvasSize = size * texelSize;
        this.canvasLeft =
                areaElementInstance.getComputedLeft()
                        + (areaElementInstance.getComputedW() - canvasSize) * EngineSetting.HALF;
        this.canvasBottom =
                areaElementInstance.getComputedTop()
                        + (areaElementInstance.getComputedH() - canvasSize) * EngineSetting.HALF;
    }

    private void updateCursor(WindowInstance windowInstance, Input rawInput) {

        boolean pointerOver = updatePointer(windowInstance, rawInput);

        stepCursor(windowInstance);

        boolean drawing = inputManager.bindingHeld(KeyBindings.JUMP, windowInstance)
                || pointerOver && rawInput.isMouseDown(Buttons.LEFT);
        boolean erasing = inputManager.bindingHeld(KeyBindings.SPRINT, windowInstance)
                || pointerOver && rawInput.isMouseDown(Buttons.RIGHT);

        if (pressing && !drawing && !erasing) {
            letGo();
            return;
        }

        if (!pressing && focusedLastFrame && (drawing || erasing)) {
            this.pressing = true;
            shipDesignManager.beginStroke(shipDesignSessionInstance, erasing && !drawing);
            return;
        }

        if (pressing)
            shipDesignManager.carryStroke(shipDesignSessionInstance);
    }

    private void letGo() {

        if (!pressing)
            return;

        this.pressing = false;
        shipDesignManager.endStroke(shipDesignSessionInstance);
        shipDesignSessionInstance.markChanged();
    }

    private boolean updatePointer(WindowInstance windowInstance, Input rawInput) {

        float mouseX = inputManager.getHoverMouseX(windowInstance);
        float mouseY = inputManager.getHoverMouseY(windowInstance);
        boolean moved = mouseX != pointerX || mouseY != pointerY;
        boolean over = isPointerFree(windowInstance) && texelSize > 0f
                && mouseX >= canvasLeft && mouseX < canvasLeft + canvasSize
                && mouseY >= canvasBottom && mouseY < canvasBottom + canvasSize;

        this.pointerX = mouseX;
        this.pointerY = mouseY;

        if (!over)
            return false;

        if (moved || rawInput.isMouseDown(Buttons.LEFT) || rawInput.isMouseDown(Buttons.RIGHT))
            shipDesignSessionInstance.moveCursor(
                    (int) ((mouseX - canvasLeft) / texelSize),
                    ShipwrightSetting.SHIP_DESIGN_SIZE - 1 - (int) ((mouseY - canvasBottom) / texelSize));

        float wheel = rawInput.getScrollY();

        if (wheel != 0f)
            shipDesignManager.stepBrushSize(shipDesignSessionInstance, wheel > 0f ? 1 : -1);

        return true;
    }

    private void stepCursor(WindowInstance windowInstance) {

        int stepX = (inputManager.bindingHeld(KeyBindings.MOVE_RIGHT, windowInstance) ? 1 : 0)
                - (inputManager.bindingHeld(KeyBindings.MOVE_LEFT, windowInstance) ? 1 : 0);
        int stepY = (inputManager.bindingHeld(KeyBindings.MOVE_BACK, windowInstance) ? 1 : 0)
                - (inputManager.bindingHeld(KeyBindings.MOVE_FORWARD, windowInstance) ? 1 : 0);

        if (stepX == 0 && stepY == 0) {
            this.stepping = false;
            return;
        }

        if (stepping) {

            repeatCountdown -= internal.getDeltaTime();

            if (repeatCountdown > 0f)
                return;

            repeatCountdown += ShipwrightSetting.SHIPWRIGHT_CURSOR_REPEAT_INTERVAL;
        } else {
            this.stepping = true;
            this.repeatCountdown = ShipwrightSetting.SHIPWRIGHT_CURSOR_REPEAT_DELAY;
        }

        int last = ShipwrightSetting.SHIP_DESIGN_SIZE - 1;

        shipDesignSessionInstance.moveCursor(
                Math.clamp(shipDesignSessionInstance.getCursorX() + stepX, 0, last),
                Math.clamp(shipDesignSessionInstance.getCursorY() + stepY, 0, last));
    }

    private boolean isPointerFree(WindowInstance windowInstance) {

        if (windowManager.getHoveredWindow() != windowInstance)
            return false;

        MenuInstance hoveredMenuInstance = elementHitSystem.getHoveredMenu();

        return hoveredMenuInstance == null || hoveredMenuInstance.getWindow() != windowInstance;
    }

    // Labels \\

    private void refreshLabels() {

        if (shipDesignSessionInstance.getRevision() == shownRevision)
            return;

        this.shownRevision = shipDesignSessionInstance.getRevision();

        setLabel(ShipwrightSetting.SHIP_DESIGN_ENTRY_NAME, resolveName());
        setLabel(ShipwrightSetting.SHIP_DESIGN_ENTRY_STATUS, shipDesignSessionInstance.getStatus());
        setLabel(ShipwrightSetting.SHIP_DESIGN_ENTRY_HINT, ShipwrightSetting.SHIP_DESIGN_TEXT_HINT);
        setLabel(ShipwrightSetting.SHIP_DESIGN_ENTRY_INSPECT, resolveInspection());
        easelMenuInstance.getEntryPoint(ShipwrightSetting.SHIP_DESIGN_ENTRY_COLOR)
                .setColorOverride(swatchColors[shipDesignSessionInstance.getColorIndex()]);
        refreshTools();
        refreshLayers();
    }

    private String resolveName() {

        textStringBuilder.setLength(0);

        if (shipDesignSessionInstance.isNaming())
            return textStringBuilder.append(shipDesignSessionInstance.getNameBuffer())
                    .append(ShipwrightSetting.SHIPWRIGHT_NAME_CARET).toString();

        if (shipDesignSessionInstance.getDesignName().isEmpty())
            textStringBuilder.append(ShipwrightSetting.SHIP_DESIGN_NAME_UNNAMED);
        else
            textStringBuilder.append(DraftNameUtility.toWords(shipDesignSessionInstance.getDesignName()));

        if (shipDesignSessionInstance.isDirty())
            textStringBuilder.append(ShipwrightSetting.SHIPWRIGHT_NAME_DIRTY);

        return textStringBuilder.toString();
    }

    private String resolveInspection() {

        textStringBuilder.setLength(0);

        return textStringBuilder.append(shipDesignSessionInstance.getTool().getTitle())
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_SEPARATOR).append(ShipwrightSetting.SHIP_DESIGN_TEXT_TEXEL)
                .append(shipDesignSessionInstance.getCursorX()).append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                .append(shipDesignSessionInstance.getCursorY()).append(ShipwrightSetting.SHIPWRIGHT_TEXT_SEPARATOR)
                .append(ShipwrightSetting.SHIP_DESIGN_TEXT_COLOR).append(shipDesignSessionInstance.getColorIndex() + 1)
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_SEPARATOR).append(ShipwrightSetting.SHIP_DESIGN_TEXT_BRUSH)
                .append(shipDesignManager.getBrushName()).append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA)
                .append(shipDesignSessionInstance.getBrushSize()).toString();
    }

    private void refreshTools() {

        ElementInstance toolsElementInstance =
                easelMenuInstance.getEntryPoint(ShipwrightSetting.SHIP_DESIGN_ENTRY_TOOLS);

        for (int i = 0; i < toolsElementInstance.getChildren().size() && i < ShipDesignTool.VALUES.length; i++)
            toolsElementInstance.getChildren().get(i).setColorOverride(
                    ShipDesignTool.VALUES[i] == shipDesignSessionInstance.getTool() ? pickedToolMenuColorStruct : null);
    }

    private void refreshLayers() {

        ImageLayerStackInstance imageLayerStackInstance = shipDesignSessionInstance.getLayered().getStack();

        if (imageLayerStackInstance == shownImageLayerStackInstance
                && imageLayerStackInstance.getLayerRevision() == shownLayerRevision
                && imageLayerStackInstance.getActiveLayer() == shownActiveLayer)
            return;

        this.shownImageLayerStackInstance = imageLayerStackInstance;
        this.shownLayerRevision = imageLayerStackInstance.getLayerRevision();
        this.shownActiveLayer = imageLayerStackInstance.getActiveLayer();

        menuManager.ejectAll(easelMenuInstance, ShipwrightSetting.SHIP_DESIGN_ENTRY_LAYERS);

        for (int i = imageLayerStackInstance.getLayerCount() - 1; i >= 0; i--) {

            int layerIndex = i;
            String layerName = imageLayerStackInstance.isLayerVisible(i)
                    ? imageLayerStackInstance.getLayerName(i)
                    : imageLayerStackInstance.getLayerName(i) + ShipwrightSetting.SHIP_DESIGN_TEXT_LAYER_HIDDEN;

            menuManager.inject(easelMenuInstance, ShipwrightSetting.SHIP_DESIGN_ENTRY_LAYERS,
                    ShipwrightSetting.SHIP_DESIGN_TEMPLATE_LAYER_ROW, row -> {
                        ElementInstance eyeElementInstance =
                                row.findChildById(ShipwrightSetting.SHIP_DESIGN_ELEMENT_LAYER_EYE);
                        ElementInstance pickElementInstance =
                                row.findChildById(ShipwrightSetting.SHIP_DESIGN_ELEMENT_LAYER_PICK);

                        eyeElementInstance.setActionArgOverride(Integer.toString(layerIndex));
                        pickElementInstance.setActionArgOverride(Integer.toString(layerIndex));
                        pickElementInstance.setColorOverride(
                                layerIndex == imageLayerStackInstance.getActiveLayer()
                                        ? pickedToolMenuColorStruct
                                        : null);
                        row.findChildById(ShipwrightSetting.SHIP_DESIGN_ELEMENT_LAYER_LABEL).setFontText(layerName);
                    });
        }
    }

    private void setLabel(int entryPoint, String value) {

        ElementInstance labelElementInstance = easelMenuInstance.getEntryPoint(entryPoint);

        if (labelElementInstance != null)
            labelElementInstance.setFontText(value);
    }

    // Accessible \\

    public boolean isOpen() {
        return easelMenuInstance != null;
    }

    public boolean isClosable() {
        return isOpen() && shipDesignSessionInstance.getStorage() == DraftStorage.SAVES;
    }

    public ShipDesignSessionInstance getSession() {
        return shipDesignSessionInstance;
    }

    public MenuInstance getEaselMenu() {
        return easelMenuInstance;
    }

    public float getCanvasLeft() {
        return canvasLeft;
    }

    public float getCanvasBottom() {
        return canvasBottom;
    }

    public float getCanvasSize() {
        return canvasSize;
    }
}
