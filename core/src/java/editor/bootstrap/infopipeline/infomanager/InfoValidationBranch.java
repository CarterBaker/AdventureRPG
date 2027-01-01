package editor.bootstrap.infopipeline.infomanager;

import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infodocument.InfoDocumentInstance;
import editor.bootstrap.infopipeline.infoissue.InfoIssueStruct;
import editor.bootstrap.infopipeline.infolink.InfoLinkStruct;
import editor.bootstrap.infopipeline.infoschema.InfoFieldStruct;
import editor.bootstrap.infopipeline.infoschema.InfoLocalStepStruct;
import editor.bootstrap.infopipeline.infoschema.InfoRecordStruct;
import editor.bootstrap.infopipeline.infoschema.InfoReferenceStruct;
import editor.bootstrap.infopipeline.infoschema.InfoRuleStruct;
import editor.bootstrap.infopipeline.infoschema.InfoSchemaHandle;
import editor.bootstrap.infopipeline.util.InfoFieldType;
import editor.bootstrap.infopipeline.util.InfoIssueSeverity;
import editor.bootstrap.infopipeline.util.InfoReferenceKind;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.arpg.ArpgValueStruct;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

class InfoValidationBranch extends BranchPackage {

    /*
     * The one judge of whether the game can load a content file. A file is
     * walked against its schema exactly as its rows are listed, and every
     * value the game would refuse becomes an issue at its row path: a
     * required field left out, a key the game never reads, a value of the
     * wrong type, a fraction where a whole number belongs, an enum value or
     * number out of bounds or below the sibling it must reach, a list of the
     * wrong length or too few values, a field its condition requires, a value
     * repeated where it must be distinct or unique, a number not among those
     * it lists, an index past its entry's list, an element not above the one
     * before it where they climb, a list of records cut short or holding a
     * slot out of bounds or a record running past its span, an entry without
     * a name or with one another entry holds, an entry the game cannot start
     * without taken away, a name that names nothing — an entry no schema
     * holds, a file no resource directory holds, or a value nothing in its own
     * entry holds — and an acyclic name that leads back to its own entry,
     * through the entries it names at any depth, shown with the loop. A key
     * the game never reads is noted as ignored rather than as an error: it
     * cannot break the game, so it is kept as it is and never stops a save.
     * The same walk lists every name a file depends on, so saving and
     * deleting can check what the game would find on disk.
     */

    // Internal
    private InfoReferenceBranch infoReferenceBranch;

    // Walk
    private ObjectArrayList<String> segments;
    private ObjectOpenHashSet<String> localValues;
    private ObjectOpenHashSet<String> distinctValues;
    private ObjectOpenHashSet<String> entryNames;
    private ObjectArrayList<String> loopNames;
    private ObjectOpenHashSet<String> loopVisited;
    private InfoSchemaHandle infoSchemaHandle;
    private String definitionName;
    private String entryName;
    private ArpgObjectStruct entryArpg;
    private ObjectArrayList<InfoIssueStruct> issues;
    private ObjectArrayList<InfoLinkStruct> links;

    // Internal \\

    @Override
    protected void create() {

        // Walk
        this.segments = new ObjectArrayList<>();
        this.localValues = new ObjectOpenHashSet<>();
        this.distinctValues = new ObjectOpenHashSet<>();
        this.entryNames = new ObjectOpenHashSet<>();
        this.loopNames = new ObjectArrayList<>();
        this.loopVisited = new ObjectOpenHashSet<>();
    }

    @Override
    protected void get() {
        this.infoReferenceBranch = get(InfoReferenceBranch.class);
    }

    // Validate \\

    ObjectArrayList<InfoIssueStruct> validate(InfoDocumentInstance infoDocumentInstance) {

        ObjectArrayList<InfoIssueStruct> found = new ObjectArrayList<>();

        this.infoSchemaHandle = infoDocumentInstance.getSchema();
        this.issues = found;

        if (infoSchemaHandle.isArrayLayout())
            validateEntries(infoDocumentInstance);
        else
            validateEntry(infoDocumentInstance.getDefinitionName(), infoDocumentInstance.getRoot());

        validateRequiredNames(infoDocumentInstance);
        endWalk();
        found.trim();

        return found;
    }

    private void validateEntries(InfoDocumentInstance infoDocumentInstance) {

        ArpgObjectStruct root = infoDocumentInstance.getRoot();

        this.entryName = null;
        this.entryArpg = null;

        for (String key : root.keySet())
            if (!key.equals(infoSchemaHandle.getEntriesKey()))
                issues.add(new InfoIssueStruct(
                        null, "", InfoSetting.INFO_PROBLEM_UNKNOWN_KEY + key, InfoIssueSeverity.IGNORED));

        ArpgElementStruct entries = root.get(infoSchemaHandle.getEntriesKey());

        if (entries == null || !entries.isArray()) {
            addFileIssue(InfoSetting.INFO_PROBLEM_NO_ENTRIES + infoSchemaHandle.getEntriesKey());
            return;
        }

        ArpgArrayStruct entryArray = entries.getAsArray();

        entryNames.clear();

        for (int i = 0; i < entryArray.size(); i++)
            validateArrayEntry(infoDocumentInstance, entryArray.get(i), i);
    }

    private void validateArrayEntry(InfoDocumentInstance infoDocumentInstance, ArpgElementStruct entry, int index) {

        if (!entry.isObject()) {
            addFileIssue(InfoSetting.INFO_PROBLEM_ENTRY_NOT_OBJECT + index);
            return;
        }

        String name = infoDocumentInstance.getEntryName(entry);

        if (name == null || name.isEmpty()) {
            addFileIssue(InfoSetting.INFO_PROBLEM_ENTRY_UNNAMED + index);
            return;
        }

        validateEntry(name, entry.getAsObject());

        segments.add(infoSchemaHandle.getNameField());

        if (!entryNames.add(name))
            addIssue(InfoSetting.INFO_PROBLEM_NAME_IN_FILE);
        else if (infoSchemaHandle.isReferencedByName()
                && infoReferenceBranch.countName(infoSchemaHandle.getSchemaName(), name) > 1)
            addIssue(InfoSetting.INFO_PROBLEM_NAME_IN_SCHEMA + infoSchemaHandle.getTabName());

        segments.pop();
    }

    private void validateEntry(String name, ArpgObjectStruct arpg) {

        this.entryName = name;
        this.entryArpg = arpg;
        segments.clear();

        validateObject(infoSchemaHandle.getRootField(), arpg);
        validateUnique(arpg);
    }

    private void validateRequiredNames(InfoDocumentInstance infoDocumentInstance) {

        ObjectArrayList<String> requiredNames = infoSchemaHandle.getRequiredNames();

        if (requiredNames.isEmpty())
            return;

        ObjectOpenHashSet<String> savedNames = new ObjectOpenHashSet<>();

        infoReferenceBranch.addSavedNames(infoDocumentInstance, infoSchemaHandle.getSchemaName(), savedNames);

        this.entryName = null;
        segments.clear();

        for (int i = 0; i < requiredNames.size(); i++)
            if (savedNames.contains(requiredNames.get(i))
                    && !infoReferenceBranch.hasName(infoSchemaHandle.getSchemaName(), requiredNames.get(i)))
                addFileIssue(InfoSetting.INFO_PROBLEM_REQUIRED_NAME + requiredNames.get(i));
    }

    private void validateUnique(ArpgObjectStruct arpg) {

        ObjectArrayList<String> uniqueKeys = infoSchemaHandle.getUniqueKeys();

        for (int i = 0; i < uniqueKeys.size(); i++) {

            ArpgElementStruct value = arpg.get(uniqueKeys.get(i));

            if (value == null || !value.isValue()
                    || infoReferenceBranch
                            .countUniqueValue(infoSchemaHandle, uniqueKeys.get(i), value.getAsValue()) <= 1)
                continue;

            segments.add(uniqueKeys.get(i));
            addIssue(InfoSetting.INFO_PROBLEM_UNIQUE);
            segments.pop();
        }
    }

    // Values \\

    private void validateValue(InfoFieldStruct infoFieldStruct, ArpgElementStruct value, ArpgObjectStruct container) {

        InfoFieldType type = infoFieldStruct.getType();

        if (type == InfoFieldType.RAW)
            return;

        if (!type.accepts(value)) {
            addIssue(InfoSetting.INFO_PROBLEM_TYPE + type.getSchemaName());
            return;
        }

        switch (type) {
            case STRING -> validateString(infoFieldStruct, value.getAsString(), container);
            case INT, FLOAT -> validateNumber(infoFieldStruct, value.getAsValue(), container);
            case ENUM -> validateEnum(infoFieldStruct, value.getAsString());
            case OBJECT -> validateObject(infoFieldStruct, value.getAsObject());
            case ARRAY -> validateArray(infoFieldStruct, value.getAsArray(), container);
            case MAP -> validateMap(infoFieldStruct, value.getAsObject(), container);
            default -> {
            }
        }
    }

    private void validateObject(InfoFieldStruct infoFieldStruct, ArpgObjectStruct object) {

        ObjectArrayList<InfoFieldStruct> fields = infoFieldStruct.getFields();

        for (int i = 0; i < fields.size(); i++) {

            InfoFieldStruct childInfoFieldStruct = fields.get(i);
            ArpgElementStruct value = object.get(childInfoFieldStruct.getKey());

            segments.add(childInfoFieldStruct.getKey());

            if (value != null && childInfoFieldStruct.getRule().hasConflict()
                    && object.has(childInfoFieldStruct.getRule().getConflictsWith()))
                addIssue(InfoSetting.INFO_PROBLEM_CONFLICT + childInfoFieldStruct.getRule().getConflictsWith());
            else if (value != null)
                validateValue(childInfoFieldStruct, value, object);
            else if (isDemanded(childInfoFieldStruct, object))
                addIssue(InfoSetting.INFO_PROBLEM_MISSING);

            segments.pop();
        }

        for (String key : object.keySet()) {

            if (infoFieldStruct.findField(key) != null)
                continue;

            segments.add(key);
            issues.add(new InfoIssueStruct(
                    entryName, joinSegments(), InfoSetting.INFO_PROBLEM_UNKNOWN_FIELD, InfoIssueSeverity.IGNORED));
            segments.pop();
        }
    }

    private boolean isDemanded(InfoFieldStruct infoFieldStruct, ArpgObjectStruct object) {

        InfoRuleStruct infoRuleStruct = infoFieldStruct.getRule();

        if (infoFieldStruct.isRequired())
            return true;

        if (infoRuleStruct.hasRequiredUnless())
            return !isExcused(infoFieldStruct, object);

        if (infoRuleStruct.hasRequiredWhen())
            return ArpgUtility.hasString(object, infoRuleStruct.getRequiredWhenKey())
                    && infoRuleStruct.isRequiredFor(object.get(infoRuleStruct.getRequiredWhenKey()).getAsString());

        return infoFieldStruct.hasReference() && infoFieldStruct.getReference().isKeyed()
                && resolveTargetSchemaName(infoFieldStruct.getReference(), object) != null;
    }

    private boolean isExcused(InfoFieldStruct infoFieldStruct, ArpgObjectStruct object) {

        ArpgElementStruct excuse = object != null ? object.get(infoFieldStruct.getRule().getRequiredUnless()) : null;

        if (excuse == null)
            return false;

        return !excuse.isValue() || !excuse.getAsValue().isBoolean() || excuse.getAsBoolean();
    }

    private void validateCount(InfoFieldStruct infoFieldStruct, int count, ArpgObjectStruct container) {

        int minCount = infoFieldStruct.getRule().getMinCount();

        if (minCount == 0 && infoFieldStruct.getRule().hasRequiredUnless() && !isExcused(infoFieldStruct, container))
            minCount = 1;

        if (count < minCount)
            addIssue(InfoSetting.INFO_PROBLEM_MIN_COUNT_PREFIX + minCount
                    + InfoSetting.INFO_PROBLEM_LENGTH_SUFFIX);
        else if (count > infoFieldStruct.getRule().getMaxCount())
            addIssue(InfoSetting.INFO_PROBLEM_MAX_COUNT_PREFIX + infoFieldStruct.getRule().getMaxCount()
                    + InfoSetting.INFO_PROBLEM_LENGTH_SUFFIX);
    }

    private void validateArray(InfoFieldStruct infoFieldStruct, ArpgArrayStruct array, ArpgObjectStruct container) {

        if (infoFieldStruct.isFixedLength() && array.size() != infoFieldStruct.getLength())
            addIssue(InfoSetting.INFO_PROBLEM_LENGTH_PREFIX + infoFieldStruct.getLength()
                    + InfoSetting.INFO_PROBLEM_LENGTH_SUFFIX);

        validateCount(infoFieldStruct, array.size(), container);

        InfoFieldStruct elementInfoFieldStruct = infoFieldStruct.getElement();

        for (int i = 0; i < array.size(); i++) {

            segments.add(Integer.toString(i));
            validateValue(elementInfoFieldStruct, array.get(i), null);
            segments.pop();
        }

        if (infoFieldStruct.getRule().hasRecord())
            validateRecords(infoFieldStruct.getRule().getRecord(), array, container);

        if (elementInfoFieldStruct.isDistinct())
            validateDistinct(array, null);

        if (elementInfoFieldStruct.getType() != InfoFieldType.OBJECT)
            return;

        for (int i = 0; i < elementInfoFieldStruct.getFields().size(); i++) {

            InfoFieldStruct childInfoFieldStruct = elementInfoFieldStruct.getFields().get(i);

            if (childInfoFieldStruct.isDistinct())
                validateDistinct(array, childInfoFieldStruct.getKey());

            if (childInfoFieldStruct.getRule().hasAscendingFrom())
                validateAscending(array, childInfoFieldStruct);
        }
    }

    private void validateRecords(InfoRecordStruct infoRecordStruct, ArpgArrayStruct array, ArpgObjectStruct container) {

        int stride = infoRecordStruct.getStride();

        if (array.size() % stride != 0) {
            addIssue(InfoSetting.INFO_PROBLEM_RECORD_PREFIX + stride + InfoSetting.INFO_PROBLEM_RECORD_SLOTS
                    + String.join(InfoSetting.INFO_PROBLEM_LIST_SEPARATOR, infoRecordStruct.getSlotKeys()));
            return;
        }

        for (int i = 0; i < array.size(); i++) {

            InfoRuleStruct slotInfoRuleStruct = infoRecordStruct.getSlotRule(i % stride);

            if (!isNumber(array.get(i)) || slotInfoRuleStruct.isWithinBounds(array.get(i).getAsDouble()))
                continue;

            segments.add(Integer.toString(i));
            addIssue(infoRecordStruct.getSlotKey(i % stride) + InfoSetting.INFO_PROBLEM_SLOT_SEPARATOR
                    + describeBounds(slotInfoRuleStruct, true));
            segments.pop();
        }

        ArpgElementStruct within =
                infoRecordStruct.hasSpan() && container != null ? container.get(infoRecordStruct.getSpanWithin())
                : null;

        if (!isNumber(within))
            return;

        for (int at = 0; at < array.size(); at += stride) {

            ArpgElementStruct start = array.get(at + infoRecordStruct.getSpanStartSlot());
            ArpgElementStruct length = array.get(at + infoRecordStruct.getSpanLengthSlot());

            if (!isNumber(start) || !isNumber(length)
                    || start.getAsDouble() + length.getAsDouble() <= within.getAsDouble())
                continue;

            segments.add(Integer.toString(at + infoRecordStruct.getSpanStartSlot()));
            addIssue(InfoSetting.INFO_PROBLEM_SPAN + infoRecordStruct.getSpanWithin());
            segments.pop();
        }
    }

    private void validateAscending(ArpgArrayStruct array, InfoFieldStruct infoFieldStruct) {

        double from = infoFieldStruct.getRule().getAscendingFrom();
        double previous = Double.NaN;

        for (int i = 0; i < array.size(); i++) {

            ArpgElementStruct value =
                    array.get(i).isObject() ? array.get(i).getAsObject().get(infoFieldStruct.getKey()) : null;

            if (!isNumber(value))
                continue;

            double number = value.getAsDouble();
            boolean wrong = i == 0 ? number != from : !Double.isNaN(previous) && number <= previous;

            previous = number;

            if (!wrong)
                continue;

            segments.add(Integer.toString(i));
            segments.add(infoFieldStruct.getKey());
            addIssue(i == 0
                    ? InfoSetting.INFO_PROBLEM_ASCENDING_FIRST
                            + formatBound(from, infoFieldStruct.getType() == InfoFieldType.INT)
                    : InfoSetting.INFO_PROBLEM_ASCENDING);
            segments.pop();
            segments.pop();
        }
    }

    private void validateDistinct(ArpgArrayStruct array, String key) {

        distinctValues.clear();

        for (int i = 0; i < array.size(); i++) {

            ArpgElementStruct value = key != null && array.get(i).isObject()
                    ? array.get(i).getAsObject().get(key)
                    : key == null ? array.get(i) : null;

            if (value == null || !value.isValue() || distinctValues.add(value.getAsString()))
                continue;

            segments.add(Integer.toString(i));

            if (key != null)
                segments.add(key);

            addIssue(InfoSetting.INFO_PROBLEM_DISTINCT);

            if (key != null)
                segments.pop();

            segments.pop();
        }
    }

    private void validateMap(InfoFieldStruct infoFieldStruct, ArpgObjectStruct map, ArpgObjectStruct container) {

        validateCount(infoFieldStruct, map.size(), container);

        for (String key : map.keySet()) {

            segments.add(key);

            if (infoFieldStruct.hasKeyReference())
                validateSchemaReference(infoFieldStruct.getKeyReference(), key, null);

            validateValue(infoFieldStruct.getElement(), map.get(key), null);
            segments.pop();
        }

        if (infoFieldStruct.getRule().hasTotal())
            validateTotal(infoFieldStruct.getRule().getTotal(), map);
    }

    private void validateTotal(float requiredTotal, ArpgObjectStruct map) {

        double total = 0.0;

        for (String key : map.keySet())
            if (map.get(key).isValue() && map.get(key).getAsValue().isNumber())
                total += map.get(key).getAsDouble();

        if (Math.abs(total - requiredTotal) > InfoSetting.INFO_TOTAL_TOLERANCE)
            addIssue(InfoSetting.INFO_PROBLEM_TOTAL + formatBound(requiredTotal, false));
    }

    private void validateNumber(InfoFieldStruct infoFieldStruct, ArpgValueStruct value, ArpgObjectStruct container) {

        InfoRuleStruct infoRuleStruct = infoFieldStruct.getRule();
        boolean whole = infoFieldStruct.getType() == InfoFieldType.INT;

        if (whole && !value.isInteger()) {
            addIssue(InfoSetting.INFO_PROBLEM_WHOLE_NUMBER);
            return;
        }

        if (!infoRuleStruct.isWithinBounds(value.getAsDouble())) {
            addIssue(describeBounds(infoRuleStruct, whole));
            return;
        }

        if (!infoRuleStruct.isOneOf(value.getAsDouble())) {
            addIssue(InfoSetting.INFO_PROBLEM_ONE_OF + describeNumbers(infoRuleStruct.getOneOf(), whole));
            return;
        }

        if (!infoRuleStruct.isMultiple(value.getAsDouble())) {
            addIssue(InfoSetting.INFO_PROBLEM_MULTIPLE_OF + formatBound(infoRuleStruct.getMultipleOf(), whole));
            return;
        }

        if (infoRuleStruct.hasIndexInto() && !isIndexOf(infoRuleStruct.getIndexInto(), value.getAsDouble())) {
            addIssue(InfoSetting.INFO_PROBLEM_INDEX_PREFIX + infoRuleStruct.getIndexInto()
                    + InfoSetting.INFO_PROBLEM_INDEX_COUNT + countEntryList(infoRuleStruct.getIndexInto())
                    + InfoSetting.INFO_PROBLEM_LENGTH_SUFFIX);
            return;
        }

        ArpgElementStruct floor = infoRuleStruct.hasAtLeastField() && container != null
                ? container.get(infoRuleStruct.getAtLeastField())
                : null;

        if (floor != null && floor.isValue() && floor.getAsValue().isNumber()
                && value.getAsDouble() < floor.getAsDouble())
            addIssue(InfoSetting.INFO_PROBLEM_BELOW_FIELD + infoRuleStruct.getAtLeastField());
    }

    private void validateEnum(InfoFieldStruct infoFieldStruct, String text) {

        ObjectArrayList<String> values = infoFieldStruct.getValues();

        for (int i = 0; i < values.size(); i++)
            if (values.get(i).equalsIgnoreCase(text))
                return;

        addIssue(InfoSetting.INFO_PROBLEM_ENUM + String.join(InfoSetting.INFO_PROBLEM_LIST_SEPARATOR, values));
    }

    // References \\

    private void validateString(InfoFieldStruct infoFieldStruct, String text, ArpgObjectStruct container) {

        if (!infoFieldStruct.hasReference())
            return;

        InfoReferenceStruct infoReferenceStruct = infoFieldStruct.getReference();

        if (infoReferenceStruct.isAllowed(text))
            return;

        switch (infoReferenceStruct.getKind()) {
            case SCHEMA -> validateSchemaReference(infoReferenceStruct, text, container);
            case RESOURCE -> validateResourceReference(infoReferenceStruct, text);
            case LOCAL -> validateLocalReference(infoReferenceStruct, text);
        }

        if (infoFieldStruct.getRule().isAcyclic())
            validateAcyclic(text);
    }

    private void validateAcyclic(String text) {

        if (entryName == null || !infoReferenceBranch.hasName(infoSchemaHandle.getSchemaName(), text))
            return;

        loopNames.clear();
        loopVisited.clear();
        loopNames.add(entryName);

        if (reachesEntry(text))
            addIssue(InfoSetting.INFO_PROBLEM_LOOP
                    + String.join(InfoSetting.INFO_PROBLEM_LOOP_SEPARATOR, loopNames));
    }

    private boolean reachesEntry(String name) {

        loopNames.add(name);

        if (name.equals(entryName))
            return true;

        ArpgObjectStruct arpg = loopVisited.add(name)
                ? infoReferenceBranch.findEntryArpg(infoSchemaHandle.getSchemaName(), name)
                : null;

        if (arpg != null) {

            ObjectArrayList<String> targets = new ObjectArrayList<>();

            collectAcyclicNames(infoSchemaHandle.getRootField(), arpg, targets);

            for (int i = 0; i < targets.size(); i++)
                if (reachesEntry(targets.get(i)))
                    return true;
        }

        loopNames.pop();

        return false;
    }

    private void collectAcyclicNames(
            InfoFieldStruct infoFieldStruct,
            ArpgElementStruct value,
            ObjectArrayList<String> names) {

        if (!infoFieldStruct.getType().accepts(value))
            return;

        switch (infoFieldStruct.getType()) {
            case STRING -> {

                if (infoFieldStruct.getRule().isAcyclic() && !value.getAsString().isEmpty())
                    names.add(value.getAsString());
            }
            case OBJECT -> {

                for (int i = 0; i < infoFieldStruct.getFields().size(); i++) {

                    ArpgElementStruct child = value.getAsObject().get(infoFieldStruct.getFields().get(i).getKey());

                    if (child != null)
                        collectAcyclicNames(infoFieldStruct.getFields().get(i), child, names);
                }
            }
            case ARRAY -> {

                for (ArpgElementStruct element : value.getAsArray())
                    collectAcyclicNames(infoFieldStruct.getElement(), element, names);
            }
            case MAP -> {

                for (String key : value.getAsObject().keySet())
                    collectAcyclicNames(infoFieldStruct.getElement(), value.getAsObject().get(key), names);
            }
            default -> {
            }
        }
    }

    private void validateSchemaReference(
            InfoReferenceStruct infoReferenceStruct,
            String text,
            ArpgObjectStruct container) {

        String targetSchemaName = resolveTargetSchemaName(infoReferenceStruct, container);

        if (targetSchemaName == null)
            return;

        String targetTabName = infoReferenceBranch.getTabName(targetSchemaName);

        if (text.isEmpty())
            addIssue(InfoSetting.INFO_PROBLEM_NAMES_NOTHING + targetTabName);
        else if (!infoReferenceBranch.hasName(targetSchemaName, text))
            addIssue(InfoSetting.INFO_PROBLEM_QUOTE + text + InfoSetting.INFO_PROBLEM_NOT_IN + targetTabName);
    }

    private void validateResourceReference(InfoReferenceStruct infoReferenceStruct, String text) {
        if (text.isEmpty())
            addIssue(InfoSetting.INFO_PROBLEM_NAMES_NOTHING + infoReferenceStruct.getDirectory());
        else if (!infoReferenceBranch
                .hasResource(infoReferenceStruct.getDirectory(), infoReferenceStruct.getNaming(), text))
            addIssue(InfoSetting.INFO_PROBLEM_QUOTE + text + InfoSetting.INFO_PROBLEM_NO_FILE
                    + infoReferenceStruct.getDirectory());
    }

    private void validateLocalReference(InfoReferenceStruct infoReferenceStruct, String text) {

        ObjectArrayList<InfoLocalStepStruct> steps = infoReferenceStruct.getLocalSteps();

        localValues.clear();
        collectLocalValues(steps, 0, entryArpg, 0);

        if (!localValues.contains(text))
            addIssue(InfoSetting.INFO_PROBLEM_QUOTE + text + InfoSetting.INFO_PROBLEM_NOT_LOCAL
                    + steps.get(steps.size() - 1).getKey());
    }

    private void collectLocalValues(
            ObjectArrayList<InfoLocalStepStruct> steps,
            int stepIndex,
            ArpgElementStruct current,
            int segmentIndex) {

        if (!current.isObject())
            return;

        InfoLocalStepStruct infoLocalStepStruct = steps.get(stepIndex);
        ArpgElementStruct value = current.getAsObject().get(infoLocalStepStruct.getKey());

        if (value == null)
            return;

        switch (infoLocalStepStruct.getStep()) {
            case FIELD -> {

                if (stepIndex < steps.size() - 1)
                    collectLocalValues(steps, stepIndex + 1, value, segmentIndex + 1);
                else if (value.isValue() && value.getAsValue().isString())
                    localValues.add(value.getAsString());
            }
            case MAP_KEYS -> {

                if (value.isObject())
                    localValues.addAll(value.getAsObject().keySet());
            }
            case ANY_ELEMENT -> {

                if (value.isArray())
                    for (ArpgElementStruct element : value.getAsArray())
                        collectLocalValues(steps, stepIndex + 1, element,
                                segmentIndex + InfoSetting.INFO_LOCAL_STEP_SEGMENTS);
            }
            case SAME_ELEMENT -> {

                int index = resolveSameIndex(infoLocalStepStruct, segmentIndex);

                if (value.isArray() && index >= 0 && index < value.getAsArray().size())
                    collectLocalValues(steps, stepIndex + 1, value.getAsArray().get(index),
                            segmentIndex + InfoSetting.INFO_LOCAL_STEP_SEGMENTS);
            }
            case SAME_KEY -> {

                String key = resolveSameKey(infoLocalStepStruct, segmentIndex);

                if (value.isObject() && key != null && value.getAsObject().has(key))
                    collectLocalValues(steps, stepIndex + 1, value.getAsObject().get(key),
                            segmentIndex + InfoSetting.INFO_LOCAL_STEP_SEGMENTS);
            }
        }
    }

    private int resolveSameIndex(InfoLocalStepStruct infoLocalStepStruct, int segmentIndex) {

        if (segmentIndex + 1 >= segments.size() || !segments.get(segmentIndex).equals(infoLocalStepStruct.getKey()))
            return EngineSetting.INDEX_NOT_FOUND;

        try {
            return Integer.parseInt(segments.get(segmentIndex + 1));
        } catch (NumberFormatException e) {
            return EngineSetting.INDEX_NOT_FOUND;
        }
    }

    private String resolveSameKey(InfoLocalStepStruct infoLocalStepStruct, int segmentIndex) {

        if (segmentIndex + 1 >= segments.size() || !segments.get(segmentIndex).equals(infoLocalStepStruct.getKey()))
            return null;

        return segments.get(segmentIndex + 1);
    }

    private String resolveTargetSchemaName(InfoReferenceStruct infoReferenceStruct, ArpgObjectStruct container) {

        if (!infoReferenceStruct.isKeyed())
            return infoReferenceStruct.getSchemaName();

        if (container == null || !ArpgUtility.hasString(container, infoReferenceStruct.getKeyField()))
            return null;

        return infoReferenceStruct.resolveSchemaName(container.get(infoReferenceStruct.getKeyField()).getAsString());
    }

    // Links \\

    ObjectArrayList<InfoLinkStruct> collectLinks(
            InfoSchemaHandle linkInfoSchemaHandle,
            String linkDefinitionName,
            ArpgObjectStruct root) {

        ObjectArrayList<InfoLinkStruct> found = new ObjectArrayList<>();

        this.infoSchemaHandle = linkInfoSchemaHandle;
        this.definitionName = linkDefinitionName;
        this.links = found;

        if (!linkInfoSchemaHandle.isArrayLayout()) {
            collectEntryLinks(linkDefinitionName, root);
        } else if (ArpgUtility.hasArray(root, linkInfoSchemaHandle.getEntriesKey())) {

            for (ArpgElementStruct entry : root.getAsArray(linkInfoSchemaHandle.getEntriesKey())) {

                String name =
                        entry.isObject()
                        && ArpgUtility.hasString(entry.getAsObject(), linkInfoSchemaHandle.getNameField())
                        ? entry.getAsObject().get(linkInfoSchemaHandle.getNameField()).getAsString()
                        : null;

                if (name != null)
                    collectEntryLinks(name, entry.getAsObject());
            }
        }

        endWalk();

        return found;
    }

    private void collectEntryLinks(String name, ArpgObjectStruct arpg) {

        this.entryName = name;
        this.entryArpg = arpg;
        segments.clear();

        collectObjectLinks(infoSchemaHandle.getRootField(), arpg);
    }

    private void collectValueLinks(
            InfoFieldStruct infoFieldStruct,
            ArpgElementStruct value,
            ArpgObjectStruct container) {

        if (!infoFieldStruct.getType().accepts(value))
            return;

        switch (infoFieldStruct.getType()) {
            case STRING -> collectStringLink(infoFieldStruct, value.getAsString(), container);
            case OBJECT -> collectObjectLinks(infoFieldStruct, value.getAsObject());
            case ARRAY -> {

                ArpgArrayStruct array = value.getAsArray();

                for (int i = 0; i < array.size(); i++) {

                    segments.add(Integer.toString(i));
                    collectValueLinks(infoFieldStruct.getElement(), array.get(i), null);
                    segments.pop();
                }
            }
            case MAP -> {

                ArpgObjectStruct map = value.getAsObject();

                for (String key : map.keySet()) {

                    segments.add(key);

                    if (infoFieldStruct.hasKeyReference())
                        addLink(infoFieldStruct.getKeyReference(), key, null);

                    collectValueLinks(infoFieldStruct.getElement(), map.get(key), null);
                    segments.pop();
                }
            }
            default -> {
            }
        }
    }

    private void collectObjectLinks(InfoFieldStruct infoFieldStruct, ArpgObjectStruct object) {

        ObjectArrayList<InfoFieldStruct> fields = infoFieldStruct.getFields();

        for (int i = 0; i < fields.size(); i++) {

            ArpgElementStruct value = object.get(fields.get(i).getKey());

            if (value == null)
                continue;

            segments.add(fields.get(i).getKey());
            collectValueLinks(fields.get(i), value, object);
            segments.pop();
        }
    }

    private void collectStringLink(InfoFieldStruct infoFieldStruct, String text, ArpgObjectStruct container) {

        if (!infoFieldStruct.hasReference() || text.isEmpty())
            return;

        addLink(infoFieldStruct.getReference(), text, container);
    }

    private void addLink(InfoReferenceStruct infoReferenceStruct, String text, ArpgObjectStruct container) {

        if (infoReferenceStruct.isAllowed(text) || infoReferenceStruct.getKind() == InfoReferenceKind.LOCAL)
            return;

        String targetName = infoReferenceStruct.getKind() == InfoReferenceKind.SCHEMA
                ? resolveTargetSchemaName(infoReferenceStruct, container)
                : infoReferenceStruct.getDirectory();

        if (targetName != null)
            links.add(new InfoLinkStruct(
                    infoReferenceStruct.getKind(), targetName, text, infoSchemaHandle.getSchemaName(), definitionName,
                    entryName,
                    joinSegments()));
    }

    // Issues \\

    private void addIssue(String message) {
        issues.add(new InfoIssueStruct(entryName, joinSegments(), message, InfoIssueSeverity.ERROR));
    }

    private void addFileIssue(String message) {
        issues.add(new InfoIssueStruct(null, "", message, InfoIssueSeverity.ERROR));
    }

    private String describeBounds(InfoRuleStruct infoRuleStruct, boolean whole) {

        if (infoRuleStruct.hasMin() && infoRuleStruct.hasMax() && !infoRuleStruct.isMinExclusive()
                && !infoRuleStruct.isMaxExclusive())
            return InfoSetting.INFO_PROBLEM_MUST_BE + InfoSetting.INFO_PROBLEM_BOUND_FROM
                    + formatBound(infoRuleStruct.getMin(), whole) + InfoSetting.INFO_PROBLEM_BOUND_TO
                    + formatBound(infoRuleStruct.getMax(), whole);

        String lower = infoRuleStruct.hasMin()
                ? describeBound(infoRuleStruct.isMinExclusive(), InfoSetting.INFO_PROBLEM_BOUND_ABOVE,
                        InfoSetting.INFO_PROBLEM_BOUND_AT_LEAST, infoRuleStruct.getMin(), whole)
                : null;
        String upper = infoRuleStruct.hasMax()
                ? describeBound(infoRuleStruct.isMaxExclusive(), InfoSetting.INFO_PROBLEM_BOUND_BELOW,
                        InfoSetting.INFO_PROBLEM_BOUND_AT_MOST, infoRuleStruct.getMax(), whole)
                : null;

        if (lower != null && upper != null)
            return InfoSetting.INFO_PROBLEM_MUST_BE + lower + InfoSetting.INFO_PROBLEM_BOUND_AND + upper;

        return InfoSetting.INFO_PROBLEM_MUST_BE + (lower != null ? lower : upper);
    }

    private String describeBound(
            boolean exclusive,
            String exclusiveText,
            String inclusiveText,
            double bound,
            boolean whole) {
        return (exclusive ? exclusiveText : inclusiveText) + formatBound(bound, whole);
    }

    private String formatBound(double bound, boolean whole) {
        return whole ? Long.toString((long) bound) : new ArpgValueStruct(bound).getAsString();
    }

    private String describeNumbers(DoubleArrayList numbers, boolean whole) {

        ObjectArrayList<String> texts = new ObjectArrayList<>(numbers.size());

        for (int i = 0; i < numbers.size(); i++)
            texts.add(formatBound(numbers.getDouble(i), whole));

        return String.join(InfoSetting.INFO_PROBLEM_LIST_SEPARATOR, texts);
    }

    // Utility \\

    private boolean isNumber(ArpgElementStruct value) {
        return value != null && value.isValue() && value.getAsValue().isNumber();
    }

    private boolean isIndexOf(String listKey, double value) {
        return value >= 0 && value < countEntryList(listKey);
    }

    private int countEntryList(String listKey) {

        ArpgElementStruct list = entryArpg != null ? entryArpg.get(listKey) : null;

        return list != null && list.isArray() ? list.getAsArray().size() : 0;
    }

    private String joinSegments() {
        return String.join(InfoSetting.INFO_PATH_SEPARATOR, segments);
    }

    private void endWalk() {

        this.infoSchemaHandle = null;
        this.definitionName = null;
        this.entryName = null;
        this.entryArpg = null;
        this.issues = null;
        this.links = null;
        segments.clear();
    }
}
