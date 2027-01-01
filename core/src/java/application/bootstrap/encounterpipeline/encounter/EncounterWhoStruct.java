package application.bootstrap.encounterpipeline.encounter;

import application.bootstrap.entitypipeline.npc.NpcHandle;
import engine.root.StructPackage;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class EncounterWhoStruct extends StructPackage {

    /*
     * Whom an encounter may come of, as far as what a being is settles it: the kinds of people and the professions it
     * comes of, any of them when none is named, the kinds it never comes of, and the ages it comes of.
     */

    // Kinds
    private final ObjectOpenHashSet<String> npcNames;
    private final ObjectOpenHashSet<String> excludedNpcNames;
    private final ObjectOpenHashSet<String> professionNames;

    // Age
    private final EncounterAge encounterAge;

    // Constructor \\

    public EncounterWhoStruct(
            String[] npcNames,
            String[] excludedNpcNames,
            String[] professionNames,
            EncounterAge encounterAge) {

        // Kinds
        this.npcNames = new ObjectOpenHashSet<>(npcNames);
        this.excludedNpcNames = new ObjectOpenHashSet<>(excludedNpcNames);
        this.professionNames = new ObjectOpenHashSet<>(professionNames);

        // Age
        this.encounterAge = encounterAge;
    }

    // Accessible \\

    public boolean admits(NpcHandle npcHandle, String professionName) {
        return !excludedNpcNames.contains(npcHandle.getNpcName())
                && (npcNames.isEmpty() && professionNames.isEmpty()
                        || npcNames.contains(npcHandle.getNpcName())
                        || professionNames.contains(professionName));
    }

    public boolean admits(boolean young) {
        return encounterAge.admits(young);
    }

    public ObjectOpenHashSet<String> getNpcNames() {
        return npcNames;
    }

    public ObjectOpenHashSet<String> getExcludedNpcNames() {
        return excludedNpcNames;
    }

    public ObjectOpenHashSet<String> getProfessionNames() {
        return professionNames;
    }
}
