package application.bootstrap.weatherpipeline.snow;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import engine.util.mathematics.vectors.Vector4;
import engine.util.mathematics.vectors.Vector4Int;

public class SnowInstance extends InstancePackage {

    /*
     * The snow lying around one grid: a window of nodes over the world, each
     * holding the depth of snow on open ground at every height band, blended
     * from the start of the quarter day to its end. The same depths answer
     * for the ground the shaders raise and whiten and for the bodies walking
     * through it, so both always agree. Nothing here is saved: SnowPackBranch
     * works it out again from the climate and the weather of any day. With it
     * goes the trail texture, the tiles of the world's trail the ground about
     * the focal entity shows, laid out round it so walking only ever uploads
     * the edge walked into.
     */

    // Pack
    private SnowPackStruct shownSnowPackStruct;
    private SnowPackStruct pendingSnowPackStruct;
    private boolean pending;
    private boolean lying;
    private double blend;

    // Upload
    private double pushedBlend;
    private Vector4Int[] packedLevels;
    private Vector4Int window;
    private Vector4 surface;

    // Trail
    private Integer trailTexture;
    private boolean[] trailTilesShown;
    private int trailBlockX;
    private int trailBlockZ;
    private Vector4 trail;

    // Constructor \\

    public void constructor() {

        // Pack
        this.shownSnowPackStruct = new SnowPackStruct();
        this.pendingSnowPackStruct = new SnowPackStruct();

        // Upload
        this.packedLevels = new Vector4Int[WeatherSetting.SNOW_VECTOR_COUNT];

        for (int i = 0; i < packedLevels.length; i++)
            packedLevels[i] = new Vector4Int();

        this.window = new Vector4Int();
        this.surface = new Vector4();

        // Trail
        this.trailTexture = EngineSetting.GL_HANDLE_NONE;
        this.trailTilesShown = new boolean[WeatherSetting.SNOW_TRAIL_TILE_COUNT];
        this.trail = new Vector4();
    }

    // Pack \\

    public void beginPending() {
        this.pending = true;
    }

    public void showPending() {

        SnowPackStruct snowPackStruct = shownSnowPackStruct;

        this.shownSnowPackStruct = pendingSnowPackStruct;
        this.pendingSnowPackStruct = snowPackStruct;
        this.pending = false;
        this.lying = true;
    }

    public void clear() {
        this.lying = false;
    }

    public void setBlend(double blend) {
        this.blend = blend;
    }

    // Depth \\

    public float resolveDepth(int chunkX, int chunkZ, float x, float y, float z) {

        if (!lying)
            return 0f;

        float nodeX = resolveNode(chunkX - window.x, x);
        float nodeZ = resolveNode(chunkZ - window.y, z);
        float band = Math.clamp(
                (y - WorldSetting.TERRAIN_SEA_LEVEL_BLOCKS) / WeatherSetting.SNOW_BAND_BLOCKS,
                0f, WeatherSetting.SNOW_BANDS - 1f);
        int lowX = Math.min((int) nodeX, WeatherSetting.SNOW_NODE_SIDE - EngineSetting.RANGE_ENDS);
        int lowZ = Math.min((int) nodeZ, WeatherSetting.SNOW_NODE_SIDE - EngineSetting.RANGE_ENDS);
        int lowBand = Math.min((int) band, WeatherSetting.SNOW_BANDS - EngineSetting.RANGE_ENDS);
        float shareX = nodeX - lowX;
        float near = blendNodes(lowX, lowZ, lowBand, shareX, band - lowBand);
        float far = blendNodes(lowX, lowZ + 1, lowBand, shareX, band - lowBand);

        return near + (far - near) * (nodeZ - lowZ);
    }

    private float resolveNode(int chunks, float blocks) {
        return Math.clamp(
                (chunks + blocks / EngineSetting.CHUNK_SIZE) / WeatherSetting.SNOW_NODE_CHUNKS,
                0f, WeatherSetting.SNOW_NODE_SIDE - 1f);
    }

    private float blendNodes(int nodeX, int nodeZ, int band, float shareX, float shareBand) {

        float low = blendBands(nodeZ * WeatherSetting.SNOW_NODE_SIDE + nodeX, band, shareBand);
        float high = blendBands(nodeZ * WeatherSetting.SNOW_NODE_SIDE + nodeX + 1, band, shareBand);

        return low + (high - low) * shareX;
    }

    private float blendBands(int node, int band, float shareBand) {

        float low = getLevelDepth(node * WeatherSetting.SNOW_BANDS + band);
        float high = getLevelDepth(node * WeatherSetting.SNOW_BANDS + band + 1);

        return low + (high - low) * shareBand;
    }

    public float getLevelDepth(int level) {

        float start = shownSnowPackStruct.getStartDepths()[level];

        return start + (shownSnowPackStruct.getEndDepths()[level] - start) * (float) blend;
    }

    // Trail \\

    public void openTrail(int trailTexture) {
        this.trailTexture = trailTexture;
    }

    public void centerTrail(int blockX, int blockZ) {

        this.trailBlockX = blockX;
        this.trailBlockZ = blockZ;
    }

    public void setTrailTileShown(int tile, boolean shown) {
        trailTilesShown[tile] = shown;
    }

    // Accessible \\

    public SnowPackStruct getShownPack() {
        return shownSnowPackStruct;
    }

    public SnowPackStruct getPendingPack() {
        return pendingSnowPackStruct;
    }

    public boolean isPending() {
        return pending;
    }

    public boolean isLying() {
        return lying;
    }

    public SnowHandle getSnowHandle() {
        return lying ? shownSnowPackStruct.getSnowHandle() : null;
    }

    public boolean hasBlendMoved() {
        return Math.abs(blend - pushedBlend) > WeatherSetting.SNOW_BLEND_STEP;
    }

    public void markPushed() {
        this.pushedBlend = blend;
    }

    public Vector4Int[] getPackedLevels() {
        return packedLevels;
    }

    public Vector4Int getWindow() {
        return window;
    }

    public Vector4 getSurface() {
        return surface;
    }

    public Integer getTrailTexture() {
        return trailTexture;
    }

    public boolean isTrailOpen() {
        return trailTexture != EngineSetting.GL_HANDLE_NONE;
    }

    public boolean isTrailTileShown(int tile) {
        return trailTilesShown[tile];
    }

    public int getTrailBlockX() {
        return trailBlockX;
    }

    public int getTrailBlockZ() {
        return trailBlockZ;
    }

    public Vector4 getTrail() {
        return trail;
    }
}
