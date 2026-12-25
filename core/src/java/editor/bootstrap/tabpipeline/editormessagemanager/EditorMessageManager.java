package editor.bootstrap.tabpipeline.editormessagemanager;

import engine.root.ManagerPackage;

public class EditorMessageManager extends ManagerPackage {

    /*
     * Holds the last thing any editor tool had to say: what it did, or why it refused. A tool still shows its message
     * in its own status, which can be too narrow for all of it; the hint bar reads it from here and shows it whole.
     */

    // State
    private String message;
    private int revision;

    // Accessible \\

    public void report(String message) {

        if (message == null || message.isEmpty())
            return;

        this.message = message;
        this.revision++;
    }

    public String getMessage() {
        return message;
    }

    public int getRevision() {
        return revision;
    }
}
