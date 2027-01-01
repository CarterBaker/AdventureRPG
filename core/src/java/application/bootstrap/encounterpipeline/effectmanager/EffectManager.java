package application.bootstrap.encounterpipeline.effectmanager;

import java.util.function.ToIntFunction;

import application.bootstrap.encounterpipeline.encounter.EffectAct;
import application.bootstrap.encounterpipeline.encounter.EncounterEffectStruct;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class EffectManager extends ManagerPackage {

    /*
     * Owns every effect an encounter may bring about, by the name data calls it by, for the engine lifetime: how each
     * is carried out and how what it is of is looked up. The effects themselves are declared by EffectBranches, those
     * here and any another pipeline makes, in their get(), so all are known before the first encounter is built. link()
     * numbers what an effect is of once every registry has loaded, and act() carries a list of them out on a turn.
     */

    // Palette
    private Object2IntOpenHashMap<String> effectName2EffectID;
    private ObjectArrayList<EffectAct> effectID2EffectAct;
    private ObjectArrayList<ToIntFunction<String>> effectID2ReferenceResolver;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.effectName2EffectID = RegistryUtility.createNameIndex();
        this.effectID2EffectAct = new ObjectArrayList<>();
        this.effectID2ReferenceResolver = new ObjectArrayList<>();
        create(RegardEffectBranch.class);
        create(PurseEffectBranch.class);
        create(LawEffectBranch.class);
        create(ActionEffectBranch.class);
    }

    // Management \\

    void addEffect(String effectName, EffectAct effectAct, ToIntFunction<String> referenceResolver) {

        if (effectName2EffectID.containsKey(effectName))
            throwException("Effect '" + effectName
                    + "' is declared more than once — every effect needs a name of its own");

        effectName2EffectID.put(effectName, effectID2EffectAct.size());
        effectID2EffectAct.add(effectAct);
        effectID2ReferenceResolver.add(referenceResolver);
    }

    // Link \\

    public void link(EncounterEffectStruct[] effects) {
        for (int i = 0; i < effects.length; i++) {

            ToIntFunction<String> referenceResolver = effectID2ReferenceResolver.get(effects[i].getEffectID());

            effects[i].link(referenceResolver == null
                    ? EngineSetting.REGISTRY_RESERVED_ID
                    : referenceResolver.applyAsInt(effects[i].getReferenceName()));
        }
    }

    // Act \\

    public void act(EncounterEffectStruct[] effects, EncounterTurnStruct encounterTurnStruct) {
        for (int i = 0; i < effects.length; i++)
            effectID2EffectAct.get(effects[i].getEffectID())
                    .act(encounterTurnStruct, effects[i].getReference(), effects[i].getAmount());
    }

    // Accessible \\

    public int getEffectIDFromEffectName(String effectName) {

        if (!effectName2EffectID.containsKey(effectName))
            throwException("No effect is called \"" + effectName + "\" — the effects are "
                    + effectName2EffectID.keySet());

        return effectName2EffectID.getInt(effectName);
    }

    public boolean isOfSomething(int effectID) {
        return effectID2ReferenceResolver.get(effectID) != null;
    }
}
