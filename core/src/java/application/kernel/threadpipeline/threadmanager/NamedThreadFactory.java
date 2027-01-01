package application.kernel.threadpipeline.threadmanager;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

class NamedThreadFactory implements ThreadFactory {

    /*
     * Thread factory naming each pool thread after its pool with a running
     * index, so thread dumps and logs show which pool a thread serves, and
     * giving it the priority of its pool.
     */

    // Naming
    private final String baseName;
    private final AtomicInteger count;

    // Priority
    private final int priority;

    // Constructor \\

    NamedThreadFactory(String baseName, int priority) {

        // Naming
        this.baseName = baseName;
        this.count = new AtomicInteger(1);

        // Priority
        this.priority = priority;
    }

    // Accessible \\

    @Override
    public Thread newThread(Runnable r) {

        Thread thread = new Thread(r, baseName + count.getAndIncrement());

        thread.setPriority(priority);

        return thread;
    }
}