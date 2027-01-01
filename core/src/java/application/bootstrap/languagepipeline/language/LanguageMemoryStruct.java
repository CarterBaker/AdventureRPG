package application.bootstrap.languagepipeline.language;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import application.bootstrap.languagepipeline.LanguageSetting;
import engine.root.StructPackage;
import engine.util.memory.BufferUtility;

public class LanguageMemoryStruct extends StructPackage {

    /*
     * The attention memory of one run of words through the layers of a language model: what each layer remembers of
     * every word, as a key it is found by and a value it hands on, both cut to eight bits with a scale for each head.
     * The LanguageForward kernel writes it as words are read and reads it for every word after them.
     */

    // Memory
    private final ByteBuffer keys;
    private final FloatBuffer keyScales;
    private final ByteBuffer values;
    private final FloatBuffer valueScales;

    // Constructor \\

    public LanguageMemoryStruct(LanguageHandle languageHandle, int layerCount) {

        int memoryHeads = layerCount * languageHandle.getKeyHeadCount() * LanguageSetting.LANGUAGE_CONTEXT_TOKENS;

        // Memory
        this.keys = BufferUtility.newByteBuffer(memoryHeads * languageHandle.getHeadWidth());
        this.keyScales = BufferUtility.newFloatBuffer(memoryHeads);
        this.values = BufferUtility.newByteBuffer(memoryHeads * languageHandle.getHeadWidth());
        this.valueScales = BufferUtility.newFloatBuffer(memoryHeads);
    }

    // Accessible \\

    public ByteBuffer getKeys() {
        return keys;
    }

    public FloatBuffer getKeyScales() {
        return keyScales;
    }

    public ByteBuffer getValues() {
        return values;
    }

    public FloatBuffer getValueScales() {
        return valueScales;
    }
}
