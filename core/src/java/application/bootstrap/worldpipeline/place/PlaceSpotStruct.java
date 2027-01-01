package application.bootstrap.worldpipeline.place;

import engine.root.StructPackage;

public class PlaceSpotStruct extends StructPackage {

    /*
     * Everything one spot of the ground is called, from the smallest to the widest: the place it lies in, the stretch
     * of land or sea that place lies in, which is the same one where nothing smaller is about, and the province around
     * them both. What surrounds a stretch is its province on land and its ocean at sea. Filled by PlaceManager and
     * reused by whoever asks.
     */

    // Places
    private PlaceStruct placeStruct;
    private PlaceStruct stretchPlaceStruct;
    private PlaceStruct provincePlaceStruct;

    // Management \\

    public void set(PlaceStruct placeStruct, PlaceStruct stretchPlaceStruct, PlaceStruct provincePlaceStruct) {

        this.placeStruct = placeStruct;
        this.stretchPlaceStruct = stretchPlaceStruct;
        this.provincePlaceStruct = provincePlaceStruct;
    }

    // Accessible \\

    public PlaceStruct getPlace() {
        return placeStruct;
    }

    public PlaceStruct getStretch() {
        return stretchPlaceStruct;
    }

    public PlaceStruct getProvince() {
        return provincePlaceStruct;
    }

    public PlaceStruct getSurroundings() {
        return stretchPlaceStruct.isOpenSea() ? stretchPlaceStruct.getOcean() : provincePlaceStruct;
    }

    public boolean isWithinStretch() {
        return placeStruct != stretchPlaceStruct;
    }
}
