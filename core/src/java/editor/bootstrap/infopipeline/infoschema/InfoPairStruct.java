package editor.bootstrap.infopipeline.infoschema;

import engine.root.EngineSetting;
import engine.root.StructPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class InfoPairStruct extends StructPackage {

    /*
     * How one entry stands for many names the game makes of it, as a kind of
     * two-sided block does: every name in its first list with every name in
     * its second, the first, the entry's own name and the second joined in
     * that order. An entry without the first list stands for its own name.
     */

    // Lists
    private final String firstKey;
    private final String secondKey;

    // Joins
    private final String nameJoin;
    private final String secondJoin;

    // Constructor \\

    public InfoPairStruct(String firstKey, String secondKey, String nameJoin, String secondJoin) {

        // Lists
        this.firstKey = firstKey;
        this.secondKey = secondKey;

        // Joins
        this.nameJoin = nameJoin;
        this.secondJoin = secondJoin;
    }

    // Names \\

    public void addNames(ArpgObjectStruct entryArpg, String entryName, ObjectArrayList<String> names) {

        ObjectArrayList<String> firstNames = collectFirstNames(entryArpg);

        for (int i = 0; i < firstNames.size(); i++)
            addNamesOfFirst(entryArpg, entryName, firstNames.get(i), names);
    }

    public ObjectArrayList<String> collectFirstNames(ArpgObjectStruct entryArpg) {

        ArpgArrayStruct firstsArpg = entryArpg.getAsArray(firstKey);
        ObjectArrayList<String> firstNames = new ObjectArrayList<>(firstsArpg.size());

        for (int i = 0; i < firstsArpg.size(); i++)
            if (firstsArpg.get(i).isValue())
                firstNames.add(toLocalName(firstsArpg.get(i).getAsString()));

        return firstNames;
    }

    public void addNamesOfFirst(
            ArpgObjectStruct entryArpg,
            String entryName,
            String firstName,
            ObjectArrayList<String> names) {

        ArpgArrayStruct secondsArpg = entryArpg.getAsArray(secondKey);

        for (int i = 0; i < secondsArpg.size(); i++)
            if (secondsArpg.get(i).isValue())
                names.add(firstName + nameJoin + entryName + secondJoin
                        + toLocalName(secondsArpg.get(i).getAsString()));
    }

    private String toLocalName(String name) {
        return name.substring(name.lastIndexOf(EngineSetting.PATH_SEPARATOR) + 1);
    }

    // Accessible \\

    public boolean isPaired(ArpgObjectStruct entryArpg) {
        return entryArpg.has(firstKey) && entryArpg.get(firstKey).isArray()
                && entryArpg.has(secondKey) && entryArpg.get(secondKey).isArray();
    }
}
