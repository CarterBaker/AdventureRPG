package editor.bootstrap.commandpipeline.commandmanager;

import java.io.File;

import editor.bootstrap.commandpipeline.CommandSetting;
import editor.bootstrap.commandpipeline.command.CommandData;
import editor.bootstrap.commandpipeline.command.CommandHandle;
import editor.bootstrap.commandpipeline.command.CommandTarget;
import engine.root.BuilderPackage;
import engine.util.arpg.ArpgArrayStruct;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.arpg.ArpgUtility;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

class CommandBuilder extends BuilderPackage {

    /*
     * Parses one command group ARPG file into a CommandHandle per entry of its
     * "commands". Every command needs a name, which must be a single word so
     * it can be typed; the label defaults to the name, and "arguments" lists
     * the argument names in the order they are typed. A command that takes
     * no arguments runs with one click from the command console's tree. A
     * command marked "shared" acts on state every window shares, such as the
     * world's clock, so it runs in one Dev window instead of each. A
     * command's "target" names the editor tool it runs in, the Dev windows
     * unless it names another.
     */

    // Build \\

    ObjectArrayList<CommandHandle> build(File file, String groupName) {

        ArpgObjectStruct arpg = ArpgUtility.loadObject(file);
        ArpgArrayStruct commandsArpg = ArpgUtility.validateArray(arpg, CommandSetting.COMMAND_KEY_COMMANDS);
        ObjectArrayList<CommandHandle> commandHandles = new ObjectArrayList<>(commandsArpg.size());

        for (int i = 0; i < commandsArpg.size(); i++)
            commandHandles.add(buildCommand(commandsArpg.get(i).getAsObject(), groupName));

        return commandHandles;
    }

    private CommandHandle buildCommand(ArpgObjectStruct commandArpg, String groupName) {

        String commandName = ArpgUtility.validateString(commandArpg, CommandSetting.COMMAND_KEY_NAME);

        if (!isSingleWord(commandName))
            throwException("Command group '" + groupName + "' declares command '" + commandName
                    + "', but a command name must be a single word.");

        String label = ArpgUtility.getString(commandArpg, CommandSetting.COMMAND_KEY_LABEL, commandName);
        String[] argumentNames = parseArgumentNames(commandArpg, commandName, groupName);

        CommandData commandData = new CommandData(
                commandName,
                label,
                groupName,
                argumentNames,
                buildUsage(commandName, argumentNames),
                ArpgUtility.getBoolean(commandArpg, CommandSetting.COMMAND_KEY_SHARED, false),
                ArpgUtility
                .getEnum(commandArpg, CommandSetting.COMMAND_KEY_TARGET, CommandTarget.class, CommandTarget.DEV));

        CommandHandle commandHandle = create(CommandHandle.class);

        commandHandle.constructor(commandData);

        return commandHandle;
    }

    // Parse \\

    private String[] parseArgumentNames(ArpgObjectStruct commandArpg, String commandName, String groupName) {

        if (!ArpgUtility.hasArray(commandArpg, CommandSetting.COMMAND_KEY_ARGUMENTS))
            return new String[0];

        ArpgArrayStruct argumentsArpg = ArpgUtility.validateArray(commandArpg, CommandSetting.COMMAND_KEY_ARGUMENTS);
        String[] argumentNames = new String[argumentsArpg.size()];

        for (int i = 0; i < argumentNames.length; i++) {

            argumentNames[i] = argumentsArpg.get(i).getAsString();

            if (!isSingleWord(argumentNames[i]))
                throwException("Command '" + commandName + "' in group '" + groupName + "' declares argument '"
                        + argumentNames[i] + "', but an argument name must be a single word.");
        }

        return argumentNames;
    }

    private String buildUsage(String commandName, String[] argumentNames) {

        StringBuilder usageStringBuilder = new StringBuilder(commandName);

        for (int i = 0; i < argumentNames.length; i++)
            usageStringBuilder.append(CommandSetting.COMMAND_ARGUMENT_OPEN)
                    .append(argumentNames[i])
                    .append(CommandSetting.COMMAND_ARGUMENT_CLOSE);

        return usageStringBuilder.toString();
    }

    // Utility \\

    private boolean isSingleWord(String text) {
        return !text.isEmpty() && text.split(CommandSetting.COMMAND_TOKEN_SEPARATOR_PATTERN)[0].equals(text);
    }
}
