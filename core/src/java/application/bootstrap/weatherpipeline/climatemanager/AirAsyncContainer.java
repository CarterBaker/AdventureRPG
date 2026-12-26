package application.bootstrap.weatherpipeline.climatemanager;

import application.bootstrap.weatherpipeline.climate.AirStruct;
import application.bootstrap.weatherpipeline.climate.StormFieldStruct;
import engine.root.AsyncContainerPackage;

public class AirAsyncContainer extends AsyncContainerPackage {

    /*
     * Thread-local scratch for reading the air of a single place on any day:
     * the storm field last laid out, which serves every place asked for at
     * the same moment, and the air read from it.
     */

    // Air
    StormFieldStruct stormFieldStruct;
    AirStruct airStruct;

    // Internal \\

    @Override
    protected void create() {

        // Air
        this.stormFieldStruct = new StormFieldStruct();
        this.airStruct = new AirStruct();
    }
}
