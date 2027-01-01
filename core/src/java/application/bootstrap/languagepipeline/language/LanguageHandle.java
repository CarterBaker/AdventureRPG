package application.bootstrap.languagepipeline.language;

import java.nio.FloatBuffer;
import java.nio.LongBuffer;

import engine.root.HandlePackage;

public class LanguageHandle extends HandlePackage {

    /*
     * Persistent reference to a loaded language model. Registered and owned by LanguageManager. Delegates all accessors
     * through LanguageData.
     */

    // Internal
    private LanguageData languageData;

    // Constructor \\

    public void constructor(LanguageData languageData) {

        // Internal
        this.languageData = languageData;
    }

    // Weights \\

    public void readWeights() {
        languageData.readWeights();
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

    public FloatBuffer getCosines() {
        return languageData.getCosines();
    }

    public FloatBuffer getSines() {
        return languageData.getSines();
    }
}
