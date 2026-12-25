package application.kernel.inputpipeline.input;

import java.util.Arrays;

import engine.input.Binding;
import engine.input.BindingType;
import engine.input.InputCode;
import engine.root.EngineSetting;
import engine.root.HandlePackage;

public class RawInputHandle extends HandlePackage {

    /*
     * Per-context snapshot of raw hardware state written each frame by InputSystem.
     * Everything that needs to know what the user is physically doing reads from
     * here.
     * InputSystem only writes if the mouse is hovering over this context's window —
     * otherwise all state stays false/zero. While a gesture of its own holds the pointer, the tools read it at rest
     * where the gesture began. No concept of active or focused window.
     */

    // Keys
    private boolean[] keysClicked;
    private boolean[] keysHeld;
    private boolean[] keysReleased;

    // Buttons
    private boolean[] buttonsClicked;
    private boolean[] buttonsHeld;
    private boolean[] buttonsReleased;

    // Mouse
    private float mouseX;
    private float mouseY;
    private float deltaX;
    private float deltaY;

    // Scroll
    private float scrollX;
    private float scrollY;

    // Internal \\

    @Override
    protected void create() {

        // Keys
        this.keysClicked = new boolean[EngineSetting.INPUT_KEY_CODE_COUNT];
        this.keysHeld = new boolean[EngineSetting.INPUT_KEY_CODE_COUNT];
        this.keysReleased = new boolean[EngineSetting.INPUT_KEY_CODE_COUNT];

        // Buttons
        this.buttonsClicked = new boolean[EngineSetting.INPUT_MOUSE_BUTTON_COUNT];
        this.buttonsHeld = new boolean[EngineSetting.INPUT_MOUSE_BUTTON_COUNT];
        this.buttonsReleased = new boolean[EngineSetting.INPUT_MOUSE_BUTTON_COUNT];
    }

    public void write(
            boolean[] keysClicked, boolean[] keysHeld, boolean[] keysReleased,
            boolean[] buttonsClicked, boolean[] buttonsHeld, boolean[] buttonsReleased,
            float mouseX, float mouseY, float deltaX, float deltaY,
            float scrollX, float scrollY) {

        System.arraycopy(keysClicked, 0, this.keysClicked, 0, this.keysClicked.length);
        System.arraycopy(keysHeld, 0, this.keysHeld, 0, this.keysHeld.length);
        System.arraycopy(keysReleased, 0, this.keysReleased, 0, this.keysReleased.length);
        System.arraycopy(buttonsClicked, 0, this.buttonsClicked, 0, this.buttonsClicked.length);
        System.arraycopy(buttonsHeld, 0, this.buttonsHeld, 0, this.buttonsHeld.length);
        System.arraycopy(buttonsReleased, 0, this.buttonsReleased, 0, this.buttonsReleased.length);

        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.deltaX = deltaX;
        this.deltaY = deltaY;
        this.scrollX = scrollX;
        this.scrollY = scrollY;
    }

    public void clear() {

        Arrays.fill(keysClicked, false);
        Arrays.fill(keysHeld, false);
        Arrays.fill(keysReleased, false);
        Arrays.fill(buttonsClicked, false);
        Arrays.fill(buttonsHeld, false);
        Arrays.fill(buttonsReleased, false);
        mouseX = mouseY = deltaX = deltaY = 0f;
        scrollX = scrollY = 0f;
    }

    // Hold \\

    public void hold(float mouseX, float mouseY) {

        clear();
        this.mouseX = mouseX;
        this.mouseY = mouseY;
    }

    // Keys \\

    public boolean isKeyClicked(int key) {
        return key >= 0 && key < keysClicked.length && keysClicked[key];
    }

    public boolean isKeyHeld(int key) {
        return key >= 0 && key < keysHeld.length && keysHeld[key];
    }

    public boolean isKeyReleased(int key) {
        return key >= 0 && key < keysReleased.length && keysReleased[key];
    }

    // Buttons \\

    public boolean isButtonClicked(int btn) {
        return btn >= 0 && btn < buttonsClicked.length && buttonsClicked[btn];
    }

    public boolean isButtonHeld(int btn) {
        return btn >= 0 && btn < buttonsHeld.length && buttonsHeld[btn];
    }

    // Bindings \\

    public boolean isBindingHeld(Binding binding) {

        for (InputCode code : binding.getCodes()) {
            if (code.type == BindingType.KEY && !isKeyHeld(code.code))
                return false;

            if (code.type == BindingType.BUTTON && !isButtonHeld(code.code))
                return false;
        }

        return true;
    }

    public boolean isBindingClicked(Binding binding) {

        InputCode[] codes = binding.getCodes();

        for (int i = 0; i < codes.length - 1; i++) {
            if (codes[i].type == BindingType.KEY && !isKeyHeld(codes[i].code))
                return false;

            if (codes[i].type == BindingType.BUTTON && !isButtonHeld(codes[i].code))
                return false;
        }

        InputCode trigger = codes[codes.length - 1];

        return trigger.type == BindingType.KEY
                ? isKeyClicked(trigger.code)
                : isButtonClicked(trigger.code);
    }

    // Mouse \\

    public float getMouseX() {
        return mouseX;
    }

    public float getMouseY() {
        return mouseY;
    }

    public float getDeltaX() {
        return deltaX;
    }

    public float getDeltaY() {
        return deltaY;
    }

    // Scroll \\

    public float getScrollX() {
        return scrollX;
    }

    public float getScrollY() {
        return scrollY;
    }
}