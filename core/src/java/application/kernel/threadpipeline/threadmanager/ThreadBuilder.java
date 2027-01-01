package application.kernel.threadpipeline.threadmanager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import application.kernel.threadpipeline.thread.ThreadHandle;
import engine.root.BuilderPackage;
import engine.root.EngineSetting;

class ThreadBuilder extends BuilderPackage {

    /*
     * Builds a ThreadHandle for one pool definition: a fixed-size executor with
     * named threads of one priority and its in-flight capacity.
     */

    // Build \\

    ThreadHandle build(String threadName, int threadSize, int inFlightCapacity, int priority) {

        ExecutorService executor = Executors.newFixedThreadPool(
                threadSize,
                new NamedThreadFactory(threadName + EngineSetting.THREAD_NAME_SEPARATOR, priority));
        ThreadHandle threadHandle = create(ThreadHandle.class);

        threadHandle.constructor(threadName, threadSize, executor);
        threadHandle.configureBackpressure(inFlightCapacity);

        return threadHandle;
    }
}