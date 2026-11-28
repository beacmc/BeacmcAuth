package com.beacmc.beacmcauth.api.auth;

import com.beacmc.beacmcauth.api.auth.premium.PremiumChangerProvider;
import com.beacmc.beacmcauth.api.auth.premium.PremiumPlayer;
import com.beacmc.beacmcauth.api.cache.Cache;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.server.Server;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Interaction manager of all authorization functions
 */
public interface AuthManager {

    /**
     * Player processing when entering the server
     *
     * @param player - Proxy ServerPlayer
     */
    CompletableFuture<Server> onConnect(ServerPlayer player);

    void onServerConnect(ServerPlayer player);

    <T> CompletableFuture<Void> onPremiumLogin(String playerName,
                                               PremiumChangerProvider<T> premiumChangerProvider,
                                               T obj);

    void onDisconnect(ServerPlayer player);

    void connectPlayer(ServerPlayer player, Server server);

    void connectAuthServer(ServerPlayer player);

    void connectLobbyServer(ServerPlayer player);

    default boolean isAuthenticating(ServerPlayer player) {
        return isAuthenticating(player.getUniqueId());
    }

    default boolean isAuthenticating(ProtectedPlayer player) {
        return isAuthenticating(player.getUniqueId());
    }

    boolean isAuthenticated(UUID uuid);

    default boolean isAuthenticated(ServerPlayer player) {
        return isAuthenticated(player.getUniqueId());
    }

    default boolean isAuthenticated(ProtectedPlayer player) {
        return isAuthenticated(player.getUniqueId());
    }

    @Nullable AuthenticatingStep getCurrentAuthStep(@NotNull UUID id);

    void setAuthStep(@NotNull UUID id, AuthenticatingStep authenticatingStep);

    boolean isAuthenticating(UUID playerName);

    @Nullable AuthenticatingPlayer getAuthenticatingPlayer(@NotNull UUID uuid);

    default @Nullable AuthenticatingPlayer getAuthenticatingPlayer(@NotNull ProtectedPlayer player) {
        return getAuthenticatingPlayer(player.getUniqueId());
    }

    default @Nullable AuthenticatingPlayer getAuthenticatingPlayer(@NotNull ServerPlayer player) {
        return getAuthenticatingPlayer(player.getUniqueId());
    }

    PremiumPlayer getOnlinePremiumPlayer(String name);

    CompletableFuture<Boolean> checkPassword(ProtectedPlayer player, String hashedPassword);

    Cache<PremiumPlayer, String> getPremiumPlayerCache();
}
