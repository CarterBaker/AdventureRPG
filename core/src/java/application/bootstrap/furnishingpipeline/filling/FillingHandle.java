package application.bootstrap.furnishingpipeline.filling;

import engine.root.HandlePackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class FillingHandle extends HandlePackage {

    /*
     * Persistent filling. Wraps FillingData and delegates all access through it.
     */

    // Internal
    private FillingData fillingData;

    // Constructor \\

    public void constructor(FillingData fillingData) {
        this.fillingData = fillingData;
    }

    // Accessible \\

    public String getFillingName() {
        return fillingData.getFillingName();
    }

    public short getFillingID() {
        return fillingData.getFillingID();
    }

    public ObjectArrayList<FillingLineStruct> getLines() {
        return fillingData.getLines();
    }
}
