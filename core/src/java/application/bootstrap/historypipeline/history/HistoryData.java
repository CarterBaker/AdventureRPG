package application.bootstrap.historypipeline.history;

import engine.root.DataPackage;

public class HistoryData extends DataPackage {

    /*
     * Immutable thing that happened loaded from ARPG: the words that raise it, the age it happened in and the year of
     * it, how obscure it can be, of which each universe draws its own, and the facts that can be known of it, from the
     * plainest to the deepest. Owned by HistoryHandle for the engine lifetime.
     */

    // Identity
    private final String historyName;
    private final short historyID;
    private final int seed;
    private final String[] raisedBy;

    // Obscurity
    private final int age;
    private final int year;
    private final float obscurityMin;
    private final float obscurityMax;

    // Facts
    private final HistoryFactStruct[] historyFactStructs;

    // Constructor \\

    public HistoryData(
            String historyName,
            short historyID,
            int seed,
            String[] raisedBy,
            int age,
            int year,
            float obscurityMin,
            float obscurityMax,
            HistoryFactStruct[] historyFactStructs) {

        // Identity
        this.historyName = historyName;
        this.historyID = historyID;
        this.seed = seed;
        this.raisedBy = raisedBy;

        // Obscurity
        this.age = age;
        this.year = year;
        this.obscurityMin = obscurityMin;
        this.obscurityMax = obscurityMax;

        // Facts
        this.historyFactStructs = historyFactStructs;
    }

    // Accessible \\

    public String getHistoryName() {
        return historyName;
    }

    public short getHistoryID() {
        return historyID;
    }

    public int getSeed() {
        return seed;
    }

    public String[] getRaisedBy() {
        return raisedBy;
    }

    public int getAge() {
        return age;
    }

    public int getYear() {
        return year;
    }

    public float getObscurityMin() {
        return obscurityMin;
    }

    public float getObscurityMax() {
        return obscurityMax;
    }

    public HistoryFactStruct[] getFacts() {
        return historyFactStructs;
    }
}
