package application.bootstrap.shaderpipeline.uniforms;

import java.lang.reflect.Field;

import engine.root.EngineSetting;
import engine.root.EngineUtility;

public class ShaderSettingUtility extends EngineUtility {

    /*
     * Single bridge from EngineSetting into shader-side assets. Shaders name a
     * setting with an ENGINE_ token and UBO descriptors name one as an array
     * count; both resolve here by field name, so every value shared between
     * Java and GLSL is written once. Unknown names and values GLSL cannot hold
     * fail loudly. Bootstrap-only.
     */

    // Resolution \\

    public static int resolveInt(String settingName) {

        Object value = resolveValue(settingName);

        if (!(value instanceof Integer integer))
            return throwException("Setting is not an int: " + settingName);

        return integer;
    }

    public static String resolveLiteral(String settingName) {

        Object value = resolveValue(settingName);

        if (value instanceof Integer || value instanceof Short || value instanceof Byte || value instanceof Boolean)
            return value.toString();

        if (value instanceof Float floatValue && Float.isFinite(floatValue))
            return Float.toString(floatValue);

        if (value instanceof Double doubleValue && Double.isFinite(doubleValue))
            return Float.toString(doubleValue.floatValue());

        return throwException("Setting has no GLSL literal form: " + settingName);
    }

    private static Object resolveValue(String settingName) {
        try {
            Field field = EngineSetting.class.getField(settingName);

            return field.get(null);
        } catch (ReflectiveOperationException exception) {
            return throwException("Unknown setting referenced by a shader asset: " + settingName, exception);
        }
    }
}
