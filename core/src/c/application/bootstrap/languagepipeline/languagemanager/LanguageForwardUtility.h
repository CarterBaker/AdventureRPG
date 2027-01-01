#ifndef ARPG_LANGUAGE_FORWARD_UTILITY_H
#define ARPG_LANGUAGE_FORWARD_UTILITY_H

#include <stdint.h>

#include "application/kernel/kernelpipeline/kernelmanager/KernelUtility.h"

/*
 * One pass of a small transformer language model over the tokens it is given:
 * the tokens are read into the attention memory after the ones already there,
 * and the likelihood of every token that could follow the last is written out.
 * LanguageThinkBranch writes the argument slots in exactly the order
 * LanguageForwardArgumentStruct lists them; every buffer is the caller's and
 * sized on the Java side before the call.
 *
 * A weight matrix is its row scales, one float a row, then panels of
 * LANGUAGE_PANEL_ROWS rows. A panel is one block for every LANGUAGE_GROUP_WIDTH
 * columns: a signed sixteen-bit share of the row scale for each row, then the
 * four-bit weights column pair by column pair, the first half of the group's
 * columns in the low nibbles and the second half in the high.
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

// Panel Block
typedef struct {
    int16_t scaleShares[LANGUAGE_PANEL_ROWS];
    uint8_t weights[LANGUAGE_GROUP_PAIRS][LANGUAGE_PANEL_ROWS];
} LanguagePanelBlockStruct;

typedef struct {

    // Shape
    int64_t layerCount;
    int64_t width;
    int64_t hiddenWidth;
    int64_t headCount;
    int64_t keyHeadCount;
    int64_t headWidth;
    int64_t vocabularySize;
    int64_t contextLength;
    double normEpsilon;

    // Weights
    const int64_t *tensors;

    // Rotation
    const float *cosines;
    const float *sines;

    // Tokens
    const int32_t *tokens;
    int64_t tokenCount;
    int64_t position;

    // Attention Memory
    int8_t *keys;
    float *keyScales;
    int8_t *values;
    float *valueScales;

    // Results
    float *likelihoods;

    // Scratch
    float *states;
    float *normed;
    float *queries;
    float *keyScratch;
    float *valueScratch;
    float *gates;
    float *ups;
    int8_t *quantized;
    float *quantizedScales;
    int32_t *quantizedSums;
    float *attention;
} LanguageForwardArgumentStruct;

KERNEL(LanguageForward);

#endif
