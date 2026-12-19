package application.bootstrap.geometrypipeline.quadpacket;

import java.util.Arrays;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicpacket.DynamicPacketState;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import engine.root.EngineSetting;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class QuadPacketInstance extends InstancePackage {

    /*
     * Packed quad records for one subchunk, chunk or mega, one bucket per material, each holding fixed-stride integer
     * records its shader pulls by index. Builders write straight into the buckets under the owner's lock; a merge
     * reserves every source first so each bucket grows at most once, then appends the records shifted by one add on
     * their position word. clear() empties the buckets for a rebuild and keeps their storage, and release() hands the
     * storage back once nothing will read it again. The texture tiles every record draws from are gathered beside them,
     * and merge with them, so the packet names what texture streaming must keep resident. The state is status only,
     * published to the render thread.
     */

    // Internal
    private volatile DynamicPacketState state;

    // Buckets
    private int bucketCount;
    private int[] bucketMaterialIDs;
    private int[] bucketStrides;
    private int[] bucketReserved;
    private IntArrayList[] bucketRecords;

    // Tiles
    private TextureTileSetStruct textureTileSetStruct;

    // Internal \\

    @Override
    protected void create() {

        // Internal
        this.state = DynamicPacketState.EMPTY;

        // Buckets
        this.bucketMaterialIDs = new int[GeometrySetting.QUAD_PACKET_INITIAL_BUCKETS];
        this.bucketStrides = new int[GeometrySetting.QUAD_PACKET_INITIAL_BUCKETS];
        this.bucketReserved = new int[GeometrySetting.QUAD_PACKET_INITIAL_BUCKETS];
        this.bucketRecords = new IntArrayList[GeometrySetting.QUAD_PACKET_INITIAL_BUCKETS];

        // Tiles
        this.textureTileSetStruct = new TextureTileSetStruct();
    }

    // State Management \\

    public void beginGenerating() {
        state = DynamicPacketState.GENERATING;
    }

    public void setReady() {
        state = DynamicPacketState.READY;
    }

    public void unlock() {
        state = DynamicPacketState.EMPTY;
    }

    public void finish() {
        state = hasRecords() ? DynamicPacketState.READY : DynamicPacketState.EMPTY;
    }

    // Records \\

    public IntArrayList getRecords(int materialID, int stride) {
        return bucketRecords[resolveBucket(materialID, stride)];
    }

    private int resolveBucket(int materialID, int stride) {

        for (int i = 0; i < bucketCount; i++) {

            if (bucketMaterialIDs[i] != materialID)
                continue;

            if (bucketStrides[i] != stride)
                throwException("Material " + materialID + " was written with a record stride of " + stride
                        + " after " + bucketStrides[i] + " — every record of one material shares its layout.");

            return i;
        }

        if (bucketCount == bucketRecords.length)
            growBuckets();

        int bucket = bucketCount++;

        bucketMaterialIDs[bucket] = materialID;
        bucketStrides[bucket] = stride;
        bucketReserved[bucket] = 0;

        if (bucketRecords[bucket] == null)
            bucketRecords[bucket] = new IntArrayList();

        return bucket;
    }

    private void growBuckets() {

        int capacity = bucketRecords.length * EngineSetting.SCRATCH_BUFFER_GROWTH_FACTOR;

        bucketMaterialIDs = Arrays.copyOf(bucketMaterialIDs, capacity);
        bucketStrides = Arrays.copyOf(bucketStrides, capacity);
        bucketReserved = Arrays.copyOf(bucketReserved, capacity);
        bucketRecords = Arrays.copyOf(bucketRecords, capacity);
    }

    // Merge \\

    public void reserve(QuadPacketInstance sourceQuadPacketInstance) {
        for (int i = 0; i < sourceQuadPacketInstance.bucketCount; i++) {

            int size = sourceQuadPacketInstance.bucketRecords[i].size();
            int materialID = sourceQuadPacketInstance.bucketMaterialIDs[i];

            if (size != 0)
                bucketReserved[resolveBucket(materialID, sourceQuadPacketInstance.bucketStrides[i])] += size;
        }
    }

    public void commitReserve() {
        for (int i = 0; i < bucketCount; i++) {

            if (bucketReserved[i] == 0)
                continue;

            IntArrayList records = bucketRecords[i];

            records.ensureCapacity(records.size() + bucketReserved[i]);
            bucketReserved[i] = 0;
        }
    }

    public void merge(QuadPacketInstance sourceQuadPacketInstance, int positionOffset) {

        textureTileSetStruct.addAll(sourceQuadPacketInstance.textureTileSetStruct);

        for (int i = 0; i < sourceQuadPacketInstance.bucketCount; i++) {

            IntArrayList from = sourceQuadPacketInstance.bucketRecords[i];
            int size = from.size();

            if (size == 0)
                continue;

            int stride = sourceQuadPacketInstance.bucketStrides[i];
            IntArrayList to = bucketRecords[resolveBucket(sourceQuadPacketInstance.bucketMaterialIDs[i], stride)];
            int start = to.size();

            to.addElements(start, from.elements(), 0, size);

            if (positionOffset == 0)
                continue;

            int[] elements = to.elements();
            int end = start + size;

            for (int record = start; record < end; record += stride)
                elements[record] += positionOffset;
        }
    }

    // Reset \\

    public void clear() {

        for (int i = 0; i < bucketCount; i++)
            bucketRecords[i].clear();

        textureTileSetStruct.clear();
        unlock();
    }

    public void release() {

        for (int i = 0; i < bucketCount; i++) {
            bucketRecords[i].clear();
            bucketRecords[i].trim();
        }

        textureTileSetStruct.release();
        unlock();
    }

    // Accessible \\

    public DynamicPacketState getState() {
        return state;
    }

    public TextureTileSetStruct getTiles() {
        return textureTileSetStruct;
    }

    public boolean hasRecords() {

        for (int i = 0; i < bucketCount; i++)
            if (!bucketRecords[i].isEmpty())
                return true;

        return false;
    }

    public int getBucketCount() {
        return bucketCount;
    }

    public int getBucketMaterialID(int bucket) {
        return bucketMaterialIDs[bucket];
    }

    public int getBucketStride(int bucket) {
        return bucketStrides[bucket];
    }

    public IntArrayList getBucketRecords(int bucket) {
        return bucketRecords[bucket];
    }
}
