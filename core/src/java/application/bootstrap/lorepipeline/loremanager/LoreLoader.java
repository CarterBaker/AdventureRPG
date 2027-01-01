package application.bootstrap.lorepipeline.loremanager;

import java.io.File;

import application.bootstrap.lorepipeline.lore.LoreHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LoreLoader extends LoaderPackage {

    /*
     * Scans the lore ARPG directory and loads everything written there into LoreManager at bootstrap. One entry may be
     * built again from its tree while it is edited.
     */

    // Internal
    private File root;
    private LoreManager loreManager;
    private LoreBuilder loreBuilder;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.LORE_PATH);

        FileUtility.verifyDirectory(root, "Lore directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS))
            queueFile(file);
    }

    @Override
    protected void create() {
        this.loreBuilder = create(LoreBuilder.class);
    }

    @Override
    protected void get() {
        this.loreManager = get(LoreManager.class);
    }

    // Management \\

    void build(ArpgObjectStruct loreArpg) {
        loreManager.addLoreHandle(loreBuilder.parseLore(loreArpg));
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<LoreHandle> lores = loreBuilder.build(file);

        for (int i = 0; i < lores.size(); i++)
            loreManager.addLoreHandle(lores.get(i));
    }
}
