package application.bootstrap.shipwrightpipeline.shipyard;

import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import engine.root.StructPackage;

public class ShipyardStageStruct extends StructPackage {

    /*
     * One stage of building a vehicle: its title, the roles of the parts that go on in it, or the bones of the hull it
     * puts up, how wide each bone is, how far apart they stand in sub-voxels, and the texture they are built in, empty
     * for the hull's own.
     */

    // Identity
    private final String title;

    // Parts
    private final boolean[] roles;

    // Frame
    private final ShipyardFrame frame;
    private final int width;
    private final int spacing;
    private final String textureName;

    // Constructor \\

    public ShipyardStageStruct(
            String title,
            boolean[] roles,
            ShipyardFrame frame,
            int width,
            int spacing,
            String textureName) {

        // Identity
        this.title = title;

        // Parts
        this.roles = roles;

        // Frame
        this.frame = frame;
        this.width = width;
        this.spacing = spacing;
        this.textureName = textureName;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public boolean takes(VehiclePartRole role) {
        return roles[role.ordinal()];
    }

    public ShipyardFrame getFrame() {
        return frame;
    }

    public int getWidth() {
        return width;
    }

    public int getSpacing() {
        return spacing;
    }

    public String getTextureName() {
        return textureName;
    }
}
