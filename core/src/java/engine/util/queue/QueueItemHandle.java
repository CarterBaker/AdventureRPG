package engine.util.queue;

import engine.root.HandlePackage;

public class QueueItemHandle extends HandlePackage {

    /*
     * One named slot of a QueueInstance, cycled in turn by the queue's owner.
     */

    // Internal
    private String queueItemName;
    private int queueItemID;

    // Constructor \\

    void constructor(
            String queueItemName,
            int queueItemID) {

        // Internal
        this.queueItemName = queueItemName;
        this.queueItemID = queueItemID;
    }

    // Accessible \\

    public String getQueueItemName() {
        return queueItemName;
    }

    public int getQueueItemID() {
        return queueItemID;
    }
}