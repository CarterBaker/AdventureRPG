#include <stdint.h>

#include "application/bootstrap/languagepipeline/languagemanager/LanguageLearnUtility.h"

/*
 * The states below each layer are kept on the way up and everything else is
 * worked out again on the way down, so a talk is learned from in the memory of
 * one layer. The four-bit weights themselves never change: a gradient passes
 * down through them, held to sixteen bits a block so the inner loop is whole
 * numbers, and only the adapters gather theirs. The way up is LanguageForward's
 * arithmetic but for the attention memory, which is not cut to eight bits here.
 */

// Gradient Quantization
#define GRADIENT_MAX 255.0f
#define GATHER_PANELS 16

// Arithmetic

static void clear(float *restrict out, int64_t count) {
    for (int64_t i = 0; i < count; i++)
        out[i] = 0.0f;
}

static void add(const float *restrict in, float *restrict out, float share, int64_t count) {
    for (int64_t i = 0; i < count; i++)
        out[i] += in[i] * share;
}

static float squash(float x) {
    return 1.0f / (1.0f + exponential(-x));
}

// Matrix

static void apply(const LanguageLearnArgumentStruct *learn, int64_t tensor, const float *restrict in,
                  float *restrict out, int64_t rowCount, int64_t columnCount, int64_t tokenCount) {

    multiply(learn->tensors[tensor], &learn->scratch, in, out, rowCount, columnCount, tokenCount);
    multiplyAdapter(learn->adapters[tensor], learn->rank, in, out, rowCount, columnCount, tokenCount);
}

static float spreadShares(const float *restrict rowScales, const LanguagePanelBlockStruct *restrict blocks,
                          const float *restrict in, int16_t *restrict steps, int64_t panelCount, int64_t groupCount) {

    float shares[GATHER_PANELS * LANGUAGE_PANEL_ROWS];

    for (int64_t panel = 0; panel < panelCount; panel++)
        for (int64_t lane = 0; lane < LANGUAGE_PANEL_ROWS; lane++) {

            int64_t row = panel * LANGUAGE_PANEL_ROWS + lane;

            shares[row] = in[row] * rowScales[row] * (float) blocks[panel * groupCount].scaleShares[lane];
        }

    float largest = findLargest(shares, panelCount * LANGUAGE_PANEL_ROWS);

    if (largest == 0.0f)
        return 0.0f;

    float inverse = GRADIENT_MAX / largest;

    for (int64_t row = 0; row < panelCount * LANGUAGE_PANEL_ROWS; row++)
        steps[row] = (int16_t) (int32_t) (shares[row] * inverse + (shares[row] < 0.0f ? -ROUNDING : ROUNDING));

    return largest / GRADIENT_MAX * SCALE_SHARE_UNIT;
}

static void passPairBack(const LanguagePanelBlockStruct *restrict blocks, const int16_t *restrict steps,
                         float *restrict out, float scale, int64_t pair, int64_t panelCount, int64_t groupCount) {

    int16_t lows[LANGUAGE_PANEL_ROWS] = {0};
    int16_t highs[LANGUAGE_PANEL_ROWS] = {0};
    int32_t low = 0;
    int32_t high = 0;

    for (int64_t panel = 0; panel < panelCount; panel++) {

        const uint8_t *restrict weights = blocks[panel * groupCount].weights[pair];
        const int16_t *restrict panelSteps = steps + panel * LANGUAGE_PANEL_ROWS;

        for (int64_t row = 0; row < LANGUAGE_PANEL_ROWS; row++) {

            int16_t weight = (int16_t) weights[row];

            lows[row] += (int16_t) (((weight & LANGUAGE_NIBBLE_MASK) - LANGUAGE_WEIGHT_BIAS) * panelSteps[row]);
            highs[row] += (int16_t) (((weight >> LANGUAGE_NIBBLE_BITS) - LANGUAGE_WEIGHT_BIAS) * panelSteps[row]);
        }
    }

    for (int64_t row = 0; row < LANGUAGE_PANEL_ROWS; row++) {
        low += lows[row];
        high += highs[row];
    }

    out[pair] += (float) low * scale;
    out[pair + LANGUAGE_GROUP_PAIRS] += (float) high * scale;
}

static void passBack(int64_t matrix, const float *restrict in, float *restrict out, int64_t rowCount,
                     int64_t columnCount, int64_t tokenCount) {

    const float *restrict rowScales = (const float *) (intptr_t) matrix;
    const LanguagePanelBlockStruct *restrict blocks = (const LanguagePanelBlockStruct *) (rowScales + rowCount);
    int64_t groupCount = columnCount / LANGUAGE_GROUP_WIDTH;
    int64_t panelTotal = rowCount / LANGUAGE_PANEL_ROWS;

    for (int64_t token = 0; token < tokenCount; token++)
        for (int64_t first = 0; first < panelTotal; first += GATHER_PANELS)
            for (int64_t group = 0; group < groupCount; group++) {

                const LanguagePanelBlockStruct *restrict chunk = blocks + first * groupCount + group;
                float *restrict to = out + token * columnCount + group * LANGUAGE_GROUP_WIDTH;
                int64_t row = first * LANGUAGE_PANEL_ROWS;
                int64_t panelCount = panelTotal - first < GATHER_PANELS ? panelTotal - first : GATHER_PANELS;
                int16_t steps[GATHER_PANELS * LANGUAGE_PANEL_ROWS];
                float scale = spreadShares(rowScales + row, chunk, in + token * rowCount + row, steps, panelCount,
                                           groupCount);

                if (scale == 0.0f)
                    continue;

                for (int64_t pair = 0; pair < LANGUAGE_GROUP_PAIRS; pair++)
                    passPairBack(chunk, steps, to, scale, pair, panelCount, groupCount);
            }
}

static void applyBack(const LanguageLearnArgumentStruct *learn, int64_t tensor, const float *restrict in,
                      const float *restrict outGradients, float *restrict inGradients, int64_t rowCount,
                      int64_t columnCount) {

    const float *restrict downs = (const float *) (intptr_t) learn->adapters[tensor];
    const float *restrict ups = downs + learn->rank * columnCount;
    float *restrict downGradients = (float *) (intptr_t) learn->gradients[tensor];
    float *restrict upGradients = downGradients + learn->rank * columnCount;

    passBack(learn->tensors[tensor], outGradients, inGradients, rowCount, columnCount, learn->tokenCount);

    for (int64_t token = 0; token < learn->tokenCount; token++)
        for (int64_t i = 0; i < learn->rank; i++) {

            const float *restrict from = in + token * columnCount;
            const float *restrict to = outGradients + token * rowCount;
            float share = dotProduct(downs + i * columnCount, from, columnCount);
            float shareGradient = dotProduct(ups + i * rowCount, to, rowCount);

            add(to, upGradients + i * rowCount, share, rowCount);
            add(from, downGradients + i * columnCount, shareGradient, columnCount);
            add(downs + i * columnCount, inGradients + token * columnCount, shareGradient, columnCount);
        }
}

// Norm

static void normalizeBack(const LanguageLearnArgumentStruct *learn, int64_t tensor, const float *restrict in,
                          const float *restrict outGradients, float *restrict inGradients, int64_t tokenCount) {

    const float *restrict weights = (const float *) (intptr_t) learn->tensors[tensor];
    int64_t width = learn->width;

    for (int64_t token = 0; token < tokenCount; token++) {

        const float *restrict from = in + token * width;
        const float *restrict gradients = outGradients + token * width;
        float *restrict to = inGradients + token * width;
        float mean = dotProduct(from, from, width) / (float) width + (float) learn->normEpsilon;
        float scale = 1.0f / __builtin_sqrtf(mean);
        float along = 0.0f;

        for (int64_t i = 0; i < width; i++)
            along += from[i] * weights[i] * gradients[i];

        along *= scale / (mean * (float) width);

        for (int64_t i = 0; i < width; i++)
            to[i] += scale * weights[i] * gradients[i] - along * from[i];
    }
}

// Attention

static void turn(const LanguageLearnArgumentStruct *learn, float *restrict heads, int64_t headCount, float way) {

    int64_t half = learn->headWidth / LANGUAGE_ROTATION_AXES;

    for (int64_t token = 0; token < learn->tokenCount; token++)
        for (int64_t head = 0; head < headCount; head++) {

            float *restrict lower = heads + (token * headCount + head) * learn->headWidth;
            float *restrict upper = lower + half;
            const float *restrict cosines = learn->cosines + token * half;
            const float *restrict sines = learn->sines + token * half;

            for (int64_t i = 0; i < half; i++) {

                float a = lower[i];
                float b = upper[i];

                lower[i] = a * cosines[i] - b * sines[i] * way;
                upper[i] = b * cosines[i] + a * sines[i] * way;
            }
        }
}

static void attendHead(const LanguageLearnArgumentStruct *learn, int64_t token, int64_t head) {

    int64_t headWidth = learn->headWidth;
    int64_t keyHeadCount = learn->keyHeadCount;
    int64_t keyHead = head / (learn->headCount / keyHeadCount);
    const float *restrict query = learn->queries + (token * learn->headCount + head) * headWidth;
    float *restrict attention = learn->attention + (token * learn->headCount + head) * learn->tokenCount;
    float *restrict out = learn->gathered + (token * learn->headCount + head) * headWidth;
    float scale = 1.0f / __builtin_sqrtf((float) headWidth);
    float highest = -__builtin_inff();
    float total = 0.0f;

    for (int64_t i = 0; i <= token; i++) {
        attention[i] =
            dotProduct(query, learn->keys + (i * keyHeadCount + keyHead) * headWidth, headWidth) * scale;
        highest = attention[i] > highest ? attention[i] : highest;
    }

    for (int64_t i = 0; i <= token; i++)
        attention[i] = exponential(attention[i] - highest);

    for (int64_t i = 0; i <= token; i++)
        total += attention[i];

    clear(out, headWidth);

    for (int64_t i = 0; i <= token; i++) {
        attention[i] /= total;
        add(learn->values + (i * keyHeadCount + keyHead) * headWidth, out, attention[i], headWidth);
    }
}

static void attendHeadBack(const LanguageLearnArgumentStruct *learn, const float *restrict gatheredGradients,
                           int64_t token, int64_t head) {

    int64_t headWidth = learn->headWidth;
    int64_t keyHeadCount = learn->keyHeadCount;
    int64_t keyHead = head / (learn->headCount / keyHeadCount);
    int64_t slot = (token * learn->headCount + head) * headWidth;
    const float *restrict gradients = gatheredGradients + slot;
    const float *restrict attention = learn->attention + (token * learn->headCount + head) * learn->tokenCount;
    float scale = 1.0f / __builtin_sqrtf((float) headWidth);
    float mean = dotProduct(learn->gathered + slot, gradients, headWidth);

    for (int64_t i = 0; i <= token; i++) {

        int64_t keySlot = (i * keyHeadCount + keyHead) * headWidth;
        float pull = dotProduct(learn->values + keySlot, gradients, headWidth) - mean;
        float share = attention[i] * pull * scale;

        add(gradients, learn->valueGradients + keySlot, attention[i], headWidth);
        add(learn->keys + keySlot, learn->queryGradients + slot, share, headWidth);
        add(learn->queries + slot, learn->keyGradients + keySlot, share, headWidth);
    }
}

// Layer

static void passLayer(const LanguageLearnArgumentStruct *learn, int64_t tensor, const float *restrict in) {

    int64_t width = learn->width;
    int64_t keyWidth = learn->keyHeadCount * learn->headWidth;
    int64_t hiddenWidth = learn->hiddenWidth;
    int64_t tokenCount = learn->tokenCount;
    float epsilon = (float) learn->normEpsilon;

    normalize((const float *) (intptr_t) learn->tensors[tensor + LANGUAGE_TENSOR_ATTENTION_NORM], in, learn->normed,
              width, tokenCount, epsilon);
    apply(learn, tensor + LANGUAGE_TENSOR_QUERY, learn->normed, learn->queries, width, width, tokenCount);
    apply(learn, tensor + LANGUAGE_TENSOR_KEY, learn->normed, learn->keys, keyWidth, width, tokenCount);
    apply(learn, tensor + LANGUAGE_TENSOR_VALUE, learn->normed, learn->values, keyWidth, width, tokenCount);
    turn(learn, learn->queries, learn->headCount, 1.0f);
    turn(learn, learn->keys, learn->keyHeadCount, 1.0f);

    for (int64_t token = 0; token < tokenCount; token++)
        for (int64_t head = 0; head < learn->headCount; head++)
            attendHead(learn, token, head);

    apply(learn, tensor + LANGUAGE_TENSOR_ATTENTION_OUTPUT, learn->gathered, learn->middle, width, width, tokenCount);
    add(in, learn->middle, 1.0f, tokenCount * width);
    normalize((const float *) (intptr_t) learn->tensors[tensor + LANGUAGE_TENSOR_HIDDEN_NORM], learn->middle,
              learn->middleNormed, width, tokenCount, epsilon);
    apply(learn, tensor + LANGUAGE_TENSOR_GATE, learn->middleNormed, learn->gates, hiddenWidth, width, tokenCount);
    apply(learn, tensor + LANGUAGE_TENSOR_UP, learn->middleNormed, learn->ups, hiddenWidth, width, tokenCount);

    for (int64_t i = 0; i < tokenCount * hiddenWidth; i++)
        learn->hidden[i] = learn->ups[i] * learn->gates[i] * squash(learn->gates[i]);

    apply(learn, tensor + LANGUAGE_TENSOR_DOWN, learn->hidden, learn->states, width, hiddenWidth, tokenCount);
    add(learn->middle, learn->states, 1.0f, tokenCount * width);
}

static void passHiddenBack(const LanguageLearnArgumentStruct *learn, int64_t tensor) {

    int64_t width = learn->width;
    int64_t hiddenWidth = learn->hiddenWidth;
    int64_t count = learn->tokenCount * hiddenWidth;
    float *restrict gates = learn->gates;
    float *restrict ups = learn->ups;
    float *restrict gradients = learn->hiddenGradients;

    clear(gradients, count);
    clear(learn->normedGradients, learn->tokenCount * width);
    applyBack(learn, tensor + LANGUAGE_TENSOR_DOWN, learn->hidden, learn->stateGradients, gradients, width,
              hiddenWidth);

    for (int64_t i = 0; i < count; i++) {

        float open = squash(gates[i]);
        float up = ups[i];

        ups[i] = gradients[i] * gates[i] * open;
        gates[i] = gradients[i] * up * open * (1.0f + gates[i] * (1.0f - open));
    }

    applyBack(learn, tensor + LANGUAGE_TENSOR_GATE, learn->middleNormed, gates, learn->normedGradients, hiddenWidth,
              width);
    applyBack(learn, tensor + LANGUAGE_TENSOR_UP, learn->middleNormed, ups, learn->normedGradients, hiddenWidth,
              width);
    normalizeBack(learn, tensor + LANGUAGE_TENSOR_HIDDEN_NORM, learn->middle, learn->normedGradients,
                  learn->stateGradients, learn->tokenCount);
}

static void attendBack(const LanguageLearnArgumentStruct *learn, int64_t tensor, const float *restrict in) {

    int64_t width = learn->width;
    int64_t keyWidth = learn->keyHeadCount * learn->headWidth;
    int64_t tokenCount = learn->tokenCount;
    float *restrict gatheredGradients = learn->middle;

    clear(gatheredGradients, tokenCount * width);
    clear(learn->queryGradients, tokenCount * width);
    clear(learn->keyGradients, tokenCount * keyWidth);
    clear(learn->valueGradients, tokenCount * keyWidth);
    clear(learn->normedGradients, tokenCount * width);
    applyBack(learn, tensor + LANGUAGE_TENSOR_ATTENTION_OUTPUT, learn->gathered, learn->stateGradients,
              gatheredGradients, width, width);

    for (int64_t token = 0; token < tokenCount; token++)
        for (int64_t head = 0; head < learn->headCount; head++)
            attendHeadBack(learn, gatheredGradients, token, head);

    turn(learn, learn->queryGradients, learn->headCount, -1.0f);
    turn(learn, learn->keyGradients, learn->keyHeadCount, -1.0f);
    applyBack(learn, tensor + LANGUAGE_TENSOR_QUERY, learn->normed, learn->queryGradients, learn->normedGradients,
              width, width);
    applyBack(learn, tensor + LANGUAGE_TENSOR_KEY, learn->normed, learn->keyGradients, learn->normedGradients,
              keyWidth, width);
    applyBack(learn, tensor + LANGUAGE_TENSOR_VALUE, learn->normed, learn->valueGradients, learn->normedGradients,
              keyWidth, width);
    normalizeBack(learn, tensor + LANGUAGE_TENSOR_ATTENTION_NORM, in, learn->normedGradients, learn->stateGradients,
                  tokenCount);
}

// Words

static float judge(const LanguageLearnArgumentStruct *learn, const float *restrict state, int32_t target,
                   float *restrict stateGradient) {

    int64_t finalNorm = learn->layerCount * LANGUAGE_LAYER_TENSORS;
    int64_t vocabularySize = learn->vocabularySize;
    int64_t width = learn->width;
    float *restrict likelihoods = learn->likelihoods;
    float highest = -__builtin_inff();
    float total = 0.0f;

    normalize((const float *) (intptr_t) learn->tensors[finalNorm], state, learn->normed, width, 1,
              (float) learn->normEpsilon);
    multiply(learn->tensors[finalNorm + 1], &learn->scratch, learn->normed, likelihoods, vocabularySize, width, 1);

    for (int64_t i = 0; i < vocabularySize; i++)
        highest = likelihoods[i] > highest ? likelihoods[i] : highest;

    for (int64_t i = 0; i < vocabularySize; i++)
        likelihoods[i] = exponential(likelihoods[i] - highest);

    for (int64_t i = 0; i < vocabularySize; i++)
        total += likelihoods[i];

    for (int64_t i = 0; i < vocabularySize; i++)
        likelihoods[i] /= total;

    float share = likelihoods[target];

    likelihoods[target] -= 1.0f;
    clear(learn->normedGradients, width);
    passBack(learn->tensors[finalNorm + 1], likelihoods, learn->normedGradients, vocabularySize, width, 1);
    normalizeBack(learn, finalNorm, state, learn->normedGradients, stateGradient, 1);

    return share;
}

// Kernel

KERNEL(LanguageLearn) {

    const LanguageLearnArgumentStruct *learn = (const LanguageLearnArgumentStruct *) arguments;
    int64_t size = learn->tokenCount * learn->width;

    for (int64_t layer = learn->firstLayer; layer < learn->layerCount; layer++) {

        float *restrict in = learn->layerStates + (layer - learn->firstLayer) * size;

        passLayer(learn, layer * LANGUAGE_LAYER_TENSORS, in);

        if (layer < learn->layerCount - 1)
            for (int64_t i = 0; i < size; i++)
                in[size + i] = learn->states[i];
    }

    clear(learn->stateGradients, size);

    for (int64_t token = 0; token < learn->tokenCount; token++)
        learn->losses[token] = learn->targets[token] < 0
            ? 1.0f
            : judge(learn, learn->states + token * learn->width, learn->targets[token],
                    learn->stateGradients + token * learn->width);

    for (int64_t layer = learn->layerCount - 1; layer >= learn->firstLayer; layer--) {

        const float *restrict in = learn->layerStates + (layer - learn->firstLayer) * size;
        int64_t tensor = layer * LANGUAGE_LAYER_TENSORS;

        passLayer(learn, tensor, in);
        passHiddenBack(learn, tensor);
        attendBack(learn, tensor, in);
    }

    return KERNEL_STATUS_SUCCESS;
}
