package application.kernel.threadpipeline.threadmanager;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

class NamedThreadFactory implements ThreadFactory {

    /*
     * Thread factory naming each pool thread after its pool with a running
     * index, so thread dumps and logs show which pool a thread serves.
     */

    // Naming
    private final String baseName;
    private final AtomicInteger count;

    // Constructor \\

    NamedThreadFactory(String baseName) {

        // Values
        this.count = new AtomicInteger(1);
        this.baseName = baseName;
    }

    // Accessible \\

    @Override
    public Thread newThread(Runnable r) {

        Thread thread = new Thread(r, baseName + count.getAndIncrement());

        thread.setPriority(Thread.NORM_PRIORITY);

        return thread;
    }
}