package application.bootstrap.languagepipeline.languagemanager;

import java.nio.FloatBuffer;
import java.util.Random;

import application.bootstrap.languagepipeline.LanguageSetting;
import application.bootstrap.languagepipeline.language.LanguageHandle;
import application.bootstrap.languagepipeline.language.LanguageLearnerInstance;
import application.bootstrap.languagepipeline.language.LanguageLearningInstance;
import application.bootstrap.languagepipeline.language.LanguageLearningState;
import application.bootstrap.languagepipeline.language.LanguageLessonStruct;
import application.bootstrap.languagepipeline.language.LanguageLessonTurnStruct;
import application.kernel.kernelpipeline.kernel.KernelArgumentInstance;
import application.kernel.kernelpipeline.kernelmanager.KernelManager;
import application.kernel.threadpipeline.thread.ThreadHandle;
import application.kernel.threadpipeline.threadmanager.ThreadManager;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LanguageLearnBranch extends BranchPackage {

    /*
     * Async — teaches a language model, for LanguageManager. plan() lays out a course: every lesson once a round for
     * LANGUAGE_LESSON_ROUNDS rounds, each round mixed with at least as many talks it knows already, drawn afresh, so
     * what it learns costs it nothing it knew. The weights themselves never change: what is learned goes into the thin
     * adapters beside the last LANGUAGE_TAUGHT_LAYERS layers. A step goes through LANGUAGE_STEP_TALKS talks, shared out
     * among the learners on the learning threads: each reads its talk through the layers below, only the first time it
     * comes up, has the LanguageLearn kernel work out how the adapters must change for the words that were truly said
     * to come likelier, and the last to leave moves every adapter weight that way by Adam's rule and opens the next
     * step. No thread ever waits on another, so a course only takes what the machine has to spare.
     */

    // Internal
    private LanguageTokenBranch languageTokenBranch;
    private LanguagePassBranch languagePassBranch;
    private LanguageTaughtBranch languageTaughtBranch;
    private KernelManager kernelManager;
    private int languageLearnKernelID;
    private ThreadManager threadManager;
    private ThreadHandle threadHandle;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.languageTokenBranch = get(LanguageTokenBranch.class);
        this.languagePassBranch = get(LanguagePassBranch.class);
        this.languageTaughtBranch = get(LanguageTaughtBranch.class);
        this.kernelManager = get(KernelManager.class);
        this.languageLearnKernelID = kernelManager.getKernelIDFromKernelName(EngineSetting.KERNEL_LANGUAGE_LEARN);
        this.threadManager = get(ThreadManager.class);
        this.threadHandle = threadManager.getThreadHandleFromThreadName(LanguageSetting.LANGUAGE_LEARNING_THREAD_NAME);
    }

    // Course \\

    LanguageLearningInstance plan(
            LanguageHandle languageHandle,
            ObjectArrayList<LanguageLessonStruct> lessons,
            ObjectArrayList<LanguageLessonStruct> knownTalks) {

        Random random = new Random(LanguageSetting.LANGUAGE_COURSE_SEED);
        int taughtCount = lessons.size();
        int rehearsedCount = Math.min(
                Math.max(taughtCount, LanguageSetting.LANGUAGE_REHEARSED_TALKS_MIN), knownTalks.size());
        int poolCount = Math.min(rehearsedCount * LanguageSetting.LANGUAGE_REHEARSED_TURNS, knownTalks.size());
        int roundLength = taughtCount + rehearsedCount;
        LanguageLessonStruct[] courseLessons = new LanguageLessonStruct[taughtCount + poolCount];
        int[] course = new int[roundLength * LanguageSetting.LANGUAGE_LESSON_ROUNDS];
        int[] knownOrder = shuffle(countUp(knownTalks.size()), 0, knownTalks.size(), random);

        for (int i = 0; i < taughtCount; i++)
            courseLessons[i] = lessons.get(i);

        for (int i = 0; i < poolCount; i++)
            courseLessons[taughtCount + i] = knownTalks.get(knownOrder[i]);

        for (int i = 0; i < course.length; i++) {

            int place = i % roundLength;
            int rehearsed = i / roundLength * rehearsedCount + place - taughtCount;

            course[i] = place < taughtCount ? place : taughtCount + rehearsed % poolCount;
        }

        for (int start = 0; start < course.length; start += roundLength)
            shuffle(course, start, roundLength, random);

        LanguageLearningInstance languageLearningInstance = create(LanguageLearningInstance.class);

        languageLearningInstance.constructor(languageHandle, courseLessons, taughtCount, course, roundLength);

        return languageLearningInstance;
    }

    private int[] countUp(int count) {

        int[] order = new int[count];

        for (int i = 0; i < count; i++)
            order[i] = i;

        return order;
    }

    private int[] shuffle(int[] order, int start, int count, Random random) {

        for (int i = count - 1; i > 0; i--) {

            int from = start + random.nextInt(i + 1);
            int moved = order[from];

            order[from] = order[start + i];
            order[start + i] = moved;
        }

        return order;
    }

    // Step \\

    void openStep(LanguageLearningInstance languageLearningInstance) {

        languageLearningInstance.openStep();

        for (int i = 0; i < LanguageSetting.LANGUAGE_LEARNERS; i++) {

            int learner = i;

            threadManager.executeAsync(threadHandle, () -> study(languageLearningInstance, learner));
        }
    }

    private void study(LanguageLearningInstance languageLearningInstance, int learner) {

        LanguageLearnerInstance languageLearnerInstance = languageLearningInstance.getLearners()[learner];
        int start = languageLearningInstance.getStepCount() * LanguageSetting.LANGUAGE_STEP_TALKS;
        int end = Math.min(start + LanguageSetting.LANGUAGE_STEP_TALKS, languageLearningInstance.getCourseLength());

        languageLearnerInstance.clearGradients();

        for (int i = start + learner; i < end && !languageLearningInstance.isStopped();
                i += LanguageSetting.LANGUAGE_LEARNERS)
            study(languageLearningInstance, languageLearnerInstance, i);

        if (languageLearningInstance.leaveStep())
            closeStep(languageLearningInstance);
    }

    private void study(
            LanguageLearningInstance languageLearningInstance,
            LanguageLearnerInstance languageLearnerInstance,
            int courseIndex) {

        LanguageHandle languageHandle = languageLearningInstance.getLanguageHandle();

        writeOut(languageHandle, languageLearningInstance.getLesson(courseIndex), languageLearnerInstance);

        int tokenCount = languageLearnerInstance.layTargets();

        FloatBuffer keptStates = languageLearningInstance.getKeptStates(courseIndex);

        if (keptStates == null) {
            readIn(languageHandle, languageLearnerInstance, tokenCount);
            languageLearningInstance.keepStates(courseIndex, languageLearnerInstance.getLayerStates(), tokenCount);
        } else
            languageLearnerInstance.getLayerStates().put(0, keptStates, 0, keptStates.capacity());

        learn(languageLearningInstance, languageLearnerInstance, tokenCount);
        languageLearnerInstance.weigh(tokenCount);
        languageLearningInstance.weigh(
                courseIndex, languageLearnerInstance.getShareTotal(), languageLearnerInstance.getWordCount());
    }

    private void closeStep(LanguageLearningInstance languageLearningInstance) {

        if (languageLearningInstance.isStopped()) {
            languageLearningInstance.finish(LanguageLearningState.STOPPED);
            return;
        }

        adjust(languageLearningInstance);
        languageLearningInstance.closeStep();

        if (languageLearningInstance.getLearnedCount() < languageLearningInstance.getCourseLength()) {
            openStep(languageLearningInstance);
            return;
        }

        languageTaughtBranch.keep(languageLearningInstance.getLanguageHandle(), languageLearningInstance.getAdapters());
        languageLearningInstance.finish(LanguageLearningState.LEARNED);
    }

    // Talk \\

    private void writeOut(
            LanguageHandle languageHandle,
            LanguageLessonStruct languageLessonStruct,
            LanguageLearnerInstance languageLearnerInstance) {

        IntArrayList tokenIDs = languageLearnerInstance.getTokenIDs();
        LanguageLessonTurnStruct[] turns = languageLessonStruct.getTurns();

        languageLearnerInstance.clearTalk();
        languageTokenBranch.appendOpening(languageHandle, LanguageSetting.LANGUAGE_ROLE_SYSTEM, tokenIDs);
        languageTokenBranch.encode(languageHandle, languageLessonStruct.getCard(), tokenIDs);
        languageTokenBranch.appendClosing(languageHandle, tokenIDs);

        for (int i = 0; i < turns.length; i++)
            writeOut(languageHandle, turns[i], languageLearnerInstance);
    }

    private void writeOut(
            LanguageHandle languageHandle,
            LanguageLessonTurnStruct languageLessonTurnStruct,
            LanguageLearnerInstance languageLearnerInstance) {

        IntArrayList tokenIDs = languageLearnerInstance.getTokenIDs();

        languageTokenBranch.appendOpening(languageHandle, LanguageSetting.LANGUAGE_ROLE_USER, tokenIDs);
        languageTokenBranch.encode(languageHandle, languageLessonTurnStruct.getHeard(), tokenIDs);
        languageTokenBranch.appendClosing(languageHandle, tokenIDs);
        languageTokenBranch.appendOpening(languageHandle, LanguageSetting.LANGUAGE_ROLE_ASSISTANT, tokenIDs);
        languageLearnerInstance.aim(false);
        languageTokenBranch.appendName(languageHandle, languageLessonTurnStruct.getName(), tokenIDs);
        languageLearnerInstance.aim(true);

        if (languageLessonTurnStruct.isSpoken()) {

            languageTokenBranch.appendBrief(languageHandle, languageLessonTurnStruct.getBrief(), tokenIDs);
            languageLearnerInstance.aim(false);
            languageTokenBranch.encode(languageHandle, languageLessonTurnStruct.getSpoken(), tokenIDs);
            tokenIDs.add(languageHandle.getTurnCloseTokenID());
            languageLearnerInstance.aim(true);
            languageTokenBranch.encode(languageHandle, LanguageSetting.LANGUAGE_LINE_BREAK, tokenIDs);
        } else
            languageTokenBranch.appendClosing(languageHandle, tokenIDs);

        languageLearnerInstance.aim(false);
    }

    private void readIn(
            LanguageHandle languageHandle,
            LanguageLearnerInstance languageLearnerInstance,
            int tokenCount) {

        int width = languageHandle.getWidth();

        for (int start = 0; start < tokenCount; start += LanguageSetting.LANGUAGE_PASS_TOKENS) {

            int count = Math.min(tokenCount - start, LanguageSetting.LANGUAGE_PASS_TOKENS);

            languagePassBranch.pass(
                    languageHandle, languageLearnerInstance.getMemory(), languageLearnerInstance.getTokenIDs(), start,
                    count, start, languageHandle.getLayerCount() - LanguageSetting.LANGUAGE_TAUGHT_LAYERS);
            languageLearnerInstance.getLayerStates().put(
                    start * width, languagePassBranch.getStates(), 0, count * width);
        }
    }

    private void learn(
            LanguageLearningInstance languageLearningInstance,
            LanguageLearnerInstance languageLearnerInstance,
            int tokenCount) {

        LanguageHandle languageHandle = languageLearningInstance.getLanguageHandle();
        KernelArgumentInstance kernelArgumentInstance = languageLearnerInstance.getKernelArguments();

        kernelArgumentInstance.reset();
        kernelArgumentInstance.putInt(languageHandle.getLayerCount());
        kernelArgumentInstance.putInt(languageHandle.getLayerCount() - LanguageSetting.LANGUAGE_TAUGHT_LAYERS);
        kernelArgumentInstance.putInt(languageHandle.getWidth());
        kernelArgumentInstance.putInt(languageHandle.getHiddenWidth());
        kernelArgumentInstance.putInt(languageHandle.getHeadCount());
        kernelArgumentInstance.putInt(languageHandle.getKeyHeadCount());
        kernelArgumentInstance.putInt(languageHandle.getHeadWidth());
        kernelArgumentInstance.putInt(languageHandle.getTokenCount());
        kernelArgumentInstance.putFloat(languageHandle.getNormEpsilon());
        kernelArgumentInstance.putBuffer(languageHandle.getTensors());
        kernelArgumentInstance.putBuffer(languageLearningInstance.getAdapters().getTable());
        kernelArgumentInstance.putBuffer(languageLearnerInstance.getGradients().getTable());
        kernelArgumentInstance.putInt(LanguageSetting.LANGUAGE_ADAPTER_RANK);
        kernelArgumentInstance.putBuffer(languageHandle.getCosines());
        kernelArgumentInstance.putBuffer(languageHandle.getSines());
        kernelArgumentInstance.putBuffer(languageLearnerInstance.getLayerStates());
        kernelArgumentInstance.putBuffer(languageLearnerInstance.getTargets());
        kernelArgumentInstance.putInt(tokenCount);
        languageLearnerInstance.putMemory();
        kernelManager.invoke(languageLearnKernelID, kernelArgumentInstance);
    }

    // Adjust \\

    private void adjust(LanguageLearningInstance languageLearningInstance) {

        FloatBuffer gradients = gather(languageLearningInstance.getLearners());
        FloatBuffer weights = languageLearningInstance.getAdapters().getWeights();
        FloatBuffer averages = languageLearningInstance.getAverages();
        FloatBuffer squareAverages = languageLearningInstance.getSquareAverages();
        float scale = resolveScale(gradients, languageLearningInstance.getLearners());
        int step = languageLearningInstance.getStepCount() + 1;
        float keep = LanguageSetting.LANGUAGE_AVERAGE_KEEP;
        float squareKeep = LanguageSetting.LANGUAGE_SQUARE_AVERAGE_KEEP;
        float rate = resolveRate(languageLearningInstance) / (1f - (float) Math.pow(keep, step));
        float squareCorrection = 1f / (1f - (float) Math.pow(squareKeep, step));

        for (int i = 0; i < weights.capacity(); i++) {

            float gradient = gradients.get(i) * scale;
            float average = averages.get(i) * keep + gradient * (1f - keep);
            float squareAverage = squareAverages.get(i) * squareKeep + gradient * gradient * (1f - squareKeep);

            averages.put(i, average);
            squareAverages.put(i, squareAverage);
            weights.put(i, weights.get(i) - rate * average / ((float) Math.sqrt(squareAverage * squareCorrection)
                    + LanguageSetting.LANGUAGE_LEARN_EPSILON));
        }
    }

    private FloatBuffer gather(LanguageLearnerInstance[] learners) {

        FloatBuffer gradients = learners[0].getGradients().getWeights();

        for (int learner = 1; learner < learners.length; learner++) {

            FloatBuffer learnerGradients = learners[learner].getGradients().getWeights();

            for (int i = 0; i < gradients.capacity(); i++)
                gradients.put(i, gradients.get(i) + learnerGradients.get(i));
        }

        return gradients;
    }

    private float resolveScale(FloatBuffer gradients, LanguageLearnerInstance[] learners) {

        int wordCount = 0;
        double squareTotal = 0d;

        for (int i = 0; i < learners.length; i++)
            wordCount += learners[i].getGatheredWordCount();

        for (int i = 0; i < gradients.capacity(); i++)
            squareTotal += (double) gradients.get(i) * gradients.get(i);

        float length = (float) Math.sqrt(squareTotal) / wordCount;

        return Math.min(1f, LanguageSetting.LANGUAGE_GRADIENT_LENGTH_MAX / length) / wordCount;
    }

    private float resolveRate(LanguageLearningInstance languageLearningInstance) {

        float progress = (float) languageLearningInstance.getLearnedCount()
                / languageLearningInstance.getCourseLength();
        float warmth = Math.min(
                1f, (languageLearningInstance.getStepCount() + 1f) / LanguageSetting.LANGUAGE_WARM_STEPS);

        return LanguageSetting.LANGUAGE_LEARN_RATE * warmth * (1f - progress);
    }
}
