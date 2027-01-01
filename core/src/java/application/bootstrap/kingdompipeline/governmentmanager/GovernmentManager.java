package application.bootstrap.kingdompipeline.governmentmanager;

import application.bootstrap.kingdompipeline.government.GovernmentHandle;
import application.bootstrap.worldpipeline.util.BiomeFieldUtility;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.WeightedTableUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class GovernmentManager extends ManagerPackage {

    /*
     * Owns the government palette for the engine lifetime: every form kingdoms are ruled in and every way land no
     * kingdom holds looks after itself. GovernmentLoader fills it at bootstrap. drawCrowned() and drawFree() draw one
     * of either kind from a seed by their weights, the same one for the same seed on every thread.
     */

    // Palette
    private Object2IntOpenHashMap<String> governmentName2GovernmentID;
    private ObjectArrayList<GovernmentHandle> governmentID2GovernmentHandle;

    // Draws
    private ObjectArrayList<GovernmentHandle> crownedGovernmentHandles;
    private float[] crownedCumulativeWeights;
    private ObjectArrayList<GovernmentHandle> freeGovernmentHandles;
    private float[] freeCumulativeWeights;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.governmentName2GovernmentID = RegistryUtility.createNameIndex();
        this.governmentID2GovernmentHandle = RegistryUtility.createPalette();
        create(GovernmentLoader.class);

        // Draws
        this.crownedGovernmentHandles = new ObjectArrayList<>();
        this.freeGovernmentHandles = new ObjectArrayList<>();
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        // Draws
        this.crownedCumulativeWeights = gather(false, crownedGovernmentHandles);
        this.freeCumulativeWeights = gather(true, freeGovernmentHandles);
    }

    private float[] gather(boolean free, ObjectArrayList<GovernmentHandle> governmentHandles) {

        FloatArrayList weights = new FloatArrayList();

        for (int i = EngineSetting.REGISTRY_RESERVED_ID + 1; i < governmentID2GovernmentHandle.size(); i++) {

            GovernmentHandle governmentHandle = governmentID2GovernmentHandle.get(i);

            if (governmentHandle.isFree() != free)
                continue;

            governmentHandles.add(governmentHandle);
            weights.add(governmentHandle.getWeight());
        }

        return WeightedTableUtility.buildCumulative(weights, EngineSetting.GOVERNMENT_PATH);
    }

    // Management \\

    void addGovernmentHandle(GovernmentHandle governmentHandle) {
        RegistryUtility.registerHandle(
                governmentName2GovernmentID, governmentID2GovernmentHandle, governmentHandle.getGovernmentName(),
                governmentHandle, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    // Draw \\

    public GovernmentHandle drawCrowned(long seed) {
        return crownedGovernmentHandles.get(WeightedTableUtility.pick(
                crownedCumulativeWeights, BiomeFieldUtility.hash01(seed)));
    }

    public GovernmentHandle drawFree(long seed) {
        return freeGovernmentHandles.get(WeightedTableUtility.pick(
                freeCumulativeWeights, BiomeFieldUtility.hash01(seed)));
    }
}
