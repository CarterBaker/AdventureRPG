package application.bootstrap.craftingpipeline.recipemanager;

import java.io.File;

import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;

class RecipeLoader extends LoaderPackage {

    /*
     * Scans the recipe ARPG directory and loads every recipe into
     * RecipeManager, one recipe per file, named by its path below the
     * directory. RecipeManager requests every one in its awake(), so every
     * station's list is whole before the game starts. The directory is
     * optional, so a game may keep no recipe yet.
     */

    // Internal
    private File root;
    private RecipeManager recipeManager;
    private RecipeBuilder internalBuilder;

    // Base \\

    @Override
    protected void create() {
        this.internalBuilder = create(RecipeBuilder.class);
    }

    @Override
    protected void get() {
        this.recipeManager = get(RecipeManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.RECIPE_PATH);

        if (!root.isDirectory())
            return;

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    // Load \\

    @Override
    protected void load(File file) {

        String recipeName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

        recipeManager.addRecipeHandle(internalBuilder.build(file, recipeName));
    }
}
