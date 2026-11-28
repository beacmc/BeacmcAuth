package com.beacmc.beacmcauth.core.command.executor;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.auth.AuthManager;
import com.beacmc.beacmcauth.api.auth.action.AuthActionTypes;
import com.beacmc.beacmcauth.api.command.CommandSender;
import com.beacmc.beacmcauth.api.command.executor.CommandExecutor;
import com.beacmc.beacmcauth.api.config.Config;
import com.beacmc.beacmcauth.api.config.settings.ConfigMessages;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.event.type.ChangePasswordEvent;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.core.cache.cooldown.GameCooldown;

import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

public class ChangepasswordCommandExecutor implements CommandExecutor {

    private final BeacmcAuth plugin;
    private final AuthManager authManager;
    private final GameCooldown cooldown;
    private final AccountService accountService;

    public ChangepasswordCommandExecutor(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.authManager = plugin.getAuthManager();
        this.cooldown = GameCooldown.getInstance();
        this.accountService = plugin.getDatabase().getAccountService();
    }


    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ServerPlayer player)) {
            sender.sendMessage("Only player");
            return;
        }

        final Config config = plugin.getConfig();
        final Pattern passwordPattern = config.getPasswordRegex();
        final ConfigMessages messages = config.getMessages();

        if (args.length < 2) {
            player.sendMessage(messages.getChangePasswordCommandUsage());
            return;
        }

        if (cooldown.isCooldown(player.getLowercaseName())) {
            player.sendMessage(messages.getCooldown());
            return;
        }

        if (plugin.getProtectionManager().isBlockedAction(player, AuthActionTypes.CHANGE_PASSWORD)) {
            player.sendMessage(messages.getChangePasswordBlockedMessage());
            return;
        }

        cooldown.createCooldown(player.getLowercaseName(), 5_000);

        accountService.getProtectedPlayer(player.getLowercaseName())
                .thenCompose(protectedPlayer ->
                        authManager.checkPassword(protectedPlayer, args[0]).thenCompose(result -> {
                            if (!result) {
                                player.sendMessage(messages.getOldPasswordWrong());
                                return CompletableFuture.completedFuture(null);
                            }

                            if (!passwordPattern.matcher(args[1]).matches()) {
                                player.sendMessage(messages.getInvalidPassword());
                                return CompletableFuture.completedFuture(null);
                            }

                            if (args[1].equals(args[0])) {
                                player.sendMessage(messages.getPasswordsMatch());
                                return CompletableFuture.completedFuture(null);
                            }

                            String oldPass = protectedPlayer.getHashedPassword().getPassword();
                            String password = args[1];

                            return accountService.changePassword(protectedPlayer, password)
                                    .thenAccept(ignored -> {
                                        player.sendMessage(messages.getChangePasswordSuccess());
                                        plugin.getEventManager()
                                                .fire(new ChangePasswordEvent(protectedPlayer, player, oldPass));
                                    });
                        })
                ).exceptionally(e -> {
                    sender.sendMessage(messages.getInternalErrorMessage());
                    e.printStackTrace();
                    return null;
                });
    }
}
