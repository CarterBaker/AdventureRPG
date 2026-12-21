package editor.bootstrap.propertiespipeline.propertiesmanager;

import java.nio.ByteBuffer;

import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.shaderpipeline.texturemanager.TextureManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.charactereditorpipeline.CharacterEditorSetting;
import editor.bootstrap.charactereditorpipeline.charactereditormanager.CharacterEditorManager;
import editor.bootstrap.commandpipeline.CommandSetting;
import editor.bootstrap.propertiespipeline.PropertiesSetting;
import engine.graphics.color.Color;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import engine.util.memory.BufferUtility;

public class ColorWheelSystem extends SystemPackage {

    /*
     * The Palette tab's colour wheel, kept in step with the paint colour while
     * a wheel element is bound to it: the wheel image drawn again only when
     * the colour moves (a hue ring,
     * inside it a triangle turned so its first corner holds the hue at full
     * strength, its others white and black, and a marker on each where the
     * colour stands); the colour's sliders are the Properties tab's. A press
     * on the ring turns
     * the hue as far round as the pointer is; a press in the triangle sets
     * saturation and brightness where the pointer is, held to the triangle
     * while the drag goes on. Image rows run bottom first, as the layout's y
     * does, and the image is never allocated again after it opens.
     */

    // Internal
    private TextureManager textureManager;
    private InputManager inputManager;
    private CharacterEditorManager characterEditorManager;

    // Wheel
    private ElementInstance elementInstance;
    private int wheelTexture;
    private float shownHue;
    private float shownSaturation;
    private float shownBrightness;
    private ByteBuffer texels;

    // Drag
    private boolean dragging;
    private int dragPart;

    // Scratch
    private Color colorScratch;
    private float[] corners;
    private float[] weights;

    // Internal \\

    @Override
    protected void create() {

        int size = PropertiesSetting.PALETTE_WHEEL_SIZE;

        // Wheel
        this.texels = BufferUtility.newByteBuffer(size * size * EngineSetting.COLOR_CHANNEL_COUNT);
        this.shownHue = Float.NaN;

        // Scratch
        this.colorScratch = new Color();
        this.corners = new float[PropertiesSetting.PALETTE_WHEEL_CORNER_COUNT * EngineSetting.VECTOR2_COMPONENT_COUNT];
        this.weights = new float[PropertiesSetting.PALETTE_WHEEL_CORNER_COUNT];
    }

    @Override
    protected void get() {

        this.textureManager = get(TextureManager.class);
        this.inputManager = get(InputManager.class);
        this.characterEditorManager = get(CharacterEditorManager.class);
    }

    @Override
    protected void awake() {

        int size = PropertiesSetting.PALETTE_WHEEL_SIZE;

        this.wheelTexture = textureManager.createTexture2D(
                size, size, EngineSetting.GL_CLAMP_TO_EDGE, EngineSetting.GL_LINEAR);
    }

    @Override
    protected void dispose() {

        if (wheelTexture != 0)
            textureManager.deleteTexture2D(wheelTexture);

        this.wheelTexture = 0;
    }

    // Update \\

    @Override
    protected void update() {

        if (elementInstance == null)
            return;

        if (dragging && !inputManager.getRawInput(context.getWindow()).isMouseDown(CommandSetting.COMMAND_DRAG_BUTTON))
            this.dragging = false;

        refreshWheel();
    }

    // Drag \\

    public void drag(ElementInstance elementInstance) {

        WindowInstance windowInstance = context.getWindow();
        float half = PropertiesSetting.PALETTE_WHEEL_SIZE * EngineSetting.HALF;
        float scale = PropertiesSetting.PALETTE_WHEEL_SIZE / Math.max(1f, elementInstance.getComputedW());
        float x = (inputManager.getHoverMouseX(windowInstance) - elementInstance.getComputedLeft()) * scale - half;
        float y = (inputManager.getHoverMouseY(windowInstance) - elementInstance.getComputedTop()) * scale - half;

        resolveCorners(shownHue);

        if (!dragging) {
            this.dragging = true;
            this.dragPart = resolvePart(x, y);
        }

        if (dragPart == PropertiesSetting.PALETTE_PART_RING)
            turnHue(x, y);
        else if (dragPart == PropertiesSetting.PALETTE_PART_TRIANGLE)
            pickInTriangle(x, y);
    }

    private int resolvePart(float x, float y) {

        float half = PropertiesSetting.PALETTE_WHEEL_SIZE * EngineSetting.HALF;
        float distance = (float) Math.hypot(x, y);

        if (distance >= PropertiesSetting.PALETTE_WHEEL_RING_INNER * half
                && distance <= PropertiesSetting.PALETTE_WHEEL_RING_OUTER * half)
            return PropertiesSetting.PALETTE_PART_RING;

        resolveWeights(x, y);

        return weights[PropertiesSetting.PALETTE_WHEEL_CORNER_HUE] >= 0f
                && weights[PropertiesSetting.PALETTE_WHEEL_CORNER_WHITE] >= 0f
                && weights[PropertiesSetting.PALETTE_WHEEL_CORNER_BLACK] >= 0f
                ? PropertiesSetting.PALETTE_PART_TRIANGLE
                : PropertiesSetting.PALETTE_PART_NONE;
    }

    private void turnHue(float x, float y) {

        float turn = (float) (Math.atan2(y, x) / (EngineSetting.FULL_TURN_RADIANS_DOUBLE));

        characterEditorManager.setPaintHSB(turn - (float) Math.floor(turn), shownSaturation, shownBrightness);
    }

    private void pickInTriangle(float x, float y) {

        resolveWeights(x, y);

        float hueWeight = Math.max(0f, weights[PropertiesSetting.PALETTE_WHEEL_CORNER_HUE]);
        float whiteWeight = Math.max(0f, weights[PropertiesSetting.PALETTE_WHEEL_CORNER_WHITE]);
        float blackWeight = Math.max(0f, weights[PropertiesSetting.PALETTE_WHEEL_CORNER_BLACK]);
        float total = hueWeight + whiteWeight + blackWeight;

        if (total <= 0f)
            return;

        hueWeight /= total;
        whiteWeight /= total;

        float brightness = hueWeight + whiteWeight;
        float saturation = brightness > 0f ? hueWeight / brightness : 0f;

        characterEditorManager.setPaintHSB(shownHue, saturation, brightness);
    }

    // Draw \\

    private void draw(float hue, float saturation, float brightness) {

        int size = PropertiesSetting.PALETTE_WHEEL_SIZE;
        float half = size * EngineSetting.HALF;
        float outer = PropertiesSetting.PALETTE_WHEEL_RING_OUTER * half;
        float inner = PropertiesSetting.PALETTE_WHEEL_RING_INNER * half;
        float soft = PropertiesSetting.PALETTE_WHEEL_EDGE_SOFTNESS;

        resolveCorners(hue);

        float hueWeight = saturation * brightness;
        float whiteWeight = brightness - hueWeight;
        float blackWeight = 1f - brightness;
        float markX =
                getCornerX(PropertiesSetting.PALETTE_WHEEL_CORNER_HUE) * hueWeight
                + getCornerX(PropertiesSetting.PALETTE_WHEEL_CORNER_WHITE) * whiteWeight
                + getCornerX(PropertiesSetting.PALETTE_WHEEL_CORNER_BLACK) * blackWeight;
        float markY =
                getCornerY(PropertiesSetting.PALETTE_WHEEL_CORNER_HUE) * hueWeight
                + getCornerY(PropertiesSetting.PALETTE_WHEEL_CORNER_WHITE) * whiteWeight
                + getCornerY(PropertiesSetting.PALETTE_WHEEL_CORNER_BLACK) * blackWeight;
        float ringMiddle = (outer + inner) * EngineSetting.HALF;
        double hueAngle = hue * EngineSetting.FULL_TURN_RADIANS_DOUBLE;
        float hueX = (float) Math.cos(hueAngle) * ringMiddle;
        float hueY = (float) Math.sin(hueAngle) * ringMiddle;
        boolean darkMark = brightness > PropertiesSetting.PALETTE_WHEEL_MARKER_DARK_ABOVE
                && saturation < PropertiesSetting.PALETTE_WHEEL_MARKER_DARK_SATURATION;

        texels.clear();

        for (int row = 0; row < size; row++) {
            for (int column = 0; column < size; column++) {

                float x = column + EngineSetting.CELL_CENTER_OFFSET - half;
                float y = row + EngineSetting.CELL_CENTER_OFFSET - half;
                float distance = (float) Math.hypot(x, y);
                float r = 0f;
                float g = 0f;
                float b = 0f;
                float a = 0f;

                float ring = Math.min(edge(outer - distance, soft), edge(distance - inner, soft));

                if (ring > 0f) {
                    float turn = (float) (Math.atan2(y, x) / (EngineSetting.FULL_TURN_RADIANS_DOUBLE));

                    colorScratch.setHSB(turn - (float) Math.floor(turn), 1f, 1f);
                    r = colorScratch.r;
                    g = colorScratch.g;
                    b = colorScratch.b;
                    a = ring;
                }

                resolveWeights(x, y);

                float inside = edge(
                        Math.min(
                        weights[PropertiesSetting.PALETTE_WHEEL_CORNER_HUE],
                        Math.min(
                        weights[PropertiesSetting.PALETTE_WHEEL_CORNER_WHITE],
                        weights[PropertiesSetting.PALETTE_WHEEL_CORNER_BLACK])) * getTriangleHeight(),
                        soft);

                if (inside > 0f) {
                    colorScratch.setHSB(hue, 1f, 1f);
                    r = colorScratch.r * weights[0] + weights[1];
                    g = colorScratch.g * weights[0] + weights[1];
                    b = colorScratch.b * weights[0] + weights[1];
                    a = Math.max(a, inside);
                }

                float marker = Math.max(
                        ring(x - hueX, y - hueY),
                        ring(x - markX, y - markY));

                if (marker > 0f) {
                    float tone = darkMark && isNear(x - markX, y - markY) ? 0f : 1f;

                    r = r + (tone - r) * marker;
                    g = g + (tone - g) * marker;
                    b = b + (tone - b) * marker;
                    a = Math.max(a, marker);
                }

                texels.put(toByte(r)).put(toByte(g)).put(toByte(b)).put(toByte(a));
            }
        }

        texels.flip();
        textureManager.updateTexture2D(wheelTexture, 0, 0, size, size, texels);
    }

    private float ring(float dx, float dy) {

        float distance = Math.abs((float) Math.hypot(dx, dy) - PropertiesSetting.PALETTE_WHEEL_MARKER_RADIUS);

        return edge(
                PropertiesSetting.PALETTE_WHEEL_MARKER_WIDTH - distance,
                PropertiesSetting.PALETTE_WHEEL_EDGE_SOFTNESS);
    }

    private boolean isNear(float dx, float dy) {

        float reach = PropertiesSetting.PALETTE_WHEEL_MARKER_RADIUS + PropertiesSetting.PALETTE_WHEEL_MARKER_WIDTH
                * EngineSetting.RADIUS_SIDES;

        return dx * dx + dy * dy <= reach * reach;
    }

    // Triangle \\

    private void resolveCorners(float hue) {

        float radius = PropertiesSetting.PALETTE_WHEEL_TRIANGLE_RADIUS * PropertiesSetting.PALETTE_WHEEL_SIZE
                * EngineSetting.HALF;

        setCorner(PropertiesSetting.PALETTE_WHEEL_CORNER_HUE, hue, radius);
        setCorner(
                PropertiesSetting.PALETTE_WHEEL_CORNER_WHITE, hue + PropertiesSetting.PALETTE_WHEEL_WHITE_TURN, radius);
        setCorner(
                PropertiesSetting.PALETTE_WHEEL_CORNER_BLACK, hue + PropertiesSetting.PALETTE_WHEEL_BLACK_TURN, radius);
    }

    private void setCorner(int corner, float turn, float radius) {

        double angle = turn * EngineSetting.FULL_TURN_RADIANS_DOUBLE;

        corners[corner * EngineSetting.VECTOR2_COMPONENT_COUNT + EngineSetting.AXIS_X] =
                (float) Math.cos(angle) * radius;
        corners[corner * EngineSetting.VECTOR2_COMPONENT_COUNT + EngineSetting.AXIS_Y] =
                (float) Math.sin(angle) * radius;
    }

    private void resolveWeights(float x, float y) {

        float ax = getCornerX(PropertiesSetting.PALETTE_WHEEL_CORNER_HUE);
        float ay = getCornerY(PropertiesSetting.PALETTE_WHEEL_CORNER_HUE);
        float bx = getCornerX(PropertiesSetting.PALETTE_WHEEL_CORNER_WHITE);
        float by = getCornerY(PropertiesSetting.PALETTE_WHEEL_CORNER_WHITE);
        float cx = getCornerX(PropertiesSetting.PALETTE_WHEEL_CORNER_BLACK);
        float cy = getCornerY(PropertiesSetting.PALETTE_WHEEL_CORNER_BLACK);
        float area = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy);

        weights[PropertiesSetting.PALETTE_WHEEL_CORNER_HUE] = ((by - cy) * (x - cx) + (cx - bx) * (y - cy)) / area;
        weights[PropertiesSetting.PALETTE_WHEEL_CORNER_WHITE] = ((cy - ay) * (x - cx) + (ax - cx) * (y - cy)) / area;
        weights[PropertiesSetting.PALETTE_WHEEL_CORNER_BLACK] =
                1f - weights[PropertiesSetting.PALETTE_WHEEL_CORNER_HUE]
                - weights[PropertiesSetting.PALETTE_WHEEL_CORNER_WHITE];
    }

    private float getTriangleHeight() {
        return PropertiesSetting.PALETTE_WHEEL_TRIANGLE_RADIUS * PropertiesSetting.PALETTE_WHEEL_SIZE
                * EngineSetting.HALF
                * PropertiesSetting.PALETTE_WHEEL_TRIANGLE_HEIGHT_SHARE;
    }

    private float getCornerX(int corner) {
        return corners[corner * EngineSetting.VECTOR2_COMPONENT_COUNT + EngineSetting.AXIS_X];
    }

    private float getCornerY(int corner) {
        return corners[corner * EngineSetting.VECTOR2_COMPONENT_COUNT + EngineSetting.AXIS_Y];
    }

    // Utility \\

    private float edge(float distance, float softness) {
        return Math.clamp(distance / softness + EngineSetting.HALF, 0f, 1f);
    }

    private byte toByte(float value) {
        return (byte) Math.round(Math.clamp(value, 0f, 1f) * EngineSetting.PACKED_COLOR_CHANNEL_MASK);
    }

    // Accessible \\

    public void bind(ElementInstance wheelElementInstance) {

        this.elementInstance = wheelElementInstance;
        this.dragging = false;

        if (wheelElementInstance != null && wheelElementInstance.hasSprite())
            wheelElementInstance.getSpriteInstance().setTexture(wheelTexture);
    }

    private void refreshWheel() {

        float hue = characterEditorManager.getPaintHSB(CharacterEditorSetting.CHARACTER_PAINT_HSB_HUE);
        float saturation = characterEditorManager.getPaintHSB(CharacterEditorSetting.CHARACTER_PAINT_HSB_SATURATION);
        float brightness = characterEditorManager.getPaintHSB(CharacterEditorSetting.CHARACTER_PAINT_HSB_BRIGHTNESS);

        if (hue == shownHue && saturation == shownSaturation && brightness == shownBrightness)
            return;

        this.shownHue = hue;
        this.shownSaturation = saturation;
        this.shownBrightness = brightness;
        draw(hue, saturation, brightness);
    }
}
