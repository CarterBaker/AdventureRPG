package application.bootstrap.menupipeline.element;

import engine.root.StructPackage;

public class ElementPoseStruct extends StructPackage {

    /*
     * Mutable scratch pose written by ElementAnimationStruct.sample() and read by ElementInstance.applyPose().
     * MenuRenderSystem owns a single instance and reuses it for every animated element each frame.
     */

    // Pose
    private float offsetX;
    private float offsetY;
    private float scaleX;
    private float scaleY;
    private float rotation;
    private float alpha;

    // Set \\

    public void set(ElementKeyframeStruct elementKeyframeStruct) {

        this.offsetX = elementKeyframeStruct.getOffsetX();
        this.offsetY = elementKeyframeStruct.getOffsetY();
        this.scaleX = elementKeyframeStruct.getScaleX();
        this.scaleY = elementKeyframeStruct.getScaleY();
        this.rotation = elementKeyframeStruct.getRotation();
        this.alpha = elementKeyframeStruct.getAlpha();
    }

    public void blend(
            ElementKeyframeStruct fromElementKeyframeStruct,
            ElementKeyframeStruct toElementKeyframeStruct,
            float t) {

        this.offsetX = lerp(fromElementKeyframeStruct.getOffsetX(), toElementKeyframeStruct.getOffsetX(), t);
        this.offsetY = lerp(fromElementKeyframeStruct.getOffsetY(), toElementKeyframeStruct.getOffsetY(), t);
        this.scaleX = lerp(fromElementKeyframeStruct.getScaleX(), toElementKeyframeStruct.getScaleX(), t);
        this.scaleY = lerp(fromElementKeyframeStruct.getScaleY(), toElementKeyframeStruct.getScaleY(), t);
        this.rotation = lerp(fromElementKeyframeStruct.getRotation(), toElementKeyframeStruct.getRotation(), t);

        this.alpha =
                Math
                .max(0f,
                Math.min(1f, lerp(fromElementKeyframeStruct.getAlpha(), toElementKeyframeStruct.getAlpha(), t)));
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    // Accessible \\

    public float getOffsetX() {
        return offsetX;
    }

    public float getOffsetY() {
        return offsetY;
    }

    public float getScaleX() {
        return scaleX;
    }

    public float getScaleY() {
        return scaleY;
    }

    public float getRotation() {
        return rotation;
    }

    public float getAlpha() {
        return alpha;
    }
}
