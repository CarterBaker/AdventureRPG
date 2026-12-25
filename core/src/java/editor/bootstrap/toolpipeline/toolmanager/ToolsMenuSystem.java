package editor.bootstrap.toolpipeline.toolmanager;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.DimensionValueStruct;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.ThemeColor;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.renderpipeline.fbomanager.FBOManager;
import application.bootstrap.shaderpipeline.spritemanager.SpriteManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.propertiespipeline.util.SliderUtility;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.tool.ToolActionGroupStruct;
import editor.bootstrap.toolpipeline.tool.ToolActionStruct;
import editor.bootstrap.toolpipeline.tool.ToolOptionStruct;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ToolsMenuSystem extends SystemPackage {

    /*
     * Opens the Tools menu: under the name of what the tools target works on,
     * the target window named after it in parentheses,
     * one row per tool it takes, its emblem beside its name, the tool in use
     * highlighted and every row carrying its tool's name, then each group of actions it lists under its
     * title, every action row carrying the action's key; and under that
     * tool's name, one row per option both it and the canvas have, laid out
     * for its kind: a number on a slider between step buttons and in a box
     * that opens for typing, a switch filled while on, and a choice naming
     * the one in use, its drop-down listing every choice under it while open,
     * every part carrying the option's name and every choice its own. The brush a tool strokes with is
     * chosen in the Brushes tab, never here. The rows are rebuilt only when
     * the target or its tool changes, a group of actions folding away under its title by a click on it, and the
     * options take only the height their rows need so the list has the rest; a value that moves, as under a dragged
     * slider, is set on its row in place.
     */

    // Internal
    private MenuManager menuManager;
    private FBOManager fboManager;
    private SpriteManager spriteManager;
    private ToolManager toolManager;
    private ActiveWindowManager activeWindowManager;

    // Menus
    private MenuInstance menuInstance;

    // Icons
    private int[] tool2IconTexture;

    // Rows
    private ObjectArrayList<ElementInstance> toolElements;
    private ObjectArrayList<ElementInstance> optionElements;
    private ObjectArrayList<ToolOption> shownOptions;
    private ObjectArrayList<ElementInstance> choiceElements;

    // Colors
    private MenuColorStruct menuColorStruct;
    private MenuColorStruct switchOffColorMenuColorStruct;

    // Status
    private int shownToolRevision;
    private int shownOptionRevision;
    private int laidOutHeight;

    // Internal \\

    @Override
    protected void create() {

        // Icons
        this.tool2IconTexture = new int[EditorTool.VALUES.length];

        // Rows
        this.toolElements = new ObjectArrayList<>();
        this.optionElements = new ObjectArrayList<>();
        this.shownOptions = new ObjectArrayList<>();
        this.choiceElements = new ObjectArrayList<>();

        // Colors
        this.menuColorStruct = new MenuColorStruct(ThemeColor.ACCENT, ToolSetting.TOOLS_SWITCH_ON_ALPHA);
        this.switchOffColorMenuColorStruct = new MenuColorStruct(ThemeColor.ACCENT, ToolSetting.TOOLS_SWITCH_OFF_ALPHA);

        // Status
        this.shownToolRevision = EngineSetting.INDEX_NOT_FOUND;
        this.shownOptionRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.fboManager = get(FBOManager.class);
        this.spriteManager = get(SpriteManager.class);
        this.toolManager = get(ToolManager.class);
        this.activeWindowManager = get(ActiveWindowManager.class);
    }

    @Override
    protected void awake() {

        WindowInstance windowInstance = context.getWindow();

        menuManager.setMenuTargetFbo(windowInstance, fboManager.cloneFbo(RenderSetting.FBO_UI, windowInstance));
        this.menuInstance = menuManager.openMenu(ToolSetting.TOOLS_MENU_TOOLS, windowInstance);
    }

    // Update \\

    @Override
    protected void update() {

        if (toolManager.getRevision() != shownToolRevision) {
            refreshRows();
            layoutPanels();
            return;
        }

        if (context.getWindow().getHeight() != laidOutHeight)
            layoutPanels();

        if (toolManager.getOptionRevision() != shownOptionRevision)
            refreshValues();
    }

    private void refreshRows() {

        shownToolRevision = toolManager.getRevision();
        shownOptionRevision = toolManager.getOptionRevision();

        ToolCanvas canvas = toolManager.getCanvas();
        EditorTool tool = canvas != null ? toolManager.getTool(canvas) : null;

        clear(toolElements, ToolSetting.TOOLS_ENTRY_TOOLS);
        clear(optionElements, ToolSetting.TOOLS_ENTRY_OPTIONS);
        clear(choiceElements, ToolSetting.TOOLS_ENTRY_OPTIONS);
        shownOptions.clear();
        setEntryText(
                ToolSetting.TOOLS_ENTRY_CANVAS_TITLE,
                canvas != null
                        ? activeWindowManager.nameContext(canvas.getLabel(), toolManager.getCanvasWindow())
                        : ToolSetting.TOOLS_TITLE_NO_CANVAS);
        setEntryText(ToolSetting.TOOLS_ENTRY_TOOL_TITLE, tool != null
                ? tool.getLabel() + ToolSetting.TOOLS_TITLE_OPTIONS_SUFFIX
                : ToolSetting.TOOLS_TITLE_NO_OPTIONS);

        if (canvas == null)
            return;

        refreshTools(canvas, tool);
        refreshOptions(canvas, tool);
    }

    private void layoutPanels() {

        this.laidOutHeight = context.getWindow().getHeight();

        float wanted = ToolSetting.TOOLS_PANEL_CHROME_PIXELS
                + optionElements.size() * ToolSetting.TOOLS_OPTION_ROW_PIXELS
                + choiceElements.size() * ToolSetting.TOOLS_CHOICE_ROW_PIXELS;
        float optionHeight = Math.min(wanted, laidOutHeight * ToolSetting.TOOLS_OPTION_PANEL_SHARE_MAX);

        setPanelHeight(ToolSetting.TOOLS_ENTRY_OPTION_PANEL, DimensionValueStruct.ofAbsolute(optionHeight));
        setPanelHeight(
                ToolSetting.TOOLS_ENTRY_TOOL_PANEL,
                DimensionValueStruct.ofPercentWithOffset(
                        EngineSetting.PERCENT_MAX,
                        -optionHeight - ToolSetting.TOOLS_PANEL_GAP_PIXELS * ToolSetting.TOOLS_PANEL_GAPS));
    }

    private void setPanelHeight(int entry, DimensionValueStruct heightDimensionValueStruct) {
        menuInstance.getEntryPoint(entry).setSizeOverride(new DimensionVector2Struct(
                DimensionValueStruct.ofPercentWithOffset(
                        EngineSetting.PERCENT_MAX, -ToolSetting.TOOLS_PANEL_GAP_PIXELS * ToolSetting.TOOLS_PANEL_SIDES),
                heightDimensionValueStruct));
    }

    // Tools \\

    private void refreshTools(ToolCanvas canvas, EditorTool selected) {

        EditorTool[] tools = canvas.getTools();

        for (int i = 0; i < tools.length; i++)
            toolElements.add(injectTool(tools[i], tools[i] == selected));

        refreshActions(canvas.getActionGroups());
    }

    private ElementInstance injectTool(EditorTool tool, boolean selected) {

        String template = selected
                ? ToolSetting.TOOLS_TEMPLATE_TOOL_ROW_SELECTED
                : ToolSetting.TOOLS_TEMPLATE_TOOL_ROW;

        return menuManager.inject(
                menuInstance, ToolSetting.TOOLS_ENTRY_TOOLS, template,
                element -> {
                    element.setActionArgOverride(ArpgUtility.toEnumName(tool));
                    setChildText(element, ToolSetting.TOOLS_ELEMENT_TOOL_LABEL, tool.getLabel());

                    ElementInstance elementInstance = element.findChildById(ToolSetting.TOOLS_ELEMENT_TOOL_ICON);

                    if (elementInstance != null && elementInstance.hasSprite())
                        elementInstance.getSpriteInstance().setTexture(resolveIcon(tool));
                });
    }

    private int resolveIcon(EditorTool tool) {

        int texture = tool2IconTexture[tool.ordinal()];

        if (texture == 0) {
            texture = spriteManager.getSpriteHandleFromSpriteName(tool.getIcon()).getGpuHandle();
            tool2IconTexture[tool.ordinal()] = texture;
        }

        return texture;
    }

    // Actions \\

    private void refreshActions(ToolActionGroupStruct[] groups) {
        for (int i = 0; i < groups.length; i++) {

            ToolActionGroupStruct toolActionGroupStruct = groups[i];
            ToolActionStruct[] actions = toolActionGroupStruct.getActions();
            boolean folded = toolManager.isActionGroupFolded(toolActionGroupStruct.getTitle());

            toolElements.add(menuManager.inject(
                    menuInstance, ToolSetting.TOOLS_ENTRY_TOOLS, ToolSetting.TOOLS_TEMPLATE_ACTION_GROUP_ROW,
                    element -> {
                        element.setActionArgOverride(toolActionGroupStruct.getTitle());
                        setChildText(
                                element, ToolSetting.TOOLS_ELEMENT_ACTION_GROUP_LABEL,
                                toolActionGroupStruct.getTitle());
                        setChildText(
                                element, ToolSetting.TOOLS_ELEMENT_ACTION_GROUP_FOLD,
                                folded
                                        ? MenuSetting.HIERARCHY_COLLAPSED_MARKER
                                        : MenuSetting.HIERARCHY_EXPANDED_MARKER);
                    }));

            if (folded)
                continue;

            for (int j = 0; j < actions.length; j++)
                toolElements.add(injectAction(actions[j]));
        }
    }

    private ElementInstance injectAction(ToolActionStruct toolActionStruct) {
        return menuManager.inject(
                menuInstance, ToolSetting.TOOLS_ENTRY_TOOLS, ToolSetting.TOOLS_TEMPLATE_ACTION_ROW,
                element -> {
                    element.setActionArgOverride(toolActionStruct.getKey());
                    setChildText(element, ToolSetting.TOOLS_ELEMENT_ACTION_LABEL, toolActionStruct.getLabel());
                });
    }

    // Options \\

    private void refreshOptions(ToolCanvas canvas, EditorTool tool) {

        ToolOption[] options = tool.getOptions();

        for (int i = 0; i < options.length; i++)
            showOption(canvas, options[i]);

        for (int i = 0; i < ToolOption.VALUES.length; i++)
            if (ToolOption.VALUES[i].isCanvasWide())
                showOption(canvas, ToolOption.VALUES[i]);
    }

    private void showOption(ToolCanvas canvas, ToolOption option) {

        ToolOptionStruct toolOptionStruct = canvas.findOption(option);

        if (toolOptionStruct == null)
            return;

        float value = toolManager.getOption(canvas, option);
        ElementInstance elementInstance = injectOption(option, toolOptionStruct);

        optionElements.add(elementInstance);
        shownOptions.add(option);
        fillValue(elementInstance, toolOptionStruct, value);

        if (toolManager.getOpenChoice() == option)
            showChoices(toolOptionStruct, Math.round(value));
    }

    private ElementInstance injectOption(ToolOption option, ToolOptionStruct toolOptionStruct) {

        String arg = ArpgUtility.toEnumName(option);

        return menuManager.inject(
                menuInstance, ToolSetting.TOOLS_ENTRY_OPTIONS,
                ToolSetting.TOOLS_TEMPLATE_OPTION_ROWS[toolOptionStruct.getKind().ordinal()],
                element -> {
                    setChildText(element, ToolSetting.TOOLS_ELEMENT_OPTION_LABEL, option.getLabel());
                    setChildArg(element, ToolSetting.TOOLS_ELEMENT_OPTION_LOWER, arg);
                    setChildArg(element, ToolSetting.TOOLS_ELEMENT_OPTION_RAISE, arg);
                    setChildArg(element, ToolSetting.TOOLS_ELEMENT_OPTION_VALUE_BUTTON, arg);

                    ElementInstance elementInstance = element.findChildById(ToolSetting.TOOLS_ELEMENT_OPTION_TRACK);

                    if (elementInstance != null)
                        elementInstance.setOnDragArgOverride(arg);
                });
    }

    private void showChoices(ToolOptionStruct toolOptionStruct, int selected) {
        for (int i = 0; i < toolOptionStruct.getChoiceCount(); i++) {

            String choiceName = toolOptionStruct.format(i);
            String template = i == selected
                    ? ToolSetting.TOOLS_TEMPLATE_CHOICE_ROW_SELECTED
                    : ToolSetting.TOOLS_TEMPLATE_CHOICE_ROW;

            choiceElements.add(menuManager.inject(
                    menuInstance, ToolSetting.TOOLS_ENTRY_OPTIONS, template,
                    element -> {
                        element.setActionArgOverride(choiceName);
                        setChildText(element, ToolSetting.TOOLS_ELEMENT_CHOICE_LABEL, choiceName);
                    }));
        }
    }

    private void refreshValues() {

        shownOptionRevision = toolManager.getOptionRevision();

        ToolCanvas canvas = toolManager.getCanvas();

        if (canvas == null)
            return;

        for (int i = 0; i < optionElements.size(); i++) {

            ToolOption option = shownOptions.get(i);
            ToolOptionStruct toolOptionStruct = canvas.findOption(option);

            if (toolOptionStruct != null)
                fillValue(optionElements.get(i), toolOptionStruct, toolManager.getOption(canvas, option));
        }
    }

    private void fillValue(ElementInstance elementInstance, ToolOptionStruct toolOptionStruct, float value) {

        setChildText(elementInstance, ToolSetting.TOOLS_ELEMENT_OPTION_VALUE, toolOptionStruct.format(value));

        ElementInstance fillElementInstance =
                elementInstance.findChildById(ToolSetting.TOOLS_ELEMENT_OPTION_SWITCH_FILL);

        if (fillElementInstance != null)
            fillElementInstance.setColorOverride(value > 0f ? menuColorStruct : switchOffColorMenuColorStruct);

        ElementInstance trackElementInstance = elementInstance.findChildById(ToolSetting.TOOLS_ELEMENT_OPTION_TRACK);

        if (trackElementInstance != null)
            SliderUtility.placeKnob(
                    trackElementInstance,
                    ToolSetting.TOOLS_ELEMENT_OPTION_KNOB,
                    SliderUtility.resolveStep(toolOptionStruct.toFraction(value)));
    }

    // Utility \\

    private void clear(ObjectArrayList<ElementInstance> elements, int entry) {

        for (int i = 0; i < elements.size(); i++)
            menuManager.eject(menuInstance, entry, elements.get(i));

        elements.clear();
    }

    private void setEntryText(int entry, String text) {

        ElementInstance elementInstance = menuInstance.getEntryPoint(entry);

        if (elementInstance != null)
            elementInstance.setFontText(text);
    }

    private void setChildText(ElementInstance elementInstance, String childID, String text) {

        ElementInstance childElementInstance = elementInstance.findChildById(childID);

        if (childElementInstance != null)
            childElementInstance.setFontText(text);
    }

    private void setChildArg(ElementInstance elementInstance, String childID, String arg) {

        ElementInstance childElementInstance = elementInstance.findChildById(childID);

        if (childElementInstance != null)
            childElementInstance.setActionArgOverride(arg);
    }
}
