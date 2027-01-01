package application.bootstrap.kingdompipeline.economymanager;

import java.io.File;

import application.bootstrap.kingdompipeline.KingdomSetting;
import application.bootstrap.kingdompipeline.economy.EconomyHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class EconomyLoader extends LoaderPackage {

    /*
     * Scans the economy ARPG directory and loads every economy into EconomyManager. Each economy's name is mapped to
     * its file during scan, so a name asked for before the bootstrap batch reaches it loads its file on demand.
     */

    // Internal
    private File root;
    private EconomyManager economyManager;
    private EconomyBuilder economyBuilder;

    // File Registry
    private Object2ObjectOpenHashMap<String, File> economyName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.ECONOMY_PATH);
        this.economyName2File = new Object2ObjectOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Economy directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS)) {
            mapNames(file);
            queueFile(file);
        }
    }

    @Override
    protected void create() {
        this.economyBuilder = create(EconomyBuilder.class);
    }

    @Override
    protected void get() {
        this.economyManager = get(EconomyManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        ObjectArrayList<EconomyHandle> economies = economyBuilder.build(file);

        for (int i = 0; i < economies.size(); i++)
            economyManager.addEconomyHandle(economies.get(i));
    }

    // On-Demand \\

    void request(String economyName) {

        File file = economyName2File.get(economyName);

        if (file == null)
            throwException("On-demand economy load failed — no file found for: \"" + economyName + "\"");

        request(file);
    }

    // Scan \\

    private void mapNames(File file) {

        ArpgArrayStruct economyArray = ArpgUtility.validateArray(ArpgUtility.loadObject(file),
                KingdomSetting.ECONOMY_KEY_ECONOMIES);

        for (int i = 0; i < economyArray.size(); i++) {
            ArpgObjectStruct economyArpg = economyArray.get(i).getAsObject();

            economyName2File.put(ArpgUtility.validateString(economyArpg, KingdomSetting.ECONOMY_KEY_NAME), file);
        }
    }
}
