package application.bootstrap.mappipeline.map;

import application.bootstrap.worldpipeline.world.GlobeViewStruct;
import application.bootstrap.worldpipeline.world.WorldHandle;
import engine.root.EngineSetting;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MapViewStruct extends StructPackage {

    /*
     * One window onto the world map, owned by whatever shows it. The owner sets the world, the block at the view's
     * centre, the zoom in blocks per pixel and the size in pixels; MapManager.resolveView() answers with the quads to
     * draw this frame and the pyramid level they come from. The draw list is reused frame to frame, so resolving a view
     * allocates nothing once it has grown to the most quads it needs. The owner also chooses whether the shared day and
     * night and weather overlays show over it. A globe world is seen on its globe, a ball of unit radius, through the
     * camera its owner resolves into the view's GlobeViewStruct.
     */

    // View
    private WorldHandle worldHandle;
    private double centerX;
    private double centerZ;
    private double blocksPerPixel;
    private float width;
    private float height;

    // Overlays
    private boolean showingDayNight;
    private boolean showingWeather;
    private boolean showingKingdoms;

    // Globe
    private final GlobeViewStruct globeViewStruct;

    // Draws
    private final ObjectArrayList<MapDrawStruct> draws;
    private int drawCount;
    private int level;

    // Constructor \\

    public MapViewStruct() {

        // Globe
        this.globeViewStruct = new GlobeViewStruct();

        // Draws
        this.draws = new ObjectArrayList<>();
    }

    // Management \\

    public void set(
            WorldHandle worldHandle,
            double centerX,
            double centerZ,
            double blocksPerPixel,
            float width,
            float height) {

        this.worldHandle = worldHandle;
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.blocksPerPixel = blocksPerPixel;
        this.width = width;
        this.height = height;
    }

    public void setOverlays(boolean showingDayNight, boolean showingWeather, boolean showingKingdoms) {

        this.showingDayNight = showingDayNight;
        this.showingWeather = showingWeather;
        this.showingKingdoms = showingKingdoms;
    }

    public void beginDraws(int level) {

        this.level = level;
        this.drawCount = 0;
    }

    public MapDrawStruct nextDraw() {

        if (drawCount == draws.size())
            draws.add(new MapDrawStruct());

        return draws.get(drawCount++);
    }

    // Conversion — view pixels, y up, to world blocks and back \\

    public double screenToWorldX(float screenX) {
        return centerX + (screenX - width * EngineSetting.HALF_DOUBLE) * blocksPerPixel;
    }

    public double screenToWorldZ(float screenY) {
        return centerZ - (screenY - height * EngineSetting.HALF_DOUBLE) * blocksPerPixel;
    }

    public float worldToScreenX(double worldX) {
        return (float) ((worldX - centerX) / blocksPerPixel + width * EngineSetting.HALF_DOUBLE);
    }

    public float worldToScreenY(double worldZ) {
        return (float) (height * EngineSetting.HALF_DOUBLE - (worldZ - centerZ) / blocksPerPixel);
    }

    // Accessible \\

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public double getCenterX() {
        return centerX;
    }

    public double getCenterZ() {
        return centerZ;
    }

    public double getBlocksPerPixel() {
        return blocksPerPixel;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public boolean isShowingDayNight() {
        return showingDayNight;
    }

    public boolean isShowingWeather() {
        return showingWeather;
    }

    public boolean isShowingKingdoms() {
        return showingKingdoms;
    }

    public int getDrawCount() {
        return drawCount;
    }

    public MapDrawStruct getDraw(int index) {
        return draws.get(index);
    }

    public int getLevel() {
        return level;
    }

    public GlobeViewStruct getGlobeView() {
        return globeViewStruct;
    }
}
