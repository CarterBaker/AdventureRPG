package application.bootstrap.savepipeline.savemanager;

import java.io.File;

import application.bootstrap.savepipeline.library.SaveLibrary;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.io.FileUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class LibrarySaveBranch extends BranchPackage {

    /*
     * The libraries a player keeps in their saves, for SaveManager, each a
     * folder under the saves. An entry is one file named by its resource
     * name, kept at the top of its library's folder; a library may keep
     * files of other kinds beside its entries (a design's picture and its
     * bake), written into the folder named here. An entry that cannot be read
     * is passed over, and writing one never stops the game.
     */

    // Directory
    private File[] library2Directory;

    // Base \\

    @Override
    protected void create() {

        // Directory
        this.library2Directory = new File[SaveLibrary.VALUES.length];

        for (int i = 0; i < SaveLibrary.VALUES.length; i++)
            library2Directory[i] = new File(internal.path, EngineSetting.SAVE_DIRECTORY + EngineSetting.PATH_SEPARATOR
                    + SaveLibrary.VALUES[i].getDirectory());
    }

    // Read \\

    // Every entry a library keeps, by resource name, sorted
    ObjectArrayList<String> list(SaveLibrary library) {

        File directory = resolveDirectory(library);
        ObjectArrayList<String> names = new ObjectArrayList<>();

        if (!directory.isDirectory())
            return names;

        ObjectArrayList<File> files = FileUtility.collectFilesShallow(directory, EngineSetting.ARPG_FILE_EXTENSIONS);

        for (int i = 0; i < files.size(); i++)
            names.add(FileUtility.getFileName(files.get(i)));

        names.sort(null);

        return names;
    }

    boolean has(SaveLibrary library, String name) {
        return resolveFile(library, name).isFile();
    }

    // An entry as it is kept, null when the library holds none of the name or it cannot be read
    ArpgObjectStruct read(SaveLibrary library, String name) {

        File file = resolveFile(library, name);

        return file.isFile() ? ArpgUtility.tryLoadObject(file) : null;
    }

    // Write \\

    boolean write(SaveLibrary library, String name, ArpgObjectStruct arpg) {

        File file = resolveFile(library, name);

        file.getParentFile().mkdirs();

        return ArpgUtility.tryWriteObject(file, arpg);
    }

    // False when the entry stays
    boolean delete(SaveLibrary library, String name) {

        File file = resolveFile(library, name);

        return !file.isFile() || file.delete();
    }

    // Utility \\

    File resolveDirectory(SaveLibrary library) {
        return library2Directory[library.ordinal()];
    }

    File resolveFile(SaveLibrary library, String name) {
        return ArpgUtility.resolveFile(resolveDirectory(library), name);
    }
}
