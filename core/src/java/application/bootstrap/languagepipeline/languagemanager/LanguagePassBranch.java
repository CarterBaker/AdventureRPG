package application.bootstrap.languagepipeline.languagemanager;

import java.nio.FloatBuffer;

import application.bootstrap.languagepipeline.LanguageSetting;
import application.bootstrap.languagepipeline.language.LanguageHandle;
import application.bootstrap.languagepipeline.language.LanguageMemoryStruct;
import application.kernel.kernelpipeline.kernel.KernelArgumentInstance;
import application.kernel.kernelpipeline.kernelmanager.KernelManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;

class LanguagePassBranch extends BranchPackage {

    /*
     * Async — the one way words go through a language model, for the branches that think and learn with it. pass()
     * reads up to LANGUAGE_PASS_TOKENS of them through the LanguageForward kernel into an attention memory, after what
     * is there already, and leaves in this thread's own memory how likely every token is to follow the last, or, when
     * only the lower layers are passed, the states those layers hand on.
     */

    // Internal
    private KernelManager kernelManager;
    private int languageForwardKernelID;

    // Scratch
    private LanguageAsyncContainer languageAsyncContainer;

    // Internal \\

    @Override
    protected void create() {

        // Scratch
        this.languageAsyncContainer = create(LanguageAsyncContainer.class);
    }

    @Override
    protected void get() {

        // Internal
        this.kernelManager = get(KernelManager.class);
        this.languageForwardKernelID =
                kernelManager.getKernelIDFromKernelName(EngineSetting.KERNEL_LANGUAGE_FORWARD);
    }

    // Pass \\

    void pass(
            LanguageHandle languageHandle,
            LanguageMemoryStruct languageMemoryStruct,
            IntArrayList tokenIDs,
            int start,
            int count,
            int position,
            int layerCount) {

        LanguageAsyncContainer threadLanguageAsyncContainer = languageAsyncContainer.getInstance();
        KernelArgumentInstance kernelArgumentInstance = threadLanguageAsyncContainer.kernelArgumentInstance;

        threadLanguageAsyncContainer.bind(languageHandle);

        for (int i = 0; i < count; i++)
            threadLanguageAsyncContainer.tokens.put(i, tokenIDs.getInt(start + i));

        kernelArgumentInstance.reset();
        kernelArgumentInstance.putInt(languageHandle.getLayerCount());
        kernelArgumentInstance.putInt(layerCount);
        kernelArgumentInstance.putInt(languageHandle.getWidth());
        kernelArgumentInstance.putInt(languageHandle.getHiddenWidth());
        kernelArgumentInstance.putInt(languageHandle.getHeadCount());
        kernelArgumentInstance.putInt(languageHandle.getKeyHeadCount());
        kernelArgumentInstance.putInt(languageHandle.getHeadWidth());
        kernelArgumentInstance.putInt(languageHandle.getTokenCount());
        kernelArgumentInstance.putInt(LanguageSetting.LANGUAGE_CONTEXT_TOKENS);
        kernelArgumentInstance.putFloat(languageHandle.getNormEpsilon());
        kernelArgumentInstance.putBuffer(languageHandle.getTensors());
        kernelArgumentInstance.putBuffer(languageHandle.getAdapters());
        kernelArgumentInstance.putInt(LanguageSetting.LANGUAGE_ADAPTER_RANK);
        kernelArgumentInstance.putBuffer(languageHandle.getCosines());
        kernelArgumentInstance.putBuffer(languageHandle.getSines());
        kernelArgumentInstance.putBuffer(threadLanguageAsyncContainer.tokens);
        kernelArgumentInstance.putInt(count);
        kernelArgumentInstance.putInt(position);
        kernelArgumentInstance.putBuffer(languageMemoryStruct.getKeys());
        kernelArgumentInstance.putBuffer(languageMemoryStruct.getKeyScales());
        kernelArgumentInstance.putBuffer(languageMemoryStruct.getValues());
        kernelArgumentInstance.putBuffer(languageMemoryStruct.getValueScales());
        threadLanguageAsyncContainer.putMemory();
        kernelManager.invoke(languageForwardKernelID, kernelArgumentInstance);
    }

    // Accessible \\

    FloatBuffer getLikelihoods() {
        return languageAsyncContainer.<LanguageAsyncContainer>getInstance().likelihoods;
    }

    FloatBuffer getStates() {
        return languageAsyncContainer.<LanguageAsyncContainer>getInstance().states;
    }

    boolean[] openChoices(int choiceCount) {
        return languageAsyncContainer.<LanguageAsyncContainer>getInstance().openChoices(choiceCount);
    }
}
