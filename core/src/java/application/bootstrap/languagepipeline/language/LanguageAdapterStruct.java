package application.bootstrap.languagepipeline.language;

import java.nio.FloatBuffer;
import java.nio.LongBuffer;

import application.bootstrap.languagepipeline.LanguageSetting;
import engine.root.StructPackage;
import engine.util.mathematics.extras.RandomUtility;
import engine.util.memory.BufferUtility;
import org.lwjgl.system.MemoryUtil;

public class LanguageAdapterStruct extends StructPackage {

    /*
     * What a language model was taught on top of the weights it came with: for each matrix of its last layers a pair of
     * thin ones, the first narrowing what comes in to LANGUAGE_ADAPTER_RANK numbers and the second widening them again,
     * added to what the matrix itself makes of it. All of them lie one after another in one buffer, and the table holds
     * the address of each in the place its matrix has among the model's tensors, nought where nothing is taught. The
     * gradients and the running averages learning keeps are laid out the same, so one index means the same number in
     * all of them. seed() readies them to be learned: narrow ones that let a little of everything through, and wide
     * ones that add nothing yet. Made for no layers it is what a model that was never taught has.
     */

    // Weights
    private final FloatBuffer weights;
    private final LongBuffer table;
    private final int[] downStarts;
    private final int[] upStarts;

    // Constructor \\

    public LanguageAdapterStruct(LanguageHandle languageHandle, int taughtLayerCount) {

        int adaptedCount = LanguageSetting.LANGUAGE_ADAPTED_TENSORS.length;

        // Weights
        this.weights = BufferUtility.newFloatBuffer(taughtLayerCount * countLayerWeights(languageHandle));
        this.table = BufferUtility.newLongBuffer(languageHandle.getTensors().capacity());
        this.downStarts = new int[taughtLayerCount * adaptedCount];
        this.upStarts = new int[downStarts.length];

        int start = 0;

        for (int i = 0; i < upStarts.length; i++) {

            int tensor = LanguageSetting.LANGUAGE_ADAPTED_TENSORS[i % adaptedCount];
            int layer = languageHandle.getLayerCount() - taughtLayerCount + i / adaptedCount;

            table.put(
                    layer * LanguageSetting.LANGUAGE_LAYER_TENSORS + tensor,
                    MemoryUtil.memAddress0(weights) + (long) start * Float.BYTES);
            downStarts[i] = start;
            upStarts[i] = start + LanguageSetting.LANGUAGE_ADAPTER_RANK * languageHandle.getTensorColumns(tensor);
            start = upStarts[i] + LanguageSetting.LANGUAGE_ADAPTER_RANK * languageHandle.getTensorRows(tensor);
        }
    }

    private int countLayerWeights(LanguageHandle languageHandle) {

        int count = 0;

        for (int i = 0; i < LanguageSetting.LANGUAGE_ADAPTED_TENSORS.length; i++)
            count += LanguageSetting.LANGUAGE_ADAPTER_RANK
                    * (languageHandle.getTensorColumns(LanguageSetting.LANGUAGE_ADAPTED_TENSORS[i])
                    + languageHandle.getTensorRows(LanguageSetting.LANGUAGE_ADAPTED_TENSORS[i]));

        return count;
    }

    // Management \\

    public void seed() {
        for (int i = 0; i < upStarts.length; i++)
            for (int j = downStarts[i]; j < upStarts[i]; j++)
                weights.put(j, LanguageSetting.LANGUAGE_ADAPTER_SPREAD
                        * (RandomUtility.toUnitFloat(RandomUtility.mix64(j + 1L))
                        - RandomUtility.toUnitFloat(RandomUtility.mix64(-j - 1L))));
    }

    // Accessible \\

    public FloatBuffer getWeights() {
        return weights;
    }

    public LongBuffer getTable() {
        return table;
    }
}
