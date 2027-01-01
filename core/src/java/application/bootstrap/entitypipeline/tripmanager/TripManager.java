package application.bootstrap.entitypipeline.tripmanager;

import application.bootstrap.entitypipeline.trip.TripHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.mathematics.extras.WeightedTableUtility;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class TripManager extends ManagerPackage {

    /*
     * Owns the trip palette: every reason one who lives at home may be away from it for some days, each as likely as
     * its weight against the others. drawTrip() picks one by a roll. Every trip is resolved in awake(), before any
     * resident comes into the world. Trip IDs are assigned in registration order.
     */

    // Palette
    private Object2IntOpenHashMap<String> tripName2TripID;
    private ObjectArrayList<TripHandle> tripID2TripHandle;

    // Draw
    private float[] cumulativeWeights;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.tripName2TripID = RegistryUtility.createNameIndex();
        this.tripID2TripHandle = RegistryUtility.createPalette();

        create(TripLoader.class);
    }

    @Override
    protected void awake() {

        internalLoader.requestAll();

        FloatArrayList weights = new FloatArrayList();

        for (int i = 1; i < tripID2TripHandle.size(); i++)
            weights.add(tripID2TripHandle.get(i).getWeight());

        // Draw
        this.cumulativeWeights = WeightedTableUtility.buildCumulative(weights, EngineSetting.TRIP_PATH);
    }

    // Management \\

    short registerTripName(String tripName) {
        return (short) RegistryUtility.registerID(
                tripName2TripID, tripID2TripHandle, tripName, EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addTripHandle(TripHandle tripHandle) {

        short tripID = tripHandle.getTripID();

        if (tripID2TripHandle.get(tripID) != null)
            throwException("Duplicate trip name: '" + tripHandle.getTripName()
                    + "' was registered more than once");

        tripID2TripHandle.set(tripID, tripHandle);
    }

    // Accessible \\

    public TripHandle drawTrip(float roll) {
        return tripID2TripHandle.get(WeightedTableUtility.pick(cumulativeWeights, roll) + 1);
    }
}
