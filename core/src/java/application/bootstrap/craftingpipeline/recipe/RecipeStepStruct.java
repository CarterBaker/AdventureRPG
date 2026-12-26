package application.bootstrap.craftingpipeline.recipe;

import application.bootstrap.craftingpipeline.worktype.WorkTypeHandle;
import application.bootstrap.itempipeline.itemdefinition.ItemDefinitionHandle;
import engine.root.StructPackage;

public class RecipeStepStruct extends StructPackage {

    /*
     * One step of a recipe: the work it is, and the shapes the piece goes through while it is done, one after another,
     * each an item standing for it. A step without shapes leaves the piece as the last one did.
     */

    // Work
    private final WorkTypeHandle workTypeHandle;

    // Shapes
    private final ItemDefinitionHandle[] shapes;

    // Constructor \\

    public RecipeStepStruct(WorkTypeHandle workTypeHandle, ItemDefinitionHandle[] shapes) {

        // Work
        this.workTypeHandle = workTypeHandle;

        // Shapes
        this.shapes = shapes;
    }

    // Accessible \\

    public WorkTypeHandle getWorkTypeHandle() {
        return workTypeHandle;
    }

    public int getShapeCount() {
        return shapes.length;
    }

    public ItemDefinitionHandle getShape(int index) {
        return shapes[index];
    }
}
