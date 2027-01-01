package application.bootstrap.menupipeline.fontmanager;

import java.io.File;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.font.FontHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;

class FontLoader extends LoaderPackage {

    /*
     * Scans the fonts directory for TTF/OTF files and loads each one into FontManager via FontBuilder. Font name is
     * derived from the file stem. No ARPG config — size, material, and charset fall back to MenuSetting defaults.
     * A file named for another with Italic after it is that font's italic and is built into it. Supports on-demand
     * loading by font name to file resolution.
     */

    // Internal
    private File root;
    private FontManager fontManager;
    private FontBuilder internalFontBuilder;

    // File Registry
    private Object2ObjectLinkedOpenHashMap<String, File> fontName2File;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(EngineSetting.FONT_PATH);
        this.fontName2File = new Object2ObjectLinkedOpenHashMap<>();

        FileUtility.verifyDirectory(root, "Font directory not found: " + root.getAbsolutePath());

        for (File file : FileUtility.collectFiles(root, EngineSetting.FONT_FILE_EXTENSIONS)) {
            String name = FileUtility.getFileName(file);

            fontName2File.put(name, file);
        }

        for (Object2ObjectMap.Entry<String, File> entry : fontName2File.object2ObjectEntrySet())
            if (!isItalic(entry.getKey()))
                queueFile(entry.getValue());
    }

    @Override
    protected void create() {
        this.internalFontBuilder = create(FontBuilder.class);
    }

    @Override
    protected void get() {
        this.fontManager = get(FontManager.class);
    }

    private boolean isItalic(String name) {
        return name.endsWith(MenuSetting.FONT_ITALIC_SUFFIX) && fontName2File.containsKey(
                name.substring(0, name.length() - MenuSetting.FONT_ITALIC_SUFFIX.length()));
    }

    // Load \\

    @Override
    protected void load(File file) {

        String name = FileUtility.getFileName(file);

        try {
            FontHandle fontHandle = internalFontBuilder.build(
                    name, file, fontName2File.get(name + MenuSetting.FONT_ITALIC_SUFFIX));

            fontManager.addFont(name, fontHandle);
        } catch (RuntimeException e) {
            throwException("Failed to load font: " + file.getAbsolutePath(), e);
        }
    }

    // On-Demand \\

    void request(String fontName) {

        File file = fontName2File.get(fontName);

        if (file == null)
            throwException("On-demand font load failed — not found in scan registry: \"" + fontName + "\"");

        request(file);
    }
}