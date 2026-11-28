package com.beacmc.beacmcauth.api.social;

import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.api.social.command.SocialCommandRegistry;
import com.beacmc.beacmcauth.api.social.confirmation.ConfirmationPlayer;
import com.beacmc.beacmcauth.api.social.keyboard.button.listener.ButtonClickRegistry;
import com.beacmc.beacmcauth.api.social.link.LinkManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface SocialManager {

    @NotNull List<ConfirmationPlayer> getConfirmationPlayers();

    @NotNull List<Social<?>> getSocials();

    CompletableFuture<Boolean> startPlayerConfirmations(ProtectedPlayer player);

    CompletableFuture<Boolean> nextConfirmationSocial(ConfirmationPlayer confirmationPlayer);

    default @Nullable Social<?> getSocialByType(SocialType type) {
        return getSocials().stream()
                .filter(social -> social.getType() == type)
                .findFirst()
                .orElse(null);
    }

    @NotNull List<Social<?>> getPlayerLinkedSocials(ProtectedPlayer player);

    default @Nullable ConfirmationPlayer getConfirmationByPlayer(ProtectedPlayer player) {
        return getConfirmationPlayers().stream()
                .filter(execute -> execute != null && execute.getPlayer().equals(player))
                .findFirst()
                .orElse(null);
    }

    default @Nullable ConfirmationPlayer getConfirmationByUniqueId(UUID uuid) {
        return getConfirmationPlayers().stream()
                .filter(execute -> execute != null && execute.getPlayer()
                        .getUniqueId()
                        .equals(uuid))
                .findFirst()
                .orElse(null);
    }

    default @Nullable ConfirmationPlayer getConfirmationByName(String id) {
        return getConfirmationPlayers().stream()
                .filter(execute -> execute != null && execute.getPlayer()
                        .getLowercaseName()
                        .equalsIgnoreCase(id))
                .findFirst()
                .orElse(null);
    }

    default boolean isConfirmation(@NotNull UUID id) {
        return getConfirmationByUniqueId(id) != null;
    }

    default boolean isConfirmation(@NotNull ServerPlayer player) {
        return isConfirmation(player.getUniqueId());
    }

    default boolean isConfirmation(@NotNull ProtectedPlayer player) {
        return isConfirmation(player.getUniqueId());
    }

    ButtonClickRegistry getButtonClickRegistry();

    SocialCommandRegistry getSocialCommandRegistry();

    LinkManager getLinkManager();
}