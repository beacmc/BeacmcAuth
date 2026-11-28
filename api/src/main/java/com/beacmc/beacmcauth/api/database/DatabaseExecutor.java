package com.beacmc.beacmcauth.api.database;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class DatabaseExecutor {

    private static final int THREADS = 6;
    private static final int QUEUE_CAPACITY = 256;

    private static final ExecutorService SERVICE =
            new ThreadPoolExecutor(
                    THREADS,
                    THREADS,
                    0L,
                    TimeUnit.MILLISECONDS,
                    new ArrayBlockingQueue<>(QUEUE_CAPACITY),
                    Thread.ofPlatform()
                            .name("BeacmcAuth-Database-", 0)
                            .factory(),
                    new ThreadPoolExecutor.AbortPolicy()
            );

    public static ExecutorService getExecutor() {
        return SERVICE;
    }

    public static void shutdown() {
        SERVICE.shutdown();
    }
}
