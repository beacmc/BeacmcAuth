package com.beacmc.beacmcauth.api.scheduler;

import java.util.concurrent.TimeUnit;

public interface TaskScheduler {

    TaskScheduler runTask(Runnable runnable, long period, TimeUnit timeUnit);

    TaskScheduler runTaskLater(Runnable runnable, long delay, TimeUnit timeUnit);

    TaskScheduler runTask(Runnable runnable);

    void cancel();
}
