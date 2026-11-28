package com.beacmc.beacmcauth.api.config.settings;

public interface Argon2Settings {

    int getIterations();

    int getMemoryKb();

    int getParallelism();
}
