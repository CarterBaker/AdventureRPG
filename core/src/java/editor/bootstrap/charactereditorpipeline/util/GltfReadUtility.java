package editor.bootstrap.charactereditorpipeline.util;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.gltf.GltfDocumentStruct;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.root.UtilityPackage.InternalException;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;

public class GltfReadUtility extends EngineUtility {

    /*
     * Opens a .glb file and reads its accessors (see .claude/docs/GLTF.md).
     * The JSON chunk is parsed through ArpgUtility.parseText and the binary
     * chunk is read in place. An accessor comes back as floats, integer
     * component types divided down when it is normalised, or as whole
     * numbers, through its buffer view's offset and stride with any sparse
     * values laid over it. Only the binary chunk is a buffer: a file that
     * points at outside files or data URIs is refused, and every refusal is a
     * catchable InternalException saying why.
     */

    // Open \\

    public static GltfDocumentStruct read(byte[] file) {

        ByteBuffer bytes = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);

        if (file.length < CharacterEditorSetting.GLTF_HEADER_BYTES
                || bytes.getInt(0) != CharacterEditorSetting.GLTF_MAGIC)
            throw new InternalException("Not a .glb file");

        if (bytes.getInt(Integer.BYTES) != CharacterEditorSetting.GLTF_VERSION)
            throw new InternalException("Only glTF 2.0 files are read");

        ArpgObjectStruct json = null;
        ByteBuffer binary = ByteBuffer.allocate(0).order(ByteOrder.LITTLE_ENDIAN);
        int position = CharacterEditorSetting.GLTF_HEADER_BYTES;

        while (position + CharacterEditorSetting.GLTF_CHUNK_HEADER_BYTES <= file.length) {

            int length = bytes.getInt(position);
            int type = bytes.getInt(position + Integer.BYTES);
            int start = position + CharacterEditorSetting.GLTF_CHUNK_HEADER_BYTES;

            if (length < 0 || start + length > file.length)
                throw new InternalException("The file ends inside one of its chunks");

            if (type == CharacterEditorSetting.GLTF_CHUNK_JSON)
                json = parseJson(new String(file, start, length, StandardCharsets.UTF_8));

            if (type == CharacterEditorSetting.GLTF_CHUNK_BIN)
                binary = ByteBuffer.wrap(file, start, length).slice().order(ByteOrder.LITTLE_ENDIAN);

            position = start + length;
        }

        if (json == null)
            throw new InternalException("The file has no JSON chunk");

        return new GltfDocumentStruct(json, binary);
    }

    private static ArpgObjectStruct parseJson(String text) {

        ArpgElementStruct root = ArpgUtility.parseText(text);

        if (!root.isObject())
            throw new InternalException("The file's JSON is not an object");

        return root.getAsObject();
    }

    // Tree \\

    static ArpgArrayStruct list(ArpgObjectStruct object, String key) {
        return ArpgUtility.hasArray(object, key) ? object.getAsArray(key) : new ArpgArrayStruct();
    }

    static ArpgObjectStruct entry(GltfDocumentStruct gltfDocumentStruct, String key, int index) {

        ArpgArrayStruct entries = list(gltfDocumentStruct.getJson(), key);

        if (index < 0 || index >= entries.size() || !entries.get(index).isObject())
            throw new InternalException("The file names entry " + index + " of '" + key + "', which it does not hold");

        return entries.get(index).getAsObject();
    }

    static int number(ArpgObjectStruct object, String key, int defaultValue) {
        return ArpgUtility.hasNumber(object, key) ? object.get(key).getAsInt() : defaultValue;
    }

    static String text(ArpgObjectStruct object, String key, String defaultValue) {
        return ArpgUtility.hasString(object, key) ? object.get(key).getAsString() : defaultValue;
    }

    // Accessors \\

    static int componentCount(String type) {
        return switch (type) {
            case CharacterEditorSetting.GLTF_TYPE_SCALAR -> 1;
            case CharacterEditorSetting.GLTF_TYPE_VEC2 -> EngineSetting.VECTOR2_COMPONENT_COUNT;
            case CharacterEditorSetting.GLTF_TYPE_VEC3 -> EngineSetting.VECTOR3_COMPONENT_COUNT;
            case CharacterEditorSetting.GLTF_TYPE_VEC4 -> EngineSetting.VECTOR4_COMPONENT_COUNT;
            case CharacterEditorSetting.GLTF_TYPE_MAT4 -> CharacterEditorSetting.GLTF_MATRIX_FLOATS;
            default -> throw new InternalException("Accessor type " + type + " is not read");
        };
    }

    private static int componentBytes(int componentType) {
        return switch (componentType) {
            case CharacterEditorSetting.GLTF_COMPONENT_BYTE, CharacterEditorSetting.GLTF_COMPONENT_UNSIGNED_BYTE ->
                    Byte.BYTES;
            case CharacterEditorSetting.GLTF_COMPONENT_SHORT, CharacterEditorSetting.GLTF_COMPONENT_UNSIGNED_SHORT ->
                    Short.BYTES;
            case CharacterEditorSetting.GLTF_COMPONENT_UNSIGNED_INT, CharacterEditorSetting.GLTF_COMPONENT_FLOAT ->
                    Integer.BYTES;
            default -> throw new InternalException("Component type " + componentType + " is not read");
        };
    }

    static float[] readFloats(GltfDocumentStruct gltfDocumentStruct, int accessorIndex) {

        ArpgObjectStruct accessor = entry(gltfDocumentStruct, CharacterEditorSetting.GLTF_KEY_ACCESSORS, accessorIndex);
        int componentType = number(
                accessor, CharacterEditorSetting.GLTF_KEY_COMPONENT_TYPE,
                CharacterEditorSetting.GLTF_COMPONENT_FLOAT);
        boolean normalized = ArpgUtility.getBoolean(accessor, CharacterEditorSetting.GLTF_KEY_NORMALIZED, false);
        double[] values = readValues(gltfDocumentStruct, accessor);
        float[] floats = new float[values.length];
        double scale = normalized ? normalScale(componentType) : 1.0;

        for (int i = 0; i < values.length; i++)
            floats[i] = (float) (normalized ? Math.max(-1.0, values[i] / scale) : values[i]);

        return floats;
    }

    static int[] readInts(GltfDocumentStruct gltfDocumentStruct, int accessorIndex) {

        ArpgObjectStruct accessor = entry(gltfDocumentStruct, CharacterEditorSetting.GLTF_KEY_ACCESSORS, accessorIndex);
        double[] values = readValues(gltfDocumentStruct, accessor);
        int[] wholes = new int[values.length];

        for (int i = 0; i < values.length; i++)
            wholes[i] = (int) values[i];

        return wholes;
    }

    private static double normalScale(int componentType) {
        return switch (componentType) {
            case CharacterEditorSetting.GLTF_COMPONENT_BYTE -> Byte.MAX_VALUE;
            case CharacterEditorSetting.GLTF_COMPONENT_UNSIGNED_BYTE -> (1 << Byte.SIZE) - 1;
            case CharacterEditorSetting.GLTF_COMPONENT_SHORT -> Short.MAX_VALUE;
            case CharacterEditorSetting.GLTF_COMPONENT_UNSIGNED_SHORT -> (1 << Short.SIZE) - 1;
            default -> 1.0;
        };
    }

    private static double[] readValues(GltfDocumentStruct gltfDocumentStruct, ArpgObjectStruct accessor) {

        int count = number(accessor, CharacterEditorSetting.GLTF_KEY_COUNT, 0);
        int components = componentCount(
                text(accessor, CharacterEditorSetting.GLTF_KEY_TYPE, CharacterEditorSetting.GLTF_TYPE_SCALAR));
        int componentType = number(
                accessor, CharacterEditorSetting.GLTF_KEY_COMPONENT_TYPE,
                CharacterEditorSetting.GLTF_COMPONENT_FLOAT);
        double[] values = new double[count * components];

        if (ArpgUtility.hasNumber(accessor, CharacterEditorSetting.GLTF_KEY_BUFFER_VIEW))
            readView(
                    gltfDocumentStruct, accessor.get(CharacterEditorSetting.GLTF_KEY_BUFFER_VIEW).getAsInt(),
                    number(accessor, CharacterEditorSetting.GLTF_KEY_BYTE_OFFSET, 0), componentType, components, count,
                    values);

        if (ArpgUtility.hasObject(accessor, CharacterEditorSetting.GLTF_KEY_SPARSE))
            readSparse(
                    gltfDocumentStruct, accessor.getAsObject(CharacterEditorSetting.GLTF_KEY_SPARSE), componentType,
                    components, values);

        return values;
    }

    private static void readSparse(
            GltfDocumentStruct gltfDocumentStruct,
            ArpgObjectStruct sparse,
            int componentType,
            int components,
            double[] values) {

        int count = number(sparse, CharacterEditorSetting.GLTF_KEY_COUNT, 0);
        ArpgObjectStruct indexArpg = ArpgUtility.validateObject(sparse, CharacterEditorSetting.GLTF_KEY_INDICES);
        ArpgObjectStruct valueArpg = ArpgUtility.validateObject(sparse, CharacterEditorSetting.GLTF_KEY_VALUES);
        double[] indices = new double[count];
        double[] replaced = new double[count * components];

        readView(
                gltfDocumentStruct, number(indexArpg, CharacterEditorSetting.GLTF_KEY_BUFFER_VIEW, 0),
                number(indexArpg, CharacterEditorSetting.GLTF_KEY_BYTE_OFFSET, 0),
                number(
                        indexArpg, CharacterEditorSetting.GLTF_KEY_COMPONENT_TYPE,
                        CharacterEditorSetting.GLTF_COMPONENT_UNSIGNED_INT),
                1, count, indices);
        readView(
                gltfDocumentStruct, number(valueArpg, CharacterEditorSetting.GLTF_KEY_BUFFER_VIEW, 0),
                number(valueArpg, CharacterEditorSetting.GLTF_KEY_BYTE_OFFSET, 0), componentType, components, count,
                replaced);

        for (int i = 0; i < count; i++)
            System.arraycopy(replaced, i * components, values, (int) indices[i] * components, components);
    }

    private static void readView(
            GltfDocumentStruct gltfDocumentStruct,
            int viewIndex,
            int accessorOffset,
            int componentType,
            int components,
            int count,
            double[] values) {

        ArpgObjectStruct view = entry(gltfDocumentStruct, CharacterEditorSetting.GLTF_KEY_BUFFER_VIEWS, viewIndex);
        ArpgObjectStruct buffer = entry(
                gltfDocumentStruct, CharacterEditorSetting.GLTF_KEY_BUFFERS,
                number(view, CharacterEditorSetting.GLTF_KEY_BUFFER, 0));
        ByteBuffer binary = gltfDocumentStruct.getBinary();
        int size = componentBytes(componentType);
        int stride = number(view, CharacterEditorSetting.GLTF_KEY_BYTE_STRIDE, size * components);
        int start = number(view, CharacterEditorSetting.GLTF_KEY_BYTE_OFFSET, 0) + accessorOffset;

        if (number(view, CharacterEditorSetting.GLTF_KEY_BUFFER, 0) != 0
                || buffer.has(CharacterEditorSetting.GLTF_KEY_URI))
            throw new InternalException("The file keeps data outside itself; only a self-contained .glb is read");

        if (count > 0 && start + (long) stride * (count - 1) + (long) size * components > binary.limit())
            throw new InternalException("An accessor reads past the end of the file's data");

        for (int i = 0; i < count; i++)
            for (int c = 0; c < components; c++)
                values[i * components + c] = readComponent(binary, start + i * stride + c * size, componentType);
    }

    private static double readComponent(ByteBuffer binary, int offset, int componentType) {
        return switch (componentType) {
            case CharacterEditorSetting.GLTF_COMPONENT_BYTE -> binary.get(offset);
            case CharacterEditorSetting.GLTF_COMPONENT_UNSIGNED_BYTE -> Byte.toUnsignedInt(binary.get(offset));
            case CharacterEditorSetting.GLTF_COMPONENT_SHORT -> binary.getShort(offset);
            case CharacterEditorSetting.GLTF_COMPONENT_UNSIGNED_SHORT -> Short.toUnsignedInt(binary.getShort(offset));
            case CharacterEditorSetting.GLTF_COMPONENT_UNSIGNED_INT -> Integer.toUnsignedLong(binary.getInt(offset));
            default -> binary.getFloat(offset);
        };
    }
}
