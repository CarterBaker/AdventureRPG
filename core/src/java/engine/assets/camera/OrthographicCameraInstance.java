package engine.assets.camera;

import engine.root.InstancePackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector2;

public class OrthographicCameraInstance extends InstancePackage {

    /*
     * Runtime orthographic camera. Wraps OrthographicCameraData and delegates
     * all mutation and access through it. Owned by CameraManager.
     */

    // Internal
    private OrthographicCameraData orthographicCameraData;

    // Constructor \\

    public void constructor(OrthographicCameraData orthographicCameraData) {
        this.orthographicCameraData = orthographicCameraData;
    }

    // Accessible \\

    public OrthographicCameraData getOrthographicCameraData() {
        return orthographicCameraData;
    }

    public void updateViewport(float width, float height) {
        orthographicCameraData.updateViewport(width, height);
    }

    public Matrix4 getProjection() {
        return orthographicCameraData.getProjection();
    }

    public Vector2 getScreenSize() {
        return orthographicCameraData.getScreenSize();
    }
}