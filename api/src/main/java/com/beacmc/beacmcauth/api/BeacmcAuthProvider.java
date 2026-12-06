package com.beacmc.beacmcauth.api;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class BeacmcAuthProvider {

    @Getter
    private static BeacmcAuth instance;

    public static void setInstance(BeacmcAuth instance) {
        if (BeacmcAuthProvider.instance != null) {
            throw new IllegalStateException("BeacmcAuthProvider instance has already been set.");
        }
        BeacmcAuthProvider.instance = instance;
    }
}
