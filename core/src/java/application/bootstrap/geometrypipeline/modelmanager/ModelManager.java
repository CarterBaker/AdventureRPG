package application.bootstrap.geometrypipeline.modelmanager;

import application.bootstrap.geometrypipeline.mesh.MeshData;
import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.mesh.MeshInstance;
import application.bootstrap.geometrypipeline.meshmanager.MeshManager;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.geometrypipeline.vao.VAOHandle;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import application.bootstrap.shaderpipeline.materialmanager.MaterialManager;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.shorts.ShortArrayList;

public class ModelManager extends ManagerPackage {

    /*
     * Creates and removes ModelInstances. All creation paths extract MeshData
     * from their source and funnel through a single internal build method.
     * GPU resource ownership is never tracked here — callers are responsible
     * for releasing any MeshInstances they created when the model is removed.
     */

    // Internal
    private MaterialManager materialManager;
    private MeshManager meshManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.materialManager = get(MaterialManager.class);
        this.meshManager = get(MeshManager.class);
    }

    // Creation \\

    public ModelInstance createModel(MeshData meshData, int materialID) {
        return buildModel(meshData, materialManager.cloneMaterial(materialID));
    }

    public ModelInstance createModel(MeshData meshData, MaterialInstance materialInstance) {
        return buildModel(meshData, materialInstance);
    }

    public ModelInstance createModel(MeshHandle meshHandle, int materialID) {
        return buildModel(meshHandle.getMeshData(), materialManager.cloneMaterial(materialID));
    }

    public ModelInstance createModel(MeshHandle meshHandle, MaterialInstance materialInstance) {
        return buildModel(meshHandle.getMeshData(), materialInstance);
    }

    public ModelInstance createModel(MeshInstance meshInstance, int materialID) {
        return buildModel(meshInstance.getMeshData(), materialManager.cloneMaterial(materialID));
    }

    public ModelInstance createModel(MeshInstance meshInstance, MaterialInstance materialInstance) {
        return buildModel(meshInstance.getMeshData(), materialInstance);
    }

    public ModelInstance createModel(ModelInstance modelInstance, int materialID) {
        return buildModel(modelInstance.getMeshData(), materialManager.cloneMaterial(materialID));
    }

    public ModelInstance createModel(ModelInstance modelInstance, MaterialInstance materialInstance) {
        return buildModel(modelInstance.getMeshData(), materialInstance);
    }

    public ModelInstance createModel(
            VAOHandle templateVAOHandle,
            FloatArrayList vertices,
            ShortArrayList indices,
            int materialID) {

        MeshInstance meshInstance = meshManager.createMesh(templateVAOHandle, vertices, indices);

        return buildModel(meshInstance.getMeshData(), materialManager.cloneMaterial(materialID));
    }

    public ModelInstance createModel(
            VAOHandle templateVAOHandle,
            FloatArrayList vertices,
            ShortArrayList indices,
            MaterialInstance materialInstance) {

        MeshInstance meshInstance = meshManager.createMesh(templateVAOHandle, vertices, indices);

        return buildModel(meshInstance.getMeshData(), materialInstance);
    }

    private ModelInstance buildModel(MeshData meshData, MaterialInstance materialInstance) {

        ModelInstance modelInstance = create(ModelInstance.class);

        modelInstance.constructor(meshData, materialInstance);

        return modelInstance;
    }

    // Removal \\

    public void removeMesh(MeshInstance meshInstance) {
        meshManager.removeMesh(meshInstance);
    }

    public void removeMesh(ModelInstance modelInstance) {
        meshManager.removeMesh(modelInstance.getMeshData());
    }
}