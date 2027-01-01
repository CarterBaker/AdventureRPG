package application.bootstrap.languagepipeline.languagemanager;

import java.io.File;
import java.io.IOException;
import java.nio.FloatBuffer;
import java.nio.LongBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardOpenOption;

import application.bootstrap.languagepipeline.LanguageSetting;
import application.bootstrap.languagepipeline.language.LanguageData;
import application.bootstrap.languagepipeline.language.LanguageHandle;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgBufferStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import org.lwjgl.system.MemoryUtil;

class LanguageBuilder extends BuilderPackage {

    /*
     * Builds a LanguageHandle from a language ARPG file: the shape of the network, its tokens as one run of bytes with
     * the length of each, the pairs of tokens that merge into one in the order they merge, and the names of the files
     * beside it that hold its weights. The weight matrices follow one another in those files in the order the
     * LanguageForward kernel reads them, never one split between two files, and a file that ends anywhere but on its
     * last matrix is refused. Bootstrap-only.
     */

    // Internal
    private LanguageManager languageManager;

    // Weights
    private MappedByteBuffer[] weights;
    private LongBuffer tensors;
    private int part;
    private int partOffset;

    // Internal \\

    @Override
    protected void get() {
        this.languageManager = get(LanguageManager.class);
    }

    // Build \\

    LanguageHandle build(File arpgFile, String languageName) {

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(arpgFile);
        int layerCount = ArpgUtility.validateInt(rootArpg, LanguageSetting.LANGUAGE_KEY_LAYERS);
        int width = ArpgUtility.validateInt(rootArpg, LanguageSetting.LANGUAGE_KEY_WIDTH);
        int hiddenWidth = ArpgUtility.validateInt(rootArpg, LanguageSetting.LANGUAGE_KEY_HIDDEN_WIDTH);
        int headCount = ArpgUtility.validateInt(rootArpg, LanguageSetting.LANGUAGE_KEY_HEADS);
        int keyHeadCount = ArpgUtility.validateInt(rootArpg, LanguageSetting.LANGUAGE_KEY_KEY_HEADS);
        int headWidth = width / headCount;
        byte[] tokenBytes = ArpgUtility.validateBytes(rootArpg, LanguageSetting.LANGUAGE_KEY_TOKEN_BYTES);
        int[] tokenStarts = parseTokenStarts(rootArpg);
        int turnOpenTokenID =
                findToken(rootArpg, LanguageSetting.LANGUAGE_KEY_TURN_OPEN, tokenBytes, tokenStarts, arpgFile);
        int turnCloseTokenID =
                findToken(rootArpg, LanguageSetting.LANGUAGE_KEY_TURN_CLOSE, tokenBytes, tokenStarts, arpgFile);
        int rotationCount =
                LanguageSetting.LANGUAGE_CONTEXT_TOKENS * headWidth / LanguageSetting.LANGUAGE_ROTATION_AXES;
        FloatBuffer cosines = BufferUtility.newFloatBuffer(rotationCount);
        FloatBuffer sines = BufferUtility.newFloatBuffer(rotationCount);

        mapWeights(rootArpg, arpgFile);
        placeTensors(layerCount, width, hiddenWidth, keyHeadCount * headWidth, tokenStarts.length - 1, arpgFile);
        bakeRotation(
                ArpgUtility.validateFloat(rootArpg, LanguageSetting.LANGUAGE_KEY_ROTATION_BASE),
                headWidth, cosines, sines);

        LanguageData languageData = new LanguageData(
                languageName,
                languageManager.registerLanguageName(languageName),
                layerCount,
                width,
                hiddenWidth,
                headCount,
                keyHeadCount,
                ArpgUtility.validateFloat(rootArpg, LanguageSetting.LANGUAGE_KEY_NORM_EPSILON),
                tokenBytes,
                tokenStarts,
                parseByteTokens(tokenBytes, tokenStarts),
                parseMerges(rootArpg),
                parseSayable(tokenBytes, tokenStarts, turnOpenTokenID, turnCloseTokenID),
                turnOpenTokenID,
                turnCloseTokenID,
                weights,
                tensors,
                cosines,
                sines);

        this.weights = null;
        this.tensors = null;

        LanguageHandle languageHandle = create(LanguageHandle.class);

        languageHandle.constructor(languageData);

        return languageHandle;
    }

    // Tokens \\

    private int[] parseTokenStarts(ArpgObjectStruct rootArpg) {

        ArpgBufferStruct lengthArpg =
                ArpgUtility.validateBuffer(rootArpg, LanguageSetting.LANGUAGE_KEY_TOKEN_LENGTHS);
        int[] tokenStarts = new int[lengthArpg.size() + 1];

        for (int tokenID = 0; tokenID < lengthArpg.size(); tokenID++)
            tokenStarts[tokenID + 1] = tokenStarts[tokenID] + lengthArpg.getInt(tokenID);

        return tokenStarts;
    }

    private int findToken(
            ArpgObjectStruct rootArpg,
            String key,
            byte[] tokenBytes,
            int[] tokenStarts,
            File arpgFile) {

        byte[] sought = ArpgUtility.validateString(rootArpg, key).getBytes(StandardCharsets.UTF_8);

        for (int tokenID = 0; tokenID < tokenStarts.length - 1; tokenID++)
            if (isToken(sought, tokenBytes, tokenStarts[tokenID], tokenStarts[tokenID + 1]))
                return tokenID;

        return throwException("Language file " + arpgFile.getPath() + " names a \"" + key
                + "\" that is not one of its tokens.");
    }

    private boolean isToken(byte[] sought, byte[] tokenBytes, int start, int end) {

        if (sought.length != end - start)
            return false;

        for (int i = 0; i < sought.length; i++)
            if (sought[i] != tokenBytes[start + i])
                return false;

        return true;
    }

    private int[] parseByteTokens(byte[] tokenBytes, int[] tokenStarts) {

        int[] byteValue2TokenID = new int[LanguageSetting.LANGUAGE_BYTE_VALUES];

        for (int tokenID = 0; tokenID < tokenStarts.length - 1; tokenID++)
            if (tokenStarts[tokenID + 1] - tokenStarts[tokenID] == 1)
                byteValue2TokenID[tokenBytes[tokenStarts[tokenID]] & LanguageSetting.LANGUAGE_BYTE_MASK] = tokenID;

        return byteValue2TokenID;
    }

    private Long2IntOpenHashMap parseMerges(ArpgObjectStruct rootArpg) {

        ArpgBufferStruct mergeArpg = ArpgUtility.validateBuffer(rootArpg, LanguageSetting.LANGUAGE_KEY_MERGES);
        int firstMerged = ArpgUtility.validateInt(rootArpg, LanguageSetting.LANGUAGE_KEY_FIRST_MERGED);
        int mergeCount = mergeArpg.size() / LanguageSetting.LANGUAGE_MERGE_TOKENS;
        Long2IntOpenHashMap mergedPair2TokenID = new Long2IntOpenHashMap(mergeCount);

        mergedPair2TokenID.defaultReturnValue(EngineSetting.INDEX_NOT_FOUND);

        for (int i = 0; i < mergeCount; i++)
            mergedPair2TokenID.put(
                    LanguageTokenBranch.packPair(
                            mergeArpg.getInt(LanguageSetting.LANGUAGE_MERGE_TOKENS * i),
                            mergeArpg.getInt(LanguageSetting.LANGUAGE_MERGE_TOKENS * i + 1)),
                    firstMerged + i);

        return mergedPair2TokenID;
    }

    private boolean[] parseSayable(byte[] tokenBytes, int[] tokenStarts, int turnOpenTokenID, int turnCloseTokenID) {

        boolean[] sayableTokens = new boolean[tokenStarts.length - 1];

        for (int tokenID = 0; tokenID < sayableTokens.length; tokenID++) {

            boolean sayable = tokenStarts[tokenID + 1] > tokenStarts[tokenID];

            for (int i = tokenStarts[tokenID]; i < tokenStarts[tokenID + 1]; i++)
                sayable &= tokenBytes[i] >= LanguageSetting.LANGUAGE_SAYABLE_FIRST
                        && tokenBytes[i] <= LanguageSetting.LANGUAGE_SAYABLE_LAST;

            sayableTokens[tokenID] = sayable;
        }

        sayableTokens[turnOpenTokenID] = false;
        sayableTokens[turnCloseTokenID] = true;

        return sayableTokens;
    }

    // Weights \\

    private void mapWeights(ArpgObjectStruct rootArpg, File arpgFile) {

        ArpgArrayStruct weightArray = ArpgUtility.validateArray(rootArpg, LanguageSetting.LANGUAGE_KEY_WEIGHTS);

        this.weights = new MappedByteBuffer[weightArray.size()];

        for (int i = 0; i < weights.length; i++)
            weights[i] = mapFile(new File(arpgFile.getParentFile(), weightArray.get(i).getAsString()));
    }

    private MappedByteBuffer mapFile(File file) {
        try (FileChannel channel = FileChannel.open(file.toPath(), StandardOpenOption.READ)) {
            return channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size());
        } catch (IOException exception) {
            return throwException("Language weights could not be read: " + file.getAbsolutePath(), exception);
        }
    }

    private void placeTensors(
            int layerCount,
            int width,
            int hiddenWidth,
            int keyWidth,
            int tokenCount,
            File arpgFile) {

        this.tensors = BufferUtility.newLongBuffer(layerCount * LanguageSetting.LANGUAGE_LAYER_TENSORS
                + LanguageSetting.LANGUAGE_CLOSING_TENSORS);
        this.part = 0;
        this.partOffset = 0;

        for (int layer = 0; layer < layerCount; layer++) {
            placeTensor(toNormBytes(width), arpgFile);
            placeTensor(toMatrixBytes(width, width), arpgFile);
            placeTensor(toMatrixBytes(keyWidth, width), arpgFile);
            placeTensor(toMatrixBytes(keyWidth, width), arpgFile);
            placeTensor(toMatrixBytes(width, width), arpgFile);
            placeTensor(toNormBytes(width), arpgFile);
            placeTensor(toMatrixBytes(hiddenWidth, width), arpgFile);
            placeTensor(toMatrixBytes(hiddenWidth, width), arpgFile);
            placeTensor(toMatrixBytes(width, hiddenWidth), arpgFile);
        }

        placeTensor(toNormBytes(width), arpgFile);
        placeTensor(toMatrixBytes(tokenCount, width), arpgFile);

        if (part != weights.length - 1 || partOffset != weights[part].limit())
            throwException("Language file " + arpgFile.getPath()
                    + " describes a network its weight files do not hold.");

        tensors.rewind();
    }

    private void placeTensor(int bytes, File arpgFile) {

        if (partOffset == weights[part].limit() && part < weights.length - 1) {
            this.part++;
            this.partOffset = 0;
        }

        if (partOffset + bytes > weights[part].limit())
            throwException("Language file " + arpgFile.getPath() + " needs more weights than file " + (part + 1)
                    + " of them holds.");

        tensors.put(MemoryUtil.memAddress0(weights[part]) + partOffset);
        this.partOffset += bytes;
    }

    private int toNormBytes(int width) {
        return width * Float.BYTES;
    }

    private int toMatrixBytes(int rows, int columns) {
        return rows * Float.BYTES + rows / LanguageSetting.LANGUAGE_PANEL_ROWS
                * (columns / LanguageSetting.LANGUAGE_GROUP_WIDTH) * LanguageSetting.LANGUAGE_PANEL_BLOCK_BYTES;
    }

    // Rotation \\

    private void bakeRotation(float rotationBase, int headWidth, FloatBuffer cosines, FloatBuffer sines) {

        int pairCount = headWidth / LanguageSetting.LANGUAGE_ROTATION_AXES;

        for (int position = 0; position < LanguageSetting.LANGUAGE_CONTEXT_TOKENS; position++)
            for (int pair = 0; pair < pairCount; pair++) {

                double angle = position * Math.pow(rotationBase, -(double) pair / pairCount);

                cosines.put(position * pairCount + pair, (float) Math.cos(angle));
                sines.put(position * pairCount + pair, (float) Math.sin(angle));
            }
    }
}
