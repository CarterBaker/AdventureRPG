package application.bootstrap.menupipeline.menumanager;

import application.bootstrap.menupipeline.MenuSetting;
import application.bootstrap.menupipeline.element.DimensionVector2Struct;
import application.bootstrap.menupipeline.element.ElementAnimationStruct;
import application.bootstrap.menupipeline.element.ElementKeyframeStruct;
import application.bootstrap.menupipeline.element.ElementType;
import application.bootstrap.menupipeline.element.LayoutStruct;
import application.bootstrap.menupipeline.element.MenuColorStruct;
import application.bootstrap.menupipeline.element.MenuEase;
import application.bootstrap.menupipeline.element.ThemeColor;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.EngineUtility;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgElementStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import engine.util.mathematics.vectors.Vector2;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class MenuFileParserUtility extends EngineUtility {

    /*
     * Stateless ARPG parsing for MenuBuilder: state blocks, click and drag callbacks, literal or themed colors, and
     * element animation timelines.
     */

    // Callbacks \\

    static String[] parseOnClick(ArpgObjectStruct arpg) {
        return parseCallback(arpg, MenuSetting.MENU_KEY_ON_CLICK);
    }

    static String[] parseOnDrag(ArpgObjectStruct arpg) {
        return parseCallback(arpg, MenuSetting.MENU_KEY_ON_DRAG);
    }

    private static String[] parseCallback(ArpgObjectStruct arpg, String key) {

        if (!arpg.has(key))
            return null;

        ArpgObjectStruct objectArpg = arpg.getAsObject(key);

        return new String[] {
                ArpgUtility.validateString(objectArpg, MenuSetting.MENU_KEY_CLASS),
                ArpgUtility.validateString(objectArpg, MenuSetting.MENU_KEY_METHOD),
                ArpgUtility.getString(objectArpg, MenuSetting.MENU_KEY_ARG, null)
        };
    }

    // State Block Keys \\

    // Element Type \\

    static ElementType parseElementType(String type, String id) {
        return switch (type.toLowerCase()) {
            case MenuSetting.MENU_KEY_SPRITE -> ElementType.SPRITE;
            case MenuSetting.MENU_KEY_TEXTURE -> ElementType.TEXTURE;
            case MenuSetting.MENU_KEY_BUTTON -> ElementType.BUTTON;
            case MenuSetting.MENU_KEY_LABEL -> ElementType.LABEL;
            case MenuSetting.MENU_KEY_CONTAINER -> ElementType.CONTAINER;
            case MenuSetting.MENU_KEY_TOOLBAR -> ElementType.TOOLBAR;
            case MenuSetting.MENU_KEY_CANVAS_AREA -> ElementType.CANVAS_AREA;
            default -> {
                throwException("Unknown element type '" + type + "' on element '" + id + "'");
                yield null;
            }
        };
    }

    // Color \\

    static MenuColorStruct parseColor(ArpgObjectStruct arpg) {
        return parseColor(arpg, MenuSetting.MENU_KEY_COLOR);
    }

    static MenuColorStruct parseHoverColor(ArpgObjectStruct arpg) {
        return parseColor(arpg, MenuSetting.MENU_KEY_HOVER_COLOR);
    }

    static MenuColorStruct parseParentHoverColor(ArpgObjectStruct arpg) {
        return parseColor(arpg, MenuSetting.MENU_KEY_PARENT_HOVER_COLOR);
    }

    private static MenuColorStruct parseColor(ArpgObjectStruct arpg, String key) {

        if (!arpg.has(key))
            return null;

        ArpgElementStruct elementArpg = arpg.get(key);

        if (elementArpg.isValue())
            return new MenuColorStruct(
                    parseThemeColor(elementArpg.getAsString(), key),
                    MenuSetting.MENU_THEME_ALPHA_DEFAULT);

        if (elementArpg.isObject()) {
            ArpgObjectStruct objectArpg = elementArpg.getAsObject();
            return new MenuColorStruct(
                    parseThemeColor(ArpgUtility.validateString(objectArpg, MenuSetting.MENU_KEY_THEME), key),
                    ArpgUtility.getFloat(objectArpg, MenuSetting.MENU_KEY_ALPHA, MenuSetting.MENU_THEME_ALPHA_DEFAULT));
        }

        ArpgArrayStruct colorArpg = elementArpg.getAsArray();

        if (colorArpg.size() != EngineSetting.COLOR_CHANNEL_COUNT)
            throwException("'" + key + "' must be exactly 4 floats [r, g, b, a], a theme name, "
                    + "or { \"theme\": name, \"alpha\": value }");

        return new MenuColorStruct(new Color(
                colorArpg.get(EngineSetting.RGBA_RED_OFFSET).getAsFloat(),
                colorArpg.get(EngineSetting.RGBA_GREEN_OFFSET).getAsFloat(),
                colorArpg.get(EngineSetting.RGBA_BLUE_OFFSET).getAsFloat(),
                colorArpg.get(EngineSetting.RGBA_ALPHA_OFFSET).getAsFloat()));
    }

    private static ThemeColor parseThemeColor(String name, String key) {

        ThemeColor themeColor = ThemeColor.fromString(name);

        if (themeColor == null)
            throwException("Unknown theme color '" + name + "' in '" + key + "'");

        return themeColor;
    }

    // Animation \\

    static ElementAnimationStruct parseAnimation(ArpgObjectStruct arpg) {

        if (!arpg.has(MenuSetting.MENU_KEY_ANIMATION))
            return null;

        ArpgObjectStruct animationArpg = arpg.getAsObject(MenuSetting.MENU_KEY_ANIMATION);
        ArpgArrayStruct keyframesArpg = ArpgUtility.validateArray(animationArpg, MenuSetting.MENU_KEY_KEYFRAMES);

        if (keyframesArpg.isEmpty())
            throwException("'animation' must define at least one keyframe");

        ObjectArrayList<ElementKeyframeStruct> keyframes = new ObjectArrayList<>(keyframesArpg.size());
        float previousTime = 0f;

        for (int i = 0; i < keyframesArpg.size(); i++) {

            ElementKeyframeStruct elementKeyframeStruct = parseKeyframe(keyframesArpg.get(i).getAsObject());

            if (elementKeyframeStruct.getTime() < previousTime)
                throwException("Animation keyframes must ascend in time — "
                        + elementKeyframeStruct.getTime() + " follows " + previousTime);

            previousTime = elementKeyframeStruct.getTime();
            keyframes.add(elementKeyframeStruct);
        }

        return new ElementAnimationStruct(
                ArpgUtility.getFloat(animationArpg, MenuSetting.MENU_KEY_DELAY, 0f),
                ArpgUtility.getBoolean(animationArpg, MenuSetting.MENU_KEY_LOOP, false),
                ArpgUtility.getFloat(animationArpg, MenuSetting.MENU_KEY_REPEAT_DELAY, 0f),
                keyframes);
    }

    private static ElementKeyframeStruct parseKeyframe(ArpgObjectStruct arpg) {

        ArpgObjectStruct offsetArpg =
                arpg.has(MenuSetting.MENU_KEY_OFFSET) ? arpg.getAsObject(MenuSetting.MENU_KEY_OFFSET)
                : new ArpgObjectStruct();
        float scaleX = 1f;
        float scaleY = 1f;

        if (arpg.has(MenuSetting.MENU_KEY_SCALE)) {

            ArpgElementStruct scaleElementArpg = arpg.get(MenuSetting.MENU_KEY_SCALE);

            if (scaleElementArpg.isValue()) {
                scaleX = scaleElementArpg.getAsFloat();
                scaleY = scaleX;
            } else {
                ArpgObjectStruct scaleArpg = scaleElementArpg.getAsObject();

                scaleX = ArpgUtility.getFloat(scaleArpg, MenuSetting.MENU_KEY_X, 1f);
                scaleY = ArpgUtility.getFloat(scaleArpg, MenuSetting.MENU_KEY_Y, 1f);
            }
        }

        return new ElementKeyframeStruct(
                ArpgUtility.validateFloat(arpg, MenuSetting.MENU_KEY_TIME),
                arpg.has(MenuSetting.MENU_KEY_EASE) ? parseEase(arpg.get(MenuSetting.MENU_KEY_EASE).getAsString())
                : MenuEase.LINEAR,
                ArpgUtility.getFloat(offsetArpg, MenuSetting.MENU_KEY_X, 0f),
                ArpgUtility.getFloat(offsetArpg, MenuSetting.MENU_KEY_Y, 0f),
                scaleX,
                scaleY,
                ArpgUtility.getFloat(arpg, MenuSetting.MENU_KEY_ROTATION, 0f),
                ArpgUtility.getFloat(arpg, MenuSetting.MENU_KEY_ALPHA, 1f));
    }

    private static MenuEase parseEase(String name) {

        MenuEase ease = MenuEase.fromString(name);

        if (ease == null)
            throwException("Unknown ease '" + name + "' in animation keyframe");

        return ease;
    }

    // Layout \\

    static LayoutStruct parseLayout(ArpgObjectStruct arpg) {
        return new LayoutStruct(
                parseOriginField(arpg, MenuSetting.MENU_KEY_ANCHOR),
                parseOriginField(arpg, MenuSetting.MENU_KEY_PIVOT),
                DimensionVector2Struct.parse(arpg, MenuSetting.MENU_KEY_POSITION,
                        MenuSetting.ELEMENT_DEFAULT_POSITION,
                        MenuSetting.ELEMENT_DEFAULT_POSITION),
                DimensionVector2Struct.parse(arpg, MenuSetting.MENU_KEY_SIZE,
                        MenuSetting.ELEMENT_DEFAULT_SIZE,
                        MenuSetting.ELEMENT_DEFAULT_SIZE),
                arpg.has(MenuSetting.MENU_KEY_MIN_SIZE)
                ? DimensionVector2Struct.parse(arpg, MenuSetting.MENU_KEY_MIN_SIZE,
                        MenuSetting.ELEMENT_DEFAULT_MIN_SIZE,
                        MenuSetting.ELEMENT_DEFAULT_MIN_SIZE) : null,
                arpg.has(MenuSetting.MENU_KEY_MAX_SIZE)
                ? DimensionVector2Struct.parse(arpg, MenuSetting.MENU_KEY_MAX_SIZE,
                        MenuSetting.ELEMENT_DEFAULT_MAX_SIZE,
                        MenuSetting.ELEMENT_DEFAULT_MAX_SIZE) : null,
                parseAspect(arpg));
    }

    // Layout Override \\

    static LayoutStruct parseLayoutOverride(ArpgObjectStruct arpg) {

        boolean hasAny =
                arpg.has(MenuSetting.MENU_KEY_ANCHOR) || arpg.has(MenuSetting.MENU_KEY_PIVOT)
                || arpg.has(MenuSetting.MENU_KEY_POSITION)
                || arpg.has(MenuSetting.MENU_KEY_SIZE) || arpg.has(MenuSetting.MENU_KEY_MIN_SIZE)
                        || arpg.has(MenuSetting.MENU_KEY_MAX_SIZE)
                || arpg.has(MenuSetting.MENU_KEY_ASPECT);

        if (!hasAny)
            return null;

        return new LayoutStruct(
                arpg.has(MenuSetting.MENU_KEY_ANCHOR) ? parseOriginField(arpg, MenuSetting.MENU_KEY_ANCHOR) : null,
                arpg.has(MenuSetting.MENU_KEY_PIVOT) ? parseOriginField(arpg, MenuSetting.MENU_KEY_PIVOT) : null,
                arpg.has(MenuSetting.MENU_KEY_POSITION)
                ? DimensionVector2Struct.parse(arpg, MenuSetting.MENU_KEY_POSITION,
                        MenuSetting.ELEMENT_DEFAULT_POSITION,
                        MenuSetting.ELEMENT_DEFAULT_POSITION) : null,
                arpg.has(MenuSetting.MENU_KEY_SIZE) ? DimensionVector2Struct.parse(arpg, MenuSetting.MENU_KEY_SIZE,
                        MenuSetting.ELEMENT_DEFAULT_SIZE,
                        MenuSetting.ELEMENT_DEFAULT_SIZE) : null,
                arpg.has(MenuSetting.MENU_KEY_MIN_SIZE)
                ? DimensionVector2Struct.parse(arpg, MenuSetting.MENU_KEY_MIN_SIZE,
                        MenuSetting.ELEMENT_DEFAULT_MIN_SIZE,
                        MenuSetting.ELEMENT_DEFAULT_MIN_SIZE) : null,
                arpg.has(MenuSetting.MENU_KEY_MAX_SIZE)
                ? DimensionVector2Struct.parse(arpg, MenuSetting.MENU_KEY_MAX_SIZE,
                        MenuSetting.ELEMENT_DEFAULT_MAX_SIZE,
                        MenuSetting.ELEMENT_DEFAULT_MAX_SIZE) : null,
                parseAspect(arpg));
    }

    // Aspect \\

    private static float parseAspect(ArpgObjectStruct arpg) {

        float aspect = ArpgUtility.getFloat(arpg, MenuSetting.MENU_KEY_ASPECT, 0f);

        if (aspect < 0f)
            throwException("'aspect' must be a positive width-over-height ratio, got " + aspect);

        return aspect;
    }

    // Origin \\

    static Vector2 parseOriginName(String name) {

        String normalized = name.toLowerCase();
        float x = MenuSetting.MENU_ANCHOR_CENTRE;
        float y = MenuSetting.MENU_ANCHOR_CENTRE;

        if (normalized.contains(MenuSetting.MENU_KEY_LEFT))
            x = 0f;
        else if (normalized.contains("right"))
            x = 1f;

        if (normalized.contains(MenuSetting.MENU_KEY_TOP))
            y = 1f;
        else if (normalized.contains("bottom"))
            y = 0f;

        return new Vector2(x, y);
    }

    static Vector2 parseOriginField(ArpgObjectStruct arpg, String key) {

        if (!arpg.has(key))
            return new Vector2(MenuSetting.MENU_ANCHOR_CENTRE, MenuSetting.MENU_ANCHOR_CENTRE);

        ArpgElementStruct elementArpg = arpg.get(key);

        if (elementArpg.isValue())
            return parseOriginName(elementArpg.getAsString());

        if (elementArpg.isObject()) {
            ArpgObjectStruct objectArpg = elementArpg.getAsObject();
            return new Vector2(
                    ArpgUtility.getFloat(objectArpg, MenuSetting.MENU_KEY_X, MenuSetting.MENU_ANCHOR_CENTRE),
                    ArpgUtility.getFloat(objectArpg, MenuSetting.MENU_KEY_Y, MenuSetting.MENU_ANCHOR_CENTRE));
        }

        return new Vector2(MenuSetting.MENU_ANCHOR_CENTRE, MenuSetting.MENU_ANCHOR_CENTRE);
    }
}