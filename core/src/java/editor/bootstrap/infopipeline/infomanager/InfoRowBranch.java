package editor.bootstrap.infopipeline.infomanager;

import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.inforow.InfoRowStruct;
import editor.bootstrap.infopipeline.infoschema.InfoFieldStruct;
import editor.bootstrap.infopipeline.util.InfoFieldType;
import editor.bootstrap.infopipeline.util.InfoRowKind;
import editor.bootstrap.propertiespipeline.util.LabelUtility;
import engine.root.BranchPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class InfoRowBranch extends BranchPackage {

    /*
     * Flattens the selected entry into info panel rows. Every schema field of
     * an object is listed under its key read as words, its plain values first
     * and its groups after, each in schema order, an absent optional one as a
     * MISSING row, followed by any keys the schema does not name. A number is
     * a NUMBER row, a boolean, an enum or a name of other content a CHOICE
     * row, anything else typed. Groups list their children beneath them while
     * expanded, and one standing in a list or a map may be duplicated; array
     * elements are labelled by index and, for objects, by their first summary
     * field. A row whose
     * path holds an error, or lies above one, is marked as holding it, and a
     * row the game ignores is marked as ignored.
     */

    // Internal
    private InfoManager infoManager;
    private InfoEditBranch infoEditBranch;
    private InfoChoiceBranch infoChoiceBranch;

    // Rows
    private ObjectOpenHashSet<String> errorPaths;
    private ObjectOpenHashSet<String> ignoredPaths;

    // Internal \\

    @Override
    protected void get() {

        this.infoManager = get(InfoManager.class);
        this.infoEditBranch = get(InfoEditBranch.class);
        this.infoChoiceBranch = get(InfoChoiceBranch.class);
    }

    // Rows \\

    void buildRows(
            ArpgObjectStruct entryArpg,
            InfoFieldStruct rootInfoFieldStruct,
            ObjectOpenHashSet<String> errorPaths,
            ObjectOpenHashSet<String> ignoredPaths,
            ObjectArrayList<InfoRowStruct> rows) {

        this.errorPaths = errorPaths;
        this.ignoredPaths = ignoredPaths;
        addObjectRows(entryArpg, rootInfoFieldStruct, "", 0, rows);
        this.errorPaths = null;
        this.ignoredPaths = null;
    }

    private void addObjectRows(
            ArpgObjectStruct arpg,
            InfoFieldStruct objectInfoFieldStruct,
            String prefix,
            int depth,
            ObjectArrayList<InfoRowStruct> rows) {

        ObjectArrayList<InfoFieldStruct> fields = objectInfoFieldStruct.getFields();

        for (int i = 0; i < fields.size(); i++)
            if (!isGroup(fields.get(i), arpg.get(fields.get(i).getKey())))
                addFieldRows(arpg, objectInfoFieldStruct, fields.get(i), prefix, depth, rows);

        for (int i = 0; i < fields.size(); i++)
            if (isGroup(fields.get(i), arpg.get(fields.get(i).getKey())))
                addFieldRows(arpg, objectInfoFieldStruct, fields.get(i), prefix, depth, rows);

        for (String key : arpg.keySet())
            if (objectInfoFieldStruct.findField(key) == null)
                addValueRows(arpg.get(key), objectInfoFieldStruct, null, false, joinPath(prefix, key), key, depth,
                        rows);
    }

    private void addFieldRows(
            ArpgObjectStruct arpg,
            InfoFieldStruct objectInfoFieldStruct,
            InfoFieldStruct infoFieldStruct,
            String prefix,
            int depth,
            ObjectArrayList<InfoRowStruct> rows) {

        String path = joinPath(prefix, infoFieldStruct.getKey());
        ArpgElementStruct value = arpg.get(infoFieldStruct.getKey());

        if (value == null) {
            rows.add(new InfoRowStruct(
                    path, LabelUtility.toWords(infoFieldStruct.getKey()), depth, InfoRowKind.MISSING, "", Float.NaN,
                    false, false, false, false, errorPaths.contains(path), false));
            return;
        }

        addValueRows(value, objectInfoFieldStruct, infoFieldStruct, false, path,
                LabelUtility.toWords(infoFieldStruct.getKey()), depth, rows);
    }

    private void addValueRows(
            ArpgElementStruct value,
            InfoFieldStruct containerInfoFieldStruct,
            InfoFieldStruct infoFieldStruct,
            boolean inArray,
            String path,
            String label,
            int depth,
            ObjectArrayList<InfoRowStruct> rows) {

        InfoFieldType type =
                infoFieldStruct != null && infoFieldStruct.getType().accepts(value) ? infoFieldStruct.getType()
                : InfoFieldType.RAW;
        boolean removable = infoEditBranch.isRemovable(containerInfoFieldStruct, infoFieldStruct, inArray);

        if (!type.isGroup()) {

            InfoRowKind kind = toValueKind(infoFieldStruct, type);
            float fraction = kind == InfoRowKind.NUMBER ? infoEditBranch.toFraction(infoFieldStruct, value) : Float.NaN;

            String preview = toPreview(value, type);

            rows.add(new InfoRowStruct(
                    path, label, depth, kind,
                    kind == InfoRowKind.CHOICE && preview.isEmpty() ? InfoSetting.INFO_VALUE_NONE : preview,
                    fraction, false, false, removable, false, errorPaths.contains(path), ignoredPaths.contains(path)));
            return;
        }

        boolean expanded = infoManager.isExpanded(path);
        boolean addable =
                type == InfoFieldType.MAP || (type == InfoFieldType.ARRAY && !infoFieldStruct.isFixedLength());
        boolean duplicable = isElement(containerInfoFieldStruct, inArray)
                && infoEditBranch.isDuplicable(containerInfoFieldStruct, inArray);

        rows.add(new InfoRowStruct(
                path, label + toGroupSuffix(type, value), depth, InfoRowKind.GROUP, "", Float.NaN,
                expanded, addable, removable, duplicable, errorPaths.contains(path), ignoredPaths.contains(path)));

        if (expanded)
            addGroupChildren(value, infoFieldStruct, type, path, depth + 1, rows);
    }

    private void addGroupChildren(
            ArpgElementStruct value,
            InfoFieldStruct infoFieldStruct,
            InfoFieldType type,
            String path,
            int depth,
            ObjectArrayList<InfoRowStruct> rows) {

        if (type == InfoFieldType.OBJECT) {
            addObjectRows(value.getAsObject(), infoFieldStruct, path, depth, rows);
            return;
        }

        if (type == InfoFieldType.ARRAY) {

            ArpgArrayStruct array = value.getAsArray();

            for (int i = 0; i < array.size(); i++)
                addValueRows(
                        array.get(i), infoFieldStruct, infoFieldStruct.getElement(), true,
                        joinPath(path, Integer.toString(i)), toIndexLabel(i, array.get(i)), depth, rows);

            return;
        }

        ArpgObjectStruct map = value.getAsObject();

        for (String key : map.keySet())
            addValueRows(map.get(key), infoFieldStruct, infoFieldStruct.getElement(), false, joinPath(path, key), key,
                    depth, rows);
    }

    // Kinds \\

    private InfoRowKind toValueKind(InfoFieldStruct infoFieldStruct, InfoFieldType type) {

        if (type == InfoFieldType.INT || type == InfoFieldType.FLOAT)
            return InfoRowKind.NUMBER;

        return type != InfoFieldType.RAW && infoChoiceBranch.isChoice(infoFieldStruct) ? InfoRowKind.CHOICE
                : InfoRowKind.VALUE;
    }

    private boolean isGroup(InfoFieldStruct infoFieldStruct, ArpgElementStruct value) {
        return infoFieldStruct.getType().isGroup() && (value == null || infoFieldStruct.getType().accepts(value));
    }

    private boolean isElement(InfoFieldStruct containerInfoFieldStruct, boolean inArray) {
        return inArray || (containerInfoFieldStruct != null && containerInfoFieldStruct.getType() == InfoFieldType.MAP);
    }

    // Labels \\

    private String toIndexLabel(int index, ArpgElementStruct element) {

        String label = InfoSetting.INFO_INDEX_OPEN + index + InfoSetting.INFO_INDEX_CLOSE;

        if (!element.isObject())
            return label;

        ArpgObjectStruct object = element.getAsObject();

        for (String summaryField : InfoSetting.INFO_SUMMARY_FIELDS)
            if (object.has(summaryField) && object.get(summaryField).isValue())
                return label + InfoSetting.INFO_SUMMARY_SEPARATOR + object.get(summaryField).getAsString();

        return label;
    }

    private String toGroupSuffix(InfoFieldType type, ArpgElementStruct value) {
        return switch (type) {
            case ARRAY -> InfoSetting.INFO_GROUP_ARRAY_OPEN + value.getAsArray().size()
                    + InfoSetting.INFO_GROUP_ARRAY_CLOSE;
            case MAP -> InfoSetting.INFO_GROUP_MAP_OPEN + value.getAsObject().size()
                    + InfoSetting.INFO_GROUP_MAP_CLOSE;
            default -> InfoSetting.INFO_GROUP_OBJECT_SUFFIX;
        };
    }

    private String toPreview(ArpgElementStruct value, InfoFieldType type) {

        String text = infoEditBranch.formatValue(value, type);

        if (text.length() <= InfoSetting.INFO_VALUE_PREVIEW_LENGTH)
            return text;

        return text.substring(0, InfoSetting.INFO_VALUE_PREVIEW_LENGTH) + InfoSetting.INFO_VALUE_ELLIPSIS;
    }

    // Utility \\

    private String joinPath(String prefix, String segment) {
        return prefix.isEmpty() ? segment : prefix + InfoSetting.INFO_PATH_SEPARATOR + segment;
    }
}
