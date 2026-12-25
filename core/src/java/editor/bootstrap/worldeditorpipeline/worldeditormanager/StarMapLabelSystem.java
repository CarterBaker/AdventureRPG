package editor.bootstrap.worldeditorpipeline.worldeditormanager;

import application.bootstrap.menupipeline.element.PositionStepsStruct;
import application.bootstrap.menupipeline.menu.MenuInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.bootstrap.universepipeline.UniverseSetting;
import application.bootstrap.universepipeline.space.SpaceBodyStruct;
import application.bootstrap.universepipeline.spacemanager.SpaceManager;
import application.bootstrap.worldpipeline.world.GlobeViewStruct;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.worldeditorpipeline.WorldEditorSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.vectors.Vector4;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class StarMapLabelSystem extends SystemPackage {

    /*
     * Names the star and every planet of the star system the World Map shows,
     * each name a small menu under its body, opened once and moved with it. A
     * name that would cover one already placed is hidden, the planet in the
     * middle placed first, then the star, then the planets outward, so
     * zooming in brings the crowded ones out one by one, and so is one that
     * would fall on the status bar.
     */

    // Internal
    private MenuManager menuManager;
    private SpaceManager spaceManager;
    private WorldMapViewSystem worldMapViewSystem;
    private StarMapSystem starMapSystem;

    // Labels
    private MenuInstance[] labels;
    private String[] labelNames;
    private boolean[] labelShown;
    private float[] labelX;
    private float[] labelY;

    // Steps
    private PositionStepsStruct positionStepsStruct;

    // Internal \\

    @Override
    protected void create() {

        int count = UniverseSetting.SPACE_MAX_BODIES + 1;

        // Labels
        this.labels = new MenuInstance[count];
        this.labelNames = new String[count];
        this.labelShown = new boolean[count];
        this.labelX = new float[count];
        this.labelY = new float[count];

        // Steps
        this.positionStepsStruct = new PositionStepsStruct();
    }

    @Override
    protected void get() {

        this.menuManager = get(MenuManager.class);
        this.spaceManager = get(SpaceManager.class);
        this.worldMapViewSystem = get(WorldMapViewSystem.class);
        this.starMapSystem = get(StarMapSystem.class);
    }

    // Update \\

    @Override
    protected void update() {

        if (!starMapSystem.isShown()) {
            hideAll();
            return;
        }

        ObjectArrayList<SpaceBodyStruct> spaceBodyStructs = spaceManager.getBodies();
        SpaceBodyStruct middleSpaceBodyStruct = starMapSystem.getMiddleBody();
        int starLabel = UniverseSetting.SPACE_MAX_BODIES;

        for (int i = 0; i < labels.length; i++)
            labelX[i] = Float.NaN;

        placeBody(middleSpaceBodyStruct);
        place(starLabel, spaceManager.getStarSystem().getSystemName(), starMapSystem.getStar());

        for (int i = 0; i < spaceBodyStructs.size(); i++)
            if (spaceBodyStructs.get(i) != middleSpaceBodyStruct)
                placeBody(spaceBodyStructs.get(i));

        for (int i = spaceBodyStructs.size(); i < starLabel; i++)
            show(i, false);
    }

    private void hideAll() {
        for (int i = 0; i < labels.length; i++)
            show(i, false);
    }

    private void placeBody(SpaceBodyStruct spaceBodyStruct) {
        place(
                spaceBodyStruct.getBodyIndex(), spaceBodyStruct.getWorldHandle().getWorldName(),
                starMapSystem.getBody(spaceBodyStruct));
    }

    private void place(int label, String bodyName, Vector4 body) {

        WindowInstance windowInstance = context.getWindow();
        GlobeViewStruct globeViewStruct = worldMapViewSystem.getMapView().getGlobeView();

        if (!starMapSystem.project(body, globeViewStruct)) {
            show(label, false);
            return;
        }

        float x = globeViewStruct.getProjectedX();
        float y = globeViewStruct.getProjectedY() - starMapSystem.resolvePixels(body, globeViewStruct)
                - WorldEditorSetting.STAR_MAP_LABEL_GAP_PIXELS;

        if (x < 0f || x > windowInstance.getWidth() || y < WorldEditorSetting.STAR_MAP_LABEL_FLOOR_PIXELS
                || y > windowInstance.getHeight() || isCrowded(x, y)) {
            show(label, false);
            return;
        }

        labelX[label] = x;
        labelY[label] = y;
        openLabel(label);
        writeLabel(label, bodyName);
        positionStepsStruct.place(
                labels[label].getEntryPoint(WorldEditorSetting.STAR_MAP_ENTRY_LABEL_ACROSS),
                labels[label].getEntryPoint(WorldEditorSetting.STAR_MAP_ENTRY_LABEL_UP),
                x / windowInstance.getWidth(), y / windowInstance.getHeight());
        show(label, true);
    }

    private boolean isCrowded(float x, float y) {

        for (int i = 0; i < labels.length; i++)
            if (Math.abs(labelX[i] - x) < WorldEditorSetting.STAR_MAP_LABEL_WIDTH_PIXELS
                    && Math.abs(labelY[i] - y) < WorldEditorSetting.STAR_MAP_LABEL_HEIGHT_PIXELS)
                return true;

        return false;
    }

    // Labels \\

    private void openLabel(int label) {

        if (labels[label] != null)
            return;

        labels[label] = menuManager.openMenu(WorldEditorSetting.STAR_MAP_MENU_LABEL, context.getWindow());
        labelShown[label] = true;
    }

    private void writeLabel(int label, String bodyName) {

        if (bodyName.equals(labelNames[label]))
            return;

        labelNames[label] = bodyName;
        labels[label].getEntryPoint(WorldEditorSetting.STAR_MAP_ENTRY_LABEL_NAME).setFontText(bodyName);
    }

    private void show(int label, boolean shown) {

        if (shown == labelShown[label])
            return;

        labelShown[label] = shown;

        if (shown)
            labels[label].show();
        else
            labels[label].hide();
    }
}
