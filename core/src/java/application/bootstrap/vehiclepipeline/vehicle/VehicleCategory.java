package application.bootstrap.vehiclepipeline.vehicle;

import application.bootstrap.vehiclepipeline.VehicleSetting;

public enum VehicleCategory {

    /*
     * What a vehicle turns out to be, worked out from what is fitted to it and never chosen: a ship unless something
     * lifts it, an airship once it hangs from an envelope, a spaceship once it stands on thrusters with neither a mast,
     * an envelope nor a capstan. A spaceship's hull is closed and rounded all over; the others keep open decks and
     * bulwarks. Vehicle types are listed grouped under these headers, in this order.
     */

    SHIP(VehicleSetting.VEHICLE_CATEGORY_TITLE_SHIP, VehicleSetting.VEHICLE_CATEGORY_NAME_SHIP, true),
    AIRSHIP(VehicleSetting.VEHICLE_CATEGORY_TITLE_AIRSHIP, VehicleSetting.VEHICLE_CATEGORY_NAME_AIRSHIP, true),
    SPACESHIP(VehicleSetting.VEHICLE_CATEGORY_TITLE_SPACESHIP, VehicleSetting.VEHICLE_CATEGORY_NAME_SPACESHIP, false);

    // Values
    public static final VehicleCategory[] VALUES = values();

    // Identity
    private final String title;
    private final String kindName;

    // Rules
    private final boolean openDecked;

    // Constructor \\

    VehicleCategory(String title, String kindName, boolean openDecked) {

        // Identity
        this.title = title;
        this.kindName = kindName;

        // Rules
        this.openDecked = openDecked;
    }

    // Accessible \\

    public String getTitle() {
        return title;
    }

    public String getKindName() {
        return kindName;
    }

    public boolean isOpenDecked() {
        return openDecked;
    }
}
