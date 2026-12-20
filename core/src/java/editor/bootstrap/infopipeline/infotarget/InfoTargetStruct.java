package editor.bootstrap.infopipeline.infotarget;

import editor.bootstrap.infopipeline.infoschema.InfoFieldStruct;
import editor.bootstrap.infopipeline.util.InfoFieldType;
import engine.root.StructPackage;
import engine.util.arpg.ArpgElementStruct;

public class InfoTargetStruct extends StructPackage {

    /*
     * What a row path resolves to inside an entry: the object or array that
     * holds the value, the key or index it sits under, the schema field that
     * describes it, and the value itself, if present. The field and its
     * container are null where the schema says nothing, and the value is null
     * for an optional field not yet added.
     */

    // Container
    private final ArpgElementStruct container;
    private final InfoFieldStruct containerInfoFieldStruct;

    // Slot
    private final String key;
    private final int index;

    // Value
    private final InfoFieldStruct infoFieldStruct;
    private final ArpgElementStruct value;

    // Constructor \\

    public InfoTargetStruct(
            ArpgElementStruct container,
            InfoFieldStruct containerInfoFieldStruct,
            String key,
            int index,
            InfoFieldStruct infoFieldStruct,
            ArpgElementStruct value) {

        // Container
        this.container = container;
        this.containerInfoFieldStruct = containerInfoFieldStruct;

        // Slot
        this.key = key;
        this.index = index;

        // Value
        this.infoFieldStruct = infoFieldStruct;
        this.value = value;
    }

    // Value \\

    public InfoFieldType resolveType() {

        if (infoFieldStruct == null)
            return InfoFieldType.RAW;

        if (value != null && !infoFieldStruct.getType().accepts(value))
            return InfoFieldType.RAW;

        return infoFieldStruct.getType();
    }

    public void write(ArpgElementStruct newValue) {
        if (container.isArray())
            container.getAsArray().set(index, newValue);
        else
            container.getAsObject().add(key, newValue);
    }

    public void remove() {
        if (container.isArray())
            container.getAsArray().remove(index);
        else
            container.getAsObject().remove(key);
    }

    // Accessible \\

    public ArpgElementStruct getContainer() {
        return container;
    }

    public boolean isInArray() {
        return container.isArray();
    }

    public InfoFieldStruct getContainerField() {
        return containerInfoFieldStruct;
    }

    public String getKey() {
        return key;
    }

    public int getIndex() {
        return index;
    }

    public InfoFieldStruct getField() {
        return infoFieldStruct;
    }

    public ArpgElementStruct getValue() {
        return value;
    }

    public boolean hasValue() {
        return value != null;
    }
}
