package com.beacmc.beacmcauth.api.database.account;

import com.beacmc.beacmcauth.api.crypto.hash.HashedPassword;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.api.social.SocialType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface AccountService {

    CompletableFuture<Void> performLogin(@NotNull ServerPlayer player, @NotNull ProtectedPlayer protectedPlayer);

    default CompletableFuture<Void> performLogin(@NotNull ServerPlayer player) {
        return getProtectedPlayer(player).thenCompose(protectedPlayer ->
            protectedPlayer != null
                    ? performLogin(player, protectedPlayer)
                    : CompletableFuture.failedFuture(
                            new IllegalAccessException("Cannot perform login. ProtectedPlayer is null"))
        );
    }

    CompletableFuture<Void> register(ProtectedPlayer player, HashedPassword hashedPassword);

    CompletableFuture<Void> register(ProtectedPlayer player, String password);

    CompletableFuture<Void> changePassword(ProtectedPlayer player, HashedPassword hashedPassword);

    CompletableFuture<Void> changePassword(ProtectedPlayer player, String password);

    CompletableFuture<Boolean> deleteAccount(ProtectedPlayer player);

    default CompletableFuture<Boolean> deleteAccount(UUID uuid) {
        return getProtectedPlayer(uuid).thenCompose(this::deleteAccount);
    }

    default CompletableFuture<Boolean> deleteAccount(String name) {
        return getProtectedPlayer(name).thenCompose(this::deleteAccount);
    }

    default CompletableFuture<Boolean> deleteAccount(ServerPlayer player) {
        return deleteAccount(player.getUniqueId());
    }

    CompletableFuture<ProtectedPlayer> getProtectedPlayer(UUID uuid);

    CompletableFuture<ProtectedPlayer> getProtectedPlayer(String name);

    default CompletableFuture<ProtectedPlayer> getProtectedPlayer(
            ServerPlayer serverPlayer
    ) {
        return getProtectedPlayer(serverPlayer.getUniqueId());
    }

    CompletableFuture<List<ProtectedPlayer>> getAlternativeAccounts(
            String regIp,
            String lastIp);

    default CompletableFuture<List<ProtectedPlayer>> getAlternativeAccounts(
            ServerPlayer player
    ) {
        return getProtectedPlayer(player.getUniqueId())
                .thenCompose(this::getAlternativeAccounts);
    }

    default CompletableFuture<List<ProtectedPlayer>> getAlternativeAccounts(
            ProtectedPlayer protectedPlayer
    ) {
        if (protectedPlayer == null) {
            return CompletableFuture.failedFuture(new NullPointerException("ProtectedPlayer is null"));
        }

        Objects.requireNonNull(protectedPlayer, "protectedPlayer is null");

        return getAlternativeAccounts(
                protectedPlayer.getRegisterIp(),
                protectedPlayer.getLastIp()
        );
    }

    CompletableFuture<List<ProtectedPlayer>> getLinkedPlayers(
            @NotNull SocialType socialType,
            long id);

    CompletableFuture<Void> switchPlayerTwoFa(
            @NotNull ProtectedPlayer player,
            @NotNull SocialType socialType,
            boolean enabled);

    CompletableFuture<Void> linkSocial(
            @NotNull ProtectedPlayer player,
            @NotNull SocialType socialType,
            long id);

    CompletableFuture<Void> unlinkSocial(
            @NotNull ProtectedPlayer player,
            @NotNull SocialType socialType);

    CompletableFuture<ProtectedPlayer> createProtectedPlayer(ServerPlayer player);

    CompletableFuture<Void> changeLicenseStatus(@NotNull ProtectedPlayer player,
                                                @Nullable UUID onlineId);

    default  CompletableFuture<Void> enableLicenseStatus(@NotNull ProtectedPlayer player,
                                                @NotNull UUID onlineId) {
        return changeLicenseStatus(player, onlineId);
    }

    default CompletableFuture<Void> disableLicenseStatus(@NotNull ProtectedPlayer player) {
        return changeLicenseStatus(player.resetSession(), null);
    }

    CompletableFuture<Void> resetSession(@NotNull ProtectedPlayer player);

    default CompletableFuture<Void> resetSession(@NotNull ServerPlayer player) {
        return getProtectedPlayer(player.getUniqueId()).thenCompose(this::resetSession);
    }

    CompletableFuture<Void> switchBan(@NotNull ProtectedPlayer player, boolean banned);

    default  CompletableFuture<Void> switchBan(@NotNull ServerPlayer player, boolean banned) {
        return getProtectedPlayer(player.getUniqueId()).thenCompose(
                protectedPlayer -> switchBan(protectedPlayer, banned));
    }
}
