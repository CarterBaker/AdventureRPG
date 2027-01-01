package application.bootstrap.encounterpipeline.factmanager;

import java.util.function.ToIntFunction;

import application.bootstrap.encounterpipeline.encounter.FactReader;
import engine.root.BranchPackage;

public abstract class FactBranch extends BranchPackage {

    /*
     * One family of facts an encounter asks about, for FactManager. A branch declares each of its facts by the name
     * data calls it by, with the method that reads it, and, for one that is of something, how what it is of is looked
     * up. Any pipeline may create one of its own: declaring is all it takes.
     */

    // Internal
    private FactManager factManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.factManager = get(FactManager.class);
        declare();
    }

    // Management \\

    protected abstract void declare();

    protected final void declare(String factName, FactReader factReader) {
        factManager.addFact(factName, factReader, null);
    }

    protected final void declare(
            String factName,
            FactReader factReader,
            ToIntFunction<String> referenceResolver) {
        factManager.addFact(factName, factReader, referenceResolver);
    }

    protected static float toFact(boolean holds) {
        return holds ? 1f : 0f;
    }
}
