package editor.bootstrap.commandpipeline.commandmanager;

import java.util.function.Consumer;

import application.bootstrap.calendarpipeline.CalendarSetting;
import editor.bootstrap.commandpipeline.CommandSetting;
import editor.bootstrap.commandpipeline.command.CommandStruct;
import editor.bootstrap.recorderpipeline.recordermanager.RecorderManager;
import engine.root.SystemPackage;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class DevCommandSystem extends SystemPackage {

    /*
     * Receives the commands the command console routes to this Dev window and
     * runs them during this window's own update, inside its crash boundary.
     * Every command this window can act on is mapped to its action once;
     * a command it has no action for is reported against the window. The
     * recorder's commands drive the one recorder every window shares.
     */

    // Internal
    private FreeCameraSystem freeCameraSystem;
    private DevItemSystem devItemSystem;
    private DevVehicleSystem devVehicleSystem;
    private DevTeleportSystem devTeleportSystem;
    private DevSpeciesSystem devSpeciesSystem;
    private DevTimeSystem devTimeSystem;
    private RecorderManager recorderManager;

    // Palette
    private Object2ObjectOpenHashMap<String, Consumer<CommandStruct>> commandName2Action;

    // Commands
    private ObjectArrayList<CommandStruct> pendingCommands;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.commandName2Action = new Object2ObjectOpenHashMap<>();
        registerActions();

        // Commands
        this.pendingCommands = new ObjectArrayList<>();
    }

    @Override
    protected void get() {

        this.freeCameraSystem = get(FreeCameraSystem.class);
        this.devItemSystem = get(DevItemSystem.class);
        this.devVehicleSystem = get(DevVehicleSystem.class);
        this.devTeleportSystem = get(DevTeleportSystem.class);
        this.devSpeciesSystem = get(DevSpeciesSystem.class);
        this.devTimeSystem = get(DevTimeSystem.class);
        this.recorderManager = get(RecorderManager.class);
    }

    private void registerActions() {

        commandName2Action.put(CommandSetting.COMMAND_FLY, command -> freeCameraSystem.toggleFreeCamera());
        commandName2Action.put(CommandSetting.COMMAND_GIVE, command -> devItemSystem.giveItem(command.getArgument(0)));
        commandName2Action.put(CommandSetting.COMMAND_SPAWN_VEHICLE,
                command -> devVehicleSystem.spawnVehicle(command.getArgument(0)));
        commandName2Action.put(CommandSetting.COMMAND_REMOVE_VEHICLE, command -> devVehicleSystem.removeVehicle());
        commandName2Action.put(CommandSetting.COMMAND_TELEPORT,
                command -> devTeleportSystem.teleport(command.getArgument(0), command.getArgument(1)));
        commandName2Action.put(CommandSetting.COMMAND_TRAVEL,
                command -> devTeleportSystem.travel(command.getArgument(0)));
        commandName2Action.put(CommandSetting.COMMAND_SPECIES,
                command -> devSpeciesSystem.become(command.getArgument(0)));
        commandName2Action.put(CommandSetting.COMMAND_TIME,
                command -> devTimeSystem.advanceTime(command.getArgument(0), command.getArgument(1)));
        commandName2Action.put(CommandSetting.COMMAND_DAWN,
                command -> devTimeSystem.skipToTimeOfDay(CalendarSetting.CLOCK_QUARTER));
        commandName2Action.put(CommandSetting.COMMAND_NOON,
                command -> devTimeSystem.skipToTimeOfDay(CalendarSetting.CLOCK_NOON));
        commandName2Action.put(CommandSetting.COMMAND_DUSK,
                command -> devTimeSystem.skipToTimeOfDay(CalendarSetting.CLOCK_THREE_QUARTERS));
        commandName2Action.put(CommandSetting.COMMAND_MIDNIGHT,
                command -> devTimeSystem.skipToTimeOfDay(CommandSetting.COMMAND_TIME_RAW_MIDNIGHT));
        commandName2Action.put(CommandSetting.COMMAND_RECORD, command -> recorderManager.record());
        commandName2Action.put(CommandSetting.COMMAND_PLAY, command -> recorderManager.play());
        commandName2Action.put(CommandSetting.COMMAND_STOP, command -> recorderManager.stop());
    }

    // Update \\

    @Override
    protected void update() {

        for (int i = 0; i < pendingCommands.size(); i++)
            executeCommand(pendingCommands.get(i));

        pendingCommands.clear();
    }

    private void executeCommand(CommandStruct commandStruct) {

        Consumer<CommandStruct> action = commandName2Action.get(commandStruct.getCommandName());

        if (action == null) {
            errorLog(context.getWindow().getTitle() + CommandSetting.COMMAND_MESSAGE_NO_ACTION
                    + commandStruct.getCommandName());
            return;
        }

        action.accept(commandStruct);
    }

    // Accessible \\

    public void queueCommand(CommandStruct commandStruct) {
        pendingCommands.add(commandStruct);
    }
}
