package application.bootstrap.shoppipeline.shopmanager;

import java.io.File;

import application.bootstrap.shoppipeline.shop.ShopHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

class ShopLoader extends LoaderPackage {

    /*
     * Scans the shop ARPG directory and loads every kind of shop into
     * ShopManager, one to a file, named by its path below the directory.
     * Supports on-demand loading by shop name, and requestAll() so
     * ShopManager completes its palette before any shop stands.
     */

    // Internal
    private File root;
    private ShopManager shopManager;
    private ShopBuilder shopBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> shopName2File;

    // Internal \\

    @Override
    protected void create() {
        this.shopBuilder = create(ShopBuilder.class);
    }

    @Override
    protected void get() {
        this.shopManager = get(ShopManager.class);
    }

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.SHOP_PATH);
        this.shopName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Shop root directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            String shopName = FileUtility.getPathWithFileNameWithoutExtension(root, file);

            shopName2File.put(shopName, file);
            queueFile(file);
        }
    }

    // Load \\

    @Override
    protected void load(File file) {

        String shopName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        ShopHandle shopHandle = shopBuilder.build(file, shopName);

        shopManager.addShopHandle(shopHandle);
    }

    // On-Demand \\

    void request(String shopName) {

        if (shopManager.hasShop(shopName))
            return;

        File file = shopName2File.get(shopName);

        if (file == null)
            throwException("On-demand shop load failed — no file found for: \"" + shopName + "\"");

        request(file);
    }
}
