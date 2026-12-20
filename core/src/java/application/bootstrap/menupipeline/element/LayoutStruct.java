package application.bootstrap.menupipeline.element;

import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector2;

public class LayoutStruct extends StructPackage {

    /*
     * Immutable layout descriptor for one UI element. Carries anchor, pivot, position, size, optional min/max
     * constraints, and an optional aspect ratio. Used in full and override forms — null fields in an override mean
     * "keep base value", as does an aspect of zero. Owns size resolution so every layout path clamps and aspect-fits an
     * element identically: with an aspect set, the element is the largest box of that ratio inside its resolved size.
     */

    // Internal
    private final Vector2 anchor;
    private final Vector2 pivot;
    private final DimensionVector2Struct positionDimensionVector2Struct;
    private final DimensionVector2Struct sizeDimensionVector2Struct;
    private final DimensionVector2Struct minSizeDimensionVector2Struct;
    private final DimensionVector2Struct maxSizeDimensionVector2Struct;
    private final float aspect;

    // Constructor \\

    public LayoutStruct(
            Vector2 anchor,
            Vector2 pivot,
            DimensionVector2Struct positionDimensionVector2Struct,
            DimensionVector2Struct sizeDimensionVector2Struct,
            DimensionVector2Struct minSizeDimensionVector2Struct,
            DimensionVector2Struct maxSizeDimensionVector2Struct,
            float aspect) {

        this.anchor = anchor;
        this.pivot = pivot;
        this.positionDimensionVector2Struct = positionDimensionVector2Struct;
        this.sizeDimensionVector2Struct = sizeDimensionVector2Struct;
        this.minSizeDimensionVector2Struct = minSizeDimensionVector2Struct;
        this.maxSizeDimensionVector2Struct = maxSizeDimensionVector2Struct;
        this.aspect = aspect;
    }

    // Merge \\

    public static LayoutStruct merge(LayoutStruct baseLayoutStruct, LayoutStruct overrideLayoutStruct) {
        return new LayoutStruct(
                overrideLayoutStruct.anchor != null ? overrideLayoutStruct.anchor : baseLayoutStruct.anchor,
                overrideLayoutStruct.pivot != null ? overrideLayoutStruct.pivot : baseLayoutStruct.pivot,
                overrideLayoutStruct.positionDimensionVector2Struct != null
                ? overrideLayoutStruct.positionDimensionVector2Struct : baseLayoutStruct.positionDimensionVector2Struct,
                overrideLayoutStruct.sizeDimensionVector2Struct != null
                ? overrideLayoutStruct.sizeDimensionVector2Struct : baseLayoutStruct.sizeDimensionVector2Struct,
                overrideLayoutStruct.minSizeDimensionVector2Struct != null
                ? overrideLayoutStruct.minSizeDimensionVector2Struct : baseLayoutStruct.minSizeDimensionVector2Struct,
                overrideLayoutStruct.maxSizeDimensionVector2Struct != null
                ? overrideLayoutStruct.maxSizeDimensionVector2Struct : baseLayoutStruct.maxSizeDimensionVector2Struct,
                overrideLayoutStruct.hasAspect() ? overrideLayoutStruct.aspect : baseLayoutStruct.aspect);
    }

    public LayoutStruct withHeight(DimensionValueStruct heightDimensionValueStruct) {
        return new LayoutStruct(
                anchor,
                pivot,
                positionDimensionVector2Struct,
                new DimensionVector2Struct(sizeDimensionVector2Struct.getX(), heightDimensionValueStruct),
                minSizeDimensionVector2Struct,
                maxSizeDimensionVector2Struct,
                aspect);
    }

    // Size \\

    public float resolveWidth(float parentW, float parentH) {

        float w = clampWidth(parentW);

        if (!hasAspect())
            return w;

        return Math.min(w, clampHeight(parentH) * aspect);
    }

    public float resolveHeight(float parentW, float parentH) {

        float h = clampHeight(parentH);

        if (!hasAspect())
            return h;

        return Math.min(h, clampWidth(parentW) / aspect);
    }

    private float clampWidth(float parentW) {

        float w = sizeDimensionVector2Struct.getX().resolve(parentW);

        if (hasMinSize())
            w = Math.max(w, minSizeDimensionVector2Struct.getX().resolve(parentW));

        if (hasMaxSize())
            w = Math.min(w, maxSizeDimensionVector2Struct.getX().resolve(parentW));

        return w;
    }

    private float clampHeight(float parentH) {

        float h = sizeDimensionVector2Struct.getY().resolve(parentH);

        if (hasMinSize())
            h = Math.max(h, minSizeDimensionVector2Struct.getY().resolve(parentH));

        if (hasMaxSize())
            h = Math.min(h, maxSizeDimensionVector2Struct.getY().resolve(parentH));

        return h;
    }

    // Accessible \\

    public Vector2 getAnchor() {
        return anchor;
    }

    public Vector2 getPivot() {
        return pivot;
    }

    public DimensionVector2Struct getPosition() {
        return positionDimensionVector2Struct;
    }

    public DimensionVector2Struct getSize() {
        return sizeDimensionVector2Struct;
    }

    public boolean hasMinSize() {
        return minSizeDimensionVector2Struct != null;
    }

    public boolean hasMaxSize() {
        return maxSizeDimensionVector2Struct != null;
    }

    public boolean hasAspect() {
        return aspect > 0f;
    }
}
