#include <stdint.h>

#include "application/bootstrap/languagepipeline/languagemanager/LanguageForwardUtility.h"

/*
 * The transformer pass, layer by layer: normalise, attend to everything read so
 * far through the attention memory, normalise again, and pass through the gated
 * hidden layer. A matrix is multiplied panel by panel with every token of the
 * call inside one panel, so its weights cross memory once a call however many
 * tokens it reads. Inputs are quantized to eight bits a group; a group's sum
 * always fits sixteen bits once the bias is taken off, so the inner loop is
 * sixteen-bit multiplies the auto-vectoriser takes whole. Keys and values are
 * kept in the attention memory at eight bits with a scale to every head.
 */

// Exponential
#define EXP_LIMIT 87.0f
#define EXP_LOG2_E 1.44269504f
#define EXP_LN2 0.693147181f
#define EXP_C2 0.5f
#define EXP_C3 0.166666667f
#define EXP_C4 0.0416666667f
#define EXP_C5 0.00833333333f
#define EXP_BIAS 127
#define EXP_MANTISSA_BITS 23

// Float Bits
#define FLOAT_MAGNITUDE_MASK 0x7FFFFFFF

// Quantization
#define QUANTIZED_MAX 127.0f
#define ROUNDING 0.5f
#define SCALE_SHARE_UNIT (1.0f / 32767.0f)

typedef union {
    int32_t bits;
    float value;
} FloatBitsStruct;

// Arithmetic

static inline float exponential(float x) {

    float clamped = x < -EXP_LIMIT ? -EXP_LIMIT : (x > EXP_LIMIT ? EXP_LIMIT : x);
    float turns = clamped * EXP_LOG2_E;
    int32_t whole = (int32_t) (turns + (turns >= 0.0f ? ROUNDING : -ROUNDING));
    float r = clamped - (float) whole * EXP_LN2;
    FloatBitsStruct power;

    power.bits = (whole + EXP_BIAS) << EXP_MANTISSA_BITS;

    return power.value * (1.0f + r * (1.0f + r * (EXP_C2 + r * (EXP_C3 + r * (EXP_C4 + r * EXP_C5)))));
}

static float findLargest(const float *restrict in, int64_t count) {

    FloatBitsStruct largest = {0};

    for (int64_t i = 0; i < count; i++) {

        FloatBitsStruct value;

        value.value = in[i];
        value.bits &= FLOAT_MAGNITUDE_MASK;
        largest.bits = value.bits > largest.bits ? value.bits : largest.bits;
    }

    return largest.value;
}

static float quantize(const float *restrict in, int8_t *restrict out, int64_t count) {

    float largest = findLargest(in, count);
    float scale = largest / QUANTIZED_MAX;
    float inverse = largest > 0.0f ? QUANTIZED_MAX / largest : 0.0f;

    for (int64_t i = 0; i < count; i++) {
        float steps = in[i] * inverse;
        out[i] = (int8_t) (int32_t) (steps + (steps >= 0.0f ? ROUNDING : -ROUNDING));
    }

    return scale;
}

// Norm

static void normalize(const LanguageForwardArgumentStruct *pass, const float *restrict weights,
                      const float *restrict in, float *restrict out, int64_t tokenCount) {

    int64_t width = pass->width;

    for (int64_t token = 0; token < tokenCount; token++) {

        const float *restrict from = in + token * width;
        float *restrict to = out + token * width;
        float sums[LANGUAGE_PANEL_ROWS] = {0.0f};
        float sum = 0.0f;

        for (int64_t i = 0; i < width; i += LANGUAGE_PANEL_ROWS)
            for (int64_t lane = 0; lane < LANGUAGE_PANEL_ROWS; lane++)
                sums[lane] += from[i + lane] * from[i + lane];

        for (int64_t lane = 0; lane < LANGUAGE_PANEL_ROWS; lane++)
            sum += sums[lane];

        float scale = 1.0f / __builtin_sqrtf(sum / (float) width + (float) pass->normEpsilon);

        for (int64_t i = 0; i < width; i++)
            to[i] = from[i] * scale * weights[i];
    }
}

// Matrix

static void quantizeInput(const LanguageForwardArgumentStruct *pass, const float *restrict in, int64_t columnCount,
                          int64_t tokenCount) {

    int64_t groupCount = columnCount / LANGUAGE_GROUP_WIDTH;

    for (int64_t token = 0; token < tokenCount; token++)
        for (int64_t group = 0; group < groupCount; group++) {

            int64_t slot = token * groupCount + group;
            int8_t *restrict quantized = pass->quantized + slot * LANGUAGE_GROUP_WIDTH;
            int32_t sum = 0;

            pass->quantizedScales[slot] =
                quantize(in + token * columnCount + group * LANGUAGE_GROUP_WIDTH, quantized, LANGUAGE_GROUP_WIDTH);

            for (int64_t i = 0; i < LANGUAGE_GROUP_WIDTH; i++)
                sum += quantized[i];

            pass->quantizedSums[slot] = sum * LANGUAGE_WEIGHT_BIAS;
        }
}

static void multiplyPanel(const LanguagePanelBlockStruct *restrict blocks, const float *restrict rowScales,
                          const int8_t *restrict quantized, const float *restrict scales,
                          const int32_t *restrict biases, int64_t groupCount, float *restrict out) {

    float totals[LANGUAGE_PANEL_ROWS] = {0.0f};

    for (int64_t group = 0; group < groupCount; group++) {

        const LanguagePanelBlockStruct *restrict block = blocks + group;
        const int8_t *restrict columns = quantized + group * LANGUAGE_GROUP_WIDTH;
        uint16_t sums[LANGUAGE_PANEL_ROWS] = {0};
        uint16_t bias = (uint16_t) biases[group];
        float scale = scales[group];

        for (int64_t pair = 0; pair < LANGUAGE_GROUP_PAIRS; pair++) {

            uint16_t low = (uint16_t) columns[pair];
            uint16_t high = (uint16_t) columns[pair + LANGUAGE_GROUP_PAIRS];

            for (int64_t row = 0; row < LANGUAGE_PANEL_ROWS; row++) {
                uint16_t weights = block->weights[pair][row];
                uint16_t lowWeight = weights & LANGUAGE_NIBBLE_MASK;
                uint16_t highWeight = weights >> LANGUAGE_NIBBLE_BITS;
                sums[row] += (uint16_t) (lowWeight * low) + (uint16_t) (highWeight * high);
            }
        }

        for (int64_t row = 0; row < LANGUAGE_PANEL_ROWS; row++)
            totals[row] += (float) (int16_t) (uint16_t) (sums[row] - bias) * (float) block->scaleShares[row] * scale;
    }

    for (int64_t row = 0; row < LANGUAGE_PANEL_ROWS; row++)
        out[row] = totals[row] * rowScales[row] * SCALE_SHARE_UNIT;
}

static void multiply(const LanguageForwardArgumentStruct *pass, int64_t tensor, const float *restrict in,
                     float *restrict out, int64_t rowCount, int64_t columnCount, int64_t tokenCount) {

    const float *restrict rowScales = (const float *) (intptr_t) pass->tensors[tensor];
    const LanguagePanelBlockStruct *restrict blocks = (const LanguagePanelBlockStruct *) (rowScales + rowCount);
    int64_t groupCount = columnCount / LANGUAGE_GROUP_WIDTH;

    quantizeInput(pass, in, columnCount, tokenCount);

    for (int64_t row = 0; row < rowCount; row += LANGUAGE_PANEL_ROWS)
        for (int64_t token = 0; token < tokenCount; token++)
            multiplyPanel(blocks + row / LANGUAGE_PANEL_ROWS * groupCount, rowScales + row,
                          pass->quantized + token * columnCount, pass->quantizedScales + token * groupCount,
                          pass->quantizedSums + token * groupCount, groupCount, out + token * rowCount + row);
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

static void rotate(const LanguageForwardArgumentStruct *pass, float *restrict head, int64_t position) {

    int64_t half = pass->headWidth / LANGUAGE_ROTATION_AXES;
    const float *restrict cosines = pass->cosines + position * half;
    const float *restrict sines = pass->sines + position * half;
    float *restrict upper = head + half;

    for (int64_t i = 0; i < half; i++) {

        float a = head[i];
        float b = upper[i];

        head[i] = a * cosines[i] - b * sines[i];
        upper[i] = b * cosines[i] + a * sines[i];
    }
}

static int32_t dot(const int8_t *restrict a, const int8_t *restrict b, int64_t count) {

    int32_t sum = 0;

    for (int64_t i = 0; i < count; i++)
        sum += (int32_t) a[i] * (int32_t) b[i];

    return sum;
}

static void remember(const LanguageForwardArgumentStruct *pass, int64_t layer) {

    int64_t headWidth = pass->headWidth;
    int64_t keyHeadCount = pass->keyHeadCount;

    for (int64_t token = 0; token < pass->tokenCount; token++)
        for (int64_t head = 0; head < keyHeadCount; head++) {

            int64_t position = pass->position + token;
            int64_t slot = (layer * keyHeadCount + head) * pass->contextLength + position;
            float *restrict key = pass->keyScratch + (token * keyHeadCount + head) * headWidth;

            rotate(pass, key, position);

            pass->keyScales[slot] = quantize(key, pass->keys + slot * headWidth, headWidth);
            pass->valueScales[slot] = quantize(pass->valueScratch + (token * keyHeadCount + head) * headWidth,
                                               pass->values + slot * headWidth, headWidth);
        }
}

static void attendHead(const LanguageForwardArgumentStruct *pass, int64_t layer, int64_t token, int64_t head,
                       float *restrict out) {

    int64_t headWidth = pass->headWidth;
    int64_t count = pass->position + token + 1;
    int64_t keyHead = head / (pass->headCount / pass->keyHeadCount);
    int64_t start = (layer * pass->keyHeadCount + keyHead) * pass->contextLength;
    const int8_t *restrict keys = pass->keys + start * headWidth;
    const int8_t *restrict values = pass->values + start * headWidth;
    const float *restrict keyScales = pass->keyScales + start;
    const float *restrict valueScales = pass->valueScales + start;
    float *restrict attention = pass->attention;
    float *restrict query = pass->queries + (token * pass->headCount + head) * headWidth;
    int8_t *restrict quantized = pass->quantized;

    rotate(pass, query, pass->position + token);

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

    normalize(pass, (const float *) (intptr_t) pass->tensors[tensor + LANGUAGE_TENSOR_ATTENTION_NORM], pass->states,
              pass->normed, tokenCount);
    multiply(pass, tensor + LANGUAGE_TENSOR_QUERY, pass->normed, pass->queries, width, width, tokenCount);
    multiply(pass, tensor + LANGUAGE_TENSOR_KEY, pass->normed, pass->keyScratch, keyWidth, width, tokenCount);
    multiply(pass, tensor + LANGUAGE_TENSOR_VALUE, pass->normed, pass->valueScratch, keyWidth, width, tokenCount);
    remember(pass, layer);

    for (int64_t token = firstToken; token < tokenCount; token++)
        for (int64_t head = 0; head < pass->headCount; head++)
            attendHead(pass, layer, token, head, pass->gates + token * width + head * pass->headWidth);

    multiply(pass, tensor + LANGUAGE_TENSOR_ATTENTION_OUTPUT, pass->gates + firstToken * width,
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

    normalize(pass, (const float *) (intptr_t) pass->tensors[tensor + LANGUAGE_TENSOR_HIDDEN_NORM], states, normed,
              tokenCount);
    multiply(pass, tensor + LANGUAGE_TENSOR_GATE, normed, gates, hiddenWidth, width, tokenCount);
    multiply(pass, tensor + LANGUAGE_TENSOR_UP, normed, ups, hiddenWidth, width, tokenCount);

    for (int64_t i = 0; i < tokenCount * hiddenWidth; i++)
        ups[i] *= gates[i] / (1.0f + exponential(-gates[i]));

    multiply(pass, tensor + LANGUAGE_TENSOR_DOWN, ups, normed, width, hiddenWidth, tokenCount);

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

    for (int64_t layer = 0; layer < pass->layerCount; layer++) {

        int64_t tensor = layer * LANGUAGE_LAYER_TENSORS;
        int64_t firstToken = layer == pass->layerCount - 1 ? lastToken : 0;

        attend(pass, layer, tensor, firstToken);
        passHidden(pass, tensor, firstToken);
    }

    normalize(pass, (const float *) (intptr_t) pass->tensors[finalNorm], pass->states + lastToken * pass->width,
              pass->normed, 1);
    multiply(pass, embedding, pass->normed, pass->likelihoods, pass->vocabularySize, pass->width, 1);

    return KERNEL_STATUS_SUCCESS;
}
