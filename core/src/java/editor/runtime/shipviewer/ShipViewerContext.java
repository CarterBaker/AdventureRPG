package editor.runtime.shipviewer;

import editor.bootstrap.propertiespipeline.properties.PropertiesProvider;
import editor.bootstrap.propertiespipeline.propertiesmanager.PropertiesSourceSystem;
import editor.bootstrap.propertiespipeline.util.PropertiesContent;
import editor.bootstrap.shipviewerpipeline.ShipViewerSetting;
import editor.bootstrap.shipviewerpipeline.shipviewermanager.ShipViewerMenuSystem;
import editor.bootstrap.shipviewerpipeline.shipviewermanager.ShipViewerRenderSystem;
import editor.bootstrap.shipviewerpipeline.shipviewermanager.ShipViewerSystem;
import editor.bootstrap.toolpipeline.tool.ViewCameraProvider;
import editor.bootstrap.toolpipeline.tool.ViewCameraStateStruct;
import editor.bootstrap.toolpipeline.tool.ViewCameraSubject;
import editor.bootstrap.toolpipeline.toolmanager.EditorInputSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewCameraSystem;
import editor.bootstrap.toolpipeline.toolmanager.ViewGizmoSystem;
import engine.root.ContextPackage;

public class ShipViewerContext extends ContextPackage implements ViewCameraProvider, PropertiesProvider {

    /*
     * Editor tab showing the ship chosen in the hierarchy, or the one on the
     * Shipwright's table as it is drawn, as the game draws it, at rest with
     * its sails set, its anchors aboard and its furniture in place, lit by one
     * fixed light. The orbit button turns the view, the pan button slides it
     * with the pointer and scrolling zooms; the axis gizmo in its corner
     * (ViewGizmoSystem) looks back at the ship along an axis clicked and its
     * middle centres the view; the toolbar's minus and plus step the cutaway
     * down through the decks and back up to them all.
     */

    // Internal
    private ShipViewerSystem shipViewerSystem;

    // View Camera
    private ViewCameraSystem viewCameraSystem;

    // Internal \\

    @Override
    protected void create() {

        create(EditorInputSystem.class);
        this.shipViewerSystem = create(ShipViewerSystem.class);
        this.viewCameraSystem = create(ViewCameraSystem.class);
        create(ShipViewerRenderSystem.class);
        create(ShipViewerMenuSystem.class);
        create(ViewGizmoSystem.class);
        create(PropertiesSourceSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Camera \\

    @Override
    public ViewCameraSubject getViewCameraSubject() {
        return shipViewerSystem;
    }

    @Override
    public String getViewCameraShare() {
        return ShipViewerSetting.VIEW_CAMERA_SHARE_SHIP;
    }

    @Override
    public ViewCameraStateStruct getViewCameraState() {
        return viewCameraSystem.getViewCameraState();
    }

    // Properties \\

    @Override
    public PropertiesContent getPropertiesContent() {
        return PropertiesContent.INFO;
    }

    // Accessible \\

    public void stepDeck(int step) {
        shipViewerSystem.stepDeck(step);
    }
}
