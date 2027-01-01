#include <stdint.h>

#include "application/bootstrap/languagepipeline/languagemanager/LanguageForwardUtility.h"
#include "application/bootstrap/languagepipeline/languagemanager/LanguageMatrixUtility.h"

/*
 * The transformer pass, layer by layer: normalise, attend to everything read so
 * far through the attention memory, normalise again, and pass through the gated
 * hidden layer, what a matrix was taught added to what it gives. Keys and
 * values are kept in the attention memory at eight bits with a scale to every
 * head. The last layer works out the last token alone, the only one asked about.
 */

// Matrix

static void apply(const LanguageForwardArgumentStruct *pass, int64_t tensor, const float *restrict in,
                  float *restrict out, int64_t rowCount, int64_t columnCount, int64_t tokenCount) {

    multiply(pass->tensors[tensor], &pass->scratch, in, out, rowCount, columnCount, tokenCount);

    if (pass->adapters != 0)
        multiplyAdapter(pass->adapters[tensor], pass->rank, in, out, rowCount, columnCount, tokenCount);
}

// Embedding

static void embed(const LanguageForwardArgumentStruct *pass, int64_t tensor) {

    int64_t width = pass->width;
    int64_t groupCount = width / LANGUAGE_GROUP_WIDTH;
    const float *restrict rowScales = (const float *) (intptr_t) pass->tensors[tensor];
    const LanguagePanelBlockStruct *restrict blocks =
        (const LanguagePanelBlockStruct *) (rowScales + pass->vocabularySize);

    for (int64_t token = 0; token < pass->tokenCount; token++) {

        int64_t row = pass->tokens[token];
        int64_t lane = row % LANGUAGE_PANEL_ROWS;
        float *restrict out = pass->states + token * width;

        for (int64_t group = 0; group < groupCount; group++) {

            const LanguagePanelBlockStruct *restrict block = blocks + row / LANGUAGE_PANEL_ROWS * groupCount + group;
            float scale = rowScales[row] * SCALE_SHARE_UNIT * (float) block->scaleShares[lane];

            for (int64_t pair = 0; pair < LANGUAGE_GROUP_PAIRS; pair++) {

                int32_t weights = block->weights[pair][lane];
                int32_t lowWeight = (weights & LANGUAGE_NIBBLE_MASK) - LANGUAGE_WEIGHT_BIAS;
                int32_t highWeight = (weights >> LANGUAGE_NIBBLE_BITS) - LANGUAGE_WEIGHT_BIAS;
                int64_t column = group * LANGUAGE_GROUP_WIDTH + pair;

                out[column] = (float) lowWeight * scale;
                out[column + LANGUAGE_GROUP_PAIRS] = (float) highWeight * scale;
            }
        }
    }
}

// Attention

static int32_t dot(const int8_t *restrict a, const int8_t *restrict b, int64_t count) {

    int32_t sum = 0;

    for (int64_t i = 0; i < count; i++)
        sum += (int32_t) a[i] * (int32_t) b[i];

    return sum;
}

static void remember(const LanguageForwardArgumentStruct *pass, int64_t layer) {

    int64_t headWidth = pass->headWidth;
    int64_t half = headWidth / LANGUAGE_ROTATION_AXES;
    int64_t keyHeadCount = pass->keyHeadCount;

    for (int64_t token = 0; token < pass->tokenCount; token++)
        for (int64_t head = 0; head < keyHeadCount; head++) {

            int64_t position = pass->position + token;
            int64_t slot = (layer * keyHeadCount + head) * pass->contextLength + position;
            float *restrict key = pass->keyScratch + (token * keyHeadCount + head) * headWidth;

            rotate(pass->cosines + position * half, pass->sines + position * half, key, headWidth);

            pass->keyScales[slot] = quantize(key, pass->keys + slot * headWidth, headWidth);
            pass->valueScales[slot] = quantize(pass->valueScratch + (token * keyHeadCount + head) * headWidth,
                                               pass->values + slot * headWidth, headWidth);
        }
}

static void attendHead(const LanguageForwardArgumentStruct *pass, int64_t layer, int64_t token, int64_t head,
                       float *restrict out) {

    int64_t headWidth = pass->headWidth;
    int64_t half = headWidth / LANGUAGE_ROTATION_AXES;
    int64_t position = pass->position + token;
    int64_t count = position + 1;
    int64_t keyHead = head / (pass->headCount / pass->keyHeadCount);
    int64_t start = (layer * pass->keyHeadCount + keyHead) * pass->contextLength;
    const int8_t *restrict keys = pass->keys + start * headWidth;
    const int8_t *restrict values = pass->values + start * headWidth;
    const float *restrict keyScales = pass->keyScales + start;
    const float *restrict valueScales = pass->valueScales + start;
    float *restrict attention = pass->attention;
    float *restrict query = pass->queries + (token * pass->headCount + head) * headWidth;
    int8_t *restrict quantized = pass->scratch.quantized;

    rotate(pass->cosines + position * half, pass->sines + position * half, query, headWidth);

    float scale = quantize(query, quantized, headWidth) / __builtin_sqrtf((float) headWidth);
    float highest = -__builtin_inff();
    float total = 0.0f;

    for (int64_t i = 0; i < count; i++) {
        attention[i] = (float) dot(quantized, keys + i * headWidth, headWidth) * keyScales[i] * scale;
        highest = attention[i] > highest ? attention[i] : highest;
    }

    for (int64_t i = 0; i < count; i++)
        attention[i] = exponential(attention[i] - highest);

    for (int64_t i = 0; i < count; i++)
        total += attention[i];

    for (int64_t i = 0; i < headWidth; i++)
        out[i] = 0.0f;

    for (int64_t i = 0; i < count; i++) {

        const int8_t *restrict value = values + i * headWidth;
        float share = attention[i] / total * valueScales[i];

        for (int64_t j = 0; j < headWidth; j++)
            out[j] += share * (float) value[j];
    }
}

static void attend(const LanguageForwardArgumentStruct *pass, int64_t layer, int64_t tensor, int64_t firstToken) {

    int64_t width = pass->width;
    int64_t keyWidth = pass->keyHeadCount * pass->headWidth;
    int64_t tokenCount = pass->tokenCount;

    normalize((const float *) (intptr_t) pass->tensors[tensor + LANGUAGE_TENSOR_ATTENTION_NORM], pass->states,
              pass->normed, width, tokenCount, (float) pass->normEpsilon);
    apply(pass, tensor + LANGUAGE_TENSOR_QUERY, pass->normed, pass->queries, width, width, tokenCount);
    apply(pass, tensor + LANGUAGE_TENSOR_KEY, pass->normed, pass->keyScratch, keyWidth, width, tokenCount);
    apply(pass, tensor + LANGUAGE_TENSOR_VALUE, pass->normed, pass->valueScratch, keyWidth, width, tokenCount);
    remember(pass, layer);

    for (int64_t token = firstToken; token < tokenCount; token++)
        for (int64_t head = 0; head < pass->headCount; head++)
            attendHead(pass, layer, token, head, pass->gates + token * width + head * pass->headWidth);

    apply(pass, tensor + LANGUAGE_TENSOR_ATTENTION_OUTPUT, pass->gates + firstToken * width,
             pass->normed + firstToken * width, width, width, tokenCount - firstToken);

    for (int64_t i = firstToken * width; i < tokenCount * width; i++)
        pass->states[i] += pass->normed[i];
}

// Hidden Layer

static void passHidden(const LanguageForwardArgumentStruct *pass, int64_t tensor, int64_t firstToken) {

    int64_t width = pass->width;
    int64_t hiddenWidth = pass->hiddenWidth;
    int64_t tokenCount = pass->tokenCount - firstToken;
    float *restrict states = pass->states + firstToken * width;
    float *restrict normed = pass->normed;
    float *restrict gates = pass->gates;
    float *restrict ups = pass->ups;

    normalize((const float *) (intptr_t) pass->tensors[tensor + LANGUAGE_TENSOR_HIDDEN_NORM], states, normed, width,
              tokenCount, (float) pass->normEpsilon);
    apply(pass, tensor + LANGUAGE_TENSOR_GATE, normed, gates, hiddenWidth, width, tokenCount);
    apply(pass, tensor + LANGUAGE_TENSOR_UP, normed, ups, hiddenWidth, width, tokenCount);

    for (int64_t i = 0; i < tokenCount * hiddenWidth; i++)
        ups[i] *= gates[i] / (1.0f + exponential(-gates[i]));

    apply(pass, tensor + LANGUAGE_TENSOR_DOWN, ups, normed, width, hiddenWidth, tokenCount);

    for (int64_t i = 0; i < tokenCount * width; i++)
        states[i] += normed[i];
}

// Kernel

KERNEL(LanguageForward) {

    const LanguageForwardArgumentStruct *pass = (const LanguageForwardArgumentStruct *) arguments;
    int64_t finalNorm = pass->layerCount * LANGUAGE_LAYER_TENSORS;
    int64_t embedding = finalNorm + 1;
    int64_t lastToken = pass->tokenCount - 1;

    embed(pass, embedding);

    for (int64_t layer = 0; layer < pass->passedLayerCount; layer++) {

        int64_t tensor = layer * LANGUAGE_LAYER_TENSORS;
        int64_t firstToken = layer == pass->layerCount - 1 ? lastToken : 0;

        attend(pass, layer, tensor, firstToken);
        passHidden(pass, tensor, firstToken);
    }

    if (pass->passedLayerCount < pass->layerCount)
        return KERNEL_STATUS_SUCCESS;

    normalize((const float *) (intptr_t) pass->tensors[finalNorm], pass->states + lastToken * pass->width,
              pass->normed, pass->width, 1, (float) pass->normEpsilon);
    apply(pass, embedding, pass->normed, pass->likelihoods, pass->vocabularySize, pass->width, 1);

    return KERNEL_STATUS_SUCCESS;
}
