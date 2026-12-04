package application.bootstrap.shipwrightpipeline;

import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignManager;
import application.bootstrap.shipwrightpipeline.shipstylemanager.ShipStyleManager;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightManager;
import engine.root.PipelinePackage;

public class ShipwrightPipeline extends PipelinePackage {

    /*
     * Registers the shipwright pipeline. ShipStyleManager owns the styles a
     * ship is dressed in and ShipDesignManager the designs it flies on its
     * flag and sets on its sails, created first so every style and design is
     * loaded before any ship is compiled; ShipwrightManager owns the
     * drafting table the editor and the game share, and every ship drawn at
     * it. The pipeline is created
     * after the vehicle pipeline, so every ship is registered as a vehicle
     * once the vehicles are loaded.
     */

    @Override
    protected void create() {
        create(ShipStyleManager.class);
        create(ShipDesignManager.class);
        create(ShipwrightManager.class);
    }
}
