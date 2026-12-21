package application.bootstrap.imagepipeline.util;

import application.bootstrap.imagepipeline.imagemap.MapGenerateScratchStruct;

public interface MapGenerator {

    /*
     * Works one map out of an image prepared in the scratch, by the map's own
     * settings, writing RGBA8888 pixels rows top first into the output.
     */

    void generate(MapGenerateScratchStruct mapGenerateScratchStruct, float[] settings, int[] out);
}
