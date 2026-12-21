package editor.bootstrap.commandpipeline.command;

import editor.bootstrap.commandpipeline.CommandSetting;

public enum ProfilerView {

    /*
     * The tables the profiler panel can show, each with its column titles:
     * the frame overview, every system's own time, each pipeline or context
     * rolled up, every GPU scope, and every thread pool's load.
     */

    OVERVIEW(CommandSetting.PROFILER_COLUMNS_OVERVIEW),
    SYSTEMS(CommandSetting.PROFILER_COLUMNS_SYSTEMS),
    GROUPS(CommandSetting.PROFILER_COLUMNS_GROUPS),
    GPU(CommandSetting.PROFILER_COLUMNS_GPU),
    THREADS(CommandSetting.PROFILER_COLUMNS_THREADS);

    // Columns
    public final String[] columns;

    ProfilerView(String[] columns) {
        this.columns = columns;
    }
}
