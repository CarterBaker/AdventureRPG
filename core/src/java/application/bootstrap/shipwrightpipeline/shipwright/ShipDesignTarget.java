package application.bootstrap.shipwrightpipeline.shipwright;

import application.bootstrap.vehiclepipeline.vehicle.VehiclePartRole;
import engine.root.EngineSetting;

public enum ShipDesignTarget {

    /*
     * The cloth a design is laid on at the drafting table: every sail of the
     * ship, or the flag over its tallest mast. Each keeps one design in the
     * blueprint, under its own key, and paints the cloth parts of its role.
     */

    SAILS(EngineSetting.SHIPWRIGHT_TEXT_ON_SAILS, EngineSetting.SHIP_DESIGN_KEY_SAILS, VehiclePartRole.SAIL),
    FLAG(EngineSetting.SHIPWRIGHT_TEXT_ON_FLAG, EngineSetting.SHIP_DESIGN_KEY_FLAG, VehiclePartRole.FLAG);

    // Values
    public static final ShipDesignTarget[] VALUES = values();

    // Identity
    private final String title;
    private final String key;

    // Cloth — the role of the parts it paints
    private final VehiclePartRole role;

    // Constructor \\

    ShipDesignTarget(String title, String key, VehiclePartRole role) {

        // Identity
        this.title = title;
        this.key = key;

        // Cloth
        this.role = role;
    }

    // Lookup \\

    // The target a part of a role is painted by, null for a role no design paints
    public static ShipDesignTarget ofRole(VehiclePartRole role) {

        for (int i = 0; i < VALUES.length; i++)
            if (VALUES[i].role == role)
                return VALUES[i];

        return null;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public String getKey() {
        return key;
    }

    public VehiclePartRole getRole() {
        return role;
    }
}
