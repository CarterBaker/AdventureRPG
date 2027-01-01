package application.bootstrap.worldpipeline.constructdraft;

import java.util.Arrays;

import application.bootstrap.craftingpipeline.CraftingSetting;
import application.bootstrap.entitypipeline.entity.EntityInstance;
import application.bootstrap.worldpipeline.WorldSetting;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.world.WorldPlacementStruct;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ConstructSiteInstance extends InstancePackage {

    /*
     * One builder's bench in use: the square of ground about the player it
     * surveys, homed on the chunk the player stood in so every texel is a
     * block of the chart the player's grid streams, and what the survey
     * found, a texel a block: the ground's height, its shaded colour, and
     * which blocks are water or already taken by a settlement, a road or a
     * placed structure, each kept with its running sums so any footprint is
     * judged in four reads. The structures the player placed reaching the
     * square are kept apart, each with its anchor and turn in the square's
     * blocks, and every block one stands on names it, so it can be picked up
     * or taken down. The survey is written on the map thread and read only
     * once it is surveyed. It also holds the structures offered, the one
     * chosen and its quarter turn in the chart's axes, the footprint that
     * turn gives about the anchor, every anchor's fit for it and the map's
     * pixels tinted by them, cleared as it is homed again so a stale map is
     * never shown, every open exit of the player's own pieces the piece
     * chosen joins, with the anchor, floor, turn and blocks the join gives
     * it, and the cursor, an anchor of the square.
     */

    // Home
    private WorldHandle worldHandle;
    private long homeChunk;
    private long homeCanonicalChunk;
    private int homeTurns;
    private long originX;
    private long originZ;
    private EntityInstance crafterEntityInstance;

    // Survey
    private volatile int surveyState;
    private float[] heights;
    private int[] colors;
    private boolean[] water;
    private boolean[] taken;
    private int[] waterSums;
    private int[] takenSums;

    // Placed
    private ObjectArrayList<WorldPlacementStruct> placements;
    private IntArrayList placedU;
    private IntArrayList placedV;
    private IntArrayList placedTurns;
    private int[] owners;
    private boolean[] owned;
    private int[] ownedSums;

    // Choice
    private ObjectArrayList<String> constructNames;
    private ObjectArrayList<String> labels;
    private int chosen;
    private int turns;
    private int level;

    // Fit
    private int footprintMinU;
    private int footprintMaxU;
    private int footprintMinV;
    private int footprintMaxV;
    private boolean[] fits;
    private byte[] pixels;
    private boolean fitStale;

    // Joins
    private IntArrayList joinU;
    private IntArrayList joinV;
    private IntArrayList joinY;
    private IntArrayList joinTurns;
    private IntArrayList joinRects;
    private int[] joinAt;

    // Cursor
    private int cursorU;
    private int cursorV;

    // Status
    private String status;
    private String pricedName;
    private String price;
    private int revision;

    // Internal \\

    @Override
    protected void create() {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        int texels = size * size;
        int sums = (size + 1) * (size + 1);

        // Survey
        this.heights = new float[texels];
        this.colors = new int[texels];
        this.water = new boolean[texels];
        this.taken = new boolean[texels];
        this.waterSums = new int[sums];
        this.takenSums = new int[sums];

        // Placed
        this.placements = new ObjectArrayList<>();
        this.placedU = new IntArrayList();
        this.placedV = new IntArrayList();
        this.placedTurns = new IntArrayList();
        this.owners = new int[texels];
        this.owned = new boolean[texels];
        this.ownedSums = new int[sums];

        // Choice
        this.constructNames = new ObjectArrayList<>();
        this.labels = new ObjectArrayList<>();
        this.chosen = EngineSetting.INDEX_NOT_FOUND;

        // Fit
        this.fits = new boolean[texels];
        this.pixels = new byte[texels * EngineSetting.COLOR_CHANNEL_COUNT];

        // Joins
        this.joinU = new IntArrayList();
        this.joinV = new IntArrayList();
        this.joinY = new IntArrayList();
        this.joinTurns = new IntArrayList();
        this.joinRects = new IntArrayList();
        this.joinAt = new int[texels];
        clearJoins();

        // Status
        this.status = CraftingSetting.DRAFTING_STATUS_NONE;
        this.price = CraftingSetting.DRAFTING_STATUS_NONE;
    }

    // Home \\

    public void home(
            WorldHandle worldHandle,
            long homeChunk,
            long homeCanonicalChunk,
            int homeTurns,
            long centreX,
            long centreZ,
            EntityInstance crafterEntityInstance) {

        int half = WorldSetting.CONSTRUCT_SITE_BLOCKS / EngineSetting.HALVES_PER_WHOLE;

        this.worldHandle = worldHandle;
        this.homeChunk = homeChunk;
        this.homeCanonicalChunk = homeCanonicalChunk;
        this.homeTurns = homeTurns;
        this.originX = centreX - half;
        this.originZ = centreZ - half;
        this.crafterEntityInstance = crafterEntityInstance;
        this.surveyState = WorldSetting.CONSTRUCT_SITE_SURVEY_RUNNING;
        this.cursorU = half;
        this.cursorV = half;
        clearPlacements();
        clearJoins();
        Arrays.fill(pixels, (byte) 0);
        markChanged();
    }

    // Survey \\

    public void finishSurvey() {

        this.fitStale = true;
        this.surveyState = WorldSetting.CONSTRUCT_SITE_SURVEY_DONE;
    }

    // Placed \\

    public void addPlacement(WorldPlacementStruct worldPlacementStruct, int anchorU, int anchorV, int quarterTurns) {

        placements.add(worldPlacementStruct);
        placedU.add(anchorU);
        placedV.add(anchorV);
        placedTurns.add(quarterTurns);
    }

    public void removePlacement(int index) {

        placements.remove(index);
        placedU.removeInt(index);
        placedV.removeInt(index);
        placedTurns.removeInt(index);
    }

    private void clearPlacements() {

        placements.clear();
        placedU.clear();
        placedV.clear();
        placedTurns.clear();
    }

    // Choice \\

    public void setChosen(int chosen) {

        this.chosen = chosen;
        this.fitStale = true;
        markChanged();
    }

    public void setTurns(int turns) {

        this.turns = turns;
        this.fitStale = true;
        markChanged();
    }

    public void setLevel(int level) {

        this.level = level;
        this.fitStale = true;
        markChanged();
    }

    // Fit \\

    public void setFootprint(int minU, int maxU, int minV, int maxV) {

        this.footprintMinU = minU;
        this.footprintMaxU = maxU;
        this.footprintMinV = minV;
        this.footprintMaxV = maxV;
    }

    public void markFitStale() {
        this.fitStale = true;
    }

    public void clearFitStale() {

        this.fitStale = false;
        markChanged();
    }

    // Joins \\

    public void clearJoins() {

        joinU.clear();
        joinV.clear();
        joinY.clear();
        joinTurns.clear();
        joinRects.clear();
        Arrays.fill(joinAt, EngineSetting.INDEX_NOT_FOUND);
    }

    public void addJoin(int anchorU, int anchorV, int anchorY, int quarterTurns, int[] rect) {

        int size = WorldSetting.CONSTRUCT_SITE_BLOCKS;
        int index = joinU.size();

        joinU.add(anchorU);
        joinV.add(anchorV);
        joinY.add(anchorY);
        joinTurns.add(quarterTurns);

        for (int i = 0; i < WorldSetting.FOOTPRINT_BOUNDS; i++)
            joinRects.add(rect[i]);

        for (int v = rect[WorldSetting.FOOTPRINT_MIN_V]; v <= rect[WorldSetting.FOOTPRINT_MAX_V]; v++)
            for (int u = rect[WorldSetting.FOOTPRINT_MIN_U]; u <= rect[WorldSetting.FOOTPRINT_MAX_U]; u++)
                if (joinAt[v * size + u] == EngineSetting.INDEX_NOT_FOUND)
                    joinAt[v * size + u] = index;
    }

    // Cursor \\

    public void moveCursor(int u, int v) {

        int last = WorldSetting.CONSTRUCT_SITE_BLOCKS - 1;
        int clampedU = Math.max(0, Math.min(last, u));
        int clampedV = Math.max(0, Math.min(last, v));

        if (clampedU == cursorU && clampedV == cursorV)
            return;

        this.cursorU = clampedU;
        this.cursorV = clampedV;
        markChanged();
    }

    // Status \\

    public void setStatus(String status) {

        this.status = status;
        markChanged();
    }

    public void markChanged() {
        revision++;
    }

    // Accessible \\

    public String getPricedName() {
        return pricedName;
    }

    public String getPrice() {
        return price;
    }

    public void setPrice(String pricedName, String price) {

        this.pricedName = pricedName;
        this.price = price;
    }

    public EntityInstance getCrafter() {
        return crafterEntityInstance;
    }

    public WorldHandle getWorldHandle() {
        return worldHandle;
    }

    public long getHomeChunk() {
        return homeChunk;
    }

    public long getHomeCanonicalChunk() {
        return homeCanonicalChunk;
    }

    public int getHomeTurns() {
        return homeTurns;
    }

    public long getOriginX() {
        return originX;
    }

    public long getOriginZ() {
        return originZ;
    }

    public int getSurveyState() {
        return surveyState;
    }

    public boolean isSurveyed() {
        return surveyState == WorldSetting.CONSTRUCT_SITE_SURVEY_DONE;
    }

    public float[] getHeights() {
        return heights;
    }

    public int[] getColors() {
        return colors;
    }

    public boolean[] getWater() {
        return water;
    }

    public boolean[] getTaken() {
        return taken;
    }

    public int[] getWaterSums() {
        return waterSums;
    }

    public int[] getTakenSums() {
        return takenSums;
    }

    public int getPlacementCount() {
        return placements.size();
    }

    public WorldPlacementStruct getPlacement(int index) {
        return placements.get(index);
    }

    public int getPlacedU(int index) {
        return placedU.getInt(index);
    }

    public int getPlacedV(int index) {
        return placedV.getInt(index);
    }

    public int getPlacedTurns(int index) {
        return placedTurns.getInt(index);
    }

    public int[] getOwners() {
        return owners;
    }

    public boolean[] getOwned() {
        return owned;
    }

    public int[] getOwnedSums() {
        return ownedSums;
    }

    public int getOwnerAtCursor() {
        return owners[cursorV * WorldSetting.CONSTRUCT_SITE_BLOCKS + cursorU];
    }

    public boolean isTakenAtCursor() {
        return taken[cursorV * WorldSetting.CONSTRUCT_SITE_BLOCKS + cursorU];
    }

    public ObjectArrayList<String> getConstructNames() {
        return constructNames;
    }

    public ObjectArrayList<String> getLabels() {
        return labels;
    }

    public int getChosen() {
        return chosen;
    }

    public boolean hasChosen() {
        return chosen != EngineSetting.INDEX_NOT_FOUND;
    }

    public String getChosenName() {
        return constructNames.get(chosen);
    }

    public int getTurns() {
        return turns;
    }

    public int getLevel() {
        return level;
    }

    public boolean isFitStale() {
        return fitStale;
    }

    public boolean[] getFits() {
        return fits;
    }

    public boolean fitsAtCursor() {
        return hasChosen() && (fits[cursorV * WorldSetting.CONSTRUCT_SITE_BLOCKS + cursorU]
                || getJoinAtCursor() != EngineSetting.INDEX_NOT_FOUND);
    }

    public int[] getJoinAt() {
        return joinAt;
    }

    public int getJoinAtCursor() {
        return joinAt[cursorV * WorldSetting.CONSTRUCT_SITE_BLOCKS + cursorU];
    }

    public int getJoinU(int index) {
        return joinU.getInt(index);
    }

    public int getJoinV(int index) {
        return joinV.getInt(index);
    }

    public int getJoinY(int index) {
        return joinY.getInt(index);
    }

    public int getCursorTurns() {

        int join = getJoinAtCursor();

        return join != EngineSetting.INDEX_NOT_FOUND ? joinTurns.getInt(join) : turns;
    }

    public int getCursorMinU() {
        return resolveCursorBound(WorldSetting.FOOTPRINT_MIN_U, cursorU + footprintMinU);
    }

    public int getCursorMaxU() {
        return resolveCursorBound(WorldSetting.FOOTPRINT_MAX_U, cursorU + footprintMaxU);
    }

    public int getCursorMinV() {
        return resolveCursorBound(WorldSetting.FOOTPRINT_MIN_V, cursorV + footprintMinV);
    }

    public int getCursorMaxV() {
        return resolveCursorBound(WorldSetting.FOOTPRINT_MAX_V, cursorV + footprintMaxV);
    }

    private int resolveCursorBound(int bound, int free) {

        int join = getJoinAtCursor();

        return join != EngineSetting.INDEX_NOT_FOUND ? joinRects.getInt(join * WorldSetting.FOOTPRINT_BOUNDS + bound)
                : free;
    }

    public byte[] getPixels() {
        return pixels;
    }

    public int getCursorU() {
        return cursorU;
    }

    public int getCursorV() {
        return cursorV;
    }

    public String getStatus() {
        return status;
    }

    public int getRevision() {
        return revision;
    }
}
