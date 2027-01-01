package application.bootstrap.languagepipeline.languagemanager;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;

import application.bootstrap.languagepipeline.LanguageSetting;
import application.bootstrap.languagepipeline.language.LanguageHandle;
import application.kernel.kernelpipeline.kernel.KernelArgumentInstance;
import engine.root.AsyncContainerPackage;
import engine.util.memory.BufferUtility;

class LanguageAsyncContainer extends AsyncContainerPackage {

    /*
     * Per-thread memory of one pass through a language model, the only memory the LanguageForward kernel works in
     * besides a conversation's own: the tokens of the pass, the likelihood of every token that could follow, the states
     * the layers hand on and the names still open while a choice is made. bind() sizes it to the model in hand, so it
     * is only made anew when another model takes the thread.
     */

    // Model
    private LanguageHandle languageHandle;

    // Tokens
    IntBuffer tokens;
    FloatBuffer likelihoods;

    // Scratch
    FloatBuffer states;
    FloatBuffer normed;
    FloatBuffer queries;
    FloatBuffer keyScratch;
    FloatBuffer valueScratch;
    FloatBuffer gates;
    FloatBuffer ups;
    ByteBuffer quantized;
    FloatBuffer quantizedScales;
    IntBuffer quantizedSums;
    FloatBuffer attention;

    // Choice
    private boolean[] openChoices;

    // Kernel
    KernelArgumentInstance kernelArgumentInstance;

    // Internal \\

    @Override
    protected void create() {

        // Tokens
        this.tokens = BufferUtility.newIntBuffer(LanguageSetting.LANGUAGE_PASS_TOKENS);

        // Scratch
        this.attention = BufferUtility.newFloatBuffer(LanguageSetting.LANGUAGE_CONTEXT_TOKENS);

        // Choice
        this.openChoices = new boolean[0];

        // Kernel
        this.kernelArgumentInstance = create(KernelArgumentInstance.class);
    }

    // Bind \\

    void bind(LanguageHandle languageHandle) {

        if (this.languageHandle == languageHandle)
            return;

        int passWidth = LanguageSetting.LANGUAGE_PASS_TOKENS * languageHandle.getWidth();
        int passKeyWidth = LanguageSetting.LANGUAGE_PASS_TOKENS * languageHandle.getKeyHeadCount()
                * languageHandle.getHeadWidth();
        int passHiddenWidth = LanguageSetting.LANGUAGE_PASS_TOKENS * languageHandle.getHiddenWidth();

        // Model
        this.languageHandle = languageHandle;

        // Tokens
        this.likelihoods = BufferUtility.newFloatBuffer(languageHandle.getTokenCount());

        // Scratch
        this.states = BufferUtility.newFloatBuffer(passWidth);
        this.normed = BufferUtility.newFloatBuffer(passWidth);
        this.queries = BufferUtility.newFloatBuffer(passWidth);
        this.keyScratch = BufferUtility.newFloatBuffer(passKeyWidth);
        this.valueScratch = BufferUtility.newFloatBuffer(passKeyWidth);
        this.gates = BufferUtility.newFloatBuffer(passHiddenWidth);
        this.ups = BufferUtility.newFloatBuffer(passHiddenWidth);
        this.quantized = BufferUtility.newByteBuffer(passHiddenWidth);
        this.quantizedScales =
                BufferUtility.newFloatBuffer(passHiddenWidth / LanguageSetting.LANGUAGE_GROUP_WIDTH);
        this.quantizedSums = BufferUtility.newIntBuffer(passHiddenWidth / LanguageSetting.LANGUAGE_GROUP_WIDTH);
    }

    void putMemory() {

        kernelArgumentInstance.putBuffer(likelihoods);
        kernelArgumentInstance.putBuffer(states);
        kernelArgumentInstance.putBuffer(normed);
        kernelArgumentInstance.putBuffer(queries);
        kernelArgumentInstance.putBuffer(keyScratch);
        kernelArgumentInstance.putBuffer(valueScratch);
        kernelArgumentInstance.putBuffer(gates);
        kernelArgumentInstance.putBuffer(ups);
        kernelArgumentInstance.putBuffer(quantized);
        kernelArgumentInstance.putBuffer(quantizedScales);
        kernelArgumentInstance.putBuffer(quantizedSums);
        kernelArgumentInstance.putBuffer(attention);
    }

    // Choice \\

    boolean[] openChoices(int choiceCount) {

        if (openChoices.length != choiceCount)
            this.openChoices = new boolean[choiceCount];

        Arrays.fill(openChoices, true);

        return openChoices;
    }
}
