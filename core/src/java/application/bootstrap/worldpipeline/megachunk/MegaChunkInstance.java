package application.bootstrap.worldpipeline.megachunk;

import application.bootstrap.geometrypipeline.dynamicpacket.DynamicPacketInstance;
import application.bootstrap.geometrypipeline.quadpacket.QuadPacketInstance;
import application.bootstrap.geometrypipeline.quadpacket.QuadRecordUtility;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.worldpipeline.chunk.ChunkInstance;
import application.bootstrap.worldpipeline.subchunk.SubChunkInstance;
import application.bootstrap.worldpipeline.world.WorldHandle;
import application.bootstrap.worldpipeline.worldrendermanager.RenderType;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderInstance;
import application.bootstrap.worldpipeline.worldrendermanager.WorldRenderManager;
import engine.root.EngineSetting;
import engine.util.mathematics.extras.Coordinate2Long;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class MegaChunkInstance extends WorldRenderInstance {

    /*
     * A merged geometry batch of MEGA_CHUNK_SIZE² chunks, built straight from
     * its chunks' subchunk records so no chunk keeps a merged copy for it. A
     * chunk joining for the first time is appended; a chunk contributing again
     * forces a full rebuild from every member, which MegaMergeBranch runs only
     * while holding all their locks. Either way every bucket is reserved
     * before a record is copied, so it grows at most once. finalizeGeometry()
     * marks the packet ready once every chunk is present. The trees rooted
     * in its chunks live in a packet of their own, each drawn at its own LOD,
     * so a tree that changes never re-merges the ground.
     */

    // Internal
    private MegaDataSyncContainer megaDataSyncContainer;
    private MegaBatchHandle megaBatchHandle;
    private DynamicPacketInstance treeDynamicPacketInstance;

    // State
    private int megaScale;
    private int megaX;
    private int megaZ;

    // Settings
    private int subChunkSpan;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.megaDataSyncContainer = create(MegaDataSyncContainer.class);
        this.megaBatchHandle = create(MegaBatchHandle.class);
        this.treeDynamicPacketInstance = create(DynamicPacketInstance.class);

        // Settings
        this.subChunkSpan = EngineSetting.CHUNK_SIZE * EngineSetting.SUB_BLOCK_DIVISIONS;

        super.create();
    }

    // Constructor \\

    public void constructor(
            WorldRenderManager worldRenderManager,
            WorldHandle worldHandle,
            long megaChunkCoordinate,
            VAOHandle vaoHandle,
            int megaScale) {

        super.constructor(
                worldRenderManager,
                worldHandle,
                RenderType.BATCHED,
                megaChunkCoordinate);

        this.megaX = Coordinate2Long.unpackX(megaChunkCoordinate);
        this.megaZ = Coordinate2Long.unpackY(megaChunkCoordinate);
        this.megaScale = megaScale;

        megaBatchHandle.constructor(megaChunkCoordinate, megaScale);
        treeDynamicPacketInstance.constructor(vaoHandle);
        megaDataSyncContainer.resetData();
    }

    // Reset \\

    public void reset() {

        megaDataSyncContainer.resetData();
        getQuadPacket().clear();
        treeDynamicPacketInstance.clear();
        megaBatchHandle.reset();
    }

    // Geometry \\

    public boolean needsMerge(ChunkInstance chunkInstance) {
        return megaBatchHandle.needsMerge(chunkInstance.getCoordinate(), chunkInstance.getMergeVersion());
    }

    public boolean isRegistered(long chunkCoordinate) {
        return megaBatchHandle.getBatchedChunks().containsKey(chunkCoordinate);
    }

    public boolean batchAndMergeSingle(ChunkInstance chunkInstance) {

        if (!megaBatchHandle.registerChunk(chunkInstance))
            return false;

        QuadPacketInstance quadPacketInstance = getQuadPacket();

        reserveChunk(quadPacketInstance, chunkInstance);
        quadPacketInstance.commitReserve();
        mergeChunk(quadPacketInstance, chunkInstance);

        megaBatchHandle.recordMerged(chunkInstance.getCoordinate());
        megaBatchHandle.recordMergedVersion(chunkInstance.getCoordinate(), chunkInstance.getMergeVersion());

        return true;
    }

    public void batchAndMergeAll(ChunkInstance chunkInstance) {

        megaBatchHandle.updateChunk(chunkInstance.getCoordinate(), chunkInstance);
        megaBatchHandle.clearMerged();

        QuadPacketInstance quadPacketInstance = getQuadPacket();
        ObjectArrayList<ChunkInstance> list = megaBatchHandle.getBatchedChunkList();
        Object[] elements = list.elements();
        int size = list.size();

        quadPacketInstance.clear();

        for (int i = 0; i < size; i++)
            reserveChunk(quadPacketInstance, (ChunkInstance) elements[i]);

        quadPacketInstance.commitReserve();

        for (int i = 0; i < size; i++) {
            ChunkInstance batchedChunkInstance = (ChunkInstance) elements[i];

            mergeChunk(quadPacketInstance, batchedChunkInstance);
            megaBatchHandle.recordMerged(batchedChunkInstance.getCoordinate());
            megaBatchHandle.recordMergedVersion(batchedChunkInstance.getCoordinate(),
                    batchedChunkInstance.getMergeVersion());
        }
    }

    private void reserveChunk(QuadPacketInstance quadPacketInstance, ChunkInstance chunkInstance) {

        SubChunkInstance[] subChunks = chunkInstance.getSubChunks();

        for (int i = 0; i < subChunks.length; i++)
            quadPacketInstance.reserve(subChunks[i].getQuadPacketInstance());
    }

    private void mergeChunk(QuadPacketInstance quadPacketInstance, ChunkInstance chunkInstance) {

        long chunkCoordinate = chunkInstance.getCoordinate();
        int offsetX = (Coordinate2Long.unpackX(chunkCoordinate) - megaX) * subChunkSpan;
        int offsetZ = (Coordinate2Long.unpackY(chunkCoordinate) - megaZ) * subChunkSpan;
        SubChunkInstance[] subChunks = chunkInstance.getSubChunks();

        for (int i = 0; i < subChunks.length; i++)
            quadPacketInstance.merge(
                    subChunks[i].getQuadPacketInstance(),
                    QuadRecordUtility.packPosition(offsetX, i * subChunkSpan, offsetZ));
    }

    public void finalizeGeometry() {
        getQuadPacket().finish();
    }

    // Accessible \\

    public MegaDataSyncContainer getMegaDataSyncContainer() {
        return megaDataSyncContainer;
    }

    public DynamicPacketInstance getTreePacketInstance() {
        return treeDynamicPacketInstance;
    }

    public boolean isReadyToRender() {
        return megaBatchHandle.isReadyToRender();
    }

    public Long2ObjectOpenHashMap<ChunkInstance> getBatchedChunks() {
        return megaBatchHandle.getBatchedChunks();
    }

    public ObjectArrayList<ChunkInstance> getBatchedChunkList() {
        return megaBatchHandle.getBatchedChunkList();
    }
}