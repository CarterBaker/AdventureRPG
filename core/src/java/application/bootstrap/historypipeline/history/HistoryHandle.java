package application.bootstrap.historypipeline.history;

import engine.root.HandlePackage;

public class HistoryHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded thing that happened. Registered and owned by HistoryManager. Delegates all
     * accessors through HistoryData.
     */

    // Internal
    private HistoryData historyData;

    // Constructor \\

    public void constructor(HistoryData historyData) {
        this.historyData = historyData;
    }

    // Accessible \\

    public String getHistoryName() {
        return historyData.getHistoryName();
    }

    public short getHistoryID() {
        return historyData.getHistoryID();
    }

    public int getSeed() {
        return historyData.getSeed();
    }

    public String[] getRaisedBy() {
        return historyData.getRaisedBy();
    }

    public int getAge() {
        return historyData.getAge();
    }

    public int getYear() {
        return historyData.getYear();
    }

    public float getObscurityMin() {
        return historyData.getObscurityMin();
    }

    public float getObscurityMax() {
        return historyData.getObscurityMax();
    }

    public HistoryFactStruct[] getFacts() {
        return historyData.getFacts();
    }
}
