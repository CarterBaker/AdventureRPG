package application.bootstrap.languagepipeline.language;

import java.nio.FloatBuffer;
import java.util.concurrent.atomic.AtomicInteger;

import application.bootstrap.languagepipeline.LanguageSetting;
import engine.root.InstancePackage;
import engine.util.memory.BufferUtility;

public class LanguageLearningInstance extends InstancePackage {

    /*
     * One course of learning a language model goes through, from its first talk to its last: the talks in the order
     * they are gone through, round after round, those taught first among the lessons and the rest only rehearsed so
     * nothing known is lost, what the layers below the taught ones make of each, worked out once as they never change,
     * what the model is learning, the running averages each step leans on, and the learners that go through the talks
     * of a step side by side. The main thread reads how far it is and how likely the model finds the words it is taught
     * in the first round and in the last, and may stop it; everything else belongs to LanguageLearnBranch, one step at
     * a time. finish() lets go of all the memory only learning needs.
     */

    // Internal
    private LanguageHandle languageHandle;

    // State
    private volatile LanguageLearningState state;
    private volatile boolean stopped;
    private volatile int learnedCount;
    private AtomicInteger studyingCount;
    private int stepCount;

    // Course
    private LanguageLessonStruct[] lessons;
    private int taughtCount;
    private int[] course;
    private int roundLength;
    private FloatBuffer[] keptStates;
    private int keptTokenCount;

    // Teaching
    private LanguageAdapterStruct languageAdapterStruct;
    private FloatBuffer averages;
    private FloatBuffer squareAverages;
    private LanguageLearnerInstance[] learners;

    // Shares
    private float firstShareTotal;
    private int firstWordCount;
    private float lastShareTotal;
    private int lastWordCount;
    private volatile float firstShare;
    private volatile float lastShare;

    // Constructor \\

    public void constructor(
            LanguageHandle languageHandle,
            LanguageLessonStruct[] lessons,
            int taughtCount,
            int[] course,
            int roundLength) {

        // Internal
        this.languageHandle = languageHandle;

        // State
        this.state = LanguageLearningState.LEARNING;
        this.studyingCount = new AtomicInteger();

        // Course
        this.lessons = lessons;
        this.taughtCount = taughtCount;
        this.course = course;
        this.roundLength = roundLength;
        this.keptStates = new FloatBuffer[lessons.length];

        // Teaching
        this.languageAdapterStruct = new LanguageAdapterStruct(languageHandle, LanguageSetting.LANGUAGE_TAUGHT_LAYERS);
        this.averages = BufferUtility.newFloatBuffer(languageAdapterStruct.getWeights().capacity());
        this.squareAverages = BufferUtility.newFloatBuffer(languageAdapterStruct.getWeights().capacity());
        this.learners = new LanguageLearnerInstance[LanguageSetting.LANGUAGE_LEARNERS];

        languageAdapterStruct.seed();

        for (int i = 0; i < learners.length; i++) {
            learners[i] = create(LanguageLearnerInstance.class);
            learners[i].constructor(languageHandle);
        }
    }

    // Management \\

    public void stop() {
        this.stopped = true;
    }

    public void openStep() {
        studyingCount.set(learners.length);
    }

    public boolean leaveStep() {
        return studyingCount.decrementAndGet() == 0;
    }

    public synchronized void keepStates(int courseIndex, FloatBuffer layerStates, int tokenCount) {

        if (keptTokenCount + tokenCount > LanguageSetting.LANGUAGE_KEPT_TOKENS_MAX)
            return;

        FloatBuffer states = BufferUtility.newFloatBuffer(tokenCount * languageHandle.getWidth());

        states.put(0, layerStates, 0, states.capacity());
        keptStates[course[courseIndex]] = states;
        this.keptTokenCount += tokenCount;
    }

    public synchronized void weigh(int courseIndex, float shareTotal, int wordCount) {

        if (course[courseIndex] >= taughtCount)
            return;

        if (courseIndex < roundLength) {
            this.firstShareTotal += shareTotal;
            this.firstWordCount += wordCount;
            this.firstShare = firstShareTotal / firstWordCount;
        }

        if (courseIndex >= course.length - roundLength) {
            this.lastShareTotal += shareTotal;
            this.lastWordCount += wordCount;
            this.lastShare = lastShareTotal / lastWordCount;
        }
    }

    public void closeStep() {

        this.stepCount++;
        this.learnedCount = Math.min(stepCount * LanguageSetting.LANGUAGE_STEP_TALKS, course.length);
    }

    public void finish(LanguageLearningState state) {

        this.keptStates = null;
        this.averages = null;
        this.squareAverages = null;
        this.learners = null;
        this.state = state;
    }

    // Accessible \\

    public LanguageHandle getLanguageHandle() {
        return languageHandle;
    }

    public LanguageLearningState getState() {
        return state;
    }

    public boolean isStopped() {
        return stopped;
    }

    public int getLearnedCount() {
        return learnedCount;
    }

    public int getStepCount() {
        return stepCount;
    }

    public int getCourseLength() {
        return course.length;
    }

    public LanguageLessonStruct getLesson(int courseIndex) {
        return lessons[course[courseIndex]];
    }

    public FloatBuffer getKeptStates(int courseIndex) {
        return keptStates[course[courseIndex]];
    }

    public LanguageAdapterStruct getAdapters() {
        return languageAdapterStruct;
    }

    public FloatBuffer getAverages() {
        return averages;
    }

    public FloatBuffer getSquareAverages() {
        return squareAverages;
    }

    public LanguageLearnerInstance[] getLearners() {
        return learners;
    }

    public float getFirstShare() {
        return firstShare;
    }

    public float getLastShare() {
        return lastShare;
    }
}
