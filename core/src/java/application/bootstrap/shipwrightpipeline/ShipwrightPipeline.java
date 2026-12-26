package application.bootstrap.shipwrightpipeline;

import application.bootstrap.shipwrightpipeline.shipdesignmanager.ShipDesignManager;
import application.bootstrap.shipwrightpipeline.shipmaterialmanager.ShipMaterialManager;
import application.bootstrap.shipwrightpipeline.shipstylemanager.ShipStyleManager;
import application.bootstrap.shipwrightpipeline.shipwrightmanager.ShipwrightManager;
import application.bootstrap.shipwrightpipeline.shipyardmanager.ShipyardManager;
import engine.root.PipelinePackage;

public class ShipwrightPipeline extends PipelinePackage {

    /*
     * Registers the shipwright pipeline. ShipMaterialManager owns what ships are built of, ShipStyleManager the styles
     * a ship is dressed in and ShipDesignManager the designs it flies on its flag and sets on its sails, created first
     * so all of them are loaded before any ship is compiled; ShipwrightManager owns the drafting table the editor and
     * the game share, and every ship drawn at it, and ShipyardManager the yards where those ships are built. The
     * pipeline is created after the vehicle pipeline, so every ship is registered as a vehicle once the vehicles are
     * loaded.
     */

    // Internal \\

    @Override
    protected void create() {

        create(ShipMaterialManager.class);
        create(ShipStyleManager.class);
        create(ShipDesignManager.class);
        create(ShipwrightManager.class);
        create(ShipyardManager.class);
    }
}
