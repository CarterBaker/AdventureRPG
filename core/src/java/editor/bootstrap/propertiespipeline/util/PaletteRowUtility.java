package editor.bootstrap.propertiespipeline.util;

import java.util.function.Predicate;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import engine.root.EngineUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public final class PaletteRowUtility extends EngineUtility {

    /*
     * The one way a tool lists content in the Palette tab: every entry of a
     * schema as a row named by the entry, its key the entry's name behind
     * the prefix the tool's branch reads it back by, the entry chosen marked,
     * or only the entries a filter keeps where a tool takes some of a schema.
     */

    // Internal
    private static final Predicate<InfoEntryStruct> EVERY_ENTRY = entry -> true;

    // Rows \\

    public static void addEntryRows(
            InfoManager infoManager,
            ObjectArrayList<CharacterViewRowStruct> rows,
            String schemaName,
            String prefix,
            String chosen) {
        addEntryRows(infoManager, rows, schemaName, prefix, chosen, EVERY_ENTRY);
    }

    public static void addEntryRows(
            InfoManager infoManager,
            ObjectArrayList<CharacterViewRowStruct> rows,
            String schemaName,
            String prefix,
            String chosen,
            Predicate<InfoEntryStruct> filter) {

        ObjectArrayList<InfoEntryStruct> entries = infoManager.getEntries(schemaName);

        for (int i = 0; i < entries.size(); i++) {

            InfoEntryStruct infoEntryStruct = entries.get(i);

            if (!filter.test(infoEntryStruct))
                continue;

            String name = infoEntryStruct.getEntryName();

            rows.add(CharacterViewRowStruct.item(prefix + name, name, name.equals(chosen)));
        }
    }
}
