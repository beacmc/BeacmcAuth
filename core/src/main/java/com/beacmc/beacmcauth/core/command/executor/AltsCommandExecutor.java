package com.beacmc.beacmcauth.core.command.executor;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.command.CommandSender;
import com.beacmc.beacmcauth.api.command.executor.CommandExecutor;
import com.beacmc.beacmcauth.api.config.Config;
import com.beacmc.beacmcauth.api.config.settings.ConfigMessages;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;

import java.util.concurrent.CompletableFuture;

public class AltsCommandExecutor implements CommandExecutor {

    private final BeacmcAuth plugin;
    private final AccountService accountService;

    public AltsCommandExecutor(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.accountService = plugin.getDatabase().getAccountService();
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!sender.hasPermission("beacmcauth.admin")) return;

        final Config config = plugin.getConfig();
        final ConfigMessages messages = config.getMessages();

        if (args.length < 1) {
            sender.sendMessage(messages.getAltsCommandUsage());
            return;
        }

        accountService.getProtectedPlayer(args[0]).thenCompose(player -> {
            if (player == null) {
                sender.sendMessage(messages.getAccountNotFound());
                return CompletableFuture.completedFuture(null);
            }
            return accountService.getAlternativeAccounts(player).thenAccept(altAccounts -> {
                if (altAccounts.size() < 2) {
                    sender.sendMessage(messages.getAltsAccountsEmpty());
                    return;
                }

                String message = String.join(", ", altAccounts.stream()
                        .map(ProtectedPlayer::getRealName)
                        .toList());
                sender.sendMessage(message);
            });
        }).exceptionally(e -> {
            sender.sendMessage(messages.getInternalErrorMessage());
            e.printStackTrace();
            return null;
        });
    }
}
