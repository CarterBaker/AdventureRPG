package editor.bootstrap.infopipeline.infomanager;

import java.io.File;

import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoschema.InfoFieldStruct;
import editor.bootstrap.infopipeline.infoschema.InfoLocalStepStruct;
import editor.bootstrap.infopipeline.infoschema.InfoPairStruct;
import editor.bootstrap.infopipeline.infoschema.InfoPieceStruct;
import editor.bootstrap.infopipeline.infoschema.InfoRecordStruct;
import editor.bootstrap.infopipeline.infoschema.InfoReferenceStruct;
import editor.bootstrap.infopipeline.infoschema.InfoRuleStruct;
import editor.bootstrap.infopipeline.infoschema.InfoSchemaData;
import editor.bootstrap.infopipeline.infoschema.InfoSchemaHandle;
import editor.bootstrap.infopipeline.util.InfoFieldType;
import editor.bootstrap.infopipeline.util.InfoLocalStep;
import editor.bootstrap.infopipeline.util.InfoReferenceKind;
import editor.bootstrap.infopipeline.util.InfoResourceNaming;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgNullStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.arpg.ArpgValueStruct;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class InfoSchemaBuilder extends BuilderPackage {

    /*
     * Parses one schema ARPG file into an InfoSchemaHandle. The entry itself is
     * an object field holding the schema's "fields"; enums need values, objects
     * need fields, and arrays and maps need an element. A primitive without a
     * "default" starts from the natural empty value of its type, and every
     * default is checked against its type so a malformed schema fails at boot.
     * An array layout must declare its name field. Only a top-level primitive
     * may be marked unique, and never the name field, which is unique already;
     * only a primitive inside an array element may be marked distinct. A string
     * may declare one reference, a map a schema reference for its keys and the
     * total its numbers must add up to, a number its bounds, a list its minimum
     * count, and any field the sibling that excuses it; every sibling a rule
     * names is checked to exist with the right type, a local reference's path
     * against the fields it walks, an index against the top-level list it
     * names, a record's span against its slots and an acyclic reference against
     * the schema's own entries, so every rule the editor enforces is itself
     * well formed. Required names list the entries the game itself cannot start
     * without, and pieces are told by a string field the schema declares.
     */

    // Build \\

    InfoSchemaHandle build(File file, String schemaName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);

        String tabName = ArpgUtility.validateString(arpg, InfoSetting.INFO_SCHEMA_KEY_TAB);
        int order = ArpgUtility.getInt(arpg, InfoSetting.INFO_SCHEMA_KEY_ORDER, 0);
        String directory = ArpgUtility.validateString(arpg, InfoSetting.INFO_SCHEMA_KEY_DIRECTORY);
        String entriesKey = ArpgUtility.getString(arpg, InfoSetting.INFO_SCHEMA_KEY_ENTRIES, null);
        String nameField =
                entriesKey != null ? ArpgUtility.validateString(arpg, InfoSetting.INFO_SCHEMA_KEY_NAME_FIELD) : null;
        String defaultFile =
                entriesKey != null ? ArpgUtility.validateString(arpg, InfoSetting.INFO_SCHEMA_KEY_DEFAULT_FILE) : null;
        boolean referencedByName = parseReferenceForm(arpg, entriesKey != null, schemaName);
        ObjectArrayList<String> requiredNames = parseStrings(
                arpg, InfoSetting.INFO_SCHEMA_KEY_REQUIRED_NAMES, describeSchema(schemaName));
        boolean fixedEntries = ArpgUtility.getBoolean(arpg, InfoSetting.INFO_SCHEMA_KEY_FIXED_ENTRIES, false);
        InfoPairStruct infoPairStruct = arpg.has(InfoSetting.INFO_SCHEMA_KEY_PAIRS)
                ? parsePairs(ArpgUtility.validateObject(arpg, InfoSetting.INFO_SCHEMA_KEY_PAIRS))
                : null;

        InfoFieldStruct rootInfoFieldStruct = new InfoFieldStruct(
                null,
                InfoFieldType.OBJECT,
                true,
                false,
                false,
                null,
                new ObjectArrayList<>(),
                null,
                null,
                createOpenRule(),
                parseFields(ArpgUtility.validateArray(arpg, InfoSetting.INFO_SCHEMA_KEY_FIELDS), true, false,
                schemaName),
                null,
                0);

        if (nameField != null && !isRequiredString(rootInfoFieldStruct.findField(nameField)))
            throwException("Info schema '" + schemaName + "' must declare its name field '" + nameField
                    + "' as a required string.");

        if (nameField != null && rootInfoFieldStruct.findField(nameField).isUnique())
            throwException("Info schema '" + schemaName + "' marks its name field '" + nameField
                    + "' unique; entry names are unique already.");

        InfoPieceStruct infoPieceStruct = arpg.has(InfoSetting.INFO_SCHEMA_KEY_PIECES)
                ? parsePieces(ArpgUtility.validateObject(arpg, InfoSetting.INFO_SCHEMA_KEY_PIECES),
                        rootInfoFieldStruct, schemaName)
                : null;

        verifyLocalReferences(rootInfoFieldStruct, rootInfoFieldStruct, schemaName);
        verifyEntryRules(rootInfoFieldStruct, rootInfoFieldStruct, entriesKey == null, schemaName);

        ObjectArrayList<String> referencedSchemaNames = new ObjectArrayList<>();
        ObjectArrayList<String> referencedDirectories = new ObjectArrayList<>();

        collectDependencies(rootInfoFieldStruct, referencedSchemaNames, referencedDirectories);

        InfoSchemaData infoSchemaData = new InfoSchemaData(
                schemaName,
                tabName,
                order,
                directory,
                entriesKey,
                nameField,
                defaultFile,
                referencedByName,
                requiredNames,
                fixedEntries,
                infoPairStruct,
                infoPieceStruct,
                rootInfoFieldStruct,
                collectUniqueKeys(rootInfoFieldStruct),
                referencedSchemaNames,
                referencedDirectories);

        InfoSchemaHandle infoSchemaHandle = create(InfoSchemaHandle.class);

        infoSchemaHandle.constructor(infoSchemaData);

        return infoSchemaHandle;
    }

    private boolean parseReferenceForm(ArpgObjectStruct arpg, boolean arrayLayout, String schemaName) {

        String referenceForm = ArpgUtility.getString(
                arpg, InfoSetting.INFO_SCHEMA_KEY_REFERENCE_FORM, InfoSetting.INFO_REFERENCE_FORM_PATH);

        if (!referenceForm.equals(InfoSetting.INFO_REFERENCE_FORM_PATH)
                && !referenceForm.equals(InfoSetting.INFO_REFERENCE_FORM_NAME))
            throwException("Info schema '" + schemaName + "' has unknown reference form '" + referenceForm
                    + "'; use '" + InfoSetting.INFO_REFERENCE_FORM_PATH + "' or '"
                    + InfoSetting.INFO_REFERENCE_FORM_NAME + "'.");

        boolean referencedByName = referenceForm.equals(InfoSetting.INFO_REFERENCE_FORM_NAME);

        if (referencedByName && !arrayLayout)
            throwException("Info schema '" + schemaName + "' keeps one entry per file, so its entries are "
                    + "referenced by their file and cannot use the reference form '"
                    + InfoSetting.INFO_REFERENCE_FORM_NAME + "'.");

        return referencedByName;
    }

    private InfoPairStruct parsePairs(ArpgObjectStruct pairsArpg) {
        return new InfoPairStruct(
                ArpgUtility.validateString(pairsArpg, InfoSetting.INFO_SCHEMA_KEY_FIRST),
                ArpgUtility.validateString(pairsArpg, InfoSetting.INFO_SCHEMA_KEY_SECOND),
                ArpgUtility.validateString(pairsArpg, InfoSetting.INFO_SCHEMA_KEY_NAME_JOIN),
                ArpgUtility.validateString(pairsArpg, InfoSetting.INFO_SCHEMA_KEY_SECOND_JOIN));
    }

    private InfoPieceStruct parsePieces(
            ArpgObjectStruct piecesArpg,
            InfoFieldStruct rootInfoFieldStruct,
            String schemaName) {

        String targetSchemaName = ArpgUtility.validateString(piecesArpg, InfoSetting.INFO_SCHEMA_KEY_PIECES_IN);
        String fieldKey = ArpgUtility.validateString(piecesArpg, InfoSetting.INFO_SCHEMA_KEY_PIECES_FIELD);
        InfoFieldStruct infoFieldStruct = rootInfoFieldStruct.findField(fieldKey);

        if (targetSchemaName.equals(schemaName))
            throwException("Info schema '" + schemaName + "' names its own pieces in itself; they belong to another "
                    + "schema.");

        if (infoFieldStruct == null || infoFieldStruct.getType() != InfoFieldType.STRING)
            throwException("Info schema '" + schemaName + "' tells its pieces by the field '" + fieldKey
                    + "', which it does not declare as a string.");

        return new InfoPieceStruct(
                targetSchemaName,
                ArpgUtility.validateString(piecesArpg, InfoSetting.INFO_SCHEMA_KEY_PIECES_PREFIX),
                fieldKey);
    }

    // Parse \\

    private ObjectArrayList<InfoFieldStruct> parseFields(
            ArpgArrayStruct fieldsArpg,
            boolean topLevel,
            boolean inArray,
            String schemaName) {

        ObjectArrayList<InfoFieldStruct> fields = new ObjectArrayList<>(fieldsArpg.size());

        for (int i = 0; i < fieldsArpg.size(); i++) {

            InfoFieldStruct infoFieldStruct =
                    parseField(fieldsArpg.get(i).getAsObject(), true, topLevel, inArray, schemaName);

            for (int j = 0; j < fields.size(); j++)
                if (fields.get(j).getKey().equals(infoFieldStruct.getKey()))
                    throwException("Info schema '" + schemaName + "' declares field '" + infoFieldStruct.getKey()
                            + "' twice in one object.");

            fields.add(infoFieldStruct);
        }

        verifySiblings(fields, schemaName);

        return fields;
    }

    private InfoFieldStruct parseField(
            ArpgObjectStruct fieldArpg,
            boolean keyed,
            boolean topLevel,
            boolean inArray,
            String schemaName) {

        String key = keyed ? ArpgUtility.validateString(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_KEY) : null;
        String typeName = ArpgUtility.validateString(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_TYPE);
        InfoFieldType type = InfoFieldType.fromSchemaName(typeName);

        if (type == null)
            throwException("Info schema '" + schemaName + "' field '" + key + "' has unknown type '"
                    + typeName + "'.");

        boolean required = ArpgUtility.getBoolean(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_REQUIRED, false);
        boolean unique = ArpgUtility.getBoolean(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_UNIQUE, false);
        boolean distinct = ArpgUtility.getBoolean(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_DISTINCT, false);
        ObjectArrayList<String> values = type == InfoFieldType.ENUM
                ? parseValues(fieldArpg, key, schemaName)
                : new ObjectArrayList<>();
        InfoReferenceStruct infoReferenceStruct = parseReference(fieldArpg, type, key, schemaName);
        InfoReferenceStruct keyInfoReferenceStruct = parseKeyReference(fieldArpg, type, key, schemaName);
        InfoRuleStruct infoRuleStruct = parseRule(fieldArpg, type, key, schemaName);
        ObjectArrayList<InfoFieldStruct> fields = type == InfoFieldType.OBJECT
                ? parseFields(ArpgUtility.validateArray(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_FIELDS), false, inArray,
                        schemaName)
                : new ObjectArrayList<>();
        InfoFieldStruct elementInfoFieldStruct = type == InfoFieldType.ARRAY || type == InfoFieldType.MAP
                ? parseField(
                        ArpgUtility.validateObject(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_ELEMENT),
                        false,
                        false,
                        type == InfoFieldType.ARRAY || inArray,
                        schemaName)
                : null;
        int length =
                type == InfoFieldType.ARRAY ? ArpgUtility.getInt(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_LENGTH, 0) : 0;
        ArpgElementStruct defaultValue = type.isGroup() ? null : parseDefault(fieldArpg, type, values, key, schemaName);

        if (length < 0)
            throwException("Info schema '" + schemaName + "' field '" + key + "' has a negative length.");

        if (unique && (!topLevel || type.isGroup() || type == InfoFieldType.RAW))
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' is marked unique, but only a top-level primitive field can be.");

        if (distinct && (!inArray || type.isGroup() || type == InfoFieldType.RAW))
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' is marked distinct, but only a primitive field inside an array element can be.");

        if (defaultValue != null && defaultValue.isValue() && defaultValue.getAsValue().isNumber()
                && (!infoRuleStruct.isWithinBounds(defaultValue.getAsDouble())
                        || !infoRuleStruct.isOneOf(defaultValue.getAsDouble())))
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' has a default outside its own bounds.");

        if (infoRuleStruct.hasRecord() && elementInfoFieldStruct.getType() != InfoFieldType.INT)
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' reads as records, but only an array of int values can.");

        if (infoRuleStruct.hasAscendingFrom() && !inArray)
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' climbs from one element to the next, but only a field inside an array element can.");

        return new InfoFieldStruct(
                key, type, required, unique, distinct, defaultValue, values, infoReferenceStruct,
                keyInfoReferenceStruct, infoRuleStruct,
                fields, elementInfoFieldStruct, length);
    }

    private ObjectArrayList<String> parseValues(ArpgObjectStruct fieldArpg, String key, String schemaName) {

        ArpgArrayStruct valuesArpg = ArpgUtility.validateArray(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_VALUES);
        ObjectArrayList<String> values = new ObjectArrayList<>(valuesArpg.size());

        for (int i = 0; i < valuesArpg.size(); i++)
            values.add(valuesArpg.get(i).getAsString());

        if (values.isEmpty())
            throwException("Info schema '" + schemaName + "' enum field '" + key + "' lists no values.");

        return values;
    }

    private ArpgElementStruct parseDefault(
            ArpgObjectStruct fieldArpg,
            InfoFieldType type,
            ObjectArrayList<String> values,
            String key,
            String schemaName) {

        ArpgElementStruct defaultValue = fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_DEFAULT)
                ? fieldArpg.get(InfoSetting.INFO_SCHEMA_KEY_DEFAULT).deepCopy()
                : createEmptyValue(type, values);

        if (!type.accepts(defaultValue))
            throwException("Info schema '" + schemaName + "' field '" + key + "' has a default that is not a "
                    + type.getSchemaName() + ".");

        if (type == InfoFieldType.ENUM && !values.contains(defaultValue.getAsString()))
            throwException("Info schema '" + schemaName + "' enum field '" + key + "' defaults to '"
                    + defaultValue.getAsString() + "', which is not one of its values.");

        return defaultValue;
    }

    private ArpgElementStruct createEmptyValue(InfoFieldType type, ObjectArrayList<String> values) {
        return switch (type) {
            case STRING -> new ArpgValueStruct("");
            case INT -> new ArpgValueStruct(0);
            case FLOAT -> new ArpgValueStruct(0.0);
            case BOOLEAN -> new ArpgValueStruct(false);
            case ENUM -> new ArpgValueStruct(values.get(0));
            default -> ArpgNullStruct.INSTANCE;
        };
    }

    // Rules \\

    private InfoRuleStruct parseRule(ArpgObjectStruct fieldArpg, InfoFieldType type, String key, String schemaName) {

        if ((fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_MIN) && fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_ABOVE))
                || (fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_MAX) && fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_BELOW)))
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' declares an inclusive and an exclusive bound on the same side.");

        boolean minExclusive = fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_ABOVE);
        boolean maxExclusive = fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_BELOW);
        double min = parseBound(
                fieldArpg, minExclusive ? InfoSetting.INFO_SCHEMA_KEY_ABOVE : InfoSetting.INFO_SCHEMA_KEY_MIN,
                Double.NEGATIVE_INFINITY, type, key, schemaName);
        double max = parseBound(
                fieldArpg, maxExclusive ? InfoSetting.INFO_SCHEMA_KEY_BELOW : InfoSetting.INFO_SCHEMA_KEY_MAX,
                Double.POSITIVE_INFINITY, type, key, schemaName);
        String atLeastField = ArpgUtility.getString(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_AT_LEAST_FIELD, null);
        DoubleArrayList oneOf = parseNumbers(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_ONE_OF, type, key, schemaName);
        double multipleOf =
                parseBound(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_MULTIPLE_OF, 0.0, type, key, schemaName);
        String indexInto = ArpgUtility.getString(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_INDEX_INTO, null);
        double ascendingFrom =
                parseBound(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_ASCENDING_FROM, Double.NaN, type, key, schemaName);
        int minCount = ArpgUtility.getInt(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_MIN_COUNT, 0);
        int maxCount = ArpgUtility.getInt(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_MAX_COUNT, Integer.MAX_VALUE);
        float total = ArpgUtility.getFloat(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_TOTAL, Float.NaN);
        InfoRecordStruct infoRecordStruct = fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_RECORD)
                ? parseRecord(ArpgUtility.validateObject(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_RECORD), key,
                        schemaName)
                : null;
        boolean acyclic = ArpgUtility.getBoolean(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_ACYCLIC, false);
        String requiredUnless = ArpgUtility.getString(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_REQUIRED_UNLESS, null);
        String conflictsWith = ArpgUtility.getString(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_CONFLICTS_WITH, null);
        ArpgObjectStruct requiredWhenArpg = fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_REQUIRED_WHEN)
                ? ArpgUtility.validateObject(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_REQUIRED_WHEN)
                : null;
        String requiredWhenKey =
                requiredWhenArpg != null
                ? ArpgUtility.validateString(requiredWhenArpg, InfoSetting.INFO_SCHEMA_KEY_KEY) : null;
        ObjectArrayList<String> requiredWhenValues = requiredWhenArpg != null
                ? parseStrings(requiredWhenArpg, InfoSetting.INFO_SCHEMA_KEY_VALUES, describeField(schemaName, key))
                : new ObjectArrayList<>();

        if (min > max || (min == max && (minExclusive || maxExclusive)))
            throwException("Info schema '" + schemaName + "' field '" + key + "' has bounds no value can meet.");

        if (atLeastField != null && type != InfoFieldType.INT && type != InfoFieldType.FLOAT)
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' must be at least another field, but only int and float fields compare.");

        boolean counted = minCount > 0 || maxCount != Integer.MAX_VALUE;

        if (minCount < 0 || maxCount < minCount)
            throwException("Info schema '" + schemaName + "' field '" + key + "' has counts no list can meet.");

        if (counted && type != InfoFieldType.ARRAY && type != InfoFieldType.MAP)
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' has a count, but only arrays and maps hold a count.");

        if (!Float.isNaN(total) && type != InfoFieldType.MAP)
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' must add up to a total, but only a map can.");

        if (requiredWhenArpg != null && requiredWhenValues.isEmpty())
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' is required when a sibling holds a value, but lists no values.");

        if (indexInto != null && type != InfoFieldType.INT)
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' indexes a list, but only an int field can.");

        if (infoRecordStruct != null && type != InfoFieldType.ARRAY)
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' reads as records, but only an array can.");

        if (acyclic && type != InfoFieldType.STRING)
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' is acyclic, but only a string naming an entry can be.");

        return new InfoRuleStruct(
                min, max, minExclusive, maxExclusive, atLeastField, oneOf, multipleOf, indexInto,
                ascendingFrom, minCount, maxCount, total, infoRecordStruct, requiredUnless, requiredWhenKey,
                requiredWhenValues, conflictsWith, acyclic);
    }

    private InfoRuleStruct createOpenRule() {
        return new InfoRuleStruct(
                Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, false, false, null, new DoubleArrayList(), 0.0,
                null, Double.NaN, 0, Integer.MAX_VALUE, Float.NaN, null, null, null, new ObjectArrayList<>(), null,
                false);
    }

    private DoubleArrayList parseNumbers(
            ArpgObjectStruct fieldArpg,
            String numbersKey,
            InfoFieldType type,
            String key,
            String schemaName) {

        DoubleArrayList numbers = new DoubleArrayList();

        if (!fieldArpg.has(numbersKey))
            return numbers;

        if (type != InfoFieldType.INT && type != InfoFieldType.FLOAT)
            throwException("Info schema '" + schemaName + "' field '" + key + "' lists the numbers it must be one "
                    + "of, but only int and float fields hold a number.");

        ArpgArrayStruct numbersArpg = ArpgUtility.validateArray(fieldArpg, numbersKey);

        for (int i = 0; i < numbersArpg.size(); i++) {

            if (!numbersArpg.get(i).isValue() || !numbersArpg.get(i).getAsValue().isNumber())
                throwException("Info schema '" + schemaName + "' field '" + key + "' lists a value under '"
                        + numbersKey + "' that is not a number.");

            numbers.add(numbersArpg.get(i).getAsDouble());
        }

        if (numbers.isEmpty())
            throwException("Info schema '" + schemaName + "' field '" + key + "' lists no numbers under '"
                    + numbersKey + "'.");

        return numbers;
    }

    private InfoRecordStruct parseRecord(ArpgObjectStruct recordArpg, String key, String schemaName) {

        ArpgArrayStruct slotsArpg = ArpgUtility.validateArray(recordArpg, InfoSetting.INFO_SCHEMA_KEY_SLOTS);
        ObjectArrayList<String> slotKeys = new ObjectArrayList<>(slotsArpg.size());
        ObjectArrayList<InfoRuleStruct> slotRules = new ObjectArrayList<>(slotsArpg.size());

        for (int i = 0; i < slotsArpg.size(); i++) {

            ArpgObjectStruct slotArpg = slotsArpg.get(i).getAsObject();
            String slotKey = ArpgUtility.validateString(slotArpg, InfoSetting.INFO_SCHEMA_KEY_KEY);

            if (slotKeys.contains(slotKey))
                throwException("Info schema '" + schemaName + "' field '" + key + "' names record slot '" + slotKey
                        + "' twice.");

            slotKeys.add(slotKey);
            slotRules.add(parseRule(slotArpg, InfoFieldType.INT, key + InfoSetting.INFO_PATH_SEPARATOR + slotKey,
                    schemaName));
        }

        if (slotKeys.isEmpty())
            throwException("Info schema '" + schemaName + "' field '" + key + "' reads as records of no slots.");

        if (!recordArpg.has(InfoSetting.INFO_SCHEMA_KEY_SPAN))
            return new InfoRecordStruct(slotKeys, slotRules, EngineSetting.INDEX_NOT_FOUND,
                    EngineSetting.INDEX_NOT_FOUND, null);

        ArpgObjectStruct spanArpg = ArpgUtility.validateObject(recordArpg, InfoSetting.INFO_SCHEMA_KEY_SPAN);
        int spanStartSlot = slotKeys.indexOf(ArpgUtility.validateString(spanArpg, InfoSetting.INFO_SCHEMA_KEY_START));
        int spanLengthSlot = slotKeys.indexOf(ArpgUtility.validateString(spanArpg, InfoSetting.INFO_SCHEMA_KEY_LENGTH));

        if (spanStartSlot == EngineSetting.INDEX_NOT_FOUND || spanLengthSlot == EngineSetting.INDEX_NOT_FOUND)
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' has a record span naming a slot the record does not hold.");

        return new InfoRecordStruct(slotKeys, slotRules, spanStartSlot, spanLengthSlot,
                ArpgUtility.validateString(spanArpg, InfoSetting.INFO_SCHEMA_KEY_WITHIN));
    }

    private void verifySiblings(ObjectArrayList<InfoFieldStruct> fields, String schemaName) {
        for (int i = 0; i < fields.size(); i++) {

            InfoFieldStruct infoFieldStruct = fields.get(i);
            InfoRuleStruct infoRuleStruct = infoFieldStruct.getRule();

            if (infoRuleStruct.hasAtLeastField())
                verifySibling(fields, infoFieldStruct, infoRuleStruct.getAtLeastField(), schemaName,
                        InfoFieldType.INT, InfoFieldType.FLOAT);

            if (infoRuleStruct.hasRequiredUnless())
                verifySibling(fields, infoFieldStruct, infoRuleStruct.getRequiredUnless(), schemaName, null, null);

            if (infoRuleStruct.hasRequiredWhen())
                verifySibling(fields, infoFieldStruct, infoRuleStruct.getRequiredWhenKey(), schemaName,
                        InfoFieldType.ENUM, InfoFieldType.STRING);

            if (infoRuleStruct.hasConflict())
                verifySibling(fields, infoFieldStruct, infoRuleStruct.getConflictsWith(), schemaName, null, null);

            if (infoRuleStruct.hasRecord() && infoRuleStruct.getRecord().hasSpan())
                verifySibling(fields, infoFieldStruct, infoRuleStruct.getRecord().getSpanWithin(), schemaName,
                        InfoFieldType.INT, InfoFieldType.FLOAT);

            if (infoFieldStruct.hasReference() && infoFieldStruct.getReference().isKeyed())
                verifySibling(fields, infoFieldStruct, infoFieldStruct.getReference().getKeyField(), schemaName,
                        InfoFieldType.ENUM, InfoFieldType.STRING);
        }
    }

    private void verifySibling(
            ObjectArrayList<InfoFieldStruct> fields,
            InfoFieldStruct infoFieldStruct,
            String siblingKey,
            String schemaName,
            InfoFieldType firstType,
            InfoFieldType secondType) {

        for (int i = 0; i < fields.size(); i++) {

            InfoFieldType type = fields.get(i).getType();

            if (fields.get(i).getKey().equals(siblingKey)
                    && (firstType == null || type == firstType || type == secondType))
                return;
        }

        throwException("Info schema '" + schemaName + "' field '" + infoFieldStruct.getKey() + "' names sibling '"
                + siblingKey + "', which its object does not declare"
                + (firstType != null ? " as " + firstType.getSchemaName() : "") + ".");
    }

    private ObjectArrayList<String> parseStrings(ArpgObjectStruct arpg, String key, String owner) {

        ObjectArrayList<String> strings = new ObjectArrayList<>();

        if (!arpg.has(key))
            return strings;

        ArpgArrayStruct stringsArpg = ArpgUtility.validateArray(arpg, key);

        for (int i = 0; i < stringsArpg.size(); i++) {

            if (!stringsArpg.get(i).isValue() || !stringsArpg.get(i).getAsValue().isString())
                throwException(owner + " lists a value under '" + key + "' that is not a string.");

            strings.add(stringsArpg.get(i).getAsString());
        }

        return strings;
    }

    private double parseBound(
            ArpgObjectStruct fieldArpg,
            String boundKey,
            double unbounded,
            InfoFieldType type,
            String key,
            String schemaName) {

        if (!fieldArpg.has(boundKey))
            return unbounded;

        if (type != InfoFieldType.INT && type != InfoFieldType.FLOAT)
            throwException("Info schema '" + schemaName + "' field '" + key + "' declares a bound '" + boundKey
                    + "', but only int and float fields have bounds.");

        if (!ArpgUtility.hasNumber(fieldArpg, boundKey))
            throwException("Info schema '" + schemaName + "' field '" + key + "' has a " + boundKey
                    + " that is not a number.");

        return fieldArpg.get(boundKey).getAsDouble();
    }

    // References \\

    private InfoReferenceStruct parseReference(
            ArpgObjectStruct fieldArpg,
            InfoFieldType type,
            String key,
            String schemaName) {

        int declared = (fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_REFERENCE) ? 1 : 0)
                + (fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_RESOURCE) ? 1 : 0)
                + (fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_LOCAL) ? 1 : 0);

        if (declared == 0) {

            if (fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_ALLOW))
                throwException("Info schema '" + schemaName + "' field '" + key
                        + "' lists allowed values but declares no reference.");

            return null;
        }

        if (declared > 1)
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' declares more than one of reference, resource and local.");

        if (type != InfoFieldType.STRING)
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' declares a reference, but only a string field can name something.");

        ObjectArrayList<String> allowedValues = parseStrings(
                fieldArpg, InfoSetting.INFO_SCHEMA_KEY_ALLOW, describeField(schemaName, key));

        if (fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_REFERENCE))
            return parseSchemaReference(fieldArpg.get(InfoSetting.INFO_SCHEMA_KEY_REFERENCE), allowedValues, key,
                    schemaName);

        if (fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_RESOURCE))
            return parseResourceReference(fieldArpg, allowedValues, key, schemaName);

        return new InfoReferenceStruct(
                InfoReferenceKind.LOCAL, null, null, null, null, null,
                parseLocalSteps(ArpgUtility.validateString(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_LOCAL), key,
                schemaName),
                allowedValues);
    }

    private InfoReferenceStruct parseKeyReference(
            ArpgObjectStruct fieldArpg,
            InfoFieldType type,
            String key,
            String schemaName) {

        if (!fieldArpg.has(InfoSetting.INFO_SCHEMA_KEY_KEY_REFERENCE))
            return null;

        if (type != InfoFieldType.MAP)
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' declares a key reference, but only a map has keys that name something.");

        return new InfoReferenceStruct(
                InfoReferenceKind.SCHEMA,
                ArpgUtility.validateString(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_KEY_REFERENCE),
                null, null, null, null, null, new ObjectArrayList<>());
    }

    private InfoReferenceStruct parseSchemaReference(
            ArpgElementStruct referenceArpg,
            ObjectArrayList<String> allowedValues,
            String key,
            String schemaName) {

        if (referenceArpg.isValue() && referenceArpg.getAsValue().isString())
            return new InfoReferenceStruct(
                    InfoReferenceKind.SCHEMA, referenceArpg.getAsString(), null, null, null, null, null,
                    allowedValues);

        if (!referenceArpg.isObject())
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' has a reference that is neither a schema name nor an object.");

        ArpgObjectStruct keyedArpg = referenceArpg.getAsObject();
        String keyField = ArpgUtility.validateString(keyedArpg, InfoSetting.INFO_SCHEMA_KEY_BY);
        ArpgObjectStruct schemasArpg = ArpgUtility.validateObject(keyedArpg, InfoSetting.INFO_SCHEMA_KEY_SCHEMAS);
        Object2ObjectOpenHashMap<String, String> keyValue2SchemaName = new Object2ObjectOpenHashMap<>();

        for (String keyValue : schemasArpg.keySet())
            keyValue2SchemaName.put(keyValue, schemasArpg.get(keyValue).getAsString());

        if (keyValue2SchemaName.isEmpty())
            throwException("Info schema '" + schemaName + "' field '" + key
                    + "' has a keyed reference that lists no schemas.");

        return new InfoReferenceStruct(
                InfoReferenceKind.SCHEMA, null, keyField, keyValue2SchemaName, null, null, null, allowedValues);
    }

    private InfoReferenceStruct parseResourceReference(
            ArpgObjectStruct fieldArpg,
            ObjectArrayList<String> allowedValues,
            String key,
            String schemaName) {

        ArpgObjectStruct resourceArpg = ArpgUtility.validateObject(fieldArpg, InfoSetting.INFO_SCHEMA_KEY_RESOURCE);
        String directory = ArpgUtility.validateString(resourceArpg, InfoSetting.INFO_SCHEMA_KEY_DIRECTORY);
        String namingName = ArpgUtility.validateString(resourceArpg, InfoSetting.INFO_SCHEMA_KEY_NAMING);
        InfoResourceNaming naming = InfoResourceNaming.fromSchemaName(namingName);

        if (naming == null)
            throwException("Info schema '" + schemaName + "' field '" + key + "' has unknown resource naming '"
                    + namingName + "'.");

        return new InfoReferenceStruct(
                InfoReferenceKind.RESOURCE, null, null, null, directory, naming, null, allowedValues);
    }

    // Local \\

    private ObjectArrayList<InfoLocalStepStruct> parseLocalSteps(String path, String key, String schemaName) {

        ObjectArrayList<String> segments = splitLocalPath(path);
        ObjectArrayList<InfoLocalStepStruct> steps = new ObjectArrayList<>(segments.size());

        for (int i = 0; i < segments.size(); i++) {

            InfoLocalStepStruct infoLocalStepStruct = parseLocalStep(segments.get(i));
            boolean last = i == segments.size() - 1;

            if (infoLocalStepStruct.getKey().isEmpty())
                throwException("Info schema '" + schemaName + "' field '" + key + "' has a local path '" + path
                        + "' with an empty step.");

            if (infoLocalStepStruct.getStep() == InfoLocalStep.MAP_KEYS && !last)
                throwException("Info schema '" + schemaName + "' field '" + key + "' has a local path '" + path
                        + "' that reads map keys before its end.");

            if (last && infoLocalStepStruct.getStep() != InfoLocalStep.FIELD
                    && infoLocalStepStruct.getStep() != InfoLocalStep.MAP_KEYS)
                throwException("Info schema '" + schemaName + "' field '" + key + "' has a local path '" + path
                        + "' that ends on an array or a map entry instead of a value or map keys.");

            steps.add(infoLocalStepStruct);
        }

        return steps;
    }

    private ObjectArrayList<String> splitLocalPath(String path) {

        ObjectArrayList<String> segments = new ObjectArrayList<>();
        char separator = InfoSetting.INFO_LOCAL_SEPARATOR.charAt(0);
        char openElement = InfoSetting.INFO_LOCAL_ANY_ELEMENT.charAt(0);
        char closeElement = InfoSetting.INFO_LOCAL_ANY_ELEMENT.charAt(1);
        char openKey = InfoSetting.INFO_LOCAL_MAP_KEYS.charAt(0);
        char closeKey = InfoSetting.INFO_LOCAL_MAP_KEYS.charAt(1);
        int depth = 0;
        int start = 0;

        for (int i = 0; i < path.length(); i++) {

            char character = path.charAt(i);

            if (character == openElement || character == openKey)
                depth++;
            else if (character == closeElement || character == closeKey)
                depth--;
            else if (character == separator && depth == 0) {
                segments.add(path.substring(start, i));
                start = i + 1;
            }
        }

        segments.add(path.substring(start));
        return segments;
    }

    private InfoLocalStepStruct parseLocalStep(String segment) {

        if (segment.endsWith(InfoSetting.INFO_LOCAL_SAME_ELEMENT))
            return new InfoLocalStepStruct(
                    segment.substring(0, segment.length() - InfoSetting.INFO_LOCAL_SAME_ELEMENT.length()),
                    InfoLocalStep.SAME_ELEMENT);

        if (segment.endsWith(InfoSetting.INFO_LOCAL_ANY_ELEMENT))
            return new InfoLocalStepStruct(
                    segment.substring(0, segment.length() - InfoSetting.INFO_LOCAL_ANY_ELEMENT.length()),
                    InfoLocalStep.ANY_ELEMENT);

        if (segment.endsWith(InfoSetting.INFO_LOCAL_SAME_KEY))
            return new InfoLocalStepStruct(
                    segment.substring(0, segment.length() - InfoSetting.INFO_LOCAL_SAME_KEY.length()),
                    InfoLocalStep.SAME_KEY);

        if (segment.endsWith(InfoSetting.INFO_LOCAL_MAP_KEYS))
            return new InfoLocalStepStruct(
                    segment.substring(0, segment.length() - InfoSetting.INFO_LOCAL_MAP_KEYS.length()),
                    InfoLocalStep.MAP_KEYS);

        return new InfoLocalStepStruct(segment, InfoLocalStep.FIELD);
    }

    private void verifyLocalReferences(
            InfoFieldStruct infoFieldStruct,
            InfoFieldStruct rootInfoFieldStruct,
            String schemaName) {

        if (infoFieldStruct.hasReference() && infoFieldStruct.getReference().getKind() == InfoReferenceKind.LOCAL)
            verifyLocalPath(infoFieldStruct, rootInfoFieldStruct, schemaName);

        for (int i = 0; i < infoFieldStruct.getFields().size(); i++)
            verifyLocalReferences(infoFieldStruct.getFields().get(i), rootInfoFieldStruct, schemaName);

        if (infoFieldStruct.getElement() != null)
            verifyLocalReferences(infoFieldStruct.getElement(), rootInfoFieldStruct, schemaName);
    }

    private void verifyLocalPath(
            InfoFieldStruct infoFieldStruct,
            InfoFieldStruct rootInfoFieldStruct,
            String schemaName) {

        ObjectArrayList<InfoLocalStepStruct> steps = infoFieldStruct.getReference().getLocalSteps();
        InfoFieldStruct currentInfoFieldStruct = rootInfoFieldStruct;

        for (int i = 0; i < steps.size(); i++) {

            InfoLocalStepStruct infoLocalStepStruct = steps.get(i);
            InfoFieldStruct stepInfoFieldStruct =
                    currentInfoFieldStruct != null && currentInfoFieldStruct.getType() == InfoFieldType.OBJECT
                    ? currentInfoFieldStruct.findField(infoLocalStepStruct.getKey())
                    : null;
            InfoFieldType expected = switch (infoLocalStepStruct.getStep()) {
                case FIELD -> i == steps.size() - 1 ? InfoFieldType.STRING : InfoFieldType.OBJECT;
                case ANY_ELEMENT, SAME_ELEMENT -> InfoFieldType.ARRAY;
                case SAME_KEY, MAP_KEYS -> InfoFieldType.MAP;
            };

            if (stepInfoFieldStruct == null || stepInfoFieldStruct.getType() != expected)
                throwException("Info schema '" + schemaName + "' field '" + infoFieldStruct.getKey()
                        + "' has a local path whose step '" + infoLocalStepStruct.getKey() + "' is not "
                        + expected.getSchemaName() + " field.");

            currentInfoFieldStruct =
                    infoLocalStepStruct.getStep() == InfoLocalStep.ANY_ELEMENT
                    || infoLocalStepStruct.getStep() == InfoLocalStep.SAME_ELEMENT
                    || infoLocalStepStruct.getStep() == InfoLocalStep.SAME_KEY
                    ? stepInfoFieldStruct.getElement()
                    : stepInfoFieldStruct;
        }
    }

    // Entry Rules \\

    private void verifyEntryRules(
            InfoFieldStruct infoFieldStruct,
            InfoFieldStruct rootInfoFieldStruct,
            boolean oneEntryPerFile,
            String schemaName) {

        InfoRuleStruct infoRuleStruct = infoFieldStruct.getRule();

        if (infoRuleStruct.hasIndexInto() && (rootInfoFieldStruct.findField(infoRuleStruct.getIndexInto()) == null
                || rootInfoFieldStruct.findField(infoRuleStruct.getIndexInto()).getType() != InfoFieldType.ARRAY))
            throwException("Info schema '" + schemaName + "' field '" + infoFieldStruct.getKey() + "' indexes '"
                    + infoRuleStruct.getIndexInto() + "', which the schema does not declare as a top-level array.");

        if (infoRuleStruct.isAcyclic() && (!oneEntryPerFile || !infoFieldStruct.hasReference()
                || infoFieldStruct.getReference().getKind() != InfoReferenceKind.SCHEMA
                        || infoFieldStruct.getReference().isKeyed()
                || !schemaName.equals(infoFieldStruct.getReference().getSchemaName())))
            throwException("Info schema '" + schemaName + "' field '" + infoFieldStruct.getKey()
                    + "' is acyclic, but only a "
                    + "reference to the schema's own entries, one to a file, can be.");

        for (int i = 0; i < infoFieldStruct.getFields().size(); i++)
            verifyEntryRules(infoFieldStruct.getFields().get(i), rootInfoFieldStruct, oneEntryPerFile, schemaName);

        if (infoFieldStruct.getElement() != null)
            verifyEntryRules(infoFieldStruct.getElement(), rootInfoFieldStruct, oneEntryPerFile, schemaName);
    }

    // Utility \\

    private ObjectArrayList<String> collectUniqueKeys(InfoFieldStruct rootInfoFieldStruct) {

        ObjectArrayList<InfoFieldStruct> fields = rootInfoFieldStruct.getFields();
        ObjectArrayList<String> uniqueKeys = new ObjectArrayList<>();

        for (int i = 0; i < fields.size(); i++)
            if (fields.get(i).isUnique())
                uniqueKeys.add(fields.get(i).getKey());

        uniqueKeys.trim();
        return uniqueKeys;
    }

    private void collectDependencies(
            InfoFieldStruct infoFieldStruct,
            ObjectArrayList<String> referencedSchemaNames,
            ObjectArrayList<String> referencedDirectories) {

        if (infoFieldStruct.hasReference())
            addDependencies(infoFieldStruct.getReference(), referencedSchemaNames, referencedDirectories);

        if (infoFieldStruct.hasKeyReference())
            addDependencies(infoFieldStruct.getKeyReference(), referencedSchemaNames, referencedDirectories);

        for (int i = 0; i < infoFieldStruct.getFields().size(); i++)
            collectDependencies(infoFieldStruct.getFields().get(i), referencedSchemaNames, referencedDirectories);

        if (infoFieldStruct.getElement() != null)
            collectDependencies(infoFieldStruct.getElement(), referencedSchemaNames, referencedDirectories);
    }

    private void addDependencies(
            InfoReferenceStruct infoReferenceStruct,
            ObjectArrayList<String> referencedSchemaNames,
            ObjectArrayList<String> referencedDirectories) {

        switch (infoReferenceStruct.getKind()) {
            case SCHEMA -> {

                if (!infoReferenceStruct.isKeyed())
                    addOnce(referencedSchemaNames, infoReferenceStruct.getSchemaName());
                else
                    for (String referencedSchemaName : infoReferenceStruct.getKeyValue2SchemaName().values())
                        addOnce(referencedSchemaNames, referencedSchemaName);
            }
            case RESOURCE -> addOnce(referencedDirectories, infoReferenceStruct.getDirectory());
            case LOCAL -> {
            }
        }
    }

    private void addOnce(ObjectArrayList<String> names, String name) {

        if (!names.contains(name))
            names.add(name);
    }

    private boolean isRequiredString(InfoFieldStruct infoFieldStruct) {
        return infoFieldStruct != null && infoFieldStruct.isRequired()
                && infoFieldStruct.getType() == InfoFieldType.STRING;
    }

    private String describeSchema(String schemaName) {
        return "Info schema '" + schemaName + "'";
    }

    private String describeField(String schemaName, String key) {
        return "Info schema '" + schemaName + "' field '" + key + "'";
    }
}
