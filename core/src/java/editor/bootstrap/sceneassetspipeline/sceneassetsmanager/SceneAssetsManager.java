package editor.bootstrap.sceneassetspipeline.sceneassetsmanager;

import application.bootstrap.physicspipeline.util.BlockCastStruct;
import application.bootstrap.worldpipeline.biomemanager.BiomeManager;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldstreammanager.WorldStreamManager;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.sceneassetspipeline.SceneAssetsSetting;
import editor.bootstrap.sceneassetspipeline.sceneassets.SceneAssetKind;
import editor.bootstrap.sceneassetspipeline.sceneassets.SceneAssetRowStruct;
import editor.bootstrap.sceneassetspipeline.sceneassets.SceneAssetSectionStruct;
import editor.bootstrap.tabpipeline.editormessagemanager.EditorMessageManager;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.Direction3Vector;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;

public class SceneAssetsManager extends ManagerPackage {

    /*
     * Owns what every Scene Assets tab shows: the assets the Dev window
     * shows as it runs, one section per SceneAssetKind. While a tab is open
     * it keeps the scene watched, and the first Dev window to see that
     * claims it, its DevSceneAssetsSystem casting the crosshair's ray and a
     * grid of rays across its view and handing each hit here; a claim no
     * longer fed lapses, so another Dev window may take the scene over. The
     * block pointed at is described the moment it changes — its block, the
     * biome it lies in, the face hit and its texture, every face's texture,
     * its material and shader, and where it stands — and the blocks and
     * biomes each scan sees are described again only when they differ from
     * the last scan, every texture, material and shader they are drawn with
     * gathered from them. A row naming content opens it in the Info Panel.
     * Each change moves the revision the tab redraws on.
     */

    // Internal
    private BiomeManager biomeManager;
    private WorldStreamManager worldStreamManager;
    private InfoManager infoManager;
    private SceneAssetsRowBranch sceneAssetsRowBranch;
    private EditorMessageManager editorMessageManager;

    // Watch
    private float watchSeconds;
    private int ownerWindowID;
    private float ownerIdleSeconds;

    // Pointed
    private boolean pointedHit;
    private short pointedBlockID;
    private long pointedChunkCoordinate;
    private int pointedSubChunkY;
    private int pointedX;
    private int pointedY;
    private int pointedZ;
    private Direction3Vector pointedFace;

    // Scan
    private WorldHandle scanWorldHandle;
    private ShortOpenHashSet seenBlockIDs;
    private ShortOpenHashSet seenBiomeIDs;
    private LongOpenHashSet seenChunks;
    private ShortOpenHashSet shownBlockIDs;
    private ShortOpenHashSet shownBiomeIDs;

    // Sections
    private SceneAssetSectionStruct[] sections;

    // Status
    private int revision;
    private String statusText;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.sceneAssetsRowBranch = create(SceneAssetsRowBranch.class);

        // Watch
        this.ownerWindowID = EngineSetting.INDEX_NOT_FOUND;

        // Scan
        this.seenBlockIDs = new ShortOpenHashSet();
        this.seenBiomeIDs = new ShortOpenHashSet();
        this.seenChunks = new LongOpenHashSet();
        this.shownBlockIDs = new ShortOpenHashSet();
        this.shownBiomeIDs = new ShortOpenHashSet();

        // Sections
        this.sections = new SceneAssetSectionStruct[SceneAssetKind.VALUES.length];

        for (int i = 0; i < sections.length; i++)
            sections[i] = new SceneAssetSectionStruct(SceneAssetKind.VALUES[i]);

        // Status
        this.statusText = SceneAssetsSetting.SCENE_ASSETS_STATUS_NO_DEV;
    }

    @Override
    protected void get() {

        this.biomeManager = get(BiomeManager.class);
        this.worldStreamManager = get(WorldStreamManager.class);
        this.infoManager = get(InfoManager.class);
        this.editorMessageManager = get(EditorMessageManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        float deltaTime = internal.getDeltaTime();

        this.watchSeconds = Math.max(0f, watchSeconds - deltaTime);

        if (ownerWindowID == EngineSetting.INDEX_NOT_FOUND)
            return;

        this.ownerIdleSeconds += deltaTime;

        if (ownerIdleSeconds >= SceneAssetsSetting.SCENE_ASSETS_OWNER_SECONDS)
            releaseOwner();
    }

    private void releaseOwner() {

        this.ownerWindowID = EngineSetting.INDEX_NOT_FOUND;
        setStatus(SceneAssetsSetting.SCENE_ASSETS_STATUS_NO_DEV);
    }

    // Watch \\

    public void watch() {
        this.watchSeconds = SceneAssetsSetting.SCENE_ASSETS_WATCH_SECONDS;
    }

    public boolean claim(int windowID) {

        if (watchSeconds <= 0f
                || ownerWindowID != EngineSetting.INDEX_NOT_FOUND && ownerWindowID != windowID)
            return false;

        this.ownerWindowID = windowID;
        this.ownerIdleSeconds = 0f;

        return true;
    }

    // Pointed \\

    public void showPointed(WorldHandle worldHandle, BlockCastStruct blockCastStruct) {

        if (!isPointedChange(blockCastStruct))
            return;

        rememberPointed(blockCastStruct);

        SceneAssetSectionStruct sceneAssetSectionStruct = sections[SceneAssetKind.POINTED.ordinal()];

        if (blockCastStruct.isHit())
            sceneAssetsRowBranch.describePointed(sceneAssetSectionStruct, blockCastStruct,
                    biomeManager.getBiome(
                            worldHandle, worldStreamManager.toCanonicalChunk(blockCastStruct.getChunkCoordinate())));
        else
            sceneAssetsRowBranch.describeNothing(sceneAssetSectionStruct);

        revision++;
    }

    private boolean isPointedChange(BlockCastStruct blockCastStruct) {

        if (blockCastStruct.isHit() != pointedHit)
            return true;

        return blockCastStruct.isHit() && (blockCastStruct.getBlock().getBlockID() != pointedBlockID
                || blockCastStruct.getChunkCoordinate() != pointedChunkCoordinate
                || blockCastStruct.getSubChunkY() != pointedSubChunkY
                || blockCastStruct.getBlockX() != pointedX
                || blockCastStruct.getBlockY() != pointedY
                || blockCastStruct.getBlockZ() != pointedZ
                || blockCastStruct.getHitFace() != pointedFace);
    }

    private void rememberPointed(BlockCastStruct blockCastStruct) {

        this.pointedHit = blockCastStruct.isHit();

        if (!pointedHit)
            return;

        this.pointedBlockID = blockCastStruct.getBlock().getBlockID();
        this.pointedChunkCoordinate = blockCastStruct.getChunkCoordinate();
        this.pointedSubChunkY = blockCastStruct.getSubChunkY();
        this.pointedX = blockCastStruct.getBlockX();
        this.pointedY = blockCastStruct.getBlockY();
        this.pointedZ = blockCastStruct.getBlockZ();
        this.pointedFace = blockCastStruct.getHitFace();
    }

    // Scan \\

    public void beginScan(WorldHandle worldHandle) {

        this.scanWorldHandle = worldHandle;
        seenBlockIDs.clear();
        seenBiomeIDs.clear();
        seenChunks.clear();
    }

    public void addSeen(BlockCastStruct blockCastStruct) {

        if (!blockCastStruct.isHit())
            return;

        seenBlockIDs.add(blockCastStruct.getBlock().getBlockID());

        if (seenChunks.add(blockCastStruct.getChunkCoordinate()))
            seenBiomeIDs.add(biomeManager.getBiome(
                    scanWorldHandle, worldStreamManager.toCanonicalChunk(blockCastStruct.getChunkCoordinate()))
                    .getBiomeID());
    }

    public void endScan() {

        setStatus(SceneAssetsSetting.SCENE_ASSETS_STATUS_WATCHING + scanWorldHandle.getWorldName());

        if (seenBlockIDs.equals(shownBlockIDs) && seenBiomeIDs.equals(shownBiomeIDs))
            return;

        shownBlockIDs.clear();
        shownBlockIDs.addAll(seenBlockIDs);
        shownBiomeIDs.clear();
        shownBiomeIDs.addAll(seenBiomeIDs);
        sceneAssetsRowBranch.describeSeen(sections, shownBlockIDs, shownBiomeIDs);
        revision++;
    }

    // Sections \\

    public void toggleSection(int sectionIndex) {

        if (sectionIndex < 0 || sectionIndex >= sections.length)
            return;

        sections[sectionIndex].toggle();
        revision++;
    }

    public void selectRow(int sectionIndex, int rowIndex) {

        if (sectionIndex < 0 || sectionIndex >= sections.length
                || rowIndex < 0 || rowIndex >= sections[sectionIndex].size())
            return;

        SceneAssetRowStruct sceneAssetRowStruct = sections[sectionIndex].get(rowIndex);

        if (sceneAssetRowStruct.isContent())
            infoManager
                    .selectEntry(sceneAssetRowStruct.getSchemaName(), sceneAssetRowStruct.getDefinitionName(),
                    sceneAssetRowStruct.getEntryName());
    }

    // Utility \\

    private void setStatus(String statusText) {

        if (statusText.equals(this.statusText))
            return;

        this.statusText = statusText;
        editorMessageManager.report(statusText);
        revision++;
    }

    // Accessible \\

    public SceneAssetSectionStruct[] getSections() {
        return sections;
    }

    public boolean isOwned() {
        return ownerWindowID != EngineSetting.INDEX_NOT_FOUND;
    }

    public int getRevision() {
        return revision;
    }

    public String getStatusText() {
        return statusText;
    }
}
