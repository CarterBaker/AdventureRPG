package editor.bootstrap.infopipeline.infomanager;

import java.io.File;

import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoschema.InfoSchemaHandle;
import engine.root.EngineSetting;
import engine.root.LoaderPackage;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class InfoSchemaLoader extends LoaderPackage {

    /*
     * Scans the schema directory and builds every info schema into
     * InfoManager. The manager requests them all at once before its tabs are
     * registered, so the hierarchy always lists every schema.
     */

    // Internal
    private File root;
    private InfoManager infoManager;
    private InfoSchemaBuilder infoSchemaBuilder;

    // Internal \\

    @Override
    protected void scan() {

        this.root = new File(InfoSetting.INFO_SCHEMA_PATH);

        FileUtility.verifyDirectory(root, "Info schema directory not found: " + root.getAbsolutePath());

        ObjectArrayList<File> schemaFiles = FileUtility.collectFiles(root, EngineSetting.ARPG_FILE_EXTENSIONS);

        for (int i = 0; i < schemaFiles.size(); i++)
            queueFile(schemaFiles.get(i));
    }

    @Override
    protected void create() {
        this.infoSchemaBuilder = create(InfoSchemaBuilder.class);
    }

    @Override
    protected void get() {
        this.infoManager = get(InfoManager.class);
    }

    // Load \\

    @Override
    protected void load(File file) {

        String schemaName = FileUtility.getPathWithFileNameWithoutExtension(root, file);
        InfoSchemaHandle infoSchemaHandle = infoSchemaBuilder.build(file, schemaName);

        infoManager.addSchema(infoSchemaHandle);
    }
}
