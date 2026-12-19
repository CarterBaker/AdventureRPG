package application.bootstrap.shaderpipeline.uniforms;

import application.bootstrap.shaderpipeline.ShaderSetting;
import application.bootstrap.shaderpipeline.uniforms.matrices.Matrix2DoubleUniform;
import application.bootstrap.shaderpipeline.uniforms.matrices.Matrix2Uniform;
import application.bootstrap.shaderpipeline.uniforms.matrices.Matrix3DoubleUniform;
import application.bootstrap.shaderpipeline.uniforms.matrices.Matrix3Uniform;
import application.bootstrap.shaderpipeline.uniforms.matrices.Matrix4DoubleUniform;
import application.bootstrap.shaderpipeline.uniforms.matrices.Matrix4Uniform;
import application.bootstrap.shaderpipeline.uniforms.matrixarrays.Matrix2ArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.matrixarrays.Matrix2DoubleArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.matrixarrays.Matrix3ArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.matrixarrays.Matrix3DoubleArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.matrixarrays.Matrix4ArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.matrixarrays.Matrix4DoubleArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.samplers.SampleImage2DArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.samplers.SampleImage2DUniform;
import application.bootstrap.shaderpipeline.uniforms.samplers.SampleUintBufferUniform;
import application.bootstrap.shaderpipeline.uniforms.samplers.SampleUintImage2DUniform;
import application.bootstrap.shaderpipeline.uniforms.scalararrays.BooleanArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.scalararrays.DoubleArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.scalararrays.FloatArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.scalararrays.IntegerArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.scalars.BooleanUniform;
import application.bootstrap.shaderpipeline.uniforms.scalars.DoubleUniform;
import application.bootstrap.shaderpipeline.uniforms.scalars.FloatUniform;
import application.bootstrap.shaderpipeline.uniforms.scalars.IntegerUniform;
import application.bootstrap.shaderpipeline.uniforms.vectorarrays.Vector2ArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.vectorarrays.Vector2BooleanArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.vectorarrays.Vector2DoubleArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.vectorarrays.Vector2IntArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.vectorarrays.Vector3ArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.vectorarrays.Vector3BooleanArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.vectorarrays.Vector3DoubleArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.vectorarrays.Vector3IntArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.vectorarrays.Vector4ArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.vectorarrays.Vector4BooleanArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.vectorarrays.Vector4DoubleArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.vectorarrays.Vector4IntArrayUniform;
import application.bootstrap.shaderpipeline.uniforms.vectors.Vector2BooleanUniform;
import application.bootstrap.shaderpipeline.uniforms.vectors.Vector2DoubleUniform;
import application.bootstrap.shaderpipeline.uniforms.vectors.Vector2IntUniform;
import application.bootstrap.shaderpipeline.uniforms.vectors.Vector2Uniform;
import application.bootstrap.shaderpipeline.uniforms.vectors.Vector3BooleanUniform;
import application.bootstrap.shaderpipeline.uniforms.vectors.Vector3DoubleUniform;
import application.bootstrap.shaderpipeline.uniforms.vectors.Vector3IntUniform;
import application.bootstrap.shaderpipeline.uniforms.vectors.Vector3Uniform;
import application.bootstrap.shaderpipeline.uniforms.vectors.Vector4BooleanUniform;
import application.bootstrap.shaderpipeline.uniforms.vectors.Vector4DoubleUniform;
import application.bootstrap.shaderpipeline.uniforms.vectors.Vector4IntUniform;
import application.bootstrap.shaderpipeline.uniforms.vectors.Vector4Uniform;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.mathematics.matrices.Matrix2;
import engine.util.mathematics.matrices.Matrix2Double;
import engine.util.mathematics.matrices.Matrix3;
import engine.util.mathematics.matrices.Matrix3Double;
import engine.util.mathematics.matrices.Matrix4;
import engine.util.mathematics.matrices.Matrix4Double;
import engine.util.mathematics.vectors.Vector2;
import engine.util.mathematics.vectors.Vector2Boolean;
import engine.util.mathematics.vectors.Vector2Double;
import engine.util.mathematics.vectors.Vector2Int;
import engine.util.mathematics.vectors.Vector3;
import engine.util.mathematics.vectors.Vector3Boolean;
import engine.util.mathematics.vectors.Vector3Double;
import engine.util.mathematics.vectors.Vector3Int;
import engine.util.mathematics.vectors.Vector4;
import engine.util.mathematics.vectors.Vector4Boolean;
import engine.util.mathematics.vectors.Vector4Double;
import engine.util.mathematics.vectors.Vector4Int;

public final class UniformUtility extends EngineUtility {

    /*
     * Stateless helpers for std140 layout calculation, UniformAttributeStruct
     * construction, and ARPG value parsing. Never instantiated.
     */

    // Std140 Layout \\

    public static int align(int offset, int alignment) {
        return ((offset + alignment - 1) / alignment) * alignment;
    }

    public static int getStd140Alignment(UniformData uniformData) {

        if (uniformData.getCount() > 1)
            return EngineSetting.STD140_ARRAY_STRIDE_ALIGNMENT;

        return uniformData.getUniformType().getStd140Alignment();
    }

    public static int getStd140Size(UniformData uniformData) {

        int base = uniformData.getUniformType().getStd140Size();

        if (uniformData.getCount() > 1)
            return align(base, EngineSetting.STD140_ARRAY_STRIDE_ALIGNMENT) * uniformData.getCount();

        return base;
    }

    // Attribute Creation \\

    public static UniformAttributeStruct<?> createUniformAttribute(UniformData uniformData) {

        int count = uniformData.getCount();
        boolean isArray = count > 1;

        return switch (uniformData.getUniformType()) {
            case FLOAT -> isArray ? new FloatArrayUniform(count) : new FloatUniform();
            case DOUBLE -> isArray ? new DoubleArrayUniform(count) : new DoubleUniform();
            case INT -> isArray ? new IntegerArrayUniform(count) : new IntegerUniform();
            case BOOL -> isArray ? new BooleanArrayUniform(count) : new BooleanUniform();
            case VECTOR2 -> isArray ? new Vector2ArrayUniform(count) : new Vector2Uniform();
            case VECTOR3 -> isArray ? new Vector3ArrayUniform(count) : new Vector3Uniform();
            case VECTOR4 -> isArray ? new Vector4ArrayUniform(count) : new Vector4Uniform();
            case VECTOR2_DOUBLE -> isArray ? new Vector2DoubleArrayUniform(count) : new Vector2DoubleUniform();
            case VECTOR3_DOUBLE -> isArray ? new Vector3DoubleArrayUniform(count) : new Vector3DoubleUniform();
            case VECTOR4_DOUBLE -> isArray ? new Vector4DoubleArrayUniform(count) : new Vector4DoubleUniform();
            case VECTOR2_INT -> isArray ? new Vector2IntArrayUniform(count) : new Vector2IntUniform();
            case VECTOR3_INT -> isArray ? new Vector3IntArrayUniform(count) : new Vector3IntUniform();
            case VECTOR4_INT -> isArray ? new Vector4IntArrayUniform(count) : new Vector4IntUniform();
            case VECTOR2_BOOLEAN -> isArray ? new Vector2BooleanArrayUniform(count) : new Vector2BooleanUniform();
            case VECTOR3_BOOLEAN -> isArray ? new Vector3BooleanArrayUniform(count) : new Vector3BooleanUniform();
            case VECTOR4_BOOLEAN -> isArray ? new Vector4BooleanArrayUniform(count) : new Vector4BooleanUniform();
            case MATRIX2 -> isArray ? new Matrix2ArrayUniform(count) : new Matrix2Uniform();
            case MATRIX3 -> isArray ? new Matrix3ArrayUniform(count) : new Matrix3Uniform();
            case MATRIX4 -> isArray ? new Matrix4ArrayUniform(count) : new Matrix4Uniform();
            case MATRIX2_DOUBLE -> isArray ? new Matrix2DoubleArrayUniform(count) : new Matrix2DoubleUniform();
            case MATRIX3_DOUBLE -> isArray ? new Matrix3DoubleArrayUniform(count) : new Matrix3DoubleUniform();
            case MATRIX4_DOUBLE -> isArray ? new Matrix4DoubleArrayUniform(count) : new Matrix4DoubleUniform();
            case SAMPLE_IMAGE_2D -> new SampleImage2DUniform();
            case SAMPLE_UINT_IMAGE_2D -> new SampleUintImage2DUniform();
            case SAMPLE_IMAGE_2D_ARRAY -> new SampleImage2DArrayUniform();
            case SAMPLE_UINT_BUFFER -> new SampleUintBufferUniform();
            default -> {
                throwException("Unsupported uniform type: " + uniformData.getUniformType());
                yield null;
            }
        };
    }

    // Apply \\

    public static void applyFromArpgObject(
            UniformAttributeStruct<?> uniformAttributeStruct,
            String uniformName,
            ArpgObjectStruct uniformArpg) {

        if (!uniformArpg.has(ShaderSetting.MATERIAL_KEY_UNIFORM_VALUE))
            throwException("Uniform '" + uniformName + "' is missing its required value");

        ArpgElementStruct valueElement = uniformArpg.get(ShaderSetting.MATERIAL_KEY_UNIFORM_VALUE);

        if (uniformAttributeStruct.getCount() > 1)
            applyArray(uniformAttributeStruct, valueElement);
        else
            applySingle(uniformAttributeStruct, valueElement);
    }

    private static void applySingle(UniformAttributeStruct<?> uniformAttributeStruct, ArpgElementStruct valueElement) {
        uniformAttributeStruct.setObject(parseElement(uniformAttributeStruct.getUniformType(), valueElement));
    }

    private static void applyArray(UniformAttributeStruct<?> uniformAttributeStruct, ArpgElementStruct valueElement) {

        if (!valueElement.isArray())
            throwException("Array uniform value must be an ARPG array");

        ArpgArrayStruct valueArray = valueElement.getAsArray();
        int count = uniformAttributeStruct.getCount();

        validateCount(valueArray, count);

        UniformType uniformType = uniformAttributeStruct.getUniformType();
        Object[] elements = new Object[count];

        for (int i = 0; i < count; i++)
            elements[i] = parseElement(uniformType, valueArray.get(i));

        uniformAttributeStruct.setObject(elements);
    }

    private static Object parseElement(UniformType uniformType, ArpgElementStruct valueElement) {
        return switch (uniformType) {
            case FLOAT -> valueElement.getAsFloat();
            case DOUBLE -> valueElement.getAsDouble();
            case INT -> valueElement.getAsInt();
            case BOOL -> valueElement.getAsBoolean();
            case VECTOR2 -> parseVector2(valueElement.getAsArray());
            case VECTOR2_DOUBLE -> parseVector2Double(valueElement.getAsArray());
            case VECTOR2_INT -> parseVector2Int(valueElement.getAsArray());
            case VECTOR2_BOOLEAN -> parseVector2Boolean(valueElement.getAsArray());
            case VECTOR3 -> parseVector3(valueElement.getAsArray());
            case VECTOR3_DOUBLE -> parseVector3Double(valueElement.getAsArray());
            case VECTOR3_INT -> parseVector3Int(valueElement.getAsArray());
            case VECTOR3_BOOLEAN -> parseVector3Boolean(valueElement.getAsArray());
            case VECTOR4 -> parseVector4(valueElement.getAsArray());
            case VECTOR4_DOUBLE -> parseVector4Double(valueElement.getAsArray());
            case VECTOR4_INT -> parseVector4Int(valueElement.getAsArray());
            case VECTOR4_BOOLEAN -> parseVector4Boolean(valueElement.getAsArray());
            case MATRIX2 -> new Matrix2(parseFloats(valueElement.getAsArray(), EngineSetting.MATRIX2_ELEMENT_COUNT));
            case MATRIX3 -> new Matrix3(parseFloats(valueElement.getAsArray(), EngineSetting.MATRIX3_ELEMENT_COUNT));
            case MATRIX4 -> new Matrix4(parseFloats(valueElement.getAsArray(), EngineSetting.MATRIX4_ELEMENT_COUNT));
            case MATRIX2_DOUBLE ->
                new Matrix2Double(parseDoubles(valueElement.getAsArray(), EngineSetting.MATRIX2_ELEMENT_COUNT));
            case MATRIX3_DOUBLE ->
                new Matrix3Double(parseDoubles(valueElement.getAsArray(), EngineSetting.MATRIX3_ELEMENT_COUNT));
            case MATRIX4_DOUBLE ->
                new Matrix4Double(parseDoubles(valueElement.getAsArray(), EngineSetting.MATRIX4_ELEMENT_COUNT));
            default -> {
                throwException("Unsupported uniform type: " + uniformType);
                yield null;
            }
        };
    }

    // Parse \\

    private static Vector2 parseVector2(ArpgArrayStruct arpgArrayStruct) {

        float[] values = parseFloats(arpgArrayStruct, EngineSetting.VECTOR2_COMPONENT_COUNT);

        return new Vector2(values[EngineSetting.AXIS_X], values[EngineSetting.AXIS_Y]);
    }

    private static Vector2Double parseVector2Double(ArpgArrayStruct arpgArrayStruct) {

        double[] values = parseDoubles(arpgArrayStruct, EngineSetting.VECTOR2_COMPONENT_COUNT);

        return new Vector2Double(values[EngineSetting.AXIS_X], values[EngineSetting.AXIS_Y]);
    }

    private static Vector2Int parseVector2Int(ArpgArrayStruct arpgArrayStruct) {

        int[] values = parseInts(arpgArrayStruct, EngineSetting.VECTOR2_COMPONENT_COUNT);

        return new Vector2Int(values[EngineSetting.AXIS_X], values[EngineSetting.AXIS_Y]);
    }

    private static Vector2Boolean parseVector2Boolean(ArpgArrayStruct arpgArrayStruct) {

        boolean[] values = parseBooleans(arpgArrayStruct, EngineSetting.VECTOR2_COMPONENT_COUNT);

        return new Vector2Boolean(values[EngineSetting.AXIS_X], values[EngineSetting.AXIS_Y]);
    }

    private static Vector3 parseVector3(ArpgArrayStruct arpgArrayStruct) {

        float[] values = parseFloats(arpgArrayStruct, EngineSetting.VECTOR3_COMPONENT_COUNT);

        return new Vector3(values[EngineSetting.AXIS_X], values[EngineSetting.AXIS_Y], values[EngineSetting.AXIS_Z]);
    }

    private static Vector3Double parseVector3Double(ArpgArrayStruct arpgArrayStruct) {

        double[] values = parseDoubles(arpgArrayStruct, EngineSetting.VECTOR3_COMPONENT_COUNT);

        return new Vector3Double(
                values[EngineSetting.AXIS_X], values[EngineSetting.AXIS_Y], values[EngineSetting.AXIS_Z]);
    }

    private static Vector3Int parseVector3Int(ArpgArrayStruct arpgArrayStruct) {

        int[] values = parseInts(arpgArrayStruct, EngineSetting.VECTOR3_COMPONENT_COUNT);

        return new Vector3Int(values[EngineSetting.AXIS_X], values[EngineSetting.AXIS_Y], values[EngineSetting.AXIS_Z]);
    }

    private static Vector3Boolean parseVector3Boolean(ArpgArrayStruct arpgArrayStruct) {

        boolean[] values = parseBooleans(arpgArrayStruct, EngineSetting.VECTOR3_COMPONENT_COUNT);

        return new Vector3Boolean(
                values[EngineSetting.AXIS_X], values[EngineSetting.AXIS_Y], values[EngineSetting.AXIS_Z]);
    }

    private static Vector4 parseVector4(ArpgArrayStruct arpgArrayStruct) {

        float[] values = parseFloats(arpgArrayStruct, EngineSetting.VECTOR4_COMPONENT_COUNT);

        return new Vector4(
                values[EngineSetting.AXIS_X], values[EngineSetting.AXIS_Y],
                values[EngineSetting.AXIS_Z], values[EngineSetting.AXIS_W]);
    }

    private static Vector4Double parseVector4Double(ArpgArrayStruct arpgArrayStruct) {

        double[] values = parseDoubles(arpgArrayStruct, EngineSetting.VECTOR4_COMPONENT_COUNT);

        return new Vector4Double(
                values[EngineSetting.AXIS_X], values[EngineSetting.AXIS_Y],
                values[EngineSetting.AXIS_Z], values[EngineSetting.AXIS_W]);
    }

    private static Vector4Int parseVector4Int(ArpgArrayStruct arpgArrayStruct) {

        int[] values = parseInts(arpgArrayStruct, EngineSetting.VECTOR4_COMPONENT_COUNT);

        return new Vector4Int(
                values[EngineSetting.AXIS_X], values[EngineSetting.AXIS_Y],
                values[EngineSetting.AXIS_Z], values[EngineSetting.AXIS_W]);
    }

    private static Vector4Boolean parseVector4Boolean(ArpgArrayStruct arpgArrayStruct) {

        boolean[] values = parseBooleans(arpgArrayStruct, EngineSetting.VECTOR4_COMPONENT_COUNT);

        return new Vector4Boolean(
                values[EngineSetting.AXIS_X], values[EngineSetting.AXIS_Y],
                values[EngineSetting.AXIS_Z], values[EngineSetting.AXIS_W]);
    }

    // Utility \\

    private static void validateCount(ArpgArrayStruct arpgArrayStruct, int count) {
        if (arpgArrayStruct.size() != count)
            throwException("Uniform value requires " + count + " values, got " + arpgArrayStruct.size());
    }

    private static float[] parseFloats(ArpgArrayStruct arpgArrayStruct, int count) {

        validateCount(arpgArrayStruct, count);

        float[] values = new float[count];

        for (int i = 0; i < count; i++)
            values[i] = arpgArrayStruct.get(i).getAsFloat();

        return values;
    }

    private static double[] parseDoubles(ArpgArrayStruct arpgArrayStruct, int count) {

        validateCount(arpgArrayStruct, count);

        double[] values = new double[count];

        for (int i = 0; i < count; i++)
            values[i] = arpgArrayStruct.get(i).getAsDouble();

        return values;
    }

    private static int[] parseInts(ArpgArrayStruct arpgArrayStruct, int count) {

        validateCount(arpgArrayStruct, count);

        int[] values = new int[count];

        for (int i = 0; i < count; i++)
            values[i] = arpgArrayStruct.get(i).getAsInt();

        return values;
    }

    private static boolean[] parseBooleans(ArpgArrayStruct arpgArrayStruct, int count) {

        validateCount(arpgArrayStruct, count);

        boolean[] values = new boolean[count];

        for (int i = 0; i < count; i++)
            values[i] = arpgArrayStruct.get(i).getAsBoolean();

        return values;
    }
}
