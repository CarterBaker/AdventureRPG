package application.bootstrap.vehiclepipeline.vehicle;

import application.bootstrap.vehiclepipeline.VehicleSetting;

public enum VehicleCategory {

    /*
     * The kind of thing a vehicle is, chosen at the drafting table. A ship floats and is driven by sails and screws; an
     * airship hangs from gas or stands on thrusters and flies, carrying neither a sail nor a rudder but bulwarks, and
     * anchors when it has a capstan; a spaceship flies on thrusters alone, with neither. An
     * airship and a spaceship both may leave the sky when they can bear their own weight and keep air aboard. Vehicle
     * types are listed grouped under these headers, in this order, and a vehicle's ARPG names its category by the
     * lower-case constant name.
     */

    SHIP(VehicleSetting.VEHICLE_CATEGORY_TITLE_SHIP, VehicleSetting.VEHICLE_CATEGORY_NAME_SHIP, true, true, false),
    AIRSHIP(VehicleSetting.VEHICLE_CATEGORY_TITLE_AIRSHIP, VehicleSetting.VEHICLE_CATEGORY_NAME_AIRSHIP, false, true,
            true),
    SPACESHIP(VehicleSetting.VEHICLE_CATEGORY_TITLE_SPACESHIP, VehicleSetting.VEHICLE_CATEGORY_NAME_SPACESHIP, false,
            false, true);

    // Values
    public static final VehicleCategory[] VALUES = values();

    // Identity
    private final String title;
    private final String kindName;

    // Rules
    private final boolean sailed;
    private final boolean openDecked;
    private final boolean flying;

    // Constructor \\

    VehicleCategory(String title, String kindName, boolean sailed, boolean openDecked, boolean flying) {

        // Identity
        this.title = title;
        this.kindName = kindName;

        // Rules
        this.sailed = sailed;
        this.openDecked = openDecked;
        this.flying = flying;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public String getKindName() {
        return kindName;
    }

    public boolean isSailed() {
        return sailed;
    }

    public boolean isOpenDecked() {
        return openDecked;
    }

    public boolean isFlying() {
        return flying;
    }
}
