package application.bootstrap.menupipeline.element;

import application.bootstrap.menupipeline.MenuSetting;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class PageTurnStruct extends StructPackage {

    /*
     * One side of a leaf of a book being turned, and where whatever is laid out on that side lies while it is in the
     * air. Seen from above the leaf is an arc of a circle that starts at the spine: it bends by the same amount all
     * along, its loose edge ahead of the rest whichever way it goes. What is laid out is placed as if the page lay
     * flat, at the right of the spine on the front and at the left on the back; place() says where a point of it is
     * now and how much narrower and larger, and that it is out of sight where its side faces away or the edge has
     * folded over it. BookSpreadShader bends the paper the same way.
     */

    // Identity
    private final boolean front;

    // Leaf
    private boolean turning;
    private float spineX;
    private float pageWidth;
    private float centerY;
    private float startAngle;
    private float bend;
    private float edge;

    // Place
    private float placedX;
    private float narrowing;
    private float enlarging;

    // Constructor \\

    public PageTurnStruct(boolean front) {

        // Identity
        this.front = front;
    }

    // Turn \\

    public void lay(float spineX, float pageWidth, float centerY) {

        this.spineX = spineX;
        this.pageWidth = pageWidth;
        this.centerY = centerY;
    }

    public void turn(float share, boolean forward) {

        float lifted = (float) Math.sin(share * Math.PI) * MenuSetting.BOOK_LEAF_BEND;

        this.turning = true;
        this.bend = (forward ? -1f : 1f) * Math.max(lifted, MenuSetting.BOOK_LEAF_BEND_LEAST);
        this.startAngle = (float) Math.PI * (forward ? share : 1f - share) + bend * EngineSetting.HALF;
        this.edge = resolveAcross(1f);
    }

    public void settle() {
        this.turning = false;
    }

    // Place \\

    public void place(float x) {

        float along = (front ? x - spineX : spineX - x) / pageWidth;
        float angle = startAngle - bend * along;
        float across = resolveAcross(along);
        float facing = (float) Math.cos(angle);
        boolean folded = front ? edge < across && resolveFacing(1f) < 0f : edge > across && resolveFacing(1f) > 0f;

        this.placedX = spineX + across * pageWidth;
        this.narrowing = folded ? 0f : Math.max(0f, front ? facing : -facing);
        this.enlarging = 1f + MenuSetting.BOOK_LEAF_LIFT
                * (float) (Math.cos(angle) - Math.cos(startAngle)) / bend;
    }

    public float raise(float y) {
        return centerY + (y - centerY) * enlarging;
    }

    private float resolveAcross(float along) {
        return (float) (Math.sin(startAngle) - Math.sin(startAngle - bend * along))
                / bend;
    }

    private float resolveFacing(float along) {
        return (float) Math.cos(startAngle - bend * along);
    }

    // Accessible \\

    public boolean isTurning() {
        return turning;
    }

    public float getStartAngle() {
        return startAngle;
    }

    public float getBend() {
        return bend;
    }

    public float getPlacedX() {
        return placedX;
    }

    public float getNarrowing() {
        return narrowing;
    }

    public float getEnlarging() {
        return enlarging;
    }

    public float resolveCovered(boolean right) {

        float crest = (startAngle - (float) Math.PI * EngineSetting.HALF) / bend;
        float furthest = crest > 0f && crest < 1f ? resolveAcross(crest) : 0f;

        return right
                ? Math.max(0f, Math.max(edge, furthest)) * pageWidth
                : Math.max(0f, -Math.min(edge, furthest)) * pageWidth;
    }
}
