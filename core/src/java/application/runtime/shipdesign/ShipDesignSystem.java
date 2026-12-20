package application.runtime.shipdesign;

import application.bootstrap.craftingpipeline.drafting.DraftLeave;
import application.bootstrap.craftingpipeline.drafting.DraftStorage;
import application.bootstrap.craftingpipeline.util.DraftNameUtility;
import application.bootstrap.imagepipeline.imagelayer.ImageLayerStackInstance;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.ElementHitSystem;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.shipwrightpipeline.ShipwrightSetting;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignSessionInstance;
import application.bootstrap.shipwrightpipeline.shipdesign.ShipDesignTool;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import application.kernel.windowpipeline.windowmanager.WindowManager;
import application.runtime.menueventsmanager.util.NameInputUtility;
import engine.graphics.color.Color;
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
    private ShipDesignSessionInstance session;

    // Menus
    private MenuInstance easelMenu;

    // Input — the bindings that opened the easel are ignored the frame it opens
    private boolean opening;
    private boolean focused;
    private boolean focusedLastFrame;
    private boolean pressing;
    private float pointerX;
    private float pointerY;

    // Cursor — seconds until a held movement binding steps the cursor again
    private float repeatCountdown;
    private boolean stepping;

    // Canvas — the window square the design's texels are drawn in, and the side of one texel in pixels
    private float canvasLeft;
    private float canvasBottom;
    private float canvasSize;
    private float texelSize;

    // Labels — what was last shown: the session's revision, and the layers as they stood
    private int shownRevision;
    private int shownLayerRevision;
    private int shownActiveLayer;
    private ImageLayerStackInstance shownStack;
    private StringBuilder text;

    // Colors — every swatch's colour and the tool in hand's
    private MenuColorStruct[] swatchColors;
    private MenuColorStruct pickedToolColor;

    // Base \\

    @Override
    protected void create() {

        // Labels
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.text = new StringBuilder();

        // Colors
        int[] palette = ShipwrightSetting.SHIP_DESIGN_PALETTE;

        this.swatchColors = new MenuColorStruct[palette.length];

        for (int i = 0; i < palette.length; i++)
            swatchColors[i] = new MenuColorStruct(new Color(
                    ((palette[i] >>> (Byte.SIZE * 2)) & EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                            / EngineSetting.COLOR_CHANNEL_BYTE_MAX,
                    ((palette[i] >>> Byte.SIZE) & EngineSetting.PACKED_COLOR_CHANNEL_MASK)
                            / EngineSetting.COLOR_CHANNEL_BYTE_MAX,
                    (palette[i] & EngineSetting.PACKED_COLOR_CHANNEL_MASK) / EngineSetting.COLOR_CHANNEL_BYTE_MAX,
                    1f));

        this.pickedToolColor = new MenuColorStruct(ShipwrightSetting.SHIPWRIGHT_PICKED_TOOL_COLOR);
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

    // The easel opened keeping its designs in a storage: the game's own at the editor's, the player's saves in the
    // game
    public void open(DraftStorage storage) {

        if (isOpen())
            return;

        if (session == null || session.getStorage() != storage)
            this.session = shipDesignManager.openSession(storage);

        this.easelMenu = menuManager.openMenu(ShipwrightSetting.SHIP_DESIGN_MENU_EASEL, context.getWindow());

        layColorSwatches();

        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownStack = null;
        this.opening = true;
        this.focused = false;
        this.focusedLastFrame = false;
        this.pressing = false;
        this.stepping = false;
    }

    public void close() {

        if (!isOpen())
            return;

        shipDesignManager.endStroke(session);
        shipDesignDialogSystem.closeDialog();

        if (session.isNaming())
            session.endNaming();

        this.easelMenu = menuManager.closeMenu(easelMenu);
    }

    // Shows the easel's menu, or hides it while a dialog stands over the easel
    public void setMenusShown(boolean shown) {

        if (!isOpen())
            return;

        if (shown)
            easelMenu.show();
        else
            easelMenu.hide();
    }

    // Every colour of the design palette laid as a swatch, a row at a time
    private void layColorSwatches() {

        int perRow = ShipwrightSetting.SHIP_DESIGN_SWATCHES_PER_ROW;

        for (int start = 0; start < swatchColors.length; start += perRow) {

            ElementInstance row = menuManager.inject(easelMenu, ShipwrightSetting.SHIP_DESIGN_ENTRY_SWATCHES,
                    ShipwrightSetting.SHIP_DESIGN_TEMPLATE_SWATCH_ROW);

            for (int i = start; i < Math.min(start + perRow, swatchColors.length); i++) {

                int colorIndex = i;

                menuManager.inject(row, ShipwrightSetting.SHIP_DESIGN_TEMPLATE_SWATCH, swatch -> {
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

        WindowInstance window = context.getWindow();
        Input rawInput = inputManager.getRawInput(window);

        this.focusedLastFrame = focused;
        this.focused = windowManager.getFocusedWindow() == window;

        fitCanvas();

        if (opening) {
            this.opening = false;
            this.pointerX = inputManager.getHoverMouseX(window);
            this.pointerY = inputManager.getHoverMouseY(window);
        } else if (shipDesignDialogSystem.isOpen())
            letGo();
        else if (session.isNaming())
            updateNaming(window, rawInput);
        else if (updateBindings(window))
            return;
        else
            updateCursor(window, rawInput);

        refreshLabels();
    }

    // The easel's bindings, true when the pause binding asked to walk away from it
    private boolean updateBindings(WindowInstance window) {

        if (isClosable() && inputManager.bindingClicked(KeyBindings.PAUSE, window)) {
            shipDesignDialogSystem.requestLeave(DraftLeave.CLOSE, ShipwrightSetting.SHIP_NAME_NONE);
            return true;
        }

        if (inputManager.bindingClicked(KeyBindings.ACTIVATE, window))
            shipDesignManager.setTool(session,
                    ShipDesignTool.VALUES[(session.getTool().ordinal() + 1) % ShipDesignTool.VALUES.length]);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_NEXT, window))
            shipDesignManager.cycleBrush(session, 1);

        if (inputManager.bindingClicked(KeyBindings.CYCLE_PREVIOUS, window))
            shipDesignManager.cycleBrush(session, -1);

        if (inputManager.bindingClicked(KeyBindings.LEVEL_UP, window))
            shipDesignManager.stepBrushSize(session, 1);

        if (inputManager.bindingClicked(KeyBindings.LEVEL_DOWN, window))
            shipDesignManager.stepBrushSize(session, -1);

        if (inputManager.bindingClicked(KeyBindings.UNDO, window))
            shipDesignManager.undo(session);

        if (inputManager.bindingClicked(KeyBindings.REDO, window))
            shipDesignManager.redo(session);

        if (inputManager.bindingClicked(KeyBindings.SAVE, window))
            shipDesignDialogSystem.save();

        return false;
    }

    // Naming \\

    public void beginNaming() {

        if (isOpen() && !session.isNaming())
            session.beginNaming();
    }

    private void updateNaming(WindowInstance window, Input rawInput) {

        if (inputManager.bindingClicked(KeyBindings.PAUSE, window)) {
            session.endNaming();
            return;
        }

        if (rawInput.isKeyClicked(Keys.ENTER) || rawInput.isKeyClicked(Keys.NUMPAD_ENTER)) {
            shipDesignManager.confirmName(session, session.getNameBuffer().toString().trim());
            return;
        }

        if (NameInputUtility.typeName(rawInput, session.getNameBuffer(), ShipwrightSetting.SHIP_NAME_MAX_LENGTH))
            session.markChanged();
    }

    // Cursor \\

    // The canvas fitted into its area at the largest whole square that fits, centred
    private void fitCanvas() {

        ElementInstance area = easelMenu.getEntryPoint(ShipwrightSetting.SHIP_DESIGN_ENTRY_CANVAS);
        int size = ShipwrightSetting.SHIP_DESIGN_SIZE;

        this.texelSize = Math.max(0f, Math.min(area.getComputedW(), area.getComputedH()) / size);
        this.canvasSize = size * texelSize;
        this.canvasLeft = area.getComputedLeft() + (area.getComputedW() - canvasSize) * 0.5f;
        this.canvasBottom = area.getComputedTop() + (area.getComputedH() - canvasSize) * 0.5f;
    }

    // Moves the cursor by the pointer and the movement bindings, then starts, carries and ends the tool's work at it
    private void updateCursor(WindowInstance window, Input rawInput) {

        boolean pointerOver = updatePointer(window, rawInput);

        stepCursor(window);

        boolean drawing = inputManager.bindingHeld(KeyBindings.JUMP, window)
                || pointerOver && rawInput.isMouseDown(Buttons.LEFT);
        boolean erasing = inputManager.bindingHeld(KeyBindings.SPRINT, window)
                || pointerOver && rawInput.isMouseDown(Buttons.RIGHT);

        if (pressing && !drawing && !erasing) {
            letGo();
            return;
        }

        if (!pressing && focusedLastFrame && (drawing || erasing)) {
            this.pressing = true;
            shipDesignManager.beginStroke(session, erasing && !drawing);
            return;
        }

        if (pressing)
            shipDesignManager.carryStroke(session);
    }

    // The press let go, the stroke under way ended and the labels told the design changed
    private void letGo() {

        if (!pressing)
            return;

        this.pressing = false;
        shipDesignManager.endStroke(session);
        session.markChanged();
    }

    // The cursor put on the texel under the pointer once it moves over the canvas, the wheel sizing the brush; true
    // while the pointer lies over the canvas
    private boolean updatePointer(WindowInstance window, Input rawInput) {

        float mouseX = inputManager.getHoverMouseX(window);
        float mouseY = inputManager.getHoverMouseY(window);
        boolean moved = mouseX != pointerX || mouseY != pointerY;
        boolean over = isPointerFree(window) && texelSize > 0f
                && mouseX >= canvasLeft && mouseX < canvasLeft + canvasSize
                && mouseY >= canvasBottom && mouseY < canvasBottom + canvasSize;

        this.pointerX = mouseX;
        this.pointerY = mouseY;

        if (!over)
            return false;

        if (moved || rawInput.isMouseDown(Buttons.LEFT) || rawInput.isMouseDown(Buttons.RIGHT))
            session.moveCursor(
                    (int) ((mouseX - canvasLeft) / texelSize),
                    ShipwrightSetting.SHIP_DESIGN_SIZE - 1 - (int) ((mouseY - canvasBottom) / texelSize));

        float wheel = rawInput.getScrollY();

        if (wheel != 0f)
            shipDesignManager.stepBrushSize(session, wheel > 0f ? 1 : -1);

        return true;
    }

    // A texel a press of a movement binding, then again and again while it is held
    private void stepCursor(WindowInstance window) {

        int stepX = (inputManager.bindingHeld(KeyBindings.MOVE_RIGHT, window) ? 1 : 0)
                - (inputManager.bindingHeld(KeyBindings.MOVE_LEFT, window) ? 1 : 0);
        int stepY = (inputManager.bindingHeld(KeyBindings.MOVE_BACK, window) ? 1 : 0)
                - (inputManager.bindingHeld(KeyBindings.MOVE_FORWARD, window) ? 1 : 0);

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

        session.moveCursor(
                Math.clamp(session.getCursorX() + stepX, 0, last),
                Math.clamp(session.getCursorY() + stepY, 0, last));
    }

    // True while this window is hovered and no menu element of its own lies under the pointer
    private boolean isPointerFree(WindowInstance window) {

        if (windowManager.getHoveredWindow() != window)
            return false;

        MenuInstance hoveredMenu = elementHitSystem.getHoveredMenu();

        return hoveredMenu == null || hoveredMenu.getWindow() != window;
    }

    // Labels \\

    private void refreshLabels() {

        if (session.getRevision() == shownRevision)
            return;

        this.shownRevision = session.getRevision();

        setLabel(ShipwrightSetting.SHIP_DESIGN_ENTRY_NAME, resolveName());
        setLabel(ShipwrightSetting.SHIP_DESIGN_ENTRY_STATUS, session.getStatus());
        setLabel(ShipwrightSetting.SHIP_DESIGN_ENTRY_HINT, ShipwrightSetting.SHIP_DESIGN_TEXT_HINT);
        setLabel(ShipwrightSetting.SHIP_DESIGN_ENTRY_INSPECT, resolveInspection());
        easelMenu.getEntryPoint(ShipwrightSetting.SHIP_DESIGN_ENTRY_COLOR)
                .setColorOverride(swatchColors[session.getColorIndex()]);
        refreshTools();
        refreshLayers();
    }

    private String resolveName() {

        text.setLength(0);

        if (session.isNaming())
            return text.append(session.getNameBuffer()).append(ShipwrightSetting.SHIPWRIGHT_NAME_CARET).toString();

        if (session.getDesignName().isEmpty())
            text.append(ShipwrightSetting.SHIP_DESIGN_NAME_UNNAMED);
        else
            text.append(DraftNameUtility.toWords(session.getDesignName()));

        if (session.isDirty())
            text.append(ShipwrightSetting.SHIPWRIGHT_NAME_DIRTY);

        return text.toString();
    }

    // The tool in hand, the texel under the cursor, the colour chosen and the brush
    private String resolveInspection() {

        text.setLength(0);

        return text.append(session.getTool().getTitle()).append(ShipwrightSetting.SHIPWRIGHT_TEXT_SEPARATOR)
                .append(ShipwrightSetting.SHIP_DESIGN_TEXT_TEXEL).append(session.getCursorX())
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA).append(session.getCursorY())
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_SEPARATOR)
                .append(ShipwrightSetting.SHIP_DESIGN_TEXT_COLOR).append(session.getColorIndex() + 1)
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_SEPARATOR)
                .append(ShipwrightSetting.SHIP_DESIGN_TEXT_BRUSH).append(shipDesignManager.getBrushName())
                .append(ShipwrightSetting.SHIPWRIGHT_TEXT_COMMA).append(session.getBrushSize())
                .toString();
    }

    // The tool in hand lit among the tools
    private void refreshTools() {

        ElementInstance tools = easelMenu.getEntryPoint(ShipwrightSetting.SHIP_DESIGN_ENTRY_TOOLS);

        for (int i = 0; i < tools.getChildren().size() && i < ShipDesignTool.VALUES.length; i++)
            tools.getChildren().get(i).setColorOverride(
                    ShipDesignTool.VALUES[i] == session.getTool() ? pickedToolColor : null);
    }

    // The layers listed again, top first, the one painted lit, only when they changed
    private void refreshLayers() {

        ImageLayerStackInstance stack = session.getLayered().getStack();

        if (stack == shownStack && stack.getLayerRevision() == shownLayerRevision
                && stack.getActiveLayer() == shownActiveLayer)
            return;

        this.shownStack = stack;
        this.shownLayerRevision = stack.getLayerRevision();
        this.shownActiveLayer = stack.getActiveLayer();

        menuManager.ejectAll(easelMenu, ShipwrightSetting.SHIP_DESIGN_ENTRY_LAYERS);

        for (int i = stack.getLayerCount() - 1; i >= 0; i--) {

            int layerIndex = i;
            String layerName = stack.isLayerVisible(i)
                    ? stack.getLayerName(i)
                    : stack.getLayerName(i) + ShipwrightSetting.SHIP_DESIGN_TEXT_LAYER_HIDDEN;

            menuManager.inject(easelMenu, ShipwrightSetting.SHIP_DESIGN_ENTRY_LAYERS,
                    ShipwrightSetting.SHIP_DESIGN_TEMPLATE_LAYER_ROW, row -> {
                        ElementInstance eye = row.findChildById(ShipwrightSetting.SHIP_DESIGN_ELEMENT_LAYER_EYE);
                        ElementInstance pick = row.findChildById(ShipwrightSetting.SHIP_DESIGN_ELEMENT_LAYER_PICK);

                        eye.setActionArgOverride(Integer.toString(layerIndex));
                        pick.setActionArgOverride(Integer.toString(layerIndex));
                        pick.setColorOverride(layerIndex == stack.getActiveLayer() ? pickedToolColor : null);
                        row.findChildById(ShipwrightSetting.SHIP_DESIGN_ELEMENT_LAYER_LABEL).setFontText(layerName);
                    });
        }
    }

    private void setLabel(int entryPoint, String value) {

        ElementInstance label = easelMenu.getEntryPoint(entryPoint);

        if (label != null)
            label.setFontText(value);
    }

    // Accessible \\

    public boolean isOpen() {
        return easelMenu != null;
    }

    // Whether the pause binding walks away from the easel: only from one in the game, never the editor's
    public boolean isClosable() {
        return isOpen() && session.getStorage() == DraftStorage.SAVES;
    }

    public ShipDesignSessionInstance getSession() {
        return session;
    }

    public MenuInstance getEaselMenu() {
        return easelMenu;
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
