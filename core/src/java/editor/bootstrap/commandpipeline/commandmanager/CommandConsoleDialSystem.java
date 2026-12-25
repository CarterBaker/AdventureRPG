package editor.bootstrap.commandpipeline.commandmanager;

import application.bootstrap.calendarpipeline.calendar.CalendarHandle;
import application.bootstrap.calendarpipeline.clock.ClockHandle;
import application.bootstrap.calendarpipeline.clockmanager.ClockManager;
import application.bootstrap.menupipeline.element.ElementInstance;
import application.bootstrap.menupipeline.menumanager.MenuManager;
import application.kernel.inputpipeline.inputmanager.InputManager;
import application.kernel.windowpipeline.window.WindowInstance;
import editor.bootstrap.commandpipeline.CommandSetting;
import editor.bootstrap.commandpipeline.command.CommandConsoleDialStruct;
import editor.bootstrap.commandpipeline.command.CommandHandle;
import editor.bootstrap.commandpipeline.command.DevTimeUnit;
import editor.bootstrap.commandpipeline.util.DevTimeUtility;
import engine.root.EngineSetting;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class CommandConsoleDialSystem extends SystemPackage {

    /*
     * The round dials the command console's tree shows for the time command,
     * one per unit of the clock. Each dial's needle and value follow the
     * shared clock live. Pressing a dial's face and circling the cursor
     * around it turns it, clockwise forward and counter-clockwise back, and
     * every whole step it passes advances its unit by one at once, carrying
     * into every larger unit as a clock does, so the world changes as the
     * dial turns; its minus and plus buttons step it by one. A cyclic unit's
     * needle goes once around its dial and reads like a clock hand; the year
     * and the age turn a fixed number of steps per turn. The cursor is
     * ignored close to the centre, where its angle is unsteady.
     */

    // Internal
    private InputManager inputManager;
    private MenuManager menuManager;
    private ClockManager clockManager;
    private CommandManager commandManager;

    // Dials
    private ObjectArrayList<CommandConsoleDialStruct> dials;

    // Drag
    private CommandConsoleDialStruct commandConsoleDialStruct;
    private int sentSteps;
    private double dragSteps;
    private float dragAngle;
    private boolean dragAngleTracked;

    // Internal \\

    @Override
    protected void create() {

        // Dials
        this.dials = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.inputManager = get(InputManager.class);
        this.menuManager = get(MenuManager.class);
        this.clockManager = get(ClockManager.class);
        this.commandManager = get(CommandManager.class);
    }

    // Update \\

    @Override
    protected void update() {

        if (commandConsoleDialStruct != null
                && !inputManager.getRawInput(context.getWindow()).isMouseDown(CommandSetting.COMMAND_DRAG_BUTTON))
            this.commandConsoleDialStruct = null;

        for (int i = 0; i < dials.size(); i++)
            refreshDial(dials.get(i));
    }

    private void refreshDial(CommandConsoleDialStruct commandConsoleDialStruct) {

        ClockHandle clockHandle = clockManager.getClockHandle();
        CalendarHandle calendarHandle = clockManager.getCalendarHandle();
        DevTimeUnit unit = commandConsoleDialStruct.getUnit();

        int value = DevTimeUtility.getValue(unit, clockHandle, calendarHandle);
        int stepsPerTurn = resolveStepsPerTurn(unit, clockHandle, calendarHandle);

        if (commandConsoleDialStruct.isShowing(value, stepsPerTurn))
            return;

        int turnSteps = Math.floorMod(value - DevTimeUtility.getMinimum(unit, calendarHandle), stepsPerTurn);

        commandConsoleDialStruct.getNeedleElement().setRotation(
                -turnSteps * CommandSetting.COMMAND_CONSOLE_DIAL_FULL_TURN_DEGREES / stepsPerTurn);
        commandConsoleDialStruct.getValueElement().setFontText(
                DevTimeUtility.formatValue(unit, value, clockManager.getClockHandle(), calendarHandle));
        commandConsoleDialStruct.setShown(value, stepsPerTurn);
    }

    // Layout \\

    public void clearDials() {

        dials.clear();
        this.commandConsoleDialStruct = null;
    }

    public boolean isAvailable(DevTimeUnit unit) {
        return DevTimeUtility.isAvailable(unit, clockManager.getClockHandle());
    }

    public void addDial(ElementInstance elementInstance, CommandHandle commandHandle, DevTimeUnit unit) {

        ElementInstance dialElementInstance =
                menuManager.inject(elementInstance, CommandSetting.COMMAND_CONSOLE_MENU_DIAL, null);

        dialElementInstance.findChildById(CommandSetting.COMMAND_CONSOLE_ELEMENT_DIAL_LABEL).setFontText(
                unit.getTitle());
        dialElementInstance.findChildById(CommandSetting.COMMAND_CONSOLE_ELEMENT_DIAL_DECREASE).setActionArgOverride(
                unit.getUnitName());
        dialElementInstance.findChildById(CommandSetting.COMMAND_CONSOLE_ELEMENT_DIAL_INCREASE).setActionArgOverride(
                unit.getUnitName());

        dials.add(new CommandConsoleDialStruct(
                unit,
                commandHandle,
                dialElementInstance.findChildById(CommandSetting.COMMAND_CONSOLE_ELEMENT_DIAL_FACE),
                dialElementInstance.findChildById(CommandSetting.COMMAND_CONSOLE_ELEMENT_DIAL_NEEDLE),
                dialElementInstance.findChildById(CommandSetting.COMMAND_CONSOLE_ELEMENT_DIAL_VALUE)));
    }

    // Turn \\

    public void turnDial(ElementInstance elementInstance) {

        if (commandConsoleDialStruct == null)
            beginDrag(elementInstance);

        if (commandConsoleDialStruct == null || commandConsoleDialStruct.getFaceElement() != elementInstance)
            return;

        if (!isOutsideDeadZone(elementInstance)) {
            this.dragAngleTracked = false;
            return;
        }

        float angle = resolveCursorAngle(elementInstance);

        if (!dragAngleTracked) {
            this.dragAngle = angle;
            this.dragAngleTracked = true;
            return;
        }

        float delta = wrapDegrees(angle - dragAngle);
        int stepsPerTurn = resolveStepsPerTurn(
                commandConsoleDialStruct.getUnit(),
                clockManager.getClockHandle(),
                clockManager.getCalendarHandle());

        this.dragAngle = angle;
        this.dragSteps -= delta / CommandSetting.COMMAND_CONSOLE_DIAL_FULL_TURN_DEGREES * stepsPerTurn;

        int steps = (int) Math.round(dragSteps);

        if (steps == sentSteps)
            return;

        sendSteps(commandConsoleDialStruct, steps - sentSteps);
        this.sentSteps = steps;
    }

    private void beginDrag(ElementInstance elementInstance) {

        CommandConsoleDialStruct dialCommandConsoleDialStruct = findDial(elementInstance);

        if (dialCommandConsoleDialStruct == null)
            return;

        this.commandConsoleDialStruct = dialCommandConsoleDialStruct;
        this.sentSteps = 0;
        this.dragSteps = 0.0;
        this.dragAngleTracked = false;
    }

    // Step \\

    public void stepDial(String unitName, int step) {

        CommandConsoleDialStruct commandConsoleDialStruct = findDial(DevTimeUnit.fromUnitName(unitName));

        if (commandConsoleDialStruct != null)
            sendSteps(commandConsoleDialStruct, step);
    }

    // Send \\

    private void sendSteps(CommandConsoleDialStruct commandConsoleDialStruct, int steps) {
        commandManager.executeCommand(commandConsoleDialStruct.getCommandHandle().getCommandName()
                + CommandSetting.COMMAND_TOKEN_SEPARATOR + commandConsoleDialStruct.getUnit().getUnitName()
                + CommandSetting.COMMAND_TOKEN_SEPARATOR + steps);
    }

    // Utility \\

    private int resolveStepsPerTurn(DevTimeUnit unit, ClockHandle clockHandle, CalendarHandle calendarHandle) {

        if (!unit.isCyclic())
            return CommandSetting.COMMAND_CONSOLE_DIAL_OPEN_STEPS_PER_TURN;

        return DevTimeUtility.getMaximum(unit, clockHandle, calendarHandle)
                - DevTimeUtility.getMinimum(unit, calendarHandle) + 1;
    }

    private boolean isOutsideDeadZone(ElementInstance elementInstance) {

        WindowInstance windowInstance = context.getWindow();
        float dx = inputManager.getHoverMouseX(windowInstance) - resolveCenterX(elementInstance);
        float dy = inputManager.getHoverMouseY(windowInstance) - resolveCenterY(elementInstance);
        float deadRadius = Math.min(elementInstance.getComputedW(), elementInstance.getComputedH()) * EngineSetting.HALF
                * CommandSetting.COMMAND_CONSOLE_DIAL_DEAD_ZONE;

        return dx * dx + dy * dy > deadRadius * deadRadius;
    }

    private float resolveCursorAngle(ElementInstance elementInstance) {

        WindowInstance windowInstance = context.getWindow();

        return (float) Math.toDegrees(Math.atan2(
                inputManager.getHoverMouseY(windowInstance) - resolveCenterY(elementInstance),
                inputManager.getHoverMouseX(windowInstance) - resolveCenterX(elementInstance)));
    }

    private float resolveCenterX(ElementInstance elementInstance) {
        return elementInstance.getComputedLeft() + elementInstance.getComputedW() * EngineSetting.HALF;
    }

    private float resolveCenterY(ElementInstance elementInstance) {
        return elementInstance.getComputedTop() + elementInstance.getComputedH() * EngineSetting.HALF;
    }

    private float wrapDegrees(float degrees) {

        float wrapped = degrees % CommandSetting.COMMAND_CONSOLE_DIAL_FULL_TURN_DEGREES;

        if (wrapped >= CommandSetting.COMMAND_CONSOLE_DIAL_HALF_TURN_DEGREES)
            wrapped -= CommandSetting.COMMAND_CONSOLE_DIAL_FULL_TURN_DEGREES;
        else if (wrapped < -CommandSetting.COMMAND_CONSOLE_DIAL_HALF_TURN_DEGREES)
            wrapped += CommandSetting.COMMAND_CONSOLE_DIAL_FULL_TURN_DEGREES;

        return wrapped;
    }

    private CommandConsoleDialStruct findDial(ElementInstance elementInstance) {

        for (int i = 0; i < dials.size(); i++)
            if (dials.get(i).getFaceElement() == elementInstance)
                return dials.get(i);

        return null;
    }

    private CommandConsoleDialStruct findDial(DevTimeUnit unit) {

        for (int i = 0; i < dials.size(); i++)
            if (dials.get(i).getUnit() == unit)
                return dials.get(i);

        return null;
    }
}
