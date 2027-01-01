#ifndef ARPG_LANGUAGE_LEARN_UTILITY_H
#define ARPG_LANGUAGE_LEARN_UTILITY_H

#include <stdint.h>

#include "application/bootstrap/languagepipeline/languagemanager/LanguageMatrixUtility.h"
#include "application/kernel/kernelpipeline/kernelmanager/KernelUtility.h"

/*
 * What one talk teaches the adapters of a language model's last layers. The
 * states the layers below hand on are read, passed through the layers taught,
 * and held against the word that truly came next wherever one is to be learned;
 * how each adapter would have to change for those words to come likelier is
 * added to its gradients, laid out as the adapters are. LanguageLearnBranch
 * writes the argument slots in exactly the order LanguageLearnArgumentStruct
 * lists them; every buffer is the caller's and sized on the Java side before
 * the call. A token that nothing is learned from has a target below nought.
 */

typedef struct {

    // Shape
    int64_t layerCount;
    int64_t firstLayer;
    int64_t width;
    int64_t hiddenWidth;
    int64_t headCount;
    int64_t keyHeadCount;
    int64_t headWidth;
    int64_t vocabularySize;
    double normEpsilon;

    // Weights
    const int64_t *tensors;
    const int64_t *adapters;
    const int64_t *gradients;
    int64_t rank;

    // Rotation
    const float *cosines;
    const float *sines;

    // Talk
    float *layerStates;
    const int32_t *targets;
    int64_t tokenCount;

    // Results
    float *losses;

    // Scratch
    float *states;
    float *normed;
    float *middle;
    float *middleNormed;
    float *queries;
    float *keys;
    float *values;
    float *attention;
    float *gathered;
    float *gates;
    float *ups;
    float *hidden;
    float *stateGradients;
    float *normedGradients;
    float *queryGradients;
    float *keyGradients;
    float *valueGradients;
    float *hiddenGradients;
    float *likelihoods;
    LanguageMatrixScratchStruct scratch;
} LanguageLearnArgumentStruct;

KERNEL(LanguageLearn);

#endif
