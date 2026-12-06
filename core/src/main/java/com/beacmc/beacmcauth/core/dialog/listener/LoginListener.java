package com.beacmc.beacmcauth.core.dialog.listener;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.auth.AuthManager;
import com.beacmc.beacmcauth.api.auth.AuthenticatingPlayer;
import com.beacmc.beacmcauth.api.auth.protection.model.AttemptResult;
import com.beacmc.beacmcauth.api.config.Config;
import com.beacmc.beacmcauth.api.config.settings.AntiBruteForceSettings;
import com.beacmc.beacmcauth.api.config.settings.ConfigMessages;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.dialog.DialogClickListener;
import com.beacmc.beacmcauth.api.event.type.AuthLoginEvent;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.core.cache.cooldown.GameCooldown;
import com.beacmc.beacmcauth.core.config.dialog.LoginDialogSettings;
import com.github.retrooper.packetevents.protocol.dialog.Dialog;
import com.github.retrooper.packetevents.protocol.nbt.NBTCompound;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.wrapper.common.client.WrapperCommonClientCustomClickAction;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@RequiredArgsConstructor
public class LoginListener implements DialogClickListener {

    private final BeacmcAuth plugin;
    private final GameCooldown cooldown;
    private final AccountService accountService;
    private final AuthManager authManager;

    public LoginListener(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.cooldown = GameCooldown.getInstance();
        this.accountService = plugin.getDatabase().getAccountService();
        this.authManager = plugin.getAuthManager();
    }

    @Override
    public void onClick(User user, WrapperCommonClientCustomClickAction<?> clickAction) {
        if (clickAction.getId().toString().equals("beacmcauth:confirm-login")
                && clickAction.getPayload() instanceof NBTCompound nbt) {

            final Config config = plugin.getConfig();
            final ConfigMessages messages = config.getMessages();

            ServerPlayer player = plugin.getProxy().getPlayer(user.getUUID());
            AuthenticatingPlayer authPlayer = authManager.getAuthenticatingPlayer(player);

            if (authPlayer == null) {
                player.closeDialog();
                return;
            }

            if (cooldown.isCooldown(player.getLowercaseName())) {
                Dialog dialog = createDialogWithError(messages.getDialogCooldown());
                player.showDialog(dialog);
                return;
            }
            cooldown.createCooldown(player.getLowercaseName(), 1_000);

            ProtectedPlayer protectedPlayer = authPlayer.getPlayer();
            String password = nbt.getStringTagValueOrNull("password");

            if (password == null || password.isBlank()) {
                return;
            }

            authManager.checkPassword(protectedPlayer, password).thenCompose(result -> {
                if (result) {
                    player.sendMessage(messages.getLoginSuccess());
                    player.resetTitle();
                    player.closeDialog();

                    return plugin.getSocialManager().startPlayerConfirmations(protectedPlayer)
                            .thenCompose(confirmation -> {
                                if (!confirmation) {
                                    return accountService.performLogin(player, protectedPlayer).thenAccept(ignored -> {
                                        plugin.getEventManager().fire(new AuthLoginEvent(protectedPlayer, player));
                                        plugin.getSongManager().stop(player.getUniqueId());
                                        authManager.connectLobbyServer(player);
                                    }).thenApply(ignored -> true);
                                }
                                return CompletableFuture.completedFuture(true);
                            });
                }

                AntiBruteForceSettings.Distributed distributedSettings = plugin.getProtectionConfig()
                        .getAntiBruteForceSettings()
                        .getDistributed();
                AttemptResult attemptResult = plugin.getProtectionManager()
                        .getAntiBruteForceManager()
                        .recordFailedAttempt(player);

                boolean distributedKickCheck = distributedSettings.isEnabled()
                        && distributedSettings.isKickAfterSingleLoginAttemptDuringAttack()
                        && attemptResult.distributedAttackDetected();

                if (!authPlayer.useAttempt() || distributedKickCheck) {
                    player.disconnect(messages.getAttemptsLeft());
                } else {
                    Dialog dialog = createDialogWithError(
                            messages.getDialogWrongPassword()
                                    .replace("%attempts%", String.valueOf(authPlayer.getAttempts()))
                    );
                    player.showDialog(dialog);
                }
                return CompletableFuture.completedFuture(true);
            }).exceptionally(e -> {
                player.disconnect(messages.getInternalError());
                e.printStackTrace();
                return null;
            });
        }
    }

    private Dialog createDialogWithError(String error) {
        Map<String, ?> placeholders = Map.of("%error%", error);
        LoginDialogSettings loginDialogSettings = (LoginDialogSettings) plugin.getConfig().getLoginDialogSettings();
        return plugin.getDialogManager().getAndSaveDialog(
                getClass().getSimpleName(),
                (manager) -> loginDialogSettings.createDialog(manager, placeholders),
                placeholders
        );
    }
}
