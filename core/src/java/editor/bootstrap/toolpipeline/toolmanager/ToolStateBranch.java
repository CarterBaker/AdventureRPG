package editor.bootstrap.toolpipeline.toolmanager;

import java.io.File;

import application.bootstrap.brushpipeline.brushmanager.BrushManager;
import editor.bootstrap.toolpipeline.ToolSetting;
import editor.bootstrap.toolpipeline.util.EditorTool;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import editor.bootstrap.toolpipeline.util.ToolOption;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class ToolStateBranch extends BranchPackage {

    /*
     * Keeps the tools as they were left between sessions, in a user file in
     * the editor's bin directory beside its layouts: the brush in use, and
     * for every canvas the tool chosen and the value of every option it
     * honours, and the groups of actions folded away, numbers kept to the precision the Tools panel steps them by.
     * A file that is missing or unreadable leaves every default as it is, and
     * anything in it that no longer exists — a brush, a canvas, a tool a
     * canvas no longer takes, an option it no longer honours — is passed
     * over, every value held to the canvas's range.
     */

    // Internal
    private ToolManager toolManager;
    private BrushManager brushManager;

    // File
    private File stateFile;

    // Internal \\

    @Override
    protected void create() {

        // File
        this.stateFile = ArpgUtility.resolveFile(
                new File(internal.path, EngineSetting.BIN_DIRECTORY),
                ToolSetting.TOOL_STATE_FILE_NAME);
    }

    @Override
    protected void get() {

        this.toolManager = get(ToolManager.class);
        this.brushManager = get(BrushManager.class);
    }

    // Restore \\

    void restore() {

        ArpgObjectStruct stateArpg = ArpgUtility.tryLoadObject(stateFile);

        if (stateArpg == null)
            return;

        String brushName = ArpgUtility.getString(stateArpg, ToolSetting.TOOL_STATE_KEY_BRUSH, "");

        if (brushManager.hasBrush(brushName))
            brushManager.selectBrush(brushName);

        restoreFolds(stateArpg);

        if (!ArpgUtility.hasObject(stateArpg, ToolSetting.TOOL_STATE_KEY_CANVASES))
            return;

        ArpgObjectStruct canvasesArpg = stateArpg.getAsObject(ToolSetting.TOOL_STATE_KEY_CANVASES);

        for (int i = 0; i < ToolCanvas.VALUES.length; i++) {

            String canvasName = ArpgUtility.toEnumName(ToolCanvas.VALUES[i]);

            if (ArpgUtility.hasObject(canvasesArpg, canvasName))
                restoreCanvas(ToolCanvas.VALUES[i], canvasesArpg.getAsObject(canvasName));
        }
    }

    private void restoreFolds(ArpgObjectStruct stateArpg) {

        if (!ArpgUtility.hasArray(stateArpg, ToolSetting.TOOL_STATE_KEY_FOLDED))
            return;

        ArpgArrayStruct foldedArpg = stateArpg.getAsArray(ToolSetting.TOOL_STATE_KEY_FOLDED);

        for (int i = 0; i < foldedArpg.size(); i++)
            toolManager.foldActionGroup(foldedArpg.get(i).getAsString());
    }

    private void restoreCanvas(ToolCanvas canvas, ArpgObjectStruct canvasArpg) {

        EditorTool tool = findTool(canvas, ArpgUtility.getString(canvasArpg, ToolSetting.TOOL_STATE_KEY_TOOL, ""));

        if (tool != null)
            toolManager.setTool(canvas, tool);

        if (!ArpgUtility.hasObject(canvasArpg, ToolSetting.TOOL_STATE_KEY_OPTIONS))
            return;

        ArpgObjectStruct optionsArpg = canvasArpg.getAsObject(ToolSetting.TOOL_STATE_KEY_OPTIONS);

        for (int i = 0; i < ToolOption.VALUES.length; i++) {

            String optionName = ArpgUtility.toEnumName(ToolOption.VALUES[i]);

            if (ArpgUtility.hasNumber(optionsArpg, optionName))
                toolManager.setOption(canvas, ToolOption.VALUES[i], optionsArpg.get(optionName).getAsFloat());
        }
    }

    private EditorTool findTool(ToolCanvas canvas, String toolName) {

        EditorTool[] tools = canvas.getTools();

        for (int i = 0; i < tools.length; i++)
            if (ArpgUtility.toEnumName(tools[i]).equals(toolName))
                return tools[i];

        return null;
    }

    // Save \\

    void save() {

        ArpgObjectStruct stateArpg = new ArpgObjectStruct();
        ArpgObjectStruct canvasesArpg = new ArpgObjectStruct();

        stateArpg.addProperty(ToolSetting.TOOL_STATE_KEY_BRUSH, brushManager.getActiveBrush().getBrushName());

        stateArpg.add(ToolSetting.TOOL_STATE_KEY_FOLDED, buildFolds());

        for (int i = 0; i < ToolCanvas.VALUES.length; i++)
            canvasesArpg.add(ArpgUtility.toEnumName(ToolCanvas.VALUES[i]), buildCanvas(ToolCanvas.VALUES[i]));

        stateArpg.add(ToolSetting.TOOL_STATE_KEY_CANVASES, canvasesArpg);
        ArpgUtility.tryWriteObject(stateFile, stateArpg);
    }

    private ArpgArrayStruct buildFolds() {

        ArpgArrayStruct foldedArpg = new ArpgArrayStruct();

        for (String title : toolManager.getFoldedGroups())
            foldedArpg.add(title);

        return foldedArpg;
    }

    private ArpgObjectStruct buildCanvas(ToolCanvas canvas) {

        ArpgObjectStruct canvasArpg = new ArpgObjectStruct();
        ArpgObjectStruct optionsArpg = new ArpgObjectStruct();
        float precision = ToolSetting.TOOL_OPTION_PRECISION;

        canvasArpg.addProperty(ToolSetting.TOOL_STATE_KEY_TOOL, ArpgUtility.toEnumName(toolManager.getTool(canvas)));

        for (int i = 0; i < ToolOption.VALUES.length; i++) {

            ToolOption option = ToolOption.VALUES[i];

            if (canvas.findOption(option) != null)
                optionsArpg.addProperty(
                        ArpgUtility.toEnumName(option),
                        Math.round(toolManager.getOption(canvas, option) * precision) / (double) precision);
        }

        canvasArpg.add(ToolSetting.TOOL_STATE_KEY_OPTIONS, optionsArpg);

        return canvasArpg;
    }
}
