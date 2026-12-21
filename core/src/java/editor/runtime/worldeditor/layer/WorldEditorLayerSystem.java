package editor.runtime.worldeditor.layer;

import editor.bootstrap.layerspipeline.layers.LayerNodeStruct;
import editor.bootstrap.worldeditorpipeline.worldeditor.WorldEditorLayer;
import editor.bootstrap.worldeditorpipeline.worldeditormanager.WorldEditorManager;
import engine.root.SystemPackage;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class WorldEditorLayerSystem extends SystemPackage {

    /*
     * Keeps the World Editor window's layer stack: the layer its tools work
     * on, Biomes when it opens, and whether each layer is shown, every layer
     * shown when it opens. The Layers tab lists the stack top first, each
     * layer named by its enum name, picks the layer the tools work on and
     * shows or hides a layer, the revision moving with every change so the
     * tab lays it out again. The Cube layer and the space layers (Stars, Sun,
     * Moon and Atmosphere) are listed only while the world is a globe, and a
     * torus world's tools never work on the Cube; the Players layer and the
     * space layers are only shown or hidden, never picked.
     */

    // Internal
    private WorldEditorManager worldEditorManager;

    // Layers
    private WorldEditorLayer layer;
    private boolean[] layer2Shown;

    // Revision
    private int revision;

    // Base \\

    @Override
    protected void create() {

        // Layers
        this.layer = WorldEditorLayer.BIOMES;
        this.layer2Shown = new boolean[WorldEditorLayer.VALUES.length];

        for (int i = 0; i < layer2Shown.length; i++)
            layer2Shown[i] = true;
    }

    @Override
    protected void get() {
        this.worldEditorManager = get(WorldEditorManager.class);
    }

    // Layers \\

    public void select(String layerKey) {

        WorldEditorLayer selected = ArpgUtility.toEnum(layerKey, WorldEditorLayer.class);

        if (selected == layer || !selected.isWorked())
            return;

        this.layer = selected;
        revision++;
    }

    public void toggleShown(String layerKey) {

        int slot = ArpgUtility.toEnum(layerKey, WorldEditorLayer.class).ordinal();

        layer2Shown[slot] = !layer2Shown[slot];
        revision++;
    }

    // The stack top first, the layer drawn over the others listed above them
    public void buildLayers(ObjectArrayList<LayerNodeStruct> roots) {

        for (int i = WorldEditorLayer.VALUES.length - 1; i >= 0; i--) {

            WorldEditorLayer listed = WorldEditorLayer.VALUES[i];

            if (listed.isGlobeOnly() && !isGlobe())
                continue;

            roots.add(new LayerNodeStruct(
                    ArpgUtility.toEnumName(listed),
                    listed.getLabel(),
                    listed == getLayer(),
                    true,
                    layer2Shown[i]));
        }
    }

    // Accessible \\

    // The layer picked, the biomes in the cube's place on a world with no cube
    public WorldEditorLayer getLayer() {
        return layer.isCube() && !isGlobe() ? WorldEditorLayer.BIOMES : layer;
    }

    private boolean isGlobe() {
        return worldEditorManager.getWorldHandle().isGlobe();
    }

    public boolean isShown(WorldEditorLayer shown) {
        return layer2Shown[shown.ordinal()];
    }

    public int getRevision() {
        return revision;
    }
}
