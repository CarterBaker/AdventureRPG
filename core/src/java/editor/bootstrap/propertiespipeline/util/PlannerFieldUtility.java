package editor.bootstrap.propertiespipeline.util;

import editor.bootstrap.charactereditorpipeline.charactereditor.CharacterViewRowStruct;
import editor.bootstrap.infopipeline.infoentry.InfoEntryStruct;
import editor.bootstrap.infopipeline.infomanager.InfoManager;
import editor.bootstrap.propertiespipeline.PropertiesSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.arpg.ArpgValueStruct;

public final class PlannerFieldUtility extends EngineUtility {

    /*
     * The one path every planner's Properties rows read, step, set and show
     * the numbers and choices of the content they design through, the Tree
     * Planner's species and the Layout Planner's layouts and roads alike,
     * straight in the content's Info entry. An edit is the Info Panel's own
     * kind of edit, made through InfoManager.editEntry(), so the file is
     * marked changed, the Info Panel shows the new value and the content is
     * rebuilt live in every window, saved or not. A number moves by whole
     * steps or to a value typed, within its bounds, the two ends of a range
     * never crossing; a choice cycles round its names. A field the file
     * leaves out reads as its fallback and is written in on its first edit.
     * A parameter's group may also name an array of objects, the element
     * given picking which of them it lies in, as the steps of a layout do;
     * no element is given for a group that is an object or the file itself.
     */

    // Rows \\

    public static CharacterViewRowStruct toRow(
            InfoManager infoManager,
            String schemaName,
            String entryName,
            PlannerParameter parameter,
            int element) {

        String text = format(infoManager, schemaName, entryName, parameter, element);

        if (parameter.getChoices() != null)
            return CharacterViewRowStruct.choice(parameter.name(), parameter.getLabel(), text);

        return CharacterViewRowStruct.ranged(
                parameter.name(), parameter.getLabel(), text,
                read(infoManager, schemaName, entryName, parameter, element),
                parameter.getMin(), parameter.getMax(), parameter.getStep());
    }

    public static String format(
            InfoManager infoManager,
            String schemaName,
            String entryName,
            PlannerParameter parameter,
            int element) {

        float value = read(infoManager, schemaName, entryName, parameter, element);

        if (parameter.getChoices() != null)
            return parameter.getChoices().getEnumConstants()[Math.round(value)].name().toLowerCase();

        if (parameter.isWhole())
            return Integer.toString(Math.round(value));

        return String.format(PropertiesSetting.PLANNER_VALUE_FORMAT, value);
    }

    public static Float parse(String text) {
        try {
            float value = Float.parseFloat(text.trim());
            return Float.isFinite(value) ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Read \\

    public static float read(
            InfoManager infoManager,
            String schemaName,
            String entryName,
            PlannerParameter parameter,
            int element) {

        InfoEntryStruct infoEntryStruct = findEntry(infoManager, schemaName, entryName);

        return infoEntryStruct != null ? read(infoEntryStruct.getArpg(), parameter, element) : parameter.getFallback();
    }

    private static float read(ArpgObjectStruct entryArpg, PlannerParameter parameter, int element) {

        ArpgElementStruct field = findField(entryArpg, parameter, element);

        if (field == null || !field.isValue())
            return parameter.getFallback();

        if (parameter.getChoices() != null)
            return findChoice(parameter, field.getAsString());

        return field.getAsFloat();
    }

    private static ArpgElementStruct findField(ArpgObjectStruct entryArpg, PlannerParameter parameter, int element) {

        ArpgObjectStruct group = findGroup(entryArpg, parameter, element);

        if (group == null || !group.has(parameter.getKey()))
            return null;

        ArpgElementStruct field = group.get(parameter.getKey());

        if (!parameter.isRangeEnd())
            return field;

        if (!field.isArray() || field.getAsArray().size() <= parameter.getEnd())
            return null;

        return field.getAsArray().get(parameter.getEnd());
    }

    private static ArpgObjectStruct findGroup(ArpgObjectStruct entryArpg, PlannerParameter parameter, int element) {

        if (parameter.getGroup().isEmpty())
            return entryArpg;

        if (element != EngineSetting.INDEX_NOT_FOUND)
            return ArpgUtility.hasArray(entryArpg, parameter.getGroup())
                    && entryArpg.getAsArray(parameter.getGroup()).size() > element
                    ? entryArpg.getAsArray(parameter.getGroup()).get(element).getAsObject()
                    : null;

        return ArpgUtility.hasObject(entryArpg, parameter.getGroup())
                ? entryArpg.getAsObject(parameter.getGroup())
                : null;
    }

    private static float findChoice(PlannerParameter parameter, String name) {

        Enum<?>[] constants = parameter.getChoices().getEnumConstants();

        for (int i = 0; i < constants.length; i++)
            if (constants[i].name().equalsIgnoreCase(name))
                return i;

        return parameter.getFallback();
    }

    // Step \\

    public static boolean step(
            InfoManager infoManager,
            String schemaName,
            String entryName,
            PlannerParameter parameter,
            int element,
            int steps) {

        if (findEntry(infoManager, schemaName, entryName) == null)
            return false;

        infoManager.editEntry(
                schemaName, entryName, entryName,
                entryArpg -> write(entryArpg, parameter, element, resolveValue(
                        entryArpg, parameter, element,
                        read(entryArpg, parameter, element) + parameter.getStep() * steps)));

        return true;
    }

    public static boolean set(
            InfoManager infoManager,
            String schemaName,
            String entryName,
            PlannerParameter parameter,
            int element,
            float value) {

        if (findEntry(infoManager, schemaName, entryName) == null)
            return false;

        infoManager.editEntry(
                schemaName, entryName, entryName,
                entryArpg -> write(entryArpg, parameter, element, resolveValue(entryArpg, parameter, element, value)));

        return true;
    }

    private static float resolveValue(
            ArpgObjectStruct entryArpg,
            PlannerParameter parameter,
            int element,
            float value) {

        if (parameter.getChoices() != null)
            return Math.floorMod((int) value, parameter.getChoices().getEnumConstants().length);

        value = Math.clamp(value, parameter.getMin(), parameter.getMax());

        if (!parameter.isRangeEnd())
            return value;

        float partner = read(entryArpg, findPartner(parameter), element);

        return parameter.getEnd() == 0 ? Math.min(value, partner) : Math.max(value, partner);
    }

    private static PlannerParameter findPartner(PlannerParameter parameter) {

        PlannerParameter[] parameters = (PlannerParameter[]) ((Enum<?>) parameter).getDeclaringClass()
                .getEnumConstants();

        for (int i = 0; i < parameters.length; i++)
            if (parameters[i] != parameter && parameters[i].isRangeEnd()
                    && parameters[i].getGroup().equals(parameter.getGroup())
                    && parameters[i].getKey().equals(parameter.getKey()))
                return parameters[i];

        return throwException("Planner parameter " + parameter + " has no other end to its range.");
    }

    // Write \\

    private static void write(ArpgObjectStruct entryArpg, PlannerParameter parameter, int element, float value) {

        ArpgObjectStruct group = resolveGroup(entryArpg, parameter, element);

        if (group == null)
            return;

        if (!parameter.isRangeEnd()) {
            group.add(parameter.getKey(), toElement(parameter, value));
            return;
        }

        resolveRange(entryArpg, group, parameter, element).set(parameter.getEnd(), toElement(parameter, value));
    }

    private static ArpgObjectStruct resolveGroup(ArpgObjectStruct entryArpg, PlannerParameter parameter, int element) {

        ArpgObjectStruct group = findGroup(entryArpg, parameter, element);

        if (group != null || element != EngineSetting.INDEX_NOT_FOUND)
            return group;

        group = new ArpgObjectStruct();
        entryArpg.add(parameter.getGroup(), group);

        return group;
    }

    private static ArpgArrayStruct resolveRange(
            ArpgObjectStruct entryArpg,
            ArpgObjectStruct group,
            PlannerParameter parameter,
            int element) {

        ArpgElementStruct field = group.has(parameter.getKey()) ? group.get(parameter.getKey()) : null;

        if (field != null && field.isArray() && field.getAsArray().size() > parameter.getEnd())
            return field.getAsArray();

        PlannerParameter partner = findPartner(parameter);
        PlannerParameter low = parameter.getEnd() == 0 ? parameter : partner;
        PlannerParameter high = parameter.getEnd() == 0 ? partner : parameter;
        ArpgArrayStruct range = new ArpgArrayStruct();

        range.add(toElement(low, read(entryArpg, low, element)));
        range.add(toElement(high, read(entryArpg, high, element)));
        group.add(parameter.getKey(), range);

        return range;
    }

    private static ArpgElementStruct toElement(PlannerParameter parameter, float value) {

        if (parameter.getChoices() != null)
            return new ArpgValueStruct(toChoiceName(parameter, (int) value));

        if (parameter.isWhole())
            return new ArpgValueStruct((long) Math.round(value));

        return new ArpgValueStruct(
                Math.round(value * PropertiesSetting.PLANNER_VALUE_PRECISION)
                        / (double) PropertiesSetting.PLANNER_VALUE_PRECISION);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static String toChoiceName(PlannerParameter parameter, int index) {
        return ArpgUtility.toEnumName((Enum) parameter.getChoices().getEnumConstants()[index]);
    }

    // Utility \\

    private static InfoEntryStruct findEntry(InfoManager infoManager, String schemaName, String entryName) {

        if (entryName == null || !infoManager.hasDocument(schemaName, entryName))
            return null;

        return infoManager.findEntry(schemaName, entryName, entryName);
    }
}
