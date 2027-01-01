package editor.bootstrap.languagetrainerpipeline.talkmanager;

import java.io.File;

import editor.bootstrap.languagetrainerpipeline.LanguageTrainerSetting;
import editor.bootstrap.languagetrainerpipeline.talk.TalkCourseStruct;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class TalkLoader extends LoaderPackage {

    /*
     * Reads every training talk in the talk directory whenever TalkManager asks for them, new files among them. Nothing
     * is queued at bootstrap: talks are only ever wanted by a training, which reads them on its own threads.
     */

    // Internal
    private TalkBuilder internalTalkBuilder;

    // File Registry
    private File root;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(LanguageTrainerSetting.TALK_PATH);

        FileUtility.verifyDirectory(root, "Talk directory not found: " + root.getAbsolutePath());
    }

    @Override
    protected void create() {
        this.internalTalkBuilder = create(TalkBuilder.class);
    }

    @Override
    protected boolean persists() {
        return true;
    }

    // Load \\

    TalkCourseStruct gather() {

        TalkCourseStruct talkCourseStruct = new TalkCourseStruct();
        ObjectArrayList<File> files = FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS);

        for (int i = 0; i < files.size(); i++)
            internalTalkBuilder.build(files.get(i), talkCourseStruct);

        return talkCourseStruct;
    }
}
