package application.bootstrap.itempipeline.itemdefinition;

import application.bootstrap.savepipeline.library.SaveLibrary;
import engine.root.StructPackage;

public class ItemBlueprintStruct extends StructPackage {

    /*
     * The design a paper carries: the library it is copied into, the asset it is copied from by its path, and the name
     * it is kept under there.
     */

    // Design
    private final SaveLibrary library;
    private final String sourceName;
    private final String designName;

    // Constructor \\

    public ItemBlueprintStruct(SaveLibrary library, String sourceName, String designName) {

        // Design
        this.library = library;
        this.sourceName = sourceName;
        this.designName = designName;
    }

    // Accessible \\

    public SaveLibrary getLibrary() {
        return library;
    }

    public String getSourceName() {
        return sourceName;
    }

    public String getDesignName() {
        return designName;
    }
}
