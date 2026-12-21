package editor.runtime.shipdesign;

import application.bootstrap.menupipeline.menueventsmanager.menus.shipdesign.ShipDesignBranch;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignDialogSystem;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignRenderSystem;
import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignSystem;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuProvider;
import editor.bootstrap.filemenupipeline.filemenu.FileMenuTableStruct;
import editor.runtime.EditorSetting;
import editor.runtime.filemenusource.FileMenuSourceSystem;
import engine.root.ContextPackage;

public class ShipDesignContext extends ContextPackage implements FileMenuProvider {

    /*
     * Editor tab holding the painter's easel, the very easel a player paints
     * at in the game — the same systems, menu and branch — except that the
     * designs painted at it are the game's own, written into the designs
     * texture pack and baked at once, their layers kept in the workspace, and
     * the easel stays open for as long as the tab does; closing the tab over
     * unsaved work asks first. Like the Shipwright, it keeps its own buttons,
     * as the game shares them.
     */

    // Internal
    private ShipDesignSystem shipDesignSystem;
    private ShipDesignDialogSystem shipDesignDialogSystem;
    private ShipDesignRenderSystem shipDesignRenderSystem;
    private ShipDesignBranch shipDesignBranch;
    private ShipDesignTabSystem shipDesignTabSystem;
    private FileMenuSourceSystem fileMenuSourceSystem;

    // Internal \\

    @Override
    protected void create() {
        this.shipDesignSystem = create(ShipDesignSystem.class);
        this.shipDesignDialogSystem = create(ShipDesignDialogSystem.class);
        this.shipDesignRenderSystem = create(ShipDesignRenderSystem.class);
        this.shipDesignBranch = create(ShipDesignBranch.class);
        this.shipDesignTabSystem = create(ShipDesignTabSystem.class);
        this.fileMenuSourceSystem = create(FileMenuSourceSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // File Menu \\

    @Override
    public FileMenuTableStruct getFileMenuTable() {
        return EditorSetting.FILE_MENU_SHIP_DESIGNS;
    }
}
