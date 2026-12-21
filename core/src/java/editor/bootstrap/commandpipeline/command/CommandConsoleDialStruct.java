package editor.bootstrap.commandpipeline.command;

import application.bootstrap.menupipeline.element.ElementInstance;
import engine.root.EngineSetting;
import engine.root.StructPackage;

public class CommandConsoleDialStruct extends StructPackage {

    /*
     * One dial in the command console's tree: the time unit it turns, the
     * command it sends, the face it is turned by, the needle and value label
     * it shows, and the value and turn last drawn on it, so a dial is redrawn
     * only when either changes.
     */

    // Dial
    private final DevTimeUnit unit;
    private final CommandHandle commandHandle;

    // Elements
    private final ElementInstance elementInstance;
    private final ElementInstance needleElementInstance;
    private final ElementInstance valueElementInstance;

    // Shown
    private int shownValue;
    private int shownStepsPerTurn;

    // Constructor \\

    public CommandConsoleDialStruct(
            DevTimeUnit unit,
            CommandHandle commandHandle,
            ElementInstance elementInstance,
            ElementInstance needleElementInstance,
            ElementInstance valueElementInstance) {

        // Dial
        this.unit = unit;
        this.commandHandle = commandHandle;

        // Elements
        this.elementInstance = elementInstance;
        this.needleElementInstance = needleElementInstance;
        this.valueElementInstance = valueElementInstance;

        // Shown
        this.shownValue = EngineSetting.INDEX_NOT_FOUND;
        this.shownStepsPerTurn = EngineSetting.INDEX_NOT_FOUND;
    }

    // Management \\

    public boolean isShowing(int value, int stepsPerTurn) {
        return shownValue == value && shownStepsPerTurn == stepsPerTurn;
    }

    public void setShown(int value, int stepsPerTurn) {

        this.shownValue = value;
        this.shownStepsPerTurn = stepsPerTurn;
    }

    // Accessible \\

    public DevTimeUnit getUnit() {
        return unit;
    }

    public CommandHandle getCommandHandle() {
        return commandHandle;
    }

    public ElementInstance getFaceElement() {
        return elementInstance;
    }

    public ElementInstance getNeedleElement() {
        return needleElementInstance;
    }

    public ElementInstance getValueElement() {
        return valueElementInstance;
    }
}
