package com.beacmc.beacmcauth.core.command.executor;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.auth.AuthManager;
import com.beacmc.beacmcauth.api.command.CommandSender;
import com.beacmc.beacmcauth.api.command.executor.CommandExecutor;
import com.beacmc.beacmcauth.api.config.Config;
import com.beacmc.beacmcauth.api.config.settings.ConfigMessages;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.event.type.AuthRegisterEvent;
import com.beacmc.beacmcauth.api.logger.ServerLogger;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.core.cache.cooldown.GameCooldown;

import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

public class RegisterCommandExecutor implements CommandExecutor {

    private final BeacmcAuth plugin;
    private final AuthManager authManager;
    private final GameCooldown cooldown;
    private final ServerLogger logger;
    private final AccountService accountService;

    public RegisterCommandExecutor(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.authManager = plugin.getAuthManager();
        this.cooldown = GameCooldown.getInstance();
        this.logger = plugin.getServerLogger();
        this.accountService = plugin.getDatabase().getAccountService();
    }

    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ServerPlayer player)) {
            sender.sendMessage("Only player");
            return;
        }

        final Config config = plugin.getConfig();
        final ConfigMessages messages = config.getMessages();

        if (authManager.isAuthenticated(player)) {
            player.sendMessage(messages.getAlreadyAuthed());
            return;
        }

        if (cooldown.isCooldown(player.getLowercaseName())) {
            player.sendMessage(messages.getCooldown());
            return;
        }
        cooldown.createCooldown(player.getLowercaseName(), 1_000);

        final Pattern passwordPattern = config.getPasswordRegex();
        final boolean repeatPassword = config.isRegisterRepeatPassword();

        accountService.getProtectedPlayer(player).thenCompose(protectedPlayer -> {
            if (protectedPlayer == null) {
                return CompletableFuture.completedFuture(null);
            }

            if (protectedPlayer.isRegister()) {
                player.sendMessage(messages.getAlreadyRegister());
                return CompletableFuture.completedFuture(null);
            }

            if (repeatPassword && args.length < 2) {
                player.sendMessage(messages.getConfirmPassword());
                return CompletableFuture.completedFuture(null);
            }

            if (repeatPassword && !args[0].equals(args[1])) {
                player.sendMessage(messages.getPasswordsDontMatch());
                return CompletableFuture.completedFuture(null);
            }

            if (args.length < 1 || !passwordPattern.matcher(args[0]).matches()) {
                player.sendMessage(messages.getInvalidPassword());
                return CompletableFuture.completedFuture(null);
            }

            String password = args[0];

            return accountService.register(protectedPlayer, password).thenAccept(ignored -> {
                player.sendMessage(messages.getRegisterSuccess()
                        .replace("%password%", password));

                player.sendTitle("&7", "&7", 0, 25, 0);
                player.sendMessage(messages.getNotLinked());
                plugin.getSongManager().stop(player.getUniqueId());
                plugin.getEventManager().fire(new AuthRegisterEvent(protectedPlayer, player));
                authManager.connectLobbyServer(player);
            });
        }).exceptionally(e -> {
            player.sendMessage(messages.getInternalErrorMessage());
            e.printStackTrace();
            return null;
        });
    }
}
