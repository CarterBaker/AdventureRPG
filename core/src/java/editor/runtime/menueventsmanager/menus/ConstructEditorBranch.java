package editor.runtime.menueventsmanager.menus;

import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.constructeditorpipeline.connectionsmanager.ConnectionsManager;
import editor.bootstrap.constructeditorpipeline.constructeditormanager.ConstructEditorManager;
import editor.bootstrap.layerspipeline.layers.LayerEdit;
import editor.runtime.EditorSetting;
import engine.root.BranchPackage;

public class ConstructEditorBranch extends BranchPackage {

    /*
     * Menu event handlers for the Construct Editor. Palette rows carry a
     * construct's or an architecture's name, a slot, an entry of the
     * construct's own, a block, a covering or a content; the Layers tab's
     * edits add, delete, reorder and rename its layers; New and Duplicate
     * first open the construct painted in the Hierarchy, so the Info Panel's
     * own New and Duplicate make the construct, named through the same
     * dialogs; Save and Revert act on its file, Undo and Redo on the editor's
     * own history of strokes. The Connections tab's Palette rows carry a
     * partial construct's name, joined at the layer picked when clicked and
     * carried while held; Save and Revert there act on the file of the piece
     * picked.
     */

    // Internal
    private ConstructEditorManager constructEditorManager;
    private ConnectionsManager connectionsManager;
    private InfoPanelBranch infoPanelBranch;
    private NameDialogBranch nameDialogBranch;

    // Base \\

    @Override
    protected void get() {
        this.constructEditorManager = get(ConstructEditorManager.class);
        this.connectionsManager = get(ConnectionsManager.class);
        this.infoPanelBranch = get(InfoPanelBranch.class);
        this.nameDialogBranch = get(NameDialogBranch.class);
    }

    // Selection \\

    public void selectRow(String key) {
        constructEditorManager.choosePaletteRow(key);
    }

    // Layers \\

    // An edit the Layers tab runs on the construct's layers, a rename typed in the name dialog over its window
    public void editLayers(LayerEdit edit, WindowInstance window) {

        switch (edit) {
            case ADD -> constructEditorManager.addLayer();
            case REMOVE -> constructEditorManager.removeLayer();
            case MOVE_UP -> constructEditorManager.moveLayer(1);
            case MOVE_DOWN -> constructEditorManager.moveLayer(-1);
            case RENAME -> nameDialogBranch.openText(
                    window,
                    EditorSetting.DIALOG_TITLE_RENAME_LAYER,
                    constructEditorManager.getLayerName(),
                    constructEditorManager::isLayerNameAvailable,
                    constructEditorManager::renameLayer);
        }
    }

    // File \\

    public void save() {
        constructEditorManager.save();
    }

    public void revert() {
        constructEditorManager.revert();
    }

    public void undo() {
        constructEditorManager.undo();
    }

    public void redo() {
        constructEditorManager.redo();
    }

    public void newConstruct(WindowInstance window) {
        if (constructEditorManager.focusConstruct())
            infoPanelBranch.newEntry(window);
    }

    public void duplicateConstruct(WindowInstance window) {
        if (constructEditorManager.focusConstruct())
            infoPanelBranch.copySelection(window);
    }

    // Connections \\

    // A piece clicked in the Palette tab joins the assembly at the layer picked
    public void selectConnectionsRow(String key) {

        String constructName = connectionsManager.findPaletteRow(key);

        if (constructName != null)
            connectionsManager.attach(constructName, null);
    }

    // A piece held in the Palette tab is carried until let go over the Connections tab or the Layers tab
    public void dragConnectionsRow(String key, WindowInstance window) {

        String constructName = connectionsManager.findPaletteRow(key);

        if (constructName != null)
            connectionsManager.dragPiece(constructName);
    }

    public void saveConnections() {
        connectionsManager.save();
    }

    public void revertConnections() {
        connectionsManager.revert();
    }
}
