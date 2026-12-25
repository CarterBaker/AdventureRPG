package editor.bootstrap.commandpipeline.command;

import editor.bootstrap.commandpipeline.CommandSetting;
import engine.root.HandlePackage;

public class CommandHandle extends HandlePackage {

    /*
     * Persistent reference to one loaded console command. Registered and owned
     * by CommandManager. Delegates all accessors through CommandData. A
     * command whose one argument is an item is picked from the command
     * console's item tiles, one whose one argument is a vehicle from its
     * vehicle tiles, one whose one argument is a planet from the universe's
     * planets, one whose one argument is a species from every species, one
     * whose two arguments are a chunk's X and Y from its chunk fields, and one
     * whose two arguments are a time unit and an amount to move it by from its
     * dials.
     */

    // Internal
    private CommandData commandData;

    // Constructor \\

    public void constructor(CommandData commandData) {

        // Internal
        this.commandData = commandData;
    }

    // Accessible \\

    public String getCommandName() {
        return commandData.getCommandName();
    }

    public String getLabel() {
        return commandData.getLabel();
    }

    public String getGroupName() {
        return commandData.getGroupName();
    }

    public int getArgumentCount() {
        return commandData.getArgumentCount();
    }

    public String getArgumentName(int index) {
        return commandData.getArgumentName(index);
    }

    public String getUsage() {
        return commandData.getUsage();
    }

    public boolean isShared() {
        return commandData.isShared();
    }

    public CommandTarget getTarget() {
        return commandData.getTarget();
    }

    public boolean isArgumentFree() {
        return commandData.getArgumentCount() == 0;
    }

    public boolean takesItem() {
        return commandData.getArgumentCount() == 1
                && commandData.getArgumentName(0).equals(CommandSetting.COMMAND_ARGUMENT_ITEM);
    }

    public boolean takesVehicle() {
        return commandData.getArgumentCount() == 1
                && commandData.getArgumentName(0).equals(CommandSetting.COMMAND_ARGUMENT_VEHICLE);
    }

    public boolean takesPlanet() {
        return commandData.getArgumentCount() == 1
                && commandData.getArgumentName(0).equals(CommandSetting.COMMAND_ARGUMENT_PLANET);
    }

    public boolean takesSpecies() {
        return commandData.getArgumentCount() == 1
                && commandData.getArgumentName(0).equals(CommandSetting.COMMAND_ARGUMENT_SPECIES);
    }

    public boolean takesChunk() {
        return commandData.getArgumentCount() == CommandSetting.COMMAND_PAIR_ARGUMENT_COUNT
                && commandData.getArgumentName(0).equals(CommandSetting.COMMAND_ARGUMENT_CHUNK_X)
                && commandData.getArgumentName(1).equals(CommandSetting.COMMAND_ARGUMENT_CHUNK_Y);
    }

    public boolean takesTime() {
        return commandData.getArgumentCount() == CommandSetting.COMMAND_PAIR_ARGUMENT_COUNT
                && commandData.getArgumentName(0).equals(CommandSetting.COMMAND_ARGUMENT_TIME_UNIT)
                && commandData.getArgumentName(1).equals(CommandSetting.COMMAND_ARGUMENT_TIME_AMOUNT);
    }
}
