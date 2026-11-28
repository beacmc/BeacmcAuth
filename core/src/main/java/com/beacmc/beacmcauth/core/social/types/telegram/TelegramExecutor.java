package com.beacmc.beacmcauth.core.social.types.telegram;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class TelegramExecutor {

    public static final ExecutorService EXECUTOR_SERVICE = new ThreadPoolExecutor(
            2,
            4,
            60L,
            TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(256),
            Thread.ofPlatform()
                    .name("BeacmcAuth-Telegram-", 0)
                    .daemon(true)
                    .factory(),
            new ThreadPoolExecutor.CallerRunsPolicy()
    );
}
