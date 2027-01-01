package application.bootstrap.languagepipeline.language;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import application.bootstrap.languagepipeline.LanguageSetting;
import application.kernel.kernelpipeline.kernel.KernelArgumentInstance;
import engine.root.InstancePackage;
import engine.util.memory.BufferUtility;
import it.unimi.dsi.fastutil.ints.IntArrayList;

public class LanguageLearnerInstance extends InstancePackage {

    /*
     * One of the learners a course of learning goes through its talks with: the words of the talk in hand and which of
     * them are to be learned, what the layers below the taught ones make of them, how the taught ones would have to
     * change for those words to come likelier, gathered over every talk it goes through in a step, and all the memory
     * the LanguageLearn kernel works in. Sized once for the longest talk learned from, and used by one thread at a
     * time.
     */

    // Talk
    private IntArrayList tokenIDs;
    private IntArrayList targetTokenIDs;
    private LanguageMemoryStruct languageMemoryStruct;

    // Kernel
    private KernelArgumentInstance kernelArgumentInstance;
    private FloatBuffer layerStates;
    private IntBuffer targets;
    private FloatBuffer shares;

    // Results
    private LanguageAdapterStruct gradientLanguageAdapterStruct;
    private float shareTotal;
    private int wordCount;
    private int gatheredWordCount;

    // Scratch
    private FloatBuffer states;
    private FloatBuffer normed;
    private FloatBuffer middle;
    private FloatBuffer middleNormed;
    private FloatBuffer queries;
    private FloatBuffer keys;
    private FloatBuffer values;
    private FloatBuffer attention;
    private FloatBuffer gathered;
    private FloatBuffer gates;
    private FloatBuffer ups;
    private FloatBuffer hidden;
    private FloatBuffer stateGradients;
    private FloatBuffer normedGradients;
    private FloatBuffer queryGradients;
    private FloatBuffer keyGradients;
    private FloatBuffer valueGradients;
    private FloatBuffer hiddenGradients;
    private FloatBuffer likelihoods;
    private ByteBuffer quantized;
    private FloatBuffer quantizedScales;
    private IntBuffer quantizedSums;

    // Constructor \\

    public void constructor(LanguageHandle languageHandle) {

        int tokenCount = LanguageSetting.LANGUAGE_LESSON_TOKENS_MAX;
        int stateSize = tokenCount * languageHandle.getWidth();
        int keySize = tokenCount * languageHandle.getKeyHeadCount() * languageHandle.getHeadWidth();
        int hiddenSize = tokenCount * languageHandle.getHiddenWidth();

        // Talk
        this.tokenIDs = new IntArrayList(tokenCount);
        this.targetTokenIDs = new IntArrayList(tokenCount);
        this.languageMemoryStruct = new LanguageMemoryStruct(
                languageHandle, languageHandle.getLayerCount() - LanguageSetting.LANGUAGE_TAUGHT_LAYERS);

        // Kernel
        this.kernelArgumentInstance = create(KernelArgumentInstance.class);
        this.layerStates = BufferUtility.newFloatBuffer(LanguageSetting.LANGUAGE_TAUGHT_LAYERS * stateSize);
        this.targets = BufferUtility.newIntBuffer(tokenCount);
        this.shares = BufferUtility.newFloatBuffer(tokenCount);

        // Results
        this.gradientLanguageAdapterStruct =
                new LanguageAdapterStruct(languageHandle, LanguageSetting.LANGUAGE_TAUGHT_LAYERS);

        // Scratch
        this.states = BufferUtility.newFloatBuffer(stateSize);
        this.normed = BufferUtility.newFloatBuffer(stateSize);
        this.middle = BufferUtility.newFloatBuffer(stateSize);
        this.middleNormed = BufferUtility.newFloatBuffer(stateSize);
        this.queries = BufferUtility.newFloatBuffer(stateSize);
        this.keys = BufferUtility.newFloatBuffer(keySize);
        this.values = BufferUtility.newFloatBuffer(keySize);
        this.attention = BufferUtility.newFloatBuffer(tokenCount * languageHandle.getHeadCount() * tokenCount);
        this.gathered = BufferUtility.newFloatBuffer(stateSize);
        this.gates = BufferUtility.newFloatBuffer(hiddenSize);
        this.ups = BufferUtility.newFloatBuffer(hiddenSize);
        this.hidden = BufferUtility.newFloatBuffer(hiddenSize);
        this.stateGradients = BufferUtility.newFloatBuffer(stateSize);
        this.normedGradients = BufferUtility.newFloatBuffer(stateSize);
        this.queryGradients = BufferUtility.newFloatBuffer(stateSize);
        this.keyGradients = BufferUtility.newFloatBuffer(keySize);
        this.valueGradients = BufferUtility.newFloatBuffer(keySize);
        this.hiddenGradients = BufferUtility.newFloatBuffer(hiddenSize);
        this.likelihoods = BufferUtility.newFloatBuffer(languageHandle.getTokenCount());
        this.quantized = BufferUtility.newByteBuffer(hiddenSize);
        this.quantizedScales = BufferUtility.newFloatBuffer(hiddenSize / LanguageSetting.LANGUAGE_GROUP_WIDTH);
        this.quantizedSums = BufferUtility.newIntBuffer(hiddenSize / LanguageSetting.LANGUAGE_GROUP_WIDTH);
    }

    // Management \\

    public void clearTalk() {

        tokenIDs.clear();
        targetTokenIDs.clear();
    }

    public void aim(boolean learned) {
        for (int i = targetTokenIDs.size(); i < tokenIDs.size(); i++)
            targetTokenIDs.add(learned ? tokenIDs.getInt(i) : LanguageSetting.LANGUAGE_TARGET_NONE);
    }

    public int layTargets() {

        int count = Math.min(tokenIDs.size(), LanguageSetting.LANGUAGE_LESSON_TOKENS_MAX);

        for (int i = 0; i + 1 < count; i++)
            targets.put(i, targetTokenIDs.getInt(i + 1));

        targets.put(count - 1, LanguageSetting.LANGUAGE_TARGET_NONE);

        return count;
    }

    public void weigh(int tokenCount) {

        this.shareTotal = 0f;
        this.wordCount = 0;

        for (int i = 0; i < tokenCount; i++) {

            if (targets.get(i) == LanguageSetting.LANGUAGE_TARGET_NONE)
                continue;

            this.shareTotal += shares.get(i);
            this.wordCount++;
        }

        this.gatheredWordCount += wordCount;
    }

    public void clearGradients() {

        FloatBuffer gradients = gradientLanguageAdapterStruct.getWeights();

        for (int i = 0; i < gradients.capacity(); i++)
            gradients.put(i, 0f);

        this.gatheredWordCount = 0;
    }

    public void putMemory() {

        kernelArgumentInstance.putBuffer(shares);
        kernelArgumentInstance.putBuffer(states);
        kernelArgumentInstance.putBuffer(normed);
        kernelArgumentInstance.putBuffer(middle);
        kernelArgumentInstance.putBuffer(middleNormed);
        kernelArgumentInstance.putBuffer(queries);
        kernelArgumentInstance.putBuffer(keys);
        kernelArgumentInstance.putBuffer(values);
        kernelArgumentInstance.putBuffer(attention);
        kernelArgumentInstance.putBuffer(gathered);
        kernelArgumentInstance.putBuffer(gates);
        kernelArgumentInstance.putBuffer(ups);
        kernelArgumentInstance.putBuffer(hidden);
        kernelArgumentInstance.putBuffer(stateGradients);
        kernelArgumentInstance.putBuffer(normedGradients);
        kernelArgumentInstance.putBuffer(queryGradients);
        kernelArgumentInstance.putBuffer(keyGradients);
        kernelArgumentInstance.putBuffer(valueGradients);
        kernelArgumentInstance.putBuffer(hiddenGradients);
        kernelArgumentInstance.putBuffer(likelihoods);
        kernelArgumentInstance.putBuffer(quantized);
        kernelArgumentInstance.putBuffer(quantizedScales);
        kernelArgumentInstance.putBuffer(quantizedSums);
    }

    // Accessible \\

    public IntArrayList getTokenIDs() {
        return tokenIDs;
    }

    public LanguageMemoryStruct getMemory() {
        return languageMemoryStruct;
    }

    public KernelArgumentInstance getKernelArguments() {
        return kernelArgumentInstance;
    }

    public FloatBuffer getLayerStates() {
        return layerStates;
    }

    public IntBuffer getTargets() {
        return targets;
    }

    public LanguageAdapterStruct getGradients() {
        return gradientLanguageAdapterStruct;
    }

    public float getShareTotal() {
        return shareTotal;
    }

    public int getWordCount() {
        return wordCount;
    }

    public int getGatheredWordCount() {
        return gatheredWordCount;
    }
}
