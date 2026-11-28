package com.beacmc.beacmcauth.api.auth.protection;

import com.beacmc.beacmcauth.api.auth.action.AuthActionType;
import com.beacmc.beacmcauth.api.auth.protection.attack.AttackStatusProvider;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public interface ProtectionManager {

    @Nullable AttackStatusProvider getAttackStatusProvider();

    ProtectionManager setAttackStatusProvider(AttackStatusProvider provider);

    AntiBruteForceManager getAntiBruteForceManager();

    boolean isBlockedAction(AuthActionType actionType);

    boolean isBlockedAction(ServerPlayer player, AuthActionType actionType);

    boolean isBlockedAction(String playerName, AuthActionType actionType);

    default boolean isAwaitingDangerousCommandConfirmation(ServerPlayer player, String command) {
        return isAwaitingDangerousCommandConfirmation(player.getUniqueId(), command);
    }

    default boolean isAwaitingDangerousCommandConfirmation(ProtectedPlayer protectedPlayer, String command) {
        return isAwaitingDangerousCommandConfirmation(protectedPlayer.getUniqueId(), command);
    }

    boolean isAwaitingDangerousCommandConfirmation(UUID playerId, String command);

    default void createAwaitingDangerousCommandConfirmation(ProtectedPlayer protectedPlayer, String command) {
        createAwaitingDangerousCommandConfirmation(protectedPlayer.getUniqueId(), command);
    }

    default void createAwaitingDangerousCommandConfirmation(ServerPlayer player, String command) {
        createAwaitingDangerousCommandConfirmation(player.getUniqueId(), command);
    }

    void createAwaitingDangerousCommandConfirmation(UUID playerId, String command);

    void clearPlayerCache(ServerPlayer player);
}
