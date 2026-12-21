package editor.bootstrap.constructeditorpipeline.constructeditor;

import application.bootstrap.entitypipeline.placement.PlacementPreviewKind;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.StructPackage;

public class VoxelPreviewPlacementStruct extends StructPackage {

    /*
     * The placement preview a voxel tab shows over what it lays, as the game
     * shows one over the world and in the same colours: a frame round a cube
     * given by its corner and size, or an item's ghost cornered and turned,
     * all in model blocks from the preview's corner, green where the game's
     * rules take it, red where they refuse and black on what breaks. Filled
     * by the tab every frame and drawn by VoxelPreviewRenderSystem.
     */

    // Kind
    private PlacementPreviewKind kind;
    private boolean valid;

    // Place
    private float cornerX;
    private float cornerY;
    private float cornerZ;
    private float size;

    // Item
    private ItemDefinitionHandle itemDefinitionHandle;
    private int orientation;

    // Constructor \\

    public VoxelPreviewPlacementStruct() {
        clear();
    }

    // Management \\

    public void clear() {

        this.kind = PlacementPreviewKind.NONE;
        this.itemDefinitionHandle = null;
    }

    public void setFrame(
            PlacementPreviewKind kind,
            boolean valid,
            float cornerX,
            float cornerY,
            float cornerZ,
            float size) {

        this.kind = kind;
        this.valid = valid;
        this.cornerX = cornerX;
        this.cornerY = cornerY;
        this.cornerZ = cornerZ;
        this.size = size;
        this.itemDefinitionHandle = null;
    }

    public void setItem(
            boolean valid,
            ItemDefinitionHandle itemDefinitionHandle,
            float cornerX,
            float cornerY,
            float cornerZ,
            int orientation) {

        this.kind = PlacementPreviewKind.ITEM;
        this.valid = valid;
        this.itemDefinitionHandle = itemDefinitionHandle;
        this.cornerX = cornerX;
        this.cornerY = cornerY;
        this.cornerZ = cornerZ;
        this.orientation = orientation;
    }

    // Accessible \\

    public PlacementPreviewKind getKind() {
        return kind;
    }

    public boolean isValid() {
        return valid;
    }

    public float getCornerX() {
        return cornerX;
    }

    public float getCornerY() {
        return cornerY;
    }

    public float getCornerZ() {
        return cornerZ;
    }

    public float getSize() {
        return size;
    }

    public ItemDefinitionHandle getItem() {
        return itemDefinitionHandle;
    }

    public int getOrientation() {
        return orientation;
    }
}
