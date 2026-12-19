package application.bootstrap.shaderpipeline.uniforms;

import java.lang.reflect.Field;

import application.bootstrap.shaderpipeline.ShaderSetting;
import engine.root.EngineUtility;

public class ShaderSettingUtility extends EngineUtility {

    /*
     * The one bridge from the Setting classes into shader-side assets. Shaders name a setting with an ENGINE_ token
     * and UBO descriptors name one as an array count; both resolve here by field name across every class in
     * SHADER_TOKEN_SETTING_CLASSES, so each value shared between Java and GLSL is written once. An unknown name, a
     * name two classes hold and a value GLSL cannot hold fail loudly. Bootstrap only.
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

        Field settingField = null;

        for (Class<?> settingClass : ShaderSetting.SHADER_TOKEN_SETTING_CLASSES) {
            try {
                Field field = settingClass.getField(settingName);

                if (settingField != null)
                    return throwException("Setting held by two Setting classes, referenced by a shader asset: "
                            + settingName);

                settingField = field;
            } catch (NoSuchFieldException exception) {
                continue;
            }
        }

        if (settingField == null)
            return throwException("Unknown setting referenced by a shader asset: " + settingName);

        try {
            return settingField.get(null);
        } catch (IllegalAccessException exception) {
            return throwException("Setting could not be read by a shader asset: " + settingName, exception);
        }
    }
}
