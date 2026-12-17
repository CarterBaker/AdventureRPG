package application.bootstrap.imagepipeline.imagebrush;

import application.bootstrap.brushpipeline.brush.BrushHandle;
import application.bootstrap.imagepipeline.util.ImageStroke;
import engine.root.StructPackage;

public class ImageBrushStruct extends StructPackage {

    /*
     * What a stroke paints with: the brush whose tip, falloff, density and
     * spacing it stamps, what the stroke does, the RGBA8888 color a painting
     * stroke lays down, its radius in pixels, so radius zero stamps single
     * pixels, the strength each stamp takes a pixel by at the tip's centre,
     * how far in degrees a swirl turns there, and whether the image's colors
     * can blend. On an image whose colors name things, as a biome map's do,
     * every stroke only ever writes a color already there or the brush's own,
     * dithering where it would fade. On a layer that holds alpha, as an
     * image editor's do, paint is laid over what is there by its strength and
     * erase wears the alpha away; elsewhere erase lays the brush's color, the
     * image's clear value, down like paint. Owned and kept current by the
     * tool that paints with it.
     */

    // Brush
    private BrushHandle brushHandle;
    private ImageStroke stroke;
    private int color;
    private int radius;
    private float strength;
    private float twist;
    private boolean blending;
    private boolean transparent;
    private float relief;
    private float reliefGreen;

    // Management \\

    public void set(
            BrushHandle brushHandle,
            ImageStroke stroke,
            int radius,
            float strength,
            float twist,
            boolean blending) {

        this.brushHandle = brushHandle;
        this.stroke = stroke;
        this.radius = radius;
        this.strength = strength;
        this.twist = twist;
        this.blending = blending;
    }

    public void setTransparent(boolean transparent) {
        this.transparent = transparent;
    }

    public void setColor(int color) {
        this.color = color;
    }

    public void setRelief(float relief, float reliefGreen) {

        this.relief = relief;
        this.reliefGreen = reliefGreen;
    }

    // Accessible \\

    public BrushHandle getBrush() {
        return brushHandle;
    }

    public ImageStroke getStroke() {
        return stroke;
    }

    public int getColor() {
        return color;
    }

    public int getRadius() {
        return radius;
    }

    public float getStrength() {
        return strength;
    }

    public float getTwist() {
        return twist;
    }

    public boolean isBlending() {
        return blending;
    }

    public float getRelief() {
        return relief;
    }

    public float getReliefGreen() {
        return reliefGreen;
    }

    public boolean isTransparent() {
        return transparent;
    }
}
