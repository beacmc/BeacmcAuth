package com.beacmc.beacmcauth.api.dialog.custom;

import org.jetbrains.annotations.NotNull;

public enum DialogType implements DialogUniqueId {

    REGISTER("register"),
    LOGIN("login");

    private final String id;

    DialogType(@NotNull String id) {
        this.id = id;
    }

    public @NotNull String id() {
        return id;
    }
}
