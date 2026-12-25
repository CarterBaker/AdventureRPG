package editor.bootstrap.charactereditorpipeline.charactereditormanager;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterEditorMode;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterModeProvider;
import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterRegionStruct;
import editor.bootstrap.charactereditorpipeline.charactermesh.CharacterPaintCanvasInstance;
import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.tabpipeline.activewindowmanager.ActiveWindowManager;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CharacterEditorModeSystem extends SystemPackage {

    /*
     * Keeps the mode a character tool tab works in, the one its context names (CharacterModeProvider; the UV Editor
     * works in UV), and the region it works on there: the region picked in the Layers tab for every tab that takes
     * regions, shared by all of them, and the whole character for the rest. The Layers tab lists the regions of the
     * race's rig for a tab that takes them, the Body holding every region nested under it, and the paint layers of the
     * map painted, top first, for the Paint tab. While the window is the active window, and whenever a layer is picked
     * for it, its region and mode are handed to the editor, so the Properties tab follows the window worked in last.
     * The window draws its preview in its own mode whatever the editor's is, and isWorkedIn() tells whether the two
     * are the same, so of several tabs open only the one worked in takes a transform asked for.
     */

    // Internal
    private ActiveWindowManager activeWindowManager;
    private CharacterEditorManager characterEditorManager;

    // Mode
    private CharacterEditorMode mode;

    // Paint Layers
    private CharacterPaintCanvasInstance characterPaintCanvasInstance;
    private int listedLayerRevision;
    private int paintRevision;

    // Internal \\

    @Override
    protected void get() {

        this.activeWindowManager = get(ActiveWindowManager.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
        this.mode = ((CharacterModeProvider) context).getMode();
    }

    @Override
    protected void start() {
        characterEditorManager.openLastCharacter();
    }

    // Update \\

    @Override
    protected void update() {
        if (activeWindowManager.isActive(context.getWindow()))
            adopt();
    }

    public void adopt() {

        characterEditorManager.setRegion(getRegion());

        if (characterEditorManager.getMode() != mode)
            characterEditorManager.setMode(mode);
    }

    // Layers \\

    public void select(String layerKey) {

        if (mode.paintsMaps())
            characterEditorManager.selectPaintLayer(Integer.parseInt(layerKey));
        else
            characterEditorManager.pickRegion(characterEditorManager.findRegion(layerKey));

        adopt();
    }

    public void toggleVisible(String layerKey) {
        if (mode.paintsMaps())
            characterEditorManager.togglePaintLayerVisible(Integer.parseInt(layerKey));
        else
            characterEditorManager.toggleRegionShown(layerKey);
    }

    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {
        if (mode.paintsMaps())
            buildPaintLayers(roots);
        else
            roots.add(buildRegion(characterEditorManager.getWholeRegion()));
    }

    private void buildPaintLayers(ObjectArrayList<LayerNodeStruct> roots) {

        CharacterPaintCanvasInstance characterPaintCanvasInstance = characterEditorManager.getPaintCanvas();

        if (characterPaintCanvasInstance == null)
            return;

        for (int i = characterPaintCanvasInstance.getLayerCount() - 1; i >= 0; i--)
            roots.add(new LayerNodeStruct(
                    Integer.toString(i),
                    characterPaintCanvasInstance.getLayerName(i),
                    i == characterPaintCanvasInstance.getActiveLayer(),
                    i > 0,
                    characterPaintCanvasInstance.isLayerVisible(i)));
    }

    private LayerNodeStruct buildRegion(CharacterRegionStruct characterRegionStruct) {

        ObjectArrayList<CharacterRegionStruct> regions = characterEditorManager.getRegions();
        LayerNodeStruct layerNodeStruct = new LayerNodeStruct(
                characterRegionStruct.getKey(),
                characterRegionStruct.getLabel(),
                characterRegionStruct == getRegion(),
                !characterRegionStruct.isWhole(),
                characterEditorManager.isRegionShown(characterRegionStruct));

        for (int i = 0; i < regions.size(); i++)
            if (regions.get(i).getParent() == characterRegionStruct)
                layerNodeStruct.addChild(buildRegion(regions.get(i)));

        return layerNodeStruct;
    }

    // Accessible \\

    public boolean isWorkedIn() {
        return characterEditorManager.getMode() == mode;
    }

    public CharacterEditorMode getMode() {
        return mode;
    }

    public CharacterRegionStruct getRegion() {
        return mode.takesRegions() ? characterEditorManager.getPickedRegion() : characterEditorManager.getWholeRegion();
    }

    public CharacterRegionStruct getFramedRegion() {
        return mode.sharesView() ? characterEditorManager.getPickedRegion() : characterEditorManager.getWholeRegion();
    }

    public int getRevision() {

        if (!mode.paintsMaps())
            return characterEditorManager.getRegionPickRevision();

        CharacterPaintCanvasInstance canvasCharacterPaintCanvasInstance = characterEditorManager.getPaintCanvas();
        int layerRevision =
                canvasCharacterPaintCanvasInstance != null ? canvasCharacterPaintCanvasInstance.getLayerRevision() : 0;

        if (canvasCharacterPaintCanvasInstance != characterPaintCanvasInstance
                || layerRevision != listedLayerRevision) {
            this.characterPaintCanvasInstance = canvasCharacterPaintCanvasInstance;
            this.listedLayerRevision = layerRevision;
            paintRevision++;
        }

        return paintRevision;
    }
}
