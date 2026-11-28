package com.beacmc.beacmcauth.core.command.executor;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.auth.AuthManager;
import com.beacmc.beacmcauth.api.auth.protection.ProtectionManager;
import com.beacmc.beacmcauth.api.command.CommandSender;
import com.beacmc.beacmcauth.api.command.executor.CommandExecutor;
import com.beacmc.beacmcauth.api.config.Config;
import com.beacmc.beacmcauth.api.config.settings.ConfigMessages;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.event.type.LogoutEvent;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.core.cache.cooldown.GameCooldown;
import lombok.RequiredArgsConstructor;

import java.util.concurrent.CompletableFuture;

@RequiredArgsConstructor
public class LogoutCommandExecutor implements CommandExecutor {

    private final BeacmcAuth plugin;
    private final AuthManager authManager;
    private final AccountService accountService;

    public LogoutCommandExecutor(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.accountService = plugin.getDatabase().getAccountService();
        this.authManager = plugin.getAuthManager();
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ServerPlayer player)) return;

        final Config config = plugin.getConfig();
        final ConfigMessages messages = config.getMessages();
        final GameCooldown cooldown = GameCooldown.getInstance();
        final ProtectionManager protectionManager = plugin.getProtectionManager();

        if (cooldown.isCooldown(player.getLowercaseName())) {
            player.sendMessage(messages.getCooldown());
            return;
        }

        if (authManager.isAuthenticating(player)) {
            player.sendMessage(messages.getNotAuthed());
            return;
        }

        accountService.getProtectedPlayer(player).thenCompose(protectedPlayer -> {
            if (protectedPlayer == null) {
                return CompletableFuture.completedFuture(null);
            }

            if (!protectionManager.isAwaitingDangerousCommandConfirmation(
                    player,
                    getClass().getSimpleName())) {

                protectionManager.createAwaitingDangerousCommandConfirmation(
                        player,
                        getClass().getSimpleName()
                );
                player.sendMessage(messages.getDangerousCommandConfirmationMessage());
                return CompletableFuture.completedFuture(null);
            }

            return accountService.resetSession(protectedPlayer)
                    .thenAccept(ignored -> {
                        plugin.getEventManager().fire(new LogoutEvent(protectedPlayer, player));
                        player.disconnect(messages.getLogoutDisconnect());
                        cooldown.createCooldown(player.getLowercaseName(), 5_000);
                    });
        }).exceptionally(e -> {
            player.disconnect(messages.getInternalError());
            e.printStackTrace();
            return null;
        });
    }
}
