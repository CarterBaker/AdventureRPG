package application.bootstrap.universepipeline.planet;

import engine.root.StructPackage;
import engine.util.mathematics.vectors.Vector3;

public class PlanetRingStruct extends StructPackage {

    /*
     * One flat ring of dust and ice round a planet, lying in the plane of its
     * equator: where it starts and ends, in the planet's radii from its
     * centre, the color of its ice and how much of what stands behind it it
     * hides.
     */

    // Internal
    private final float innerRadius;
    private final float outerRadius;
    private final Vector3 color;
    private final float opacity;

    // Constructor \\

    public PlanetRingStruct(float innerRadius, float outerRadius, Vector3 color, float opacity) {

        // Internal
        this.innerRadius = innerRadius;
        this.outerRadius = outerRadius;
        this.color = color;
        this.opacity = opacity;
    }

    // Accessible \\

    public float getInnerRadius() {
        return innerRadius;
    }

    public float getOuterRadius() {
        return outerRadius;
    }

    public Vector3 getColor() {
        return color;
    }

    public float getOpacity() {
        return opacity;
    }
}
