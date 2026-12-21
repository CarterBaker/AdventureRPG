package application.runtime.trainer;

import java.io.BufferedReader;
import java.io.PrintStream;

import application.bootstrap.dialoguepipeline.dialoguemanager.TrainerTalkSystem;
import engine.root.ContextPackage;

public class TrainerContext extends ContextPackage {

    /*
     * Context paired with the trainer engine's hidden window. Creates the one system that holds practice talks over the
     * console and forwards it the console the engine hands over, since the engine's log takes over the standard streams
     * while it runs. Nothing else runs: no menu, world or player.
     */

    // Talk
    private TrainerTalkSystem trainerTalkSystem;

    // Internal \\

    @Override
    protected void create() {
        this.trainerTalkSystem = create(TrainerTalkSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Console \\

    public void bindConsole(PrintStream console, BufferedReader input) {
        trainerTalkSystem.bindConsole(console, input);
    }
}
