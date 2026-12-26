package application.bootstrap.rankpipeline.rankmanager;

import java.io.File;

import application.bootstrap.rankpipeline.rank.RankHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class RankLoader extends LoaderPackage {

    /*
     * Scans the rank ARPG directory and loads every rank into RankManager at bootstrap.
     */

    // Internal
    private File root;
    private RankManager rankManager;
    private RankBuilder rankBuilder;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.RANK_PATH);

        FileUtility.verifyDirectory(root, "Rank directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.rankBuilder = create(RankBuilder.class);
    }

    @Override
    protected void get() {
        this.rankManager = get(RankManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<RankHandle> ranks = rankBuilder.build(file);

        for (int i = 0; i < ranks.size(); i++)
            rankManager.addRankHandle(ranks.get(i));
    }
}
