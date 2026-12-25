package editor.bootstrap.editormenupipeline.editormenueventsmanager.menus;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.editormenupipeline.EditorMenuSetting;
import editor.bootstrap.propertiespipeline.util.SliderUtility;
import editor.bootstrap.toolpipeline.tool.ToolOptionStruct;
import editor.bootstrap.toolpipeline.toolmanager.ToolManager;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolOption;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgUtility;

public class ToolBranch extends BranchPackage {

    /*
     * Menu event handlers for the Tools and Brushes panels, and the shared
     * tool keys. Tools and their options work on the canvas the tools
     * target, and an action runs on the target's window; an option is
     * stepped by its buttons, set by its slider at the share of its range
     * under the pointer, typed into its box, or pulled over the view by its
     * key; a switch flips with a click,
     * and a choice opens its drop-down, whose rows carry their choice's name
     * and pick it. The brush chosen is the tip
     * every canvas strokes with, and choosing one shows it in the Info Panel.
     * Tool rows carry their tool's name, action rows their action's key,
     * option buttons, sliders and boxes their option's name and brush rows
     * their brush's.
     */

    // Internal
    private InputManager inputManager;
    private ToolManager toolManager;
    private BrushManager brushManager;
    private NameDialogBranch nameDialogBranch;

    // Internal \\

    @Override
    protected void get() {

        this.inputManager = get(InputManager.class);
        this.toolManager = get(ToolManager.class);
        this.brushManager = get(BrushManager.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
    }

    // Tools \\

    public void selectTool(String toolName) {
        toolManager.selectTool(ArpgUtility.toEnum(toolName, EditorTool.class));
    }

    // Actions \\

    public void runAction(String actionKey) {
        toolManager.runAction(actionKey);
    }

    public void toggleActionGroup(String title) {
        toolManager.toggleActionGroup(title);
    }

    // Options \\

    public void lowerOption(String optionName) {
        toolManager.stepOption(ArpgUtility.toEnum(optionName, ToolOption.class), -1);
    }

    public void raiseOption(String optionName) {
        toolManager.stepOption(ArpgUtility.toEnum(optionName, ToolOption.class), 1);
    }

    public void cycleOption(String optionName) {
        toolManager.cycleOption(ArpgUtility.toEnum(optionName, ToolOption.class));
    }

    public void toggleChoice(String optionName) {
        toolManager.toggleChoice(ArpgUtility.toEnum(optionName, ToolOption.class));
    }

    public void chooseOption(String choiceName) {
        toolManager.choose(choiceName);
    }

    public void dragOption(String optionName, WindowInstance windowInstance, ElementInstance elementInstance) {

        ToolOption option = ArpgUtility.toEnum(optionName, ToolOption.class);
        ToolOptionStruct toolOptionStruct = toolManager.findTargetOption(option);

        if (toolOptionStruct != null)
            toolManager.setTargetOption(
                    option,
                    toolOptionStruct.fromFraction(
                    SliderUtility.resolveFraction(inputManager.getHoverMouseX(windowInstance), elementInstance)));
    }

    public void editOption(String optionName, WindowInstance windowInstance) {

        ToolOption option = ArpgUtility.toEnum(optionName, ToolOption.class);
        ToolOptionStruct toolOptionStruct = toolManager.findTargetOption(option);

        if (toolOptionStruct == null)
            return;

        nameDialogBranch.openText(
                windowInstance,
                EditorMenuSetting.DIALOG_TITLE_EDIT_VALUE,
                toolOptionStruct.format(toolManager.getOption(toolManager.getCanvas(), option)),
                toolOptionStruct::accepts,
                text -> toolManager.setTargetOption(option, toolOptionStruct.parse(text)));
    }

    public void pullOption(String optionName) {
        toolManager.pullOption(ArpgUtility.toEnum(optionName, ToolOption.class));
    }

    public void shrinkSize() {
        toolManager.stepSize(-1);
    }

    public void growSize() {
        toolManager.stepSize(1);
    }

    // Brushes \\

    public void selectBrush(String brushName) {

        brushManager.selectBrush(brushName);
        toolManager.showActiveBrush();
    }

    public void previousBrush() {

        brushManager.cycleBrush(-1);
        toolManager.showActiveBrush();
    }

    public void nextBrush() {

        brushManager.cycleBrush(1);
        toolManager.showActiveBrush();
    }
}
