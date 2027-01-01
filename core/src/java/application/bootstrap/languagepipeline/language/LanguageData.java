package application.bootstrap.languagepipeline.language;

import java.nio.FloatBuffer;
import java.nio.LongBuffer;
import java.nio.MappedByteBuffer;
import java.util.zip.CRC32;

import application.bootstrap.languagepipeline.LanguageSetting;
import engine.root.DataPackage;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

public class LanguageData extends DataPackage {

    /*
     * Immutable language model loaded from ARPG: the shape of its network, the tokens it reads and writes, the merges a
     * sentence is cut into them by, and its weights, mapped straight from their files so none are ever copied and read
     * in by readWeights() ahead of their first use; digestWeights() tells one set of them from another. The tensor
     * table holds the address of each weight matrix in the order the LanguageForward kernel reads them, and the
     * rotations how each place in a conversation turns what is remembered there. Owned by LanguageHandle for the engine
     * lifetime.
     */

    // Identity
    private final String languageName;
    private final int languageID;

    // Shape
    private final int layerCount;
    private final int width;
    private final int hiddenWidth;
    private final int headCount;
    private final int keyHeadCount;
    private final float normEpsilon;

    // Tokens
    private final byte[] tokenBytes;
    private final int[] tokenStarts;
    private final int[] byteValue2TokenID;
    private final Long2IntOpenHashMap mergedPair2TokenID;
    private final boolean[] sayableTokens;
    private final int turnOpenTokenID;
    private final int turnCloseTokenID;

    // Weights
    private final MappedByteBuffer[] weights;
    private final LongBuffer tensors;

    // Rotation
    private final FloatBuffer cosines;
    private final FloatBuffer sines;

    // Constructor \\

    public LanguageData(
            String languageName,
            int languageID,
            int layerCount,
            int width,
            int hiddenWidth,
            int headCount,
            int keyHeadCount,
            float normEpsilon,
            byte[] tokenBytes,
            int[] tokenStarts,
            int[] byteValue2TokenID,
            Long2IntOpenHashMap mergedPair2TokenID,
            boolean[] sayableTokens,
            int turnOpenTokenID,
            int turnCloseTokenID,
            MappedByteBuffer[] weights,
            LongBuffer tensors,
            FloatBuffer cosines,
            FloatBuffer sines) {

        // Identity
        this.languageName = languageName;
        this.languageID = languageID;

        // Shape
        this.layerCount = layerCount;
        this.width = width;
        this.hiddenWidth = hiddenWidth;
        this.headCount = headCount;
        this.keyHeadCount = keyHeadCount;
        this.normEpsilon = normEpsilon;

        // Tokens
        this.tokenBytes = tokenBytes;
        this.tokenStarts = tokenStarts;
        this.byteValue2TokenID = byteValue2TokenID;
        this.mergedPair2TokenID = mergedPair2TokenID;
        this.sayableTokens = sayableTokens;
        this.turnOpenTokenID = turnOpenTokenID;
        this.turnCloseTokenID = turnCloseTokenID;

        // Weights
        this.weights = weights;
        this.tensors = tensors;

        // Rotation
        this.cosines = cosines;
        this.sines = sines;
    }

    // Weights \\

    void readWeights() {
        for (int i = 0; i < weights.length; i++)
            weights[i].load();
    }

    long digestWeights() {

        CRC32 crc32 = new CRC32();

        for (int i = 0; i < weights.length; i++)
            crc32.update(weights[i].duplicate());

        return crc32.getValue();
    }

    // Accessible \\

    public String getLanguageName() {
        return languageName;
    }

    public int getLanguageID() {
        return languageID;
    }

    public int getLayerCount() {
        return layerCount;
    }

    public int getWidth() {
        return width;
    }

    public int getHiddenWidth() {
        return hiddenWidth;
    }

    public int getHeadCount() {
        return headCount;
    }

    public int getKeyHeadCount() {
        return keyHeadCount;
    }

    public int getHeadWidth() {
        return width / headCount;
    }

    public float getNormEpsilon() {
        return normEpsilon;
    }

    public int getTokenCount() {
        return tokenStarts.length - 1;
    }

    public byte[] getTokenBytes() {
        return tokenBytes;
    }

    public int getTokenStart(int tokenID) {
        return tokenStarts[tokenID];
    }

    public int getTokenEnd(int tokenID) {
        return tokenStarts[tokenID + 1];
    }

    public int getTokenIDFromByteValue(int byteValue) {
        return byteValue2TokenID[byteValue];
    }

    public int getTokenIDFromMergedPair(long mergedPair) {
        return mergedPair2TokenID.get(mergedPair);
    }

    public boolean isSayable(int tokenID) {
        return sayableTokens[tokenID];
    }

    public int getTurnOpenTokenID() {
        return turnOpenTokenID;
    }

    public int getTurnCloseTokenID() {
        return turnCloseTokenID;
    }

    public LongBuffer getTensors() {
        return tensors;
    }

    public int getTensorRows(int tensor) {
        return switch (tensor) {
            case LanguageSetting.LANGUAGE_TENSOR_KEY, LanguageSetting.LANGUAGE_TENSOR_VALUE ->
                keyHeadCount * getHeadWidth();
            case LanguageSetting.LANGUAGE_TENSOR_GATE, LanguageSetting.LANGUAGE_TENSOR_UP -> hiddenWidth;
            default -> width;
        };
    }

    public int getTensorColumns(int tensor) {
        return tensor == LanguageSetting.LANGUAGE_TENSOR_DOWN ? hiddenWidth : width;
    }

    public FloatBuffer getCosines() {
        return cosines;
    }

    public FloatBuffer getSines() {
        return sines;
    }
}
