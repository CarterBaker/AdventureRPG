package editor.bootstrap.toolpipeline.tool;

import application.kernel.inputpipeline.input.RawInputHandle;
import editor.bootstrap.toolpipeline.ToolSetting;
import engine.input.Keys;
import engine.root.StructPackage;

public class TypedNumberStruct extends StructPackage {

    /*
     * The number typed while a gesture is held, as Blender takes one in the middle of a move: digits and the point add
     * to it, Backspace takes the last away, and the minus turns its sign round whenever it is pressed. Until a digit
     * is typed there is no number and the gesture follows the pointer.
     */

    // Number
    private final StringBuilder digitStringBuilder;
    private boolean negative;
    private float value;

    // Constructor \\

    public TypedNumberStruct() {

        // Number
        this.digitStringBuilder = new StringBuilder();
    }

    // Read \\

    public void read(RawInputHandle rawInputHandle) {

        boolean changed = false;

        for (int i = 0; i < ToolSetting.TYPED_NUMBER_DIGITS; i++)
            if (rawInputHandle.isKeyClicked(Keys.NUM_0 + i) || rawInputHandle.isKeyClicked(Keys.NUMPAD_0 + i)) {
                digitStringBuilder.append(i);
                changed = true;
            }

        if ((rawInputHandle.isKeyClicked(Keys.PERIOD) || rawInputHandle.isKeyClicked(Keys.NUMPAD_DECIMAL))
                && digitStringBuilder.indexOf(ToolSetting.TYPED_NUMBER_POINT) < 0) {
            digitStringBuilder.append(ToolSetting.TYPED_NUMBER_POINT);
            changed = true;
        }

        if (rawInputHandle.isKeyClicked(Keys.BACKSPACE) && !digitStringBuilder.isEmpty()) {
            digitStringBuilder.setLength(digitStringBuilder.length() - 1);
            changed = true;
        }

        if (rawInputHandle.isKeyClicked(Keys.MINUS) || rawInputHandle.isKeyClicked(Keys.NUMPAD_SUBTRACT)) {
            this.negative = !negative;
            changed = true;
        }

        if (changed)
            resolveValue();
    }

    private void resolveValue() {

        this.value = hasValue() ? Float.parseFloat(digitStringBuilder.toString()) : 0f;

        if (negative)
            this.value = -value;
    }

    public void clear() {

        digitStringBuilder.setLength(0);
        this.negative = false;
        this.value = 0f;
    }

    // Accessible \\

    public boolean hasValue() {
        return digitStringBuilder.length() > 1
                || digitStringBuilder.length() == 1
                && digitStringBuilder.indexOf(ToolSetting.TYPED_NUMBER_POINT) < 0;
    }

    public float getValue() {
        return value;
    }
}
