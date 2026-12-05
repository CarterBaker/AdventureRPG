package application.bootstrap.craftingpipeline.drafting;

import engine.root.StructPackage;

public abstract class DraftBlueprintStruct<B extends DraftBlueprintStruct<B>> extends StructPackage {

    /*
     * What every drafting table draws on its sheet, whatever it builds: a
     * ship's blueprint, a structure's drawing. It can copy itself and take on
     * another's whole state, so the shared history keeps whole snapshots, and
     * it carries the name shown for it, typed at the table.
     */

    // Management \\

    // A whole copy, kept by the history as the blueprint stood
    public abstract B copy();

    // Takes on everything another blueprint holds
    public abstract void set(B other);

    public abstract void setDisplayName(String displayName);

    // Accessible \\

    public abstract String getDisplayName();
}
