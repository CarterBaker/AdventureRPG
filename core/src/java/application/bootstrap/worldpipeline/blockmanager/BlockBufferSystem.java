package application.bootstrap.worldpipeline.blockmanager;

import application.bootstrap.shaderpipeline.ubo.UBOHandle;
import application.bootstrap.shaderpipeline.ubomanager.UBOManager;
import application.bootstrap.worldpipeline.WorldSetting;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.mathematics.extras.Direction3Vector;
import engine.util.mathematics.vectors.Vector2;

public class BlockBufferSystem extends SystemPackage {

    /*
     * Seeds GPU-side UBOs with data that cannot be expressed statically in ARPG.
     * Atlas layer indices and UV scale are declared via companion ubo.json files
     * inside the texture directory and are handled by TextureManager directly.
     * This system is responsible only for procedurally computed orientation data.
     */

    // Internal
    private UBOManager uboManager;

    // Internal \\

    @Override
    protected void get() {
        this.uboManager = get(UBOManager.class);
    }

    @Override
    protected void awake() {
        pushBlockOrientationMap();
    }

    // Block Orientation Map \\

    private void pushBlockOrientationMap() {

        UBOHandle uboHandle = uboManager.getUBOHandleFromUBOName(EngineSetting.BLOCK_ORIENTATION_MAP_DATA_UBO);

        Vector2[] faceOrientations = new Vector2[WorldSetting.ENCODED_ORIENTATION_COUNT];

        for (Direction3Vector face : Direction3Vector.VALUES) {

            int axisMode;

            if (face == Direction3Vector.UP || face == Direction3Vector.DOWN)
                axisMode = WorldSetting.BLOCK_FACE_AXIS_MODE_HORIZONTAL;
            else if (face == Direction3Vector.EAST || face == Direction3Vector.WEST)
                axisMode = WorldSetting.BLOCK_FACE_AXIS_MODE_EAST_WEST;
            else
                axisMode = WorldSetting.BLOCK_FACE_AXIS_MODE_NORTH_SOUTH;

            for (int spin = 0; spin < WorldSetting.ENCODED_FACE_SPIN_COUNT; spin++) {
                int index = face.ordinal() * WorldSetting.ENCODED_FACE_SPIN_COUNT + spin;

                faceOrientations[index] = new Vector2(axisMode, spin);
            }
        }

        uboHandle.updateUniform(EngineSetting.UNIFORM_FACE_ORIENTATIONS, faceOrientations);
        uboManager.push(uboHandle);
    }
}