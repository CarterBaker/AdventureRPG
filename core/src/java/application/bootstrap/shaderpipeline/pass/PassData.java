package application.bootstrap.shaderpipeline.pass;

import application.bootstrap.geometrypipeline.mesh.MeshHandle;
import application.bootstrap.geometrypipeline.model.ModelInstance;
import application.bootstrap.shaderpipeline.material.MaterialInstance;
import engine.root.DataPackage;

public class PassData extends DataPackage {

    /*
     * Complete pass record. Identity and mesh are shared references — never
     * cloned. Material and ModelInstance are per-instance state — deep-copied
     * when a PassInstance is created. Owned by PassHandle (registered) or
     * PassInstance (cloned) for their respective lifetimes.
     */

    // Identity
    private final String passName;
    private final int passID;

    // Shared
    private final MeshHandle meshHandle;

    // Per Instance State
    private final MaterialInstance materialInstance;
    private final ModelInstance modelInstance;

    // Constructor \\

    public PassData(
            String passName,
            int passID,
            MeshHandle meshHandle,
            MaterialInstance materialInstance,
            ModelInstance modelInstance) {

        this.passName = passName;
        this.passID = passID;
        this.meshHandle = meshHandle;
        this.materialInstance = materialInstance;
        this.modelInstance = modelInstance;
    }

    // Utility \\

    public <T> void setUniform(String uniformName, T value) {
        materialInstance.setUniform(uniformName, value);
    }

    // Accessible \\

    public String getPassName() {
        return passName;
    }

    public int getPassID() {
        return passID;
    }

    public MeshHandle getMeshHandle() {
        return meshHandle;
    }

    public MaterialInstance getMaterial() {
        return materialInstance;
    }

    public ModelInstance getModelInstance() {
        return modelInstance;
    }
}