package com.beacmc.beacmcauth.core.command.executor;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.command.CommandSender;
import com.beacmc.beacmcauth.api.command.executor.CommandExecutor;
import com.beacmc.beacmcauth.api.config.Config;
import com.beacmc.beacmcauth.api.config.settings.ConfigMessages;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.api.social.SocialManager;
import com.beacmc.beacmcauth.api.social.SocialType;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class AuthCommandExecutor implements CommandExecutor {

    private final BeacmcAuth plugin;
    private final AccountService accountService;
    private final SocialManager socialManager;

    public AuthCommandExecutor(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.socialManager = plugin.getSocialManager();
        this.accountService = plugin.getDatabase().getAccountService();
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        final Config config = plugin.getConfig();

        if (!sender.hasPermission("beacmcauth.admin")) return;

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            handleReloadConfig(sender, args);
            return;
        }

        if (args.length == 2) {
            switch (args[0]) {
                case "delete" -> handleDeleteAccount(sender, args);
                case "disablepremium" -> handleDisablePremium(sender, args);
            }
            return;
        }

        if (args.length == 3) {
            switch (args[0]) {
                case "changepass" -> handleChangePassword(sender, args);
                case "unlink" -> handleUnlinkSocial(sender, args);
            }
            return;
        }

        sender.sendMessage(config.getMessages().getAuthHelp());
    }

    private void handleReloadConfig(CommandSender sender, String[] ignored) {
        final Config config = plugin.getConfig();

        plugin.reloadAllConfigurations();
        plugin.reloadDialogs();
        sender.sendMessage(config.getMessages().getAuthReload());
    }

    private void handleDeleteAccount(CommandSender sender, String[] args) {
        final Config config = plugin.getConfig();
        final ConfigMessages messages = config.getMessages();

        accountService.getProtectedPlayer(args[1]).thenCompose(protectedPlayer -> {
            if (protectedPlayer == null) {
                sender.sendMessage(messages.getAccountNotFound());
                return CompletableFuture.completedFuture(null);
            }

            return accountService.deleteAccount(protectedPlayer).thenAccept(result -> {
                if (result) {
                    @Nullable ServerPlayer player = plugin.getProxy()
                            .getPlayer(protectedPlayer.getLowercaseName());
                    if (player != null) {
                        player.disconnect(messages.getYourAccountDeletedDisconnect());
                    }
                    sender.sendMessage(messages.getAccountDeleted());
                }
            });
        }).exceptionally(e -> {
            sender.sendMessage(messages.getInternalErrorMessage());
            e.printStackTrace();
            return null;
        });
    }

    private void handleUnlinkSocial(CommandSender sender, String[] args) {
        final Config config = plugin.getConfig();
        final ConfigMessages messages = config.getMessages();

        accountService.getProtectedPlayer(args[1]).thenCompose(protectedPlayer -> {
            if (protectedPlayer == null) {
                sender.sendMessage(messages.getAccountNotFound());
                return CompletableFuture.completedFuture(null);
            }

            String social = args[2];
            SocialType socialType = SocialType.getSocialType(social);
            if (socialType == null) {
                sender.sendMessage(messages.getAuthHelp());
                return CompletableFuture.completedFuture(null);
            }

            return Objects.requireNonNull(socialManager.getSocialByType(socialType))
                    .unlinkPlayer(protectedPlayer)
                    .thenAccept(ignored -> sender.sendMessage(messages.getAccountUnlinked()));
        }).exceptionally(e -> {
            sender.sendMessage(messages.getInternalErrorMessage());
            e.printStackTrace();
            return null;
        });
    }

    private void handleDisablePremium(CommandSender sender, String[] args) {
        final Config config = plugin.getConfig();
        final ConfigMessages messages = config.getMessages();

        accountService.getProtectedPlayer(args[1]).thenCompose(protectedPlayer -> {
            if (protectedPlayer == null) {
                sender.sendMessage(messages.getAccountNotFound());
                return CompletableFuture.completedFuture(null);
            }

            return accountService.disableLicenseStatus(protectedPlayer)
                    .thenAccept(ignored ->
                            sender.sendMessage(messages.getAccountDisabledPremium()));
        }).exceptionally(e -> {
            sender.sendMessage(messages.getInternalErrorMessage());
            e.printStackTrace();
            return null;
        });
    }

    private void handleChangePassword(CommandSender sender, String[] args) {
        final Config config = plugin.getConfig();
        final ConfigMessages messages = config.getMessages();

        accountService.getProtectedPlayer(args[1]).thenCompose(protectedPlayer -> {
            if (protectedPlayer == null) {
                sender.sendMessage(messages.getAccountNotFound());
                return CompletableFuture.completedFuture(null);
            }

            if (!protectedPlayer.isRegister()) {
                sender.sendMessage(messages.getAccountNotFound());
                return CompletableFuture.completedFuture(null);
            }

            String password = args[2];
            return accountService.changePassword(protectedPlayer, password)
                    .thenAccept(ignored ->
                            sender.sendMessage(messages.getAccountPasswordChanged()));
        }).exceptionally(e -> {
            sender.sendMessage(messages.getInternalErrorMessage());
            e.printStackTrace();
            return null;
        });
    }
}
