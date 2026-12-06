package com.beacmc.beacmcauth.api.command;

public interface CommandSender {

    void sendMessage(String message);

    void sendMessage(String message, boolean cache);

    boolean hasPermission(String perm);
}
