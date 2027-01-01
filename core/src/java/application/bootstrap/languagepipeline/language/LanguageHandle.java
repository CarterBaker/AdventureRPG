package application.bootstrap.languagepipeline.language;

import java.nio.FloatBuffer;
import java.nio.LongBuffer;

import engine.root.HandlePackage;

public class LanguageHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded language model. Registered and owned by LanguageManager. Delegates all accessors
     * through LanguageData. What the model was taught since it was built lies here, beside weights that never change;
     * adopt() puts another teaching in its place, and only the language thread may, between two passes.
     */

    // Internal
    private LanguageData languageData;

    // Teaching
    private LanguageAdapterStruct languageAdapterStruct;

    // Constructor \\

    public void constructor(LanguageData languageData) {

        // Internal
        this.languageData = languageData;

        // Teaching
        this.languageAdapterStruct = new LanguageAdapterStruct(this, 0);
    }

    // Weights \\

    public void readWeights() {
        languageData.readWeights();
    }

    public long digestWeights() {
        return languageData.digestWeights();
    }

    // Teaching \\

    public void adopt(LanguageAdapterStruct languageAdapterStruct) {
        this.languageAdapterStruct = languageAdapterStruct;
    }

    // Accessible \\

    public String getLanguageName() {
        return languageData.getLanguageName();
    }

    public int getLanguageID() {
        return languageData.getLanguageID();
    }

    public int getLayerCount() {
        return languageData.getLayerCount();
    }

    public int getWidth() {
        return languageData.getWidth();
    }

    public int getHiddenWidth() {
        return languageData.getHiddenWidth();
    }

    public int getHeadCount() {
        return languageData.getHeadCount();
    }

    public int getKeyHeadCount() {
        return languageData.getKeyHeadCount();
    }

    public int getHeadWidth() {
        return languageData.getHeadWidth();
    }

    public float getNormEpsilon() {
        return languageData.getNormEpsilon();
    }

    public int getTokenCount() {
        return languageData.getTokenCount();
    }

    public byte[] getTokenBytes() {
        return languageData.getTokenBytes();
    }

    public int getTokenStart(int tokenID) {
        return languageData.getTokenStart(tokenID);
    }

    public int getTokenEnd(int tokenID) {
        return languageData.getTokenEnd(tokenID);
    }

    public int getTokenIDFromByteValue(int byteValue) {
        return languageData.getTokenIDFromByteValue(byteValue);
    }

    public int getTokenIDFromMergedPair(long mergedPair) {
        return languageData.getTokenIDFromMergedPair(mergedPair);
    }

    public boolean isSayable(int tokenID) {
        return languageData.isSayable(tokenID);
    }

    public int getTurnOpenTokenID() {
        return languageData.getTurnOpenTokenID();
    }

    public int getTurnCloseTokenID() {
        return languageData.getTurnCloseTokenID();
    }

    public LongBuffer getTensors() {
        return languageData.getTensors();
    }

    public int getTensorRows(int tensor) {
        return languageData.getTensorRows(tensor);
    }

    public int getTensorColumns(int tensor) {
        return languageData.getTensorColumns(tensor);
    }

    public LongBuffer getAdapters() {
        return languageAdapterStruct.getTable();
    }

    public FloatBuffer getCosines() {
        return languageData.getCosines();
    }

    public FloatBuffer getSines() {
        return languageData.getSines();
    }
}
