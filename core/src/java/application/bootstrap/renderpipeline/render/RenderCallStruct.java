package application.bootstrap.renderpipeline.render;

import java.util.function.Consumer;

import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.ubo.UBOInstance;
import application.bootstrap.shaderpipeline.uniforms.UniformStruct;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class RenderCallStruct extends StructPackage {

    /*
     * One render submission, drawn from a fixed pool by cursor and rewound each
     * frame. The mask is copied in on init, since submitters reuse pooled masks
     * while calls draw later. The material's uniforms and instance UBOs are
     * snapshotted into grow-only arrays read up to their counts, so a call
     * allocates nothing once its arrays have reached the largest material.
     */

    // Internal
    private ModelInstance modelInstance;
    private MaterialInstance materialInstance;
    private final MaskStruct maskStruct;
    private boolean masked;

    // Snapshot
    private UniformStruct<?>[] cachedUniforms;
    private int cachedUniformCount;
    private UBOInstance[] cachedInstanceUBOs;
    private int cachedInstanceUBOCount;
    private final Consumer<UBOInstance> instanceUBOCollector;

    // Constructor \\

    public RenderCallStruct() {

        // Internal
        this.maskStruct = new MaskStruct();

        // Snapshot
        this.cachedUniforms = new UniformStruct<?>[0];
        this.cachedInstanceUBOs = new UBOInstance[0];
        this.instanceUBOCollector = this::collectInstanceUBO;
    }

    // Init \\

    public void init(ModelInstance modelInstance, MaskStruct maskStruct) {

        this.modelInstance = modelInstance;
        this.materialInstance = modelInstance.getMaterial();
        this.masked = maskStruct != null;

        if (masked)
            this.maskStruct.set(maskStruct);

        snapshotUniforms();
        snapshotInstanceUBOs();
    }

    private void snapshotUniforms() {

        ObjectArrayList<String> keys = materialInstance.getUniformKeys();
        int keyCount = keys == null ? 0 : keys.size();

        if (cachedUniforms.length < keyCount)
            cachedUniforms = new UniformStruct<?>[keyCount];

        Object2ObjectOpenHashMap<String, UniformStruct<?>> uniforms = materialInstance.getUniforms();

        for (int i = 0; i < keyCount; i++)
            cachedUniforms[i] = uniforms.get(keys.get(i));

        cachedUniformCount = keyCount;
    }

    private void snapshotInstanceUBOs() {

        Int2ObjectOpenHashMap<UBOInstance> instanceUBOs = materialInstance.getInstanceUBOs();
        int uboCount = instanceUBOs == null ? 0 : instanceUBOs.size();

        if (cachedInstanceUBOs.length < uboCount)
            cachedInstanceUBOs = new UBOInstance[uboCount];

        cachedInstanceUBOCount = 0;

        if (uboCount > 0)
            instanceUBOs.values().forEach(instanceUBOCollector);
    }

    private void collectInstanceUBO(UBOInstance uboInstance) {
        cachedInstanceUBOs[cachedInstanceUBOCount++] = uboInstance;
    }

    // Accessible \\

    public ModelInstance getModelInstance() {
        return modelInstance;
    }

    public MaterialInstance getMaterialInstance() {
        return materialInstance;
    }

    public UniformStruct<?>[] getCachedUniforms() {
        return cachedUniforms;
    }

    public int getCachedUniformCount() {
        return cachedUniformCount;
    }

    public UBOInstance[] getCachedInstanceUBOs() {
        return cachedInstanceUBOs;
    }

    public int getCachedInstanceUBOCount() {
        return cachedInstanceUBOCount;
    }

    public MaskStruct getMask() {
        return masked ? maskStruct : null;
    }
}
