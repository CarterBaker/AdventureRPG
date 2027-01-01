#ifndef ARPG_LANGUAGE_FORWARD_UTILITY_H
#define ARPG_LANGUAGE_FORWARD_UTILITY_H

#include <stdint.h>

#include "application/bootstrap/languagepipeline/languagemanager/LanguageMatrixUtility.h"
#include "application/kernel/kernelpipeline/kernelmanager/KernelUtility.h"

/*
 * One pass of a small transformer language model over the tokens it is given:
 * the tokens are read into the attention memory after the ones already there,
 * and the likelihood of every token that could follow the last is written out.
 * LanguageThinkBranch writes the argument slots in exactly the order
 * LanguageForwardArgumentStruct lists them; every buffer is the caller's and
 * sized on the Java side before the call. The adapters are a table laid out as
 * the tensors are, null where the model was taught nothing. Only the first
 * passedLayerCount layers are passed through; short of all of them, the states
 * they hand on are the result, one for every token.
 */

typedef struct {

    // Shape
    int64_t layerCount;
    int64_t passedLayerCount;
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
    const int64_t *adapters;
    int64_t rank;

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
    LanguageMatrixScratchStruct scratch;
    float *attention;
} LanguageForwardArgumentStruct;

KERNEL(LanguageForward);

#endif
