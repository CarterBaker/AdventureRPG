package editor.bootstrap.infopipeline.infomanager;

import java.util.regex.Pattern;

import editor.bootstrap.infopipeline.InfoSetting;
import editor.bootstrap.infopipeline.infoschema.InfoFieldStruct;
import editor.bootstrap.infopipeline.infoschema.InfoRuleStruct;
import editor.bootstrap.infopipeline.infotarget.InfoTargetStruct;
import editor.bootstrap.infopipeline.util.InfoFieldType;
import engine.root.BranchPackage;
import engine.root.EngineSetting;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgNullStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.arpg.ArpgValueStruct;

class InfoEditBranch extends BranchPackage {

    /*
     * Performs every change to an entry's ARPG tree. A row path is resolved against the entry and its schema into an
     * InfoTargetStruct; typed text is parsed by the type the value actually holds, so anything that does not match its
     * schema is shown and edited as raw ARPG text. New values are built from the schema: objects with their required
     * fields, arrays filled to their fixed length or the fewest they may hold, and primitives from their default. A
     * number steps by one whole or by a small decimal, kept inside the range its schema declares, and a number
     * declaring both ends of its range is also set at a share of it. A group standing in an array or a map is
     * duplicated beside itself. The same removal and duplication rules decide both what the panel offers and what is
     * allowed.
     */

    // Internal
    private Pattern pathPattern;

    // Internal \\

    @Override
    protected void create() {
        this.pathPattern = Pattern.compile(Pattern.quote(InfoSetting.INFO_PATH_SEPARATOR));
    }

    // Resolve \\

    InfoTargetStruct resolve(ArpgObjectStruct entryArpg, InfoFieldStruct rootInfoFieldStruct, String path) {

        String[] segments = pathPattern.split(path);
        ArpgElementStruct container = entryArpg;
        InfoFieldStruct containerInfoFieldStruct = rootInfoFieldStruct;

        for (int i = 0; i < segments.length; i++) {

            if (!container.isArray() && !container.isObject())
                return null;

            String segment = segments[i];
            String key = null;
            int index = EngineSetting.INDEX_NOT_FOUND;
            InfoFieldStruct infoFieldStruct;
            ArpgElementStruct value;

            if (container.isArray()) {

                ArpgArrayStruct array = container.getAsArray();

                index = parseIndex(segment);

                if (index < 0 || index >= array.size())
                    return null;

                infoFieldStruct =
                        containerInfoFieldStruct != null && containerInfoFieldStruct.getType() == InfoFieldType.ARRAY
                        ? containerInfoFieldStruct.getElement()
                        : null;
                value = array.get(index);
            } else {

                key = segment;
                infoFieldStruct = findChildField(containerInfoFieldStruct, key);
                value = container.getAsObject().get(key);
            }

            if (i == segments.length - 1)
                return new InfoTargetStruct(container, containerInfoFieldStruct, key, index, infoFieldStruct, value);

            if (value == null)
                return null;

            containerInfoFieldStruct =
                    infoFieldStruct != null && infoFieldStruct.getType().accepts(value) ? infoFieldStruct : null;
            container = value;
        }

        return null;
    }

    private InfoFieldStruct findChildField(InfoFieldStruct containerInfoFieldStruct, String key) {

        if (containerInfoFieldStruct == null)
            return null;

        return switch (containerInfoFieldStruct.getType()) {
            case OBJECT -> containerInfoFieldStruct.findField(key);
            case MAP -> containerInfoFieldStruct.getElement();
            default -> null;
        };
    }

    private int parseIndex(String segment) {
        try {
            return Integer.parseInt(segment);
        } catch (NumberFormatException e) {
            return EngineSetting.INDEX_NOT_FOUND;
        }
    }

    // Parse \\

    ArpgElementStruct parse(InfoTargetStruct infoTargetStruct, String text) {
        return switch (infoTargetStruct.resolveType()) {
            case STRING -> new ArpgValueStruct(text);
            case INT -> parseInt(text);
            case FLOAT -> parseFloat(text);
            case BOOLEAN -> parseBoolean(text);
            case ENUM -> parseEnum(infoTargetStruct.getField(), text);
            case RAW -> ArpgUtility.tryParseText(text);
            default -> null;
        };
    }

    private ArpgElementStruct parseInt(String text) {
        try {
            return new ArpgValueStruct(Long.parseLong(text.trim()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private ArpgElementStruct parseFloat(String text) {
        try {
            double value = Double.parseDouble(text.trim());
            return Double.isFinite(value) ? new ArpgValueStruct(value) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private ArpgElementStruct parseBoolean(String text) {

        String trimmed = text.trim();

        if (trimmed.equalsIgnoreCase(Boolean.TRUE.toString()))
            return new ArpgValueStruct(true);

        if (trimmed.equalsIgnoreCase(Boolean.FALSE.toString()))
            return new ArpgValueStruct(false);

        return null;
    }

    private ArpgElementStruct parseEnum(InfoFieldStruct infoFieldStruct, String text) {

        int valueIndex = findEnumIndex(infoFieldStruct, text.trim());

        return valueIndex != EngineSetting.INDEX_NOT_FOUND
                ? new ArpgValueStruct(infoFieldStruct.getValues().get(valueIndex))
                : null;
    }

    // Values \\

    private int findEnumIndex(InfoFieldStruct infoFieldStruct, String value) {

        for (int i = 0; i < infoFieldStruct.getValues().size(); i++)
            if (infoFieldStruct.getValues().get(i).equalsIgnoreCase(value))
                return i;

        return EngineSetting.INDEX_NOT_FOUND;
    }

    // Numbers \\

    boolean step(InfoTargetStruct infoTargetStruct, int steps) {

        double stepSize = infoTargetStruct.resolveType() == InfoFieldType.INT ? 1.0 : InfoSetting.INFO_FLOAT_STEP;

        return writeNumber(infoTargetStruct, infoTargetStruct.getValue().getAsDouble() + steps * stepSize);
    }

    boolean setFraction(InfoTargetStruct infoTargetStruct, float fraction) {

        InfoRuleStruct infoRuleStruct = infoTargetStruct.getField().getRule();

        return writeNumber(infoTargetStruct,
                infoRuleStruct.getMin()
                + Math.clamp(fraction, 0f, 1f) * (infoRuleStruct.getMax() - infoRuleStruct.getMin()));
    }

    float toFraction(InfoFieldStruct infoFieldStruct, ArpgElementStruct value) {

        if (!hasRange(infoFieldStruct) || !value.isValue() || !value.getAsValue().isNumber())
            return Float.NaN;

        InfoRuleStruct infoRuleStruct = infoFieldStruct.getRule();

        return (float) Math
                .clamp((value.getAsDouble() - infoRuleStruct.getMin())
                / (infoRuleStruct.getMax() - infoRuleStruct.getMin()), 0.0, 1.0);
    }

    boolean hasRange(InfoFieldStruct infoFieldStruct) {

        if (infoFieldStruct == null || infoFieldStruct.getRule() == null)
            return false;

        InfoRuleStruct infoRuleStruct = infoFieldStruct.getRule();

        return infoRuleStruct.hasMin() && infoRuleStruct.hasMax() && infoRuleStruct.getMax() > infoRuleStruct.getMin();
    }

    private boolean writeNumber(InfoTargetStruct infoTargetStruct, double value) {

        InfoRuleStruct infoRuleStruct = infoTargetStruct.getField().getRule();
        double held = infoRuleStruct != null ? holdInRange(infoRuleStruct, value) : value;
        double scale = InfoSetting.INFO_FLOAT_SCALE;
        ArpgValueStruct number = infoTargetStruct.resolveType() == InfoFieldType.INT
                ? new ArpgValueStruct(Math.round(held))
                : new ArpgValueStruct(Math.round(held * scale) / scale);

        if (infoRuleStruct != null && !infoRuleStruct.isWithinBounds(number.getAsDouble()))
            return false;

        infoTargetStruct.write(number);

        return true;
    }

    private double holdInRange(InfoRuleStruct infoRuleStruct, double value) {

        double held = infoRuleStruct.hasMin() ? Math.max(value, infoRuleStruct.getMin()) : value;

        return infoRuleStruct.hasMax() ? Math.min(held, infoRuleStruct.getMax()) : held;
    }

    String formatValue(ArpgElementStruct value, InfoFieldType type) {
        return type != InfoFieldType.RAW && value.isValue() ? value.getAsString() : value.toString();
    }

    // Structure \\

    ArpgElementStruct createDefault(InfoFieldStruct infoFieldStruct) {
        return switch (infoFieldStruct.getType()) {
            case OBJECT -> createDefaultObject(infoFieldStruct);
            case ARRAY -> createDefaultArray(infoFieldStruct);
            case MAP -> new ArpgObjectStruct();
            default -> infoFieldStruct.getDefaultValue().deepCopy();
        };
    }

    private ArpgObjectStruct createDefaultObject(InfoFieldStruct infoFieldStruct) {

        ArpgObjectStruct object = new ArpgObjectStruct();

        for (int i = 0; i < infoFieldStruct.getFields().size(); i++) {

            InfoFieldStruct childInfoFieldStruct = infoFieldStruct.getFields().get(i);

            if (childInfoFieldStruct.isRequired())
                object.add(childInfoFieldStruct.getKey(), createDefault(childInfoFieldStruct));
        }

        return object;
    }

    private ArpgArrayStruct createDefaultArray(InfoFieldStruct infoFieldStruct) {

        ArpgArrayStruct array = new ArpgArrayStruct();
        int count = Math.max(infoFieldStruct.getLength(), infoFieldStruct.getRule().getMinCount());

        for (int i = 0; i < count; i++)
            array.add(createDefault(infoFieldStruct.getElement()));

        return array;
    }

    void addField(InfoTargetStruct infoTargetStruct) {
        infoTargetStruct.write(createDefault(infoTargetStruct.getField()));
    }

    void addElement(InfoTargetStruct infoTargetStruct) {

        ArpgArrayStruct array = infoTargetStruct.getValue().getAsArray();
        InfoFieldStruct elementInfoFieldStruct = infoTargetStruct.resolveType() == InfoFieldType.ARRAY
                ? infoTargetStruct.getField().getElement()
                : null;

        if (elementInfoFieldStruct != null)
            array.add(createDefault(elementInfoFieldStruct));
        else
            array.add(array.isEmpty() ? ArpgNullStruct.INSTANCE : array.get(array.size() - 1).deepCopy());
    }

    void addMapEntry(InfoTargetStruct infoTargetStruct, String key) {

        InfoFieldStruct elementInfoFieldStruct = infoTargetStruct.getField().getElement();

        infoTargetStruct.getValue().getAsObject().add(key, createDefault(elementInfoFieldStruct));
    }

    boolean isMapKeyAvailable(InfoTargetStruct infoTargetStruct, String key) {
        return !key.isEmpty()
                && !key.contains(InfoSetting.INFO_PATH_SEPARATOR)
                && !infoTargetStruct.getValue().getAsObject().has(key);
    }

    void duplicateElement(InfoTargetStruct infoTargetStruct) {
        infoTargetStruct.getContainer().getAsArray()
                .add(infoTargetStruct.getIndex() + 1, infoTargetStruct.getValue().deepCopy());
    }

    void duplicateMapEntry(InfoTargetStruct infoTargetStruct, String key) {
        infoTargetStruct.getContainer().getAsObject().add(key, infoTargetStruct.getValue().deepCopy());
    }

    boolean isDuplicateKeyAvailable(InfoTargetStruct infoTargetStruct, String key) {
        return !key.isEmpty()
                && !key.contains(InfoSetting.INFO_PATH_SEPARATOR)
                && !infoTargetStruct.getContainer().getAsObject().has(key);
    }

    // Rules \\

    boolean isAddable(InfoTargetStruct infoTargetStruct) {

        InfoFieldType type = infoTargetStruct.resolveType();

        return type == InfoFieldType.MAP
                || (type == InfoFieldType.ARRAY && !infoTargetStruct.getField().isFixedLength());
    }

    boolean isRemovable(InfoTargetStruct infoTargetStruct) {
        return isRemovable(infoTargetStruct.getContainerField(), infoTargetStruct.getField(),
                infoTargetStruct.getContainer().isArray());
    }

    boolean isDuplicable(InfoTargetStruct infoTargetStruct) {
        return isDuplicable(infoTargetStruct.getContainerField(), infoTargetStruct.getContainer().isArray());
    }

    boolean isDuplicable(InfoFieldStruct containerInfoFieldStruct, boolean inArray) {

        if (inArray)
            return containerInfoFieldStruct == null || !containerInfoFieldStruct.isFixedLength();

        return containerInfoFieldStruct != null && containerInfoFieldStruct.getType() == InfoFieldType.MAP;
    }

    boolean isMapEntry(InfoTargetStruct infoTargetStruct) {
        return !infoTargetStruct.isInArray()
                && infoTargetStruct.getContainerField() != null
                && infoTargetStruct.getContainerField().getType() == InfoFieldType.MAP;
    }

    boolean isRemovable(InfoFieldStruct containerInfoFieldStruct, InfoFieldStruct infoFieldStruct, boolean inArray) {

        if (inArray)
            return containerInfoFieldStruct == null || !containerInfoFieldStruct.isFixedLength();

        if (containerInfoFieldStruct != null && containerInfoFieldStruct.getType() == InfoFieldType.MAP)
            return true;

        return infoFieldStruct == null || !infoFieldStruct.isRequired();
    }
}
