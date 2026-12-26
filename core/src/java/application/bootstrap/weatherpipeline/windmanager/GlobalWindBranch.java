package application.bootstrap.weatherpipeline.windmanager;

import application.bootstrap.weatherpipeline.WeatherSetting;
import application.bootstrap.weatherpipeline.wind.WindHandle;
import application.bootstrap.weatherpipeline.wind.WindInstance;
import engine.root.BranchPackage;
import engine.util.mathematics.vectors.Vector3;

class GlobalWindBranch extends BranchPackage {

    /*
     * Keeps the wind shared by whatever is not tied to a grid of its own, the
     * hair and cloth of the living and the gas in the air: it blows the way
     * the wind does over the first grid, at one even speed.
     */

    // Internal
    private WindHandle windHandle;

    // Assignment \\

    void assignData(WindHandle windHandle) {

        this.windHandle = windHandle;

        windHandle.setGlobalWindSpeed(WeatherSetting.WIND_GLOBAL_SPEED);
    }

    // Global Wind \\

    void follow(WindInstance windInstance) {

        Vector3 direction = windInstance.getLocalWindDirection();

        windHandle.setGlobalWindDirection(direction.x, direction.y, direction.z);
    }
}
