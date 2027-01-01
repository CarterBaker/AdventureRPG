package application.bootstrap.dialoguepipeline.replymanager;

import application.bootstrap.dialoguepipeline.dialogue.DialogueAction;
import application.bootstrap.dialoguepipeline.reply.ReplyHandle;
import engine.root.EngineSetting;
import engine.root.ManagerPackage;
import engine.util.arpg.ArpgObjectStruct;
import engine.util.registry.RegistryUtility;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class ReplyManager extends ManagerPackage {

    /*
     * Owns the reply palette: everything a being can answer with. IDs are assigned in registration order, and a name
     * declared twice is rejected. Files of other kinds hand what they have beings say to buildReply(), which keeps it
     * here with the rest. Every reply is resolved in awake(), so the response model holds one weight per reply ID.
     */

    // Palette
    private Object2IntOpenHashMap<String> replyName2ReplyID;
    private ObjectArrayList<ReplyHandle> replyID2ReplyHandle;

    // Internal \\

    @Override
    protected void create() {

        // Palette
        this.replyName2ReplyID = RegistryUtility.createNameIndex();
        this.replyID2ReplyHandle = RegistryUtility.createPalette();
        create(ReplyLoader.class);
    }

    @Override
    protected void awake() {
        internalLoader.requestAll();
    }

    // Management \\

    short registerReplyName(String replyName) {
        return (short) RegistryUtility.registerID(
                replyName2ReplyID, replyID2ReplyHandle, replyName,
                EngineSetting.REGISTRY_SHORT_ID_COUNT);
    }

    void addReplyHandle(ReplyHandle replyHandle) {

        short replyID = replyHandle.getReplyID();

        if (replyID2ReplyHandle.get(replyID) != null)
            throwException("Duplicate reply name: '" + replyHandle.getReplyName()
                    + "' is declared more than once — every reply name must be unique");

        replyID2ReplyHandle.set(replyID, replyHandle);
    }

    // Build \\

    public short buildReply(
            ArpgObjectStruct replyArpg,
            String replyName,
            DialogueAction dialogueAction,
            String owner) {

        ReplyHandle replyHandle = ((ReplyLoader) internalLoader).build(replyArpg, replyName, dialogueAction, owner);

        addReplyHandle(replyHandle);

        return replyHandle.getReplyID();
    }

    // Accessible \\

    public boolean hasReply(String replyName) {
        return RegistryUtility.getHandle(replyName2ReplyID, replyID2ReplyHandle, replyName) != null;
    }

    public short getReplyIDFromReplyName(String replyName) {

        if (!hasReply(replyName) && internalLoader != null)
            ((ReplyLoader) internalLoader).request(replyName);

        if (!hasReply(replyName))
            throwException("Reply not found after load: \"" + replyName + "\"");

        return (short) replyName2ReplyID.getInt(replyName);
    }

    public ReplyHandle getReplyHandleFromReplyID(short replyID) {

        ReplyHandle replyHandle = RegistryUtility.getHandle(replyID2ReplyHandle, replyID);

        if (replyHandle == null)
            throwException("Reply ID not found: " + replyID);

        return replyHandle;
    }

    public int getReplyIDCount() {
        return replyID2ReplyHandle.size();
    }
}
