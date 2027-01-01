package application.bootstrap.worldpipeline.place;

import engine.root.StructPackage;

public class PlaceStruct extends StructPackage {

    /*
     * One named piece of the world, a place, a town, an ocean or a province: the number it is known by, which is the
     * same on every visit and in every save of its world, what it is called, and the ocean it is part of when it is
     * open sea. A province's number is the cell its heart stands in.
     */

    // Identity
    private final long placeID;
    private final String placeName;

    // Ocean
    private final PlaceStruct oceanPlaceStruct;

    // Constructor \\

    public PlaceStruct(long placeID, String placeName) {
        this(placeID, placeName, null);
    }

    public PlaceStruct(long placeID, String placeName, PlaceStruct oceanPlaceStruct) {

        // Identity
        this.placeID = placeID;
        this.placeName = placeName;

        // Ocean
        this.oceanPlaceStruct = oceanPlaceStruct;
    }

    // Accessible \\

    public long getPlaceID() {
        return placeID;
    }

    public String getPlaceName() {
        return placeName;
    }

    public boolean isOpenSea() {
        return oceanPlaceStruct != null;
    }

    public PlaceStruct getOcean() {
        return oceanPlaceStruct;
    }
}
