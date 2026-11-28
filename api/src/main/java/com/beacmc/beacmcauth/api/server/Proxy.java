package com.beacmc.beacmcauth.api.server;

import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.scheduler.TaskScheduler;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public interface Proxy {

    <T> void callEvent(T event);

    Server getServer(String name);

    ServerPlayer getPlayer(UUID uuid);

    ServerPlayer getPlayer(String name);

    default ServerPlayer getPlayer(@NotNull ProtectedPlayer player) {
        return getPlayer(player.getUniqueId());
    }

    default boolean isOnline(UUID uuid) {
        return getPlayer(uuid) != null;
    }

    default boolean isOnline(String name) {
        return getPlayer(name) != null;
    }

    default boolean isOnline(@NotNull ProtectedPlayer player) {
        return isOnline(player.getUniqueId());
    }

    default boolean isOnline(@NotNull ServerPlayer player) {
        return isOnline(player.getUniqueId());
    }

    List<ServerPlayer> getPlayers();

    ProxyType getType();

    void registerListener(Object listener);

    Server[] getAllServers();

    void shutdown();

    TaskScheduler runTask(Runnable runnable, long period, TimeUnit timeUnit);

    TaskScheduler runTaskLater(Runnable runnable, long delay, TimeUnit timeUnit);

    TaskScheduler runTask(Runnable runnable);

    void sendData(String channel, byte[] message, Server... servers);

    void registerChannel(String channel);

    void unregisterChannel(String channel);

    <T> T getOriginalProxyServer();

    <T> T getPlugin(@NotNull String name);
}
