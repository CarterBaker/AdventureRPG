package application.bootstrap.encounterpipeline.factmanager;

import java.util.function.ToIntFunction;

import application.bootstrap.encounterpipeline.encounter.EncounterFactStruct;
import application.bootstrap.encounterpipeline.encounter.EncounterTurnStruct;
import application.bootstrap.encounterpipeline.encounter.FactReader;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class FactManager extends ManagerPackage {

    /*
     * Owns every fact an encounter may ask about, by the name data calls it by, for the engine lifetime: how each is
     * read and how what it is of is looked up. The facts themselves are declared by FactBranches, those here and any
     * another pipeline makes, in their get(), so all are known before the first encounter is built. link() numbers what
     * a fact is of once every registry has loaded, and isMet() says whether all of a list of facts hold of a turn.
     */

    // Palette
    private Object2IntOpenHashMap<String> factName2FactID;
    private ObjectArrayList<FactReader> factID2FactReader;
    private ObjectArrayList<ToIntFunction<String>> factID2ReferenceResolver;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.factName2FactID = RegistryUtility.createNameIndex();
        this.factID2FactReader = new ObjectArrayList<>();
        this.factID2ReferenceResolver = new ObjectArrayList<>();
        create(PersonFactBranch.class);
        create(PlayerFactBranch.class);
        create(PurseFactBranch.class);
        create(LawFactBranch.class);
        create(MomentFactBranch.class);
        create(EncounterFactBranch.class);
    }

    // Management \\

    void addFact(String factName, FactReader factReader, ToIntFunction<String> referenceResolver) {

        if (factName2FactID.containsKey(factName))
            throwException("Fact '" + factName + "' is declared more than once — every fact needs a name of its own");

        factName2FactID.put(factName, factID2FactReader.size());
        factID2FactReader.add(factReader);
        factID2ReferenceResolver.add(referenceResolver);
    }

    // Link \\

    public void link(EncounterFactStruct[] facts) {
        for (int i = 0; i < facts.length; i++) {

            ToIntFunction<String> referenceResolver = factID2ReferenceResolver.get(facts[i].getFactID());

            facts[i].link(referenceResolver == null
                    ? EngineSetting.REGISTRY_RESERVED_ID
                    : referenceResolver.applyAsInt(facts[i].getReferenceName()));
        }
    }

    // Read \\

    public boolean isMet(EncounterFactStruct[] facts, EncounterTurnStruct encounterTurnStruct) {

        for (int i = 0; i < facts.length; i++)
            if (!facts[i].isMet(read(facts[i], encounterTurnStruct)))
                return false;

        return true;
    }

    private float read(EncounterFactStruct encounterFactStruct, EncounterTurnStruct encounterTurnStruct) {
        return factID2FactReader.get(encounterFactStruct.getFactID())
                .read(encounterTurnStruct, encounterFactStruct.getReference());
    }

    // Accessible \\

    public int getFactIDFromFactName(String factName) {

        if (!factName2FactID.containsKey(factName))
            throwException("No fact is called \"" + factName + "\" — the facts are " + factName2FactID.keySet());

        return factName2FactID.getInt(factName);
    }

    public boolean isOfSomething(int factID) {
        return factID2ReferenceResolver.get(factID) != null;
    }
}
