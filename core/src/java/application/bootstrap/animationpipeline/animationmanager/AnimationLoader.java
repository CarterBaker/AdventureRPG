package application.bootstrap.animationpipeline.animationmanager;

import java.io.File;

import application.bootstrap.animationpipeline.animation.AnimationClipHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class AnimationLoader extends LoaderPackage {

    /*
     * Scans the animation ARPG directory and loads every clip into
     * AnimationManager. Supports on-demand loading for clips not yet in
     * the palette at runtime, and unregistered preview builds of a clip
     * still being edited.
     */

    // Internal
    private File root;
    private AnimationManager animationManager;
    private AnimationBuilder animationBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> clipName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.ANIMATION_PATH);
        this.clipName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Animation ARPG directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String clipName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            clipName2File.put(clipName, file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.animationBuilder = create(AnimationBuilder.class);
    }

    @Override
    protected void get() {
        this.animationManager = get(AnimationManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        String clipName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        AnimationClipHandle animationClipHandle = animationBuilder.build(file, clipName);

        if (animationClipHandle == null)
            throwException("Failed to build animation clip from: " + file.getAbsolutePath());

        animationManager.addClip(clipName, animationClipHandle);
    }

    // On-Demand \\

    void registerFile(String name, File file) {
        clipName2File.put(name, file);
    }

    void request(String clipName) {

        File file = clipName2File.get(clipName);

        if (file == null)
            throwException("On-demand animation load failed — not found in scan registry: \"" + clipName + "\"");

        request(file);
    }

    // Preview \\

    AnimationClipHandle buildPreview(String clipName, ArpgObjectStruct clipArpg) {
        return animationBuilder.build(clipArpg, clipName, clipName);
    }
}