package com.beacmc.beacmcauth.core.command.executor;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.auth.AuthManager;
import com.beacmc.beacmcauth.api.auth.premium.PremiumPlayer;
import com.beacmc.beacmcauth.api.auth.protection.ProtectionManager;
import com.beacmc.beacmcauth.api.command.CommandSender;
import com.beacmc.beacmcauth.api.command.executor.CommandExecutor;
import com.beacmc.beacmcauth.api.config.Config;
import com.beacmc.beacmcauth.api.config.settings.ConfigMessages;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.logger.ServerLogger;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.core.cache.cooldown.GameCooldown;

public class PremiumCommandExecutor implements CommandExecutor {

    private final AuthManager authManager;
    private final BeacmcAuth plugin;
    private final GameCooldown cooldown;
    private final ServerLogger logger;
    private final AccountService accountService;

    public PremiumCommandExecutor(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.logger = plugin.getServerLogger();
        this.authManager = plugin.getAuthManager();
        this.cooldown = GameCooldown.getInstance();
        this.accountService = plugin.getDatabase().getAccountService();
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ServerPlayer player)) return;
        if (!player.hasPermission("beacmcauth.premium")) return;

        final Config config = plugin.getConfig();
        final ConfigMessages messages = config.getMessages();
        final ProtectionManager protectionManager = plugin.getProtectionManager();

        if (cooldown.isCooldown(player.getLowercaseName())) {
            player.sendMessage(config.getMessages().getCooldown());
            return;
        }
        cooldown.createCooldown(player.getLowercaseName(), 500);

        accountService.getProtectedPlayer(player).thenAccept(protectedPlayer -> {
            if (protectedPlayer == null) return;
            if (protectedPlayer.getOnlineId() != null) {
                player.sendMessage(messages.getAlreadyPremium());
                return;
            }

            if (!protectionManager.isAwaitingDangerousCommandConfirmation(
                    player,
                    getClass().getSimpleName())) {

                protectionManager.createAwaitingDangerousCommandConfirmation(
                        player,
                        getClass().getSimpleName()
                );
                player.sendMessage(messages.getDangerousCommandConfirmationMessage());
                return;
            }

            PremiumPlayer premiumPlayer = new PremiumPlayer(
                    protectedPlayer.getLowercaseName(),
                    null,
                    true,
                    System.currentTimeMillis() + config.getLifetimeOfTemporaryPremiumVerificationTimeUnit()
                            .toMillis(config.getLifetimeOfTemporaryPremiumVerificationTimeUnitValue())
            );

            authManager.getPremiumPlayerCache().addCache(premiumPlayer);
            player.disconnect(messages.getPremiumSuccess());
        }).exceptionally(e -> {
            player.disconnect(messages.getInternalErrorMessage());
            e.printStackTrace();
            return null;
        });
    }
}
