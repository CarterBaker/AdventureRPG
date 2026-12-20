package application.bootstrap.menupipeline.menumanager;

import java.io.File;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.menu.MenuHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class MenuLoader extends LoaderPackage {

    /*
     * Discovers menu ARPG files in scan(), processes one file per load() call — each file may produce multiple
     * MenuHandles — then resolves all deferred element refs in onComplete() once every file has been processed.
     * On-demand: resolves the owning file from the menu name, loads it immediately, then resolves deferred refs for
     * that file.
     */

    // Internal
    private File root;
    private MenuManager menuManager;
    private MenuBuilder internalMenuBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> resourceName2File;
    private Object2ObjectOpenHashMap<String, String> menuName2ResourceName;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.MENU_PATH);
        this.resourceName2File = new Object2ObjectOpenHashMap<>();
        this.menuName2ResourceName = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root,
                "Menu ARPG directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String resourceName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            resourceName2File.put(resourceName, file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.internalMenuBuilder = create(MenuBuilder.class);
    }

    @Override
    protected void get() {
        this.menuManager = get(MenuManager.class);
    }

    @Override
    protected void awake() {
        internalMenuBuilder.init(root);
    }

    // Load \\

    @Override
    protected void load(File file) {

        String filePath = FileUtility.getPathWithFileNameWithoutExtension(root, file);

        try {
            for (MenuHandle menuHandle : internalMenuBuilder.processFile(file, filePath)) {
                menuName2ResourceName.put(menuHandle.getName(), filePath);
                menuManager.addMenu(menuHandle.getName(), menuHandle);
            }
        } catch (RuntimeException e) {
            throwException("Failed to process menu file: " + file.getAbsolutePath(), e);
        }
    }

    @Override
    protected void onComplete() {
        internalMenuBuilder.resolveAllDeferredRefs();
    }

    // On-Demand \\

    void request(String menuName) {

        String resourceName = menuName2ResourceName.get(menuName);

        if (resourceName == null) {
            String prefix = menuName.contains(MenuSetting.MENU_PATH_SEPARATOR)
                    ? menuName.substring(0, menuName.lastIndexOf(MenuSetting.MENU_PATH_SEPARATOR))
                    : menuName;

            for (String rn : resourceName2File.keySet()) {
                if (rn.endsWith(prefix) || rn.equals(prefix)) {
                    resourceName = rn;
                    break;
                }
            }
        }

        if (resourceName == null)
            throwException("On-demand menu load failed — no file found for: \"" + menuName + "\"");

        request(resourceName2File.get(resourceName));
        internalMenuBuilder.resolveAllDeferredRefs();
    }
}