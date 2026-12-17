package application.bootstrap.renderpipeline.render;

import engine.root.StructPackage;

public class MaskStruct extends StructPackage {

    /*
     * Scissor rectangle used by the menu mask stack. Pooled in MenuManager —
     * mutated in place via set() rather than allocated per frame.
     */

    // Internal
    private int x;
    private int y;
    private int w;
    private int h;

    // Constructor \\

    public MaskStruct() {
    }

    // Mutation \\

    public void set(int x, int y, int w, int h) {

        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    public void set(MaskStruct otherMaskStruct) {
        set(otherMaskStruct.x, otherMaskStruct.y, otherMaskStruct.w, otherMaskStruct.h);
    }

    // Comparison \\

    public boolean matches(MaskStruct otherMaskStruct) {
        return otherMaskStruct != null && x == otherMaskStruct.x && y == otherMaskStruct.y && w == otherMaskStruct.w
                && h == otherMaskStruct.h;
    }

    // Accessible \\

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getW() {
        return w;
    }

    public int getH() {
        return h;
    }
}