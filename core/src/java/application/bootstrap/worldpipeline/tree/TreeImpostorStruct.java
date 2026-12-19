package application.bootstrap.worldpipeline.tree;

import engine.root.StructPackage;

public class TreeImpostorStruct extends StructPackage {

    /*
     * One species' baked impostor, as its file holds it: the checksum of the
     * species and bake it was made from, the shared tree's height and the
     * sphere about its trunk every frame was framed on, in blocks from the
     * centre of its root, and the albedo and normal atlases as BC7 chains from
     * the whole atlas down to one texel. Its frame is fixed once read, so any
     * thread may hold it; the atlases are written to file before the impostor
     * is handed over and are released once uploaded, as nothing reads them
     * after.
     */

    // Source
    private final long source;

    // Frame
    private final float height;
    private final float centerY;
    private final float radius;

    // Maps
    private byte[] albedo;
    private byte[] normal;

    // Constructor \\

    public TreeImpostorStruct(long source, float height, float centerY, float radius, byte[] albedo, byte[] normal) {

        // Source
        this.source = source;

        // Frame
        this.height = height;
        this.centerY = centerY;
        this.radius = radius;

        // Maps
        this.albedo = albedo;
        this.normal = normal;
    }

    // Release \\

    public void releaseMaps() {

        this.albedo = null;
        this.normal = null;
    }

    // Accessible \\

    public long getSource() {
        return source;
    }

    public float getHeight() {
        return height;
    }

    public float getCenterY() {
        return centerY;
    }

    public float getRadius() {
        return radius;
    }

    public byte[] getAlbedo() {
        return albedo;
    }

    public byte[] getNormal() {
        return normal;
    }
}
