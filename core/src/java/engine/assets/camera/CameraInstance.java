package engine.assets.camera;

import engine.root.InstancePackage;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector3;

public class CameraInstance extends InstancePackage {

    /*
     * Runtime camera, perspective or orthographic. Wraps CameraData and delegates all mutation
     * and reads through it. No UBO ownership, no dirty tracking —
     * CameraBufferSystem
     * reads from whichever camera is active on the window and pushes to the
     * shared CameraData UBO immediately before each draw pass.
     */

    // Data
    private CameraData cameraData;

    // Constructor \\

    public void constructor(CameraData cameraData) {
        this.cameraData = cameraData;
    }

    // Mutation \\

    public void setRotation(Vector2 input) {
        cameraData.setRotation(input);
    }

    public void setPosition(Vector3 input) {
        cameraData.setPosition(input);
    }

    public void setDirection(Vector3 input) {
        cameraData.setDirection(input);
    }

    public void updateViewport(float width, float height) {
        cameraData.updateViewport(width, height);
    }

    public void setFOV(float fov) {
        cameraData.setFOV(fov);
    }

    public void setNearPlane(float nearPlane) {
        cameraData.setNearPlane(nearPlane);
    }

    public void setOrthographic(float halfHeight, float depth) {
        cameraData.setOrthographic(halfHeight, depth);
    }

    public void setPerspective() {
        cameraData.setPerspective();
    }

    public void setShake(float yawDegrees, float pitchDegrees, float rollDegrees) {
        cameraData.setShake(yawDegrees, pitchDegrees, rollDegrees);
    }

    // Accessible \\

    public Matrix4 getProjection() {
        return cameraData.getProjection();
    }

    public Matrix4 getView() {
        return cameraData.getView();
    }

    public Matrix4 getViewProjection() {
        return cameraData.getViewProjection();
    }

    public Matrix4 getInverseProjection() {
        return cameraData.getInverseProjection();
    }

    public Matrix4 getInverseView() {
        return cameraData.getInverseView();
    }

    public Vector3 getPosition() {
        return cameraData.getPosition();
    }

    public Vector3 getDirection() {
        return cameraData.getDirection();
    }

    public Vector3 getUp() {
        return cameraData.getUp();
    }

    public Vector2 getViewport() {
        return cameraData.getViewport();
    }

    public float getFOV() {
        return cameraData.getFOV();
    }

    public float getNearPlane() {
        return cameraData.getNearPlane();
    }

    public float getFarPlane() {
        return cameraData.getFarPlane();
    }

    public float getShakeYawDegrees() {
        return cameraData.getShakeYawDegrees();
    }

    public float getShakePitchDegrees() {
        return cameraData.getShakePitchDegrees();
    }

    public float getShakeRollDegrees() {
        return cameraData.getShakeRollDegrees();
    }

    public void getPickRay(float ndcX, float ndcY, Vector3 outOrigin, Vector3 outDirection) {
        cameraData.getPickRay(ndcX, ndcY, outOrigin, outDirection);
    }

    public void getEye(float x, float y, float z, Vector3 out) {
        cameraData.getEye(x, y, z, out);
    }
}