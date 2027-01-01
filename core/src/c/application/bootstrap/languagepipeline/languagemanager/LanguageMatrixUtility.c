#include <stdint.h>

#include "application/bootstrap/languagepipeline/languagemanager/LanguageMatrixUtility.h"

/*
 * A matrix is multiplied panel by panel with every token of the call inside one
 * panel, so its weights cross memory once a call however many tokens it reads.
 * Inputs are quantized to eight bits a group; a group's sum always fits sixteen
 * bits once the bias is taken off, so the inner loop is sixteen-bit multiplies
 * the auto-vectoriser takes whole.
 */

// Float Bits
#define FLOAT_MAGNITUDE_MASK 0x7FFFFFFF

// Arithmetic

float dotProduct(const float *restrict a, const float *restrict b, int64_t count) {

    float sums[LANGUAGE_PANEL_ROWS] = {0.0f};
    float sum = 0.0f;

    for (int64_t i = 0; i < count; i += LANGUAGE_PANEL_ROWS)
        for (int64_t lane = 0; lane < LANGUAGE_PANEL_ROWS; lane++)
            sums[lane] += a[i + lane] * b[i + lane];

    for (int64_t lane = 0; lane < LANGUAGE_PANEL_ROWS; lane++)
        sum += sums[lane];

    return sum;
}

float findLargest(const float *restrict in, int64_t count) {

    FloatBitsStruct largest = {0};

    for (int64_t i = 0; i < count; i++) {

        FloatBitsStruct value;

        value.value = in[i];
        value.bits &= FLOAT_MAGNITUDE_MASK;
        largest.bits = value.bits > largest.bits ? value.bits : largest.bits;
    }

    return largest.value;
}

float quantize(const float *restrict in, int8_t *restrict out, int64_t count) {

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

void normalize(const float *restrict weights, const float *restrict in, float *restrict out, int64_t width,
               int64_t tokenCount, float epsilon) {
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

        float scale = 1.0f / __builtin_sqrtf(sum / (float) width + epsilon);

        for (int64_t i = 0; i < width; i++)
            to[i] = from[i] * scale * weights[i];
    }
}

// Rotation

void rotate(const float *restrict cosines, const float *restrict sines, float *restrict head, int64_t headWidth) {

    int64_t half = headWidth / LANGUAGE_ROTATION_AXES;
    float *restrict upper = head + half;

    for (int64_t i = 0; i < half; i++) {

        float a = head[i];
        float b = upper[i];

        head[i] = a * cosines[i] - b * sines[i];
        upper[i] = b * cosines[i] + a * sines[i];
    }
}

// Matrix

static void quantizeInput(const LanguageMatrixScratchStruct *scratch, const float *restrict in, int64_t columnCount,
                          int64_t tokenCount) {

    int64_t groupCount = columnCount / LANGUAGE_GROUP_WIDTH;

    for (int64_t token = 0; token < tokenCount; token++)
        for (int64_t group = 0; group < groupCount; group++) {

            int64_t slot = token * groupCount + group;
            int8_t *restrict quantized = scratch->quantized + slot * LANGUAGE_GROUP_WIDTH;
            int32_t sum = 0;

            scratch->quantizedScales[slot] =
                quantize(in + token * columnCount + group * LANGUAGE_GROUP_WIDTH, quantized, LANGUAGE_GROUP_WIDTH);

            for (int64_t i = 0; i < LANGUAGE_GROUP_WIDTH; i++)
                sum += quantized[i];

            scratch->quantizedSums[slot] = sum * LANGUAGE_WEIGHT_BIAS;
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

void multiply(int64_t matrix, const LanguageMatrixScratchStruct *scratch, const float *restrict in,
              float *restrict out, int64_t rowCount, int64_t columnCount, int64_t tokenCount) {

    const float *restrict rowScales = (const float *) (intptr_t) matrix;
    const LanguagePanelBlockStruct *restrict blocks = (const LanguagePanelBlockStruct *) (rowScales + rowCount);
    int64_t groupCount = columnCount / LANGUAGE_GROUP_WIDTH;

    quantizeInput(scratch, in, columnCount, tokenCount);

    for (int64_t row = 0; row < rowCount; row += LANGUAGE_PANEL_ROWS)
        for (int64_t token = 0; token < tokenCount; token++)
            multiplyPanel(blocks + row / LANGUAGE_PANEL_ROWS * groupCount, rowScales + row,
                          scratch->quantized + token * columnCount, scratch->quantizedScales + token * groupCount,
                          scratch->quantizedSums + token * groupCount, groupCount, out + token * rowCount + row);
}

// Adapter

void multiplyAdapter(int64_t adapter, int64_t rank, const float *restrict in, float *restrict out, int64_t rowCount,
                     int64_t columnCount, int64_t tokenCount) {

    const float *restrict downs = (const float *) (intptr_t) adapter;
    const float *restrict ups = downs + rank * columnCount;

    if (adapter == 0)
        return;

    for (int64_t token = 0; token < tokenCount; token++)
        for (int64_t i = 0; i < rank; i++) {

            float share = dotProduct(downs + i * columnCount, in + token * columnCount, columnCount);
            const float *restrict up = ups + i * rowCount;
            float *restrict to = out + token * rowCount;

            for (int64_t row = 0; row < rowCount; row++)
                to[row] += share * up[row];
        }
}
