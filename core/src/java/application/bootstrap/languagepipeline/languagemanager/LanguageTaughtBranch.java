package application.bootstrap.languagepipeline.languagemanager;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import application.bootstrap.languagepipeline.LanguageSetting;
import application.bootstrap.languagepipeline.language.LanguageAdapterStruct;
import application.bootstrap.languagepipeline.language.LanguageHandle;
import application.kernel.threadpipeline.thread.ThreadHandle;
import application.kernel.threadpipeline.threadmanager.ThreadManager;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

class LanguageTaughtBranch extends BranchPackage {

    /*
     * Keeps what a language model was taught, for LanguageManager: one file for each model, named for it, holding the
     * adapters it learned and the digest of the weights they were learned beside. keep() puts a finished teaching in
     * use and writes it, recall() puts it back in use when the model is loaded, and forget() goes back to the model as
     * it came. A teaching belongs to the weights it was learned beside: when those are replaced it is left unused, and
     * is learned again from the same lessons. All of it runs on the language thread, so nothing changes under a
     * sentence being thought of.
     */

    // Internal
    private ThreadManager threadManager;
    private ThreadHandle threadHandle;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.threadManager = get(ThreadManager.class);
        this.threadHandle = threadManager.getThreadHandleFromThreadName(LanguageSetting.LANGUAGE_THREAD_NAME);
    }

    // Keep \\

    void keep(LanguageHandle languageHandle, LanguageAdapterStruct languageAdapterStruct) {
        threadManager.executeAsync(threadHandle, () -> {
            languageHandle.adopt(languageAdapterStruct);
            write(languageHandle, languageAdapterStruct);
        });
    }

    private void write(LanguageHandle languageHandle, LanguageAdapterStruct languageAdapterStruct) {

        ByteBuffer weightBytes = ByteBuffer
                .allocate(languageAdapterStruct.getWeights().capacity() * Float.BYTES)
                .order(ByteOrder.LITTLE_ENDIAN);
        ArpgObjectStruct rootArpg = new ArpgObjectStruct();
        File file = toFile(languageHandle);

        weightBytes.asFloatBuffer().put(0, languageAdapterStruct.getWeights(), 0, weightBytes.capacity() / Float.BYTES);
        rootArpg.addProperty(LanguageSetting.LANGUAGE_KEY_TAUGHT_BESIDE, languageHandle.digestWeights());
        rootArpg.addProperty(LanguageSetting.LANGUAGE_KEY_TAUGHT_WEIGHTS, weightBytes.array());

        if (!ArpgUtility.tryWriteObject(file, rootArpg))
            throwException("What the language model learned could not be written: " + file.getAbsolutePath());
    }

    // Recall \\

    void recall(LanguageHandle languageHandle) {

        File file = toFile(languageHandle);

        if (!file.isFile())
            return;

        ArpgObjectStruct rootArpg = ArpgUtility.loadObject(file);

        if (ArpgUtility.validateLong(rootArpg, LanguageSetting.LANGUAGE_KEY_TAUGHT_BESIDE)
                != languageHandle.digestWeights()) {
            log("The language model \"" + languageHandle.getLanguageName()
                    + "\" was replaced since it was last taught. Train it again in the Dialogue Trainer.");
            return;
        }

        LanguageAdapterStruct languageAdapterStruct =
                new LanguageAdapterStruct(languageHandle, LanguageSetting.LANGUAGE_TAUGHT_LAYERS);
        byte[] weightBytes = ArpgUtility.validateBytes(rootArpg, LanguageSetting.LANGUAGE_KEY_TAUGHT_WEIGHTS);

        if (weightBytes.length != languageAdapterStruct.getWeights().capacity() * Float.BYTES)
            throwException("Taught language file " + file.getPath() + " does not hold what this model learns.");

        languageAdapterStruct.getWeights().put(
                0, ByteBuffer.wrap(weightBytes).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer(), 0,
                languageAdapterStruct.getWeights().capacity());
        languageHandle.adopt(languageAdapterStruct);
    }

    // Forget \\

    void forget(LanguageHandle languageHandle) {
        threadManager.executeAsync(threadHandle, () -> {

            File file = toFile(languageHandle);

            languageHandle.adopt(new LanguageAdapterStruct(languageHandle, 0));

            if (file.isFile() && !file.delete())
                throwException("What the language model learned could not be removed: " + file.getAbsolutePath());
        });
    }

    // Utility \\

    private File toFile(LanguageHandle languageHandle) {
        return ArpgUtility.resolveFile(
                new File(LanguageSetting.LANGUAGE_TAUGHT_PATH), languageHandle.getLanguageName());
    }
}
