package application.bootstrap.encounterpipeline.effectmanager;

import java.util.function.ToIntFunction;

import application.bootstrap.encounterpipeline.encounter.EffectAct;
import engine.root.BranchPackage;

public abstract class EffectBranch extends BranchPackage {

    /*
     * One family of effects an encounter brings about, for EffectManager. A branch declares each of its effects by the
     * name data calls it by, with the method that carries out it, and, for one that is of something, how what it is of
     * is looked up. Any pipeline may create one of its own: declaring is all it takes.
     */

    // Internal
    private EffectManager effectManager;

    // Internal \\

    @Override
    protected void get() {

        // Internal
        this.effectManager = get(EffectManager.class);
        declare();
    }

    // Management \\

    protected abstract void declare();

    protected final void declare(String effectName, EffectAct effectAct) {
        effectManager.addEffect(effectName, effectAct, null);
    }

    protected final void declare(
            String effectName,
            EffectAct effectAct,
            ToIntFunction<String> referenceResolver) {
        effectManager.addEffect(effectName, effectAct, referenceResolver);
    }
}
