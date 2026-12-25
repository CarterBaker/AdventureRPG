package application.bootstrap.universepipeline.util;

import application.bootstrap.universepipeline.planet.PlanetRingStruct;
import engine.root.EngineUtility;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector4;

public class PlanetUniformUtility extends EngineUtility {

    /*
     * Packs a planet's moons and rings into the vectors a shader reads them
     * by, the same way for the sky over the planet and for the planet seen
     * from space: a color with one value beside it, and each ring as where it
     * starts and ends and how much it hides.
     */

    // Pack \\

    public static Vector4[] createVectors(int count) {

        Vector4[] vectors = new Vector4[count];

        for (int i = 0; i < count; i++)
            vectors[i] = new Vector4();

        return vectors;
    }

    public static void packVector(Vector3 source, float value, Vector4 out) {
        out.set(source.x, source.y, source.z, value);
    }

    public static void packRings(PlanetRingStruct[] planetRingStructs, Vector4[] outSpans, Vector4[] outColors) {
        for (int i = 0; i < planetRingStructs.length; i++) {

            PlanetRingStruct planetRingStruct = planetRingStructs[i];

            outSpans[i].set(
                    planetRingStruct.getInnerRadius(), planetRingStruct.getOuterRadius(),
                    planetRingStruct.getOpacity(), 0f);
            packVector(planetRingStruct.getColor(), 1f, outColors[i]);
        }
    }
}
