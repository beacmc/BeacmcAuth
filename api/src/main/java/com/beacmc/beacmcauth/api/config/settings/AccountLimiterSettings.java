package com.beacmc.beacmcauth.api.config.settings;

public interface AccountLimiterSettings {

    boolean isEnabled();

    int getLimit();
}
