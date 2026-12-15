package engine.root;

public enum EngineState {

    /*
     * The engine's own lifecycle state: the kernel and bootstrap cycles, the create and start cycles that bring
     * every context up, the running update cycle, and exit.
     */

    KERNEL,
    BOOTSTRAP,
    CREATE,
    START,
    UPDATE,
    EXIT;
}