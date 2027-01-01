package application.bootstrap.furnishingpipeline.filling;

import engine.root.DataPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class FillingData extends DataPackage {

    /*
     * Immutable filling built from ARPG by FillingBuilder: what the generated world lays on a piece of furniture marked
     * with it, line by line, those that lie for good ahead of those renewed and the longest-lying first, so what is
     * renewed never moves what stays.
     */

    // Identity
    private final String fillingName;
    private final short fillingID;

    // Lines
    private final ObjectArrayList<FillingLineStruct> lines;

    // Constructor \\

    public FillingData(String fillingName, short fillingID, ObjectArrayList<FillingLineStruct> lines) {

        // Identity
        this.fillingName = fillingName;
        this.fillingID = fillingID;

        // Lines
        this.lines = lines;
    }

    // Accessible \\

    public String getFillingName() {
        return fillingName;
    }

    public short getFillingID() {
        return fillingID;
    }

    public ObjectArrayList<FillingLineStruct> getLines() {
        return lines;
    }
}
