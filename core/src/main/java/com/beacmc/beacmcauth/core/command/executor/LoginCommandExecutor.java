package com.beacmc.beacmcauth.core.command.executor;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.auth.AuthManager;
import com.beacmc.beacmcauth.api.auth.AuthenticatingPlayer;
import com.beacmc.beacmcauth.api.auth.protection.model.AttemptResult;
import com.beacmc.beacmcauth.api.command.CommandSender;
import com.beacmc.beacmcauth.api.command.executor.CommandExecutor;
import com.beacmc.beacmcauth.api.config.Config;
import com.beacmc.beacmcauth.api.config.settings.AntiBruteForceSettings;
import com.beacmc.beacmcauth.api.config.settings.ConfigMessages;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.event.type.AuthLoginEvent;
import com.beacmc.beacmcauth.api.logger.ServerLogger;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.api.social.SocialManager;
import com.beacmc.beacmcauth.core.cache.cooldown.GameCooldown;

import java.util.concurrent.CompletableFuture;

public class LoginCommandExecutor implements CommandExecutor {

    private final BeacmcAuth plugin;
    private final GameCooldown cooldown;
    private final ServerLogger logger;
    private final AccountService accountService;
    private final AuthManager authManager;
    private final SocialManager socialManager;

    public LoginCommandExecutor(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.logger = plugin.getServerLogger();
        this.cooldown = GameCooldown.getInstance();
        this.accountService = plugin.getDatabase().getAccountService();
        this.authManager = plugin.getAuthManager();
        this.socialManager = plugin.getSocialManager();
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ServerPlayer player)) {
            sender.sendMessage("Only player");
            return;
        }

        final Config config = plugin.getConfig();
        final ConfigMessages messages = config.getMessages();

        if (!authManager.isAuthenticating(player)) {
            player.sendMessage(messages.getAlreadyAuthed());
            return;
        }

        if (cooldown.isCooldown(player.getLowercaseName())) {
            player.sendMessage(messages.getCooldown());
            return;
        }
        cooldown.createCooldown(player.getLowercaseName(), 1_000);

        accountService.getProtectedPlayer(player).thenCompose(protectedPlayer -> {
            if (!protectedPlayer.isRegister()) {
                player.sendMessage(messages.getNotRegistered());
                return CompletableFuture.completedFuture(null);
            }

            if (args.length < 1) {
                player.sendMessage(messages.getEnterPassword());
                return CompletableFuture.completedFuture(null);
            }

            String password = args[0];

            return authManager.checkPassword(protectedPlayer, password).thenCompose(result -> {
                if (!result) {
                    AuthenticatingPlayer authPlayer = authManager.getAuthenticatingPlayer(protectedPlayer);
                    if (authPlayer == null) {
                        player.disconnect(messages.getInternalError());
                        return CompletableFuture.completedFuture(null);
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
                        player.sendMessage(messages.getWrongPassword().replace(
                                "%attempts%",
                                String.valueOf(authPlayer.getAttempts()))
                        );
                    }
                    return CompletableFuture.completedFuture(null);
                }

                player.sendMessage(messages.getLoginSuccess());
                player.sendTitle("&7", "&7", 0, 25, 0);

                return socialManager.startPlayerConfirmations(protectedPlayer)
                        .thenAccept(confirmation -> {
                            if (!confirmation) {
                                accountService.performLogin(player, protectedPlayer)
                                        .thenAccept(ignored -> {
                                            plugin.getEventManager().fire(new AuthLoginEvent(protectedPlayer, player));
                                            plugin.getSongManager().stop(player.getUniqueId());
                                            player.sendMessage(messages.getNotLinked());
                                            authManager.connectLobbyServer(player);
                                        });
                            }
                        });
            });
        }).exceptionally(e -> {
            player.disconnect(messages.getInternalError());
            e.printStackTrace();
            return null;
        });
    }
}
