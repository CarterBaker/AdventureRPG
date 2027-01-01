package application.bootstrap.craftingpipeline.buildmaterial;

import engine.root.StructPackage;

public class BuildSurfaceStruct extends StructPackage {

    /*
     * One texture a ship's parts are drawn with, as the thing it stands for: the material it is built of, what a cubic
     * metre of ship clad in it weighs in tonnes, and the colour the drafting table draws it in.
     */

    // Identity
    private final String textureName;
    private final BuildMaterialHandle buildMaterialHandle;

    // Weight
    private final float density;

    // Drafting
    private final int color;

    // Constructor \\

    public BuildSurfaceStruct(String textureName, BuildMaterialHandle buildMaterialHandle, float density, int color) {

        // Identity
        this.textureName = textureName;
        this.buildMaterialHandle = buildMaterialHandle;

        // Weight
        this.density = density;

        // Drafting
        this.color = color;
    }

    // Accessible \\

    public String getTextureName() {
        return textureName;
    }

    public BuildMaterialHandle getMaterial() {
        return buildMaterialHandle;
    }

    public float getDensity() {
        return density;
    }

    public int getColor() {
        return color;
    }
}
