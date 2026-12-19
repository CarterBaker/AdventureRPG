package application.bootstrap.geometrypipeline.dynamicpacket;

import java.util.concurrent.atomic.AtomicReference;

import application.bootstrap.geometrypipeline.GeometrySetting;
import application.bootstrap.geometrypipeline.dynamicmodel.DynamicModelHandle;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.renderpipeline.RenderSetting;
import application.bootstrap.shaderpipeline.texture.TextureTileSetStruct;
import engine.root.InstancePackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

public class DynamicPacketInstance extends InstancePackage {

    /*
     * Geometry packet for one subchunk, chunk or mega, bucketed per material. Builders already hold the owner's lock,
     * so its state is status only. clear() is the full reset used by pooling and dumps, and buckets are reused for the
     * pooled object's lifetime. The texture tiles its vertices draw from are gathered beside them, for texture
     * streaming. Merges shift copied vertices in place inside the target bucket, so they allocate nothing.
     */

    // Internal
    private AtomicReference<DynamicPacketState> state;
    private VAOHandle vaoHandle;

    // Model Management
    private Int2ObjectOpenHashMap<ObjectArrayList<DynamicModelHandle>> materialID2ModelCollection;

    // Tiles
    private TextureTileSetStruct textureTileSetStruct;

    // Offsets

    // Internal \\

    @Override
    protected void create() {

        this.state = new AtomicReference<>(DynamicPacketState.EMPTY);
        this.materialID2ModelCollection = new Int2ObjectOpenHashMap<>();
        this.textureTileSetStruct = new TextureTileSetStruct();
    }

    // Constructor \\

    public void constructor(VAOHandle vaoHandle) {

        // Internal
        this.vaoHandle = vaoHandle;

        clear();
    }

    // State Management \\

    public void beginGenerating() {
        state.set(DynamicPacketState.GENERATING);
    }

    public void setReady() {
        state.set(DynamicPacketState.READY);
    }

    public void unlock() {
        state.set(DynamicPacketState.EMPTY);
    }

    // Dynamic Packet \\

    public boolean addVertices(int materialID, FloatArrayList vertList) {
        return addVertices(materialID, vertList, GeometrySetting.DYNAMIC_PACKET_NO_OFFSET_INDICES,
                GeometrySetting.DYNAMIC_PACKET_NO_OFFSETS);
    }

    private boolean addVertices(int materialID, FloatArrayList vertList, int[] offsetIndices, float[] offsets) {

        int floatsPerQuad = vaoHandle.getVAOData().getVertStride() * RenderSetting.QUAD_VERTEX_COUNT;

        if (vertList.size() % floatsPerQuad != 0)
            return false;

        ObjectArrayList<DynamicModelHandle> modelList = materialID2ModelCollection.computeIfAbsent(
                materialID, k -> new ObjectArrayList<>());

        int processed = 0;
        int total = vertList.size();

        while (processed < total) {

            DynamicModelHandle targetDynamicModelHandle = null;
            Object[] existing = modelList.elements();
            int existingCount = modelList.size();

            for (int i = 0; i < existingCount; i++) {
                DynamicModelHandle candidateDynamicModelHandle = (DynamicModelHandle) existing[i];

                if (!candidateDynamicModelHandle.isFull()) {
                    targetDynamicModelHandle = candidateDynamicModelHandle;
                    break;
                }
            }

            boolean addToMaterialBucket = false;

            if (targetDynamicModelHandle == null) {
                targetDynamicModelHandle = create(DynamicModelHandle.class);
                targetDynamicModelHandle.constructor(materialID, vaoHandle);
                addToMaterialBucket = true;
            }

            int added = targetDynamicModelHandle.tryAddVertices(vertList, processed, total - processed, offsetIndices,
                    offsets);

            if (added <= 0)
                return false;
            else if (addToMaterialBucket)
                modelList.add(targetDynamicModelHandle);

            processed += added;
        }

        return true;
    }

    public boolean merge(DynamicPacketInstance otherDynamicPacketInstance, int[] offsetIndices, float[] offsets) {

        if (otherDynamicPacketInstance == null)
            return true;

        textureTileSetStruct.addAll(otherDynamicPacketInstance.textureTileSetStruct);

        if (otherDynamicPacketInstance.materialID2ModelCollection == null)
            return true;

        int stride = vaoHandle.getVAOData().getVertStride();

        if (offsetIndices.length != offsets.length)
            throwException("offsetIndices and offsets must have same length");

        for (int index : offsetIndices) {
            if (index >= stride)
                throwException("offsetIndex " + index + " exceeds vertStride " + stride);
        }

        ObjectIterator<Int2ObjectMap.Entry<ObjectArrayList<DynamicModelHandle>>> iterator = otherDynamicPacketInstance
                .materialID2ModelCollection
                .int2ObjectEntrySet()
                .fastIterator();

        while (iterator.hasNext()) {

            Int2ObjectMap.Entry<ObjectArrayList<DynamicModelHandle>> entry = iterator.next();
            int materialID = entry.getIntKey();
            ObjectArrayList<DynamicModelHandle> sourceModels = entry.getValue();

            if (sourceModels == null)
                continue;

            Object[] sources = sourceModels.elements();
            int sourceCount = sourceModels.size();

            for (int i = 0; i < sourceCount; i++) {

                DynamicModelHandle sourceDynamicModelHandle = (DynamicModelHandle) sources[i];

                if (sourceDynamicModelHandle == null || sourceDynamicModelHandle.isEmpty())
                    continue;

                if (!addVertices(materialID, sourceDynamicModelHandle.getVertices(), offsetIndices, offsets))
                    return false;
            }
        }

        return true;
    }

    public void clearModels() {

        textureTileSetStruct.clear();

        for (ObjectArrayList<DynamicModelHandle> modelList : materialID2ModelCollection.values()) {
            Object[] elements = modelList.elements();
            int count = modelList.size();

            for (int i = 0; i < count; i++)
                ((DynamicModelHandle) elements[i]).clear();
        }
    }

    public void clear() {

        clearModels();
        unlock();
    }

    // Accessible \\

    public TextureTileSetStruct getTiles() {
        return textureTileSetStruct;
    }

    public DynamicPacketState getState() {
        return state.get();
    }

    public boolean hasModels() {

        for (ObjectArrayList<DynamicModelHandle> models : materialID2ModelCollection.values()) {
            Object[] elements = models.elements();
            int count = models.size();

            for (int i = 0; i < count; i++)
                if (!((DynamicModelHandle) elements[i]).isEmpty())
                    return true;
        }

        return false;
    }

    public Int2ObjectOpenHashMap<ObjectArrayList<DynamicModelHandle>> getMaterialID2ModelCollection() {
        return materialID2ModelCollection;
    }
}