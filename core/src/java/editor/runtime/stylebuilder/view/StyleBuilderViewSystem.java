package editor.runtime.stylebuilder.view;

import application.bootstrap.geometrypipeline.subvoxelmanager.SubVoxelManager;
import application.bootstrap.shipwrightpipeline.shipstyle.ShipStyleSlot;
import editor.bootstrap.stylebuilderpipeline.stylebuildermanager.StyleBuilderManager;
import editor.bootstrap.stylebuilderpipeline.StyleBuilderSetting;
import editor.runtime.voxelpreview.VoxelPreviewSystem;
import engine.root.EngineSetting;
import engine.root.SystemPackage;

public class StyleBuilderViewSystem extends SystemPackage {

    /*
     * Lays out what the Style Builder shows into the window's
     * VoxelPreviewSystem: every slot of the style a cube of the material it
     * is painted with, or built with where the style leaves it, side by side
     * along x a gap apart in slot order, the slot picked standing twice as
     * tall. Nothing is shown before a style is chosen. The layout is made
     * again only when the builder's revision moves.
     */

    // Internal
    private StyleBuilderManager styleBuilderManager;
    private VoxelPreviewSystem voxelPreviewSystem;
    private SubVoxelManager subVoxelManager;

    // Layout
    private int shownRevision;

    // Base \\

    @Override
    protected void create() {

        // Layout
        this.shownRevision = EngineSetting.INDEX_NOT_FOUND;
    }

    @Override
    protected void get() {
        this.styleBuilderManager = get(StyleBuilderManager.class);
        this.voxelPreviewSystem = get(VoxelPreviewSystem.class);
        this.subVoxelManager = get(SubVoxelManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        int revision = styleBuilderManager.getRevision();

        if (revision == shownRevision)
            return;

        this.shownRevision = revision;
        layOut();
    }

    // Every slot a cube of its material along x from the corner
    private void layOut() {

        voxelPreviewSystem.begin();

        if (styleBuilderManager.getStyleName() != null) {

            int cube = StyleBuilderSetting.PREVIEW_CUBE_SUB_VOXELS;
            int x = 0;

            for (int i = 0; i < ShipStyleSlot.VALUES.length; i++) {

                ShipStyleSlot slot = ShipStyleSlot.VALUES[i];
                int height = slot == styleBuilderManager.getSlot()
                        ? StyleBuilderSetting.PREVIEW_PICKED_SUB_VOXELS
                        : cube;

                voxelPreviewSystem.layBox(x, 0, 0, x + cube, height, cube,
                        subVoxelManager.resolveTile(styleBuilderManager.resolveTexture(slot)));
                x += cube + StyleBuilderSetting.PREVIEW_GAP_SUB_VOXELS;
            }
        }

        voxelPreviewSystem.finish();
    }
}
