#ifndef ARPG_LANGUAGE_MATRIX_UTILITY_H
#define ARPG_LANGUAGE_MATRIX_UTILITY_H

#include <stdint.h>

#include "application/kernel/kernelpipeline/kernelmanager/KernelUtility.h"

/*
 * The arithmetic every pass through a language model is made of, shared by the
 * kernels that run one and learn from one. A weight matrix is its row scales,
 * one float a row, then panels of LANGUAGE_PANEL_ROWS rows. A panel is one
 * block for every LANGUAGE_GROUP_WIDTH columns: a signed sixteen-bit share of
 * the row scale for each row, then the four-bit weights column pair by column
 * pair, the first half of the group's columns in the low nibbles and the second
 * half in the high.
 *
 * An adapter is what a matrix was taught on top of its weights: rank rows as
 * long as the matrix's columns, then rank columns as long as its rows, each
 * laid end to end. A matrix without one has a null address in the table.
 */

// Matrix Layout
#define LANGUAGE_PANEL_ROWS 16
#define LANGUAGE_GROUP_WIDTH 32
#define LANGUAGE_GROUP_PAIRS 16
#define LANGUAGE_WEIGHT_BIAS 8
#define LANGUAGE_NIBBLE_BITS 4
#define LANGUAGE_NIBBLE_MASK 15

// Rotation
#define LANGUAGE_ROTATION_AXES 2

// Layer Tensors
#define LANGUAGE_TENSOR_ATTENTION_NORM 0
#define LANGUAGE_TENSOR_QUERY 1
#define LANGUAGE_TENSOR_KEY 2
#define LANGUAGE_TENSOR_VALUE 3
#define LANGUAGE_TENSOR_ATTENTION_OUTPUT 4
#define LANGUAGE_TENSOR_HIDDEN_NORM 5
#define LANGUAGE_TENSOR_GATE 6
#define LANGUAGE_TENSOR_UP 7
#define LANGUAGE_TENSOR_DOWN 8
#define LANGUAGE_LAYER_TENSORS 9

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

// Quantization
#define QUANTIZED_MAX 127.0f
#define ROUNDING 0.5f
#define SCALE_SHARE_UNIT (1.0f / 32767.0f)

// Panel Block
typedef struct {
    int16_t scaleShares[LANGUAGE_PANEL_ROWS];
    uint8_t weights[LANGUAGE_GROUP_PAIRS][LANGUAGE_PANEL_ROWS];
} LanguagePanelBlockStruct;

// Scratch
typedef struct {
    int8_t *quantized;
    float *quantizedScales;
    int32_t *quantizedSums;
} LanguageMatrixScratchStruct;

typedef union {
    int32_t bits;
    float value;
} FloatBitsStruct;

static inline float exponential(float x) {

    float clamped = x < -EXP_LIMIT ? -EXP_LIMIT : (x > EXP_LIMIT ? EXP_LIMIT : x);
    float turns = clamped * EXP_LOG2_E;
    int32_t whole = (int32_t) (turns + (turns >= 0.0f ? ROUNDING : -ROUNDING));
    float r = clamped - (float) whole * EXP_LN2;
    FloatBitsStruct power;

    power.bits = (whole + EXP_BIAS) << EXP_MANTISSA_BITS;

    return power.value * (1.0f + r * (1.0f + r * (EXP_C2 + r * (EXP_C3 + r * (EXP_C4 + r * EXP_C5)))));
}

#define dotProduct KERNEL_SYMBOL(ARPG_, LanguageDotProduct, KERNEL_VARIANT_SUFFIX)
#define findLargest KERNEL_SYMBOL(ARPG_, LanguageFindLargest, KERNEL_VARIANT_SUFFIX)
#define quantize KERNEL_SYMBOL(ARPG_, LanguageQuantize, KERNEL_VARIANT_SUFFIX)
#define normalize KERNEL_SYMBOL(ARPG_, LanguageNormalize, KERNEL_VARIANT_SUFFIX)
#define rotate KERNEL_SYMBOL(ARPG_, LanguageRotate, KERNEL_VARIANT_SUFFIX)
#define multiply KERNEL_SYMBOL(ARPG_, LanguageMultiply, KERNEL_VARIANT_SUFFIX)
#define multiplyAdapter KERNEL_SYMBOL(ARPG_, LanguageMultiplyAdapter, KERNEL_VARIANT_SUFFIX)

float dotProduct(const float *restrict a, const float *restrict b, int64_t count);

float findLargest(const float *restrict in, int64_t count);

float quantize(const float *restrict in, int8_t *restrict out, int64_t count);

void normalize(const float *restrict weights, const float *restrict in, float *restrict out, int64_t width,
               int64_t tokenCount, float epsilon);

void rotate(const float *restrict cosines, const float *restrict sines, float *restrict head, int64_t headWidth);

void multiply(int64_t matrix, const LanguageMatrixScratchStruct *scratch, const float *restrict in,
              float *restrict out, int64_t rowCount, int64_t columnCount, int64_t tokenCount);

void multiplyAdapter(int64_t adapter, int64_t rank, const float *restrict in, float *restrict out, int64_t rowCount,
                     int64_t columnCount, int64_t tokenCount);

#endif
