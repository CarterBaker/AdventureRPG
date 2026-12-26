package application.bootstrap.questpipeline.landmarkmanager;

import application.bootstrap.questpipeline.landmark.LandmarkHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class LandmarkManager extends ManagerPackage {

    /*
     * Owns the landmark palette for the engine lifetime: the kinds of building people give directions by, each standing
     * for every construct its file names. Drives LandmarkLoader at bootstrap. Landmark IDs are assigned in registration
     * order. findLandmark() answers what a construct is called, and findAsked() which landmark a word asks for.
     */

    // Palette
    private Object2IntOpenHashMap<String> landmarkName2LandmarkID;
    private ObjectArrayList<LandmarkHandle> landmarkID2LandmarkHandle;

    // Constructs
    private Object2ObjectOpenHashMap<String, LandmarkHandle> constructName2LandmarkHandle;

    // Asked
    private Int2ObjectOpenHashMap<LandmarkHandle> wordHash2LandmarkHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.landmarkName2LandmarkID = RegistryUtility.createNameIndex();
        this.landmarkID2LandmarkHandle = RegistryUtility.createPalette();

        // Constructs
        this.constructName2LandmarkHandle = new Object2ObjectOpenHashMap<>();

        // Asked
        this.wordHash2LandmarkHandle = new Int2ObjectOpenHashMap<>();
        create(LandmarkLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerLandmarkName(String landmarkName) {
        return (short) RegistryUtility.registerID(
                landmarkName2LandmarkID, landmarkID2LandmarkHandle, landmarkName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addLandmarkHandle(LandmarkHandle landmarkHandle) {

        short landmarkID = landmarkHandle.getLandmarkID();

        if (landmarkID2LandmarkHandle.get(landmarkID) != null)
            throwException("Duplicate landmark name: '" + landmarkHandle.getLandmarkName()
                    + "' is declared more than once — every landmark name must be unique");

        landmarkID2LandmarkHandle.set(landmarkID, landmarkHandle);
    }

    void mapConstruct(String constructName, LandmarkHandle landmarkHandle) {

        LandmarkHandle claimedLandmarkHandle = constructName2LandmarkHandle.put(constructName, landmarkHandle);

        if (claimedLandmarkHandle != null)
            throwException("Construct \"" + constructName + "\" is both the landmark '"
                    + claimedLandmarkHandle.getLandmarkName() + "' and '" + landmarkHandle.getLandmarkName()
                    + "' — it may be only one.");
    }

    void mapAsked(int wordHash, LandmarkHandle landmarkHandle) {
        wordHash2LandmarkHandle.put(wordHash, landmarkHandle);
    }

    // Accessible \\

    public LandmarkHandle findLandmark(String constructName) {
        return constructName2LandmarkHandle.get(constructName);
    }

    public LandmarkHandle findAsked(int wordHash) {
        return wordHash2LandmarkHandle.get(wordHash);
    }
}
