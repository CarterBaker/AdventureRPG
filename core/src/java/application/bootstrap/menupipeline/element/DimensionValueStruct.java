package application.bootstrap.menupipeline.element;

import application.bootstrap.menupipeline.MenuSetting;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.root.StructPackage;

public class DimensionValueStruct extends StructPackage {

    /*
     * A single resolved dimension — either a percentage of the parent dimension or an absolute pixel value, with an
     * optional pixel offset. Created via parse() from ARPG string values like "50%", "100px", "32", or "calc(100% -
     * 24px)". A height of "fit" is a placeholder MenuBuilder replaces with the height of the rows the element holds as
     * it builds it.
     */

    // Internal
    private final float value;
    private final boolean percentage;
    private final float offset;
    private final boolean fit;

    // Constructor \\

    private DimensionValueStruct(float value, boolean percentage, float offset) {
        this(value, percentage, offset, false);
    }

    private DimensionValueStruct(float value, boolean percentage, float offset, boolean fit) {

        this.value = value;
        this.percentage = percentage;
        this.offset = offset;
        this.fit = fit;
    }

    // Parse \\

    public static DimensionValueStruct parse(String raw) {

        raw = raw.trim();

        if (raw.equals(MenuSetting.ELEMENT_SIZE_FIT))
            return new DimensionValueStruct(0f, false, 0f, true);

        if (raw.startsWith(MenuSetting.MENU_DIMENSION_CALC_OPEN)
                && raw.endsWith(MenuSetting.MENU_DIMENSION_CALC_CLOSE)) {

            String expr =
                    raw
                    .substring(MenuSetting.MENU_DIMENSION_CALC_OPEN.length(),
                    raw.length() - MenuSetting.MENU_DIMENSION_CALC_CLOSE.length()).trim();

            int plusIdx = expr.lastIndexOf('+');
            int minusIdx = expr.lastIndexOf('-');
            int opIdx = Math.max(plusIdx, minusIdx);

            if (opIdx < 1)
                EngineUtility.throwException("Unsupported calc() expression: " + raw);

            float sign = opIdx == plusIdx ? 1f : -1f;
            float pct =
                    Float
                    .parseFloat(expr.substring(0, opIdx).trim().replace(MenuSetting.MENU_DIMENSION_PERCENT_SUFFIX, ""));
            float px =
                    Float
                    .parseFloat(expr.substring(opIdx + 1).trim().replace(MenuSetting.MENU_DIMENSION_PIXEL_SUFFIX, ""));

            return new DimensionValueStruct(pct, true, sign * px);
        }

        if (raw.endsWith(MenuSetting.MENU_DIMENSION_PERCENT_SUFFIX))
            return new DimensionValueStruct(
                    Float
                    .parseFloat(raw.substring(0, raw.length() - MenuSetting.MENU_DIMENSION_PERCENT_SUFFIX.length())),
                    true, 0f);

        if (raw.endsWith(MenuSetting.MENU_DIMENSION_PIXEL_SUFFIX))
            return new DimensionValueStruct(
                    Float.parseFloat(raw.substring(0, raw.length() - MenuSetting.MENU_DIMENSION_PIXEL_SUFFIX.length())),
                    false, 0f);

        if (raw.endsWith(MenuSetting.DIMENSION_VALUE_KEY_P))
            return new DimensionValueStruct(
                    Float.parseFloat(raw.substring(0, raw.length() - 1)), false, 0f);

        return new DimensionValueStruct(Float.parseFloat(raw), false, 0f);
    }

    public static DimensionValueStruct ofAbsolute(float value) {
        return new DimensionValueStruct(value, false, 0f);
    }

    public static DimensionValueStruct ofPercent(float value) {
        return new DimensionValueStruct(value, true, 0f);
    }

    public static DimensionValueStruct ofPercentWithOffset(float value, float offset) {
        return new DimensionValueStruct(value, true, offset);
    }

    // Accessible \\

    public float resolve(float parentDimension) {
        return (percentage ? (value / EngineSetting.PERCENT_MAX) * parentDimension : value) + offset;
    }

    public boolean isPercentage() {
        return percentage;
    }

    public float getRawValue() {
        return value;
    }

    public float getOffset() {
        return offset;
    }

    public boolean isFit() {
        return fit;
    }
}