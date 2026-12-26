package application.bootstrap.geometrypipeline.model;

import application.bootstrap.geometrypipeline.mesh.MeshData;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import engine.root.InstancePackage;

public class ModelInstance extends InstancePackage {

    /*
     * Runtime model handed to external systems by ModelManager. Stores render
     * integers via MeshData and a MaterialInstance with independent uniform and
     * UBO state. A limit on the indices drawn leaves the rest of a mesh out until
     * the model is given another mesh. Carries no ownership over GPU resources.
     */

    // Internal
    private MeshData meshData;
    private MaterialInstance materialInstance;
    private int drawnIndexLimit;

    // Constructor \\

    public void constructor(MeshData meshData, MaterialInstance materialInstance) {

        // Internal
        this.meshData = meshData;
        this.materialInstance = materialInstance;
        this.drawnIndexLimit = Integer.MAX_VALUE;
    }

    public void updateMeshData(MeshData meshData) {

        this.meshData = meshData;
        this.drawnIndexLimit = Integer.MAX_VALUE;
    }

    public void setDrawnIndexLimit(int drawnIndexLimit) {
        this.drawnIndexLimit = drawnIndexLimit;
    }

    // Accessible \\

    public MeshData getMeshData() {
        return meshData;
    }

    public MaterialInstance getMaterial() {
        return materialInstance;
    }

    public int getVertStride() {
        return meshData.getVertStride();
    }

    public int getIndexCount() {
        return Math.min(meshData.getIndexCount(), drawnIndexLimit);
    }

    public int getIndexType() {
        return meshData.getIndexType();
    }
}