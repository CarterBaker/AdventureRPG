package editor.runtime.cameraplanner;

import editor.bootstrap.cameraplannerpipeline.cameraplannermanager.CameraPlannerManager;
import editor.bootstrap.cameraplannerpipeline.cameraplannermanager.CameraPlannerMenuSystem;
import editor.bootstrap.propertiespipeline.properties.PropertyRowProvider;
import editor.bootstrap.propertiespipeline.properties.PropertyRowSource;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.toolpipeline.tool.ToolActionProvider;
import editor.bootstrap.toolpipeline.tool.ToolCanvasProvider;
import editor.bootstrap.toolpipeline.toolmanager.ToolCanvasSystem;
import editor.bootstrap.toolpipeline.util.ToolCanvas;
import engine.root.ContextPackage;

public class CameraPlannerContext extends ContextPackage
        implements ToolCanvasProvider, ToolActionProvider, PropertyRowProvider {

    /*
     * Editor tab for the cameras the main menu looks out from: every camera
     * placed on the active world to pick from, the picked camera's name,
     * view and exact coordinates, stepped or typed, and the buttons that set
     * the World Editor to place cameras and open a Preview tab whose main
     * menu looks out from the picked one as it is edited. It is all words;
     * the cameras stand on the World Editor's map, each drawn with its own
     * icon turned the way it looks. The design, its cameras and their live
     * edits live in the editor.
     */

    // Internal
    private CameraPlannerManager cameraPlannerManager;

    // Internal \\

    @Override
    protected void create() {

        create(CameraPlannerMenuSystem.class);
        create(ToolCanvasSystem.class);
        create(PropertiesSourceSystem.class);
    }

    @Override
    protected void get() {
        this.cameraPlannerManager = get(CameraPlannerManager.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Tools \\

    @Override
    public ToolCanvas getToolCanvas() {
        return ToolCanvas.CAMERAS;
    }

    @Override
    public void runToolAction(String actionKey) {
        cameraPlannerManager.runAction(actionKey, getWindow());
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.ROWS;
    }

    @Override
    public PropertyRowSource getPropertyRows() {
        return cameraPlannerManager.getRows();
    }
}
