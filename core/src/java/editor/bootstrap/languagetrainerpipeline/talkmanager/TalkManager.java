package editor.bootstrap.languagetrainerpipeline.talkmanager;

import application.bootstrap.languagepipeline.LanguageSetting;
import application.kernel.threadpipeline.thread.ThreadHandle;
import application.kernel.threadpipeline.threadmanager.ThreadManager;
import editor.bootstrap.languagetrainerpipeline.talk.TalkCourseStruct;
import engine.root.ManagerPackage;

public class TalkManager extends ManagerPackage {

    /*
     * Hands out the training talks: the conversations the language model was made from, kept as files anybody can read
     * and change, and those written since. Nothing holds on to them; request() has them all read anew on the learning
     * threads each time the model is trained, so what was just changed is what is taught, and take() hands them over
     * once, when they are read.
     */

    // Internal
    private ThreadManager threadManager;
    private ThreadHandle threadHandle;

    // State
    private volatile TalkCourseStruct talkCourseStruct;

    // Internal \\

    @Override
    protected void create() {
        create(TalkLoader.class);
    }

    @Override
    protected void get() {

        // Internal
        this.threadManager = get(ThreadManager.class);
        this.threadHandle = threadManager.getThreadHandleFromThreadName(LanguageSetting.LANGUAGE_LEARNING_THREAD_NAME);
    }

    // On-Demand \\

    public void request() {

        this.talkCourseStruct = null;
        threadManager.executeAsync(
                threadHandle, () -> this.talkCourseStruct = ((TalkLoader) internalLoader).gather());
    }

    // Accessible \\

    public TalkCourseStruct take() {

        TalkCourseStruct takenTalkCourseStruct = talkCourseStruct;

        this.talkCourseStruct = null;

        return takenTalkCourseStruct;
    }
}
