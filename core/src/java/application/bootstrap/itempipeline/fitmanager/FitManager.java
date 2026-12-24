package application.bootstrap.itempipeline.fitmanager;

import application.bootstrap.itempipeline.fit.FitHandle;
import engine.root.ManagerPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

public class FitManager extends ManagerPackage {

    /*
     * Owns the named fits for the engine lifetime, a name declared twice
     * rejected. The first lookup of a name not yet held loads every fit file.
     */

    // Fits
    private Object2ObjectOpenHashMap<String, FitHandle> fitName2FitHandle;

    // Internal \\

    @Override
    protected void create() {

        // Fits
        this.fitName2FitHandle = new Object2ObjectOpenHashMap<>();
        create(FitLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    void addFitHandle(FitHandle fitHandle) {
        if (fitName2FitHandle.put(fitHandle.getFitName(), fitHandle) != null)
            throwException("Duplicate fit name: '" + fitHandle.getFitName()
                    + "' is declared more than once — every fit name must be unique");
    }

    // Accessible \\

    public FitHandle getFitHandleFromFitName(String fitName) {

        if (!fitName2FitHandle.containsKey(fitName))
            internalLoader.requestAll();

        FitHandle fitHandle = fitName2FitHandle.get(fitName);

        if (fitHandle == null)
            throwException("Fit not found: \"" + fitName + "\"");

        return fitHandle;
    }
}
