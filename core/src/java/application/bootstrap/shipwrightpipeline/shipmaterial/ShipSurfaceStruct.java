package application.bootstrap.shipwrightpipeline.shipmaterial;

import engine.root.StructPackage;

public class ShipSurfaceStruct extends StructPackage {

    /*
     * One texture a ship's parts are drawn with, as the thing it stands for: the material it is built of, what a cubic
     * metre of ship clad in it weighs in tonnes, and the colour the drafting table draws it in.
     */

    // Identity
    private final String textureName;
    private final ShipMaterialHandle shipMaterialHandle;

    // Weight
    private final float density;

    // Drafting
    private final int color;

    // Constructor \\

    public ShipSurfaceStruct(String textureName, ShipMaterialHandle shipMaterialHandle, float density, int color) {

        // Identity
        this.textureName = textureName;
        this.shipMaterialHandle = shipMaterialHandle;

        // Weight
        this.density = density;

        // Drafting
        this.color = color;
    }

    // Accessible \\

    public String getTextureName() {
        return textureName;
    }

    public ShipMaterialHandle getMaterial() {
        return shipMaterialHandle;
    }

    public float getDensity() {
        return density;
    }

    public int getColor() {
        return color;
    }
}
