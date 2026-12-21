package application.runtime.benchmark;

import application.bootstrap.worldpipeline.worldstreammanager.FlightBenchmarkSystem;
import application.runtime.RuntimeContext;

public class FlightBenchmarkContext extends RuntimeContext {

    /*
     * Context paired with the frame-time benchmark engine's hidden window. Runs every system the game runs, exactly as
     * the game does, and adds the one system that flies the player's camera along a fixed line and times each frame.
     */

    // Benchmark
    private FlightBenchmarkSystem flightBenchmarkSystem;

    // Internal \\

    @Override
    protected void create() {

        super.create();

        // Benchmark
        this.flightBenchmarkSystem = create(FlightBenchmarkSystem.class);
    }

    @Override
    protected void awake() {
        getWindow().setCaptureEligible(false);
    }

    // Accessible \\

    public String getReport() {
        return flightBenchmarkSystem.getReport();
    }
}
