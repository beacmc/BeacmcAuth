package com.beacmc.beacmcauth.core.social.base.button;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.config.Config;
import com.beacmc.beacmcauth.api.config.settings.ConfigMessages;
import com.beacmc.beacmcauth.api.config.social.SocialConfig;
import com.beacmc.beacmcauth.api.config.social.SocialMessages;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.api.social.Social;
import com.beacmc.beacmcauth.api.social.SocialPlayer;
import com.beacmc.beacmcauth.api.social.keyboard.button.Button;
import com.beacmc.beacmcauth.api.social.keyboard.button.listener.ButtonClickListener;
import com.beacmc.beacmcauth.core.util.CodeGenerator;

import java.util.concurrent.CompletableFuture;

public class AccountSettingClick implements ButtonClickListener {

    private final BeacmcAuth plugin;
    private final AccountService accountService;

    public AccountSettingClick(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.accountService = plugin.getDatabase().getAccountService();
    }

    @Override
    public void execute(SocialPlayer<?> socialPlayer, Social<?> social, Button button) {
        String[] args = button.getCallbackData().split(":");
        if (args.length < 2) return;

        String id = args[1];

        (switch (args[0]) {
            case "toggle-2fa" -> handleTwoFA(socialPlayer, social, id);
            case "kick" -> handleKick(socialPlayer, social, id);
            case "toggle-ban" -> handleBan(socialPlayer, social, id);
            case "unlink" -> handleUnlink(socialPlayer, social, id);
            case "reset-password" -> handleResetPassword(socialPlayer, social, id);
            default -> CompletableFuture.completedFuture(null);
        }).exceptionally(e -> {
            e.printStackTrace();
            return null;
        });
    }

    private CompletableFuture<Void> handleKick(SocialPlayer<?> socialPlayer, Social<?> social, String id) {
        final SocialConfig socialConfig = social.getSocialConfig();
        final Config config = plugin.getConfig();
        final ConfigMessages messages = config.getMessages();
        final SocialMessages socialMessages = socialConfig.getMessages();

        return accountService.getProtectedPlayer(id).thenCompose(protectedPlayer -> {
            if (protectedPlayer == null || !socialPlayer.checkAccountLink(protectedPlayer)) {
                return socialPlayer.sendPrivateMessage(socialMessages.getAccountNotLinked());
            }

            ServerPlayer player = plugin.getProxy().getPlayer(protectedPlayer.getLowercaseName());

            if (player == null) {
                return socialPlayer.sendPrivateMessage(socialMessages.getPlayerOffline());
            }

            String disconnectMessage = switch (social.getType()) {
                case DISCORD -> messages.getDiscordKick();
                case TELEGRAM -> messages.getTelegramKick();
            };
            player.disconnect(disconnectMessage);
            return socialPlayer.sendPrivateMessage(socialMessages.getAccountKickSuccess());
        });
    }

    private CompletableFuture<Void> handleTwoFA(SocialPlayer<?> socialPlayer, Social<?> social, String id) {
        final SocialConfig socialConfig = social.getSocialConfig();
        final SocialMessages messages = socialConfig.getMessages();

        if (social.isCooldown(socialPlayer.getID())) {
            return socialPlayer.sendPrivateMessage(messages.getCooldown());
        }
        social.createCooldown(socialPlayer.getID(), 500);

        return accountService.getProtectedPlayer(id).thenCompose(protectedPlayer -> {
            if (protectedPlayer == null || !socialPlayer.checkAccountLink(protectedPlayer)) {
                return socialPlayer.sendPrivateMessage(messages.getAccountNotLinked());
            }

            boolean enabled = !social.isPlayerTwoFaEnabled(protectedPlayer);
            return social.switchPlayerTwoFa(protectedPlayer, enabled).thenCompose(ignored -> {
                if (enabled) {
                    return socialPlayer.sendPrivateMessage(messages.getAccount2faEnabled());
                } else {
                    return socialPlayer.sendPrivateMessage(messages.getAccount2faDisabled());
                }
            });
        });
    }

    private CompletableFuture<Void> handleBan(SocialPlayer<?> socialPlayer, Social<?> social, String id) {
        final SocialConfig socialConfig = social.getSocialConfig();
        final Config config = plugin.getConfig();
        final SocialMessages messages = socialConfig.getMessages();

        if (social.isCooldown(socialPlayer.getID())) {
            return socialPlayer.sendPrivateMessage(messages.getCooldown());
        }
        social.createCooldown(socialPlayer.getID(), 500);

        return accountService.getProtectedPlayer(id).thenCompose(protectedPlayer -> {
            if (protectedPlayer == null || !socialPlayer.checkAccountLink(protectedPlayer)) {
                return socialPlayer.sendPrivateMessage(messages.getAccountNotLinked());
            }

            boolean banned = !protectedPlayer.isBanned();
            return accountService.switchBan(protectedPlayer, banned).thenCompose(ignored -> {
                if (banned) {
                    ServerPlayer player = plugin.getProxy().getPlayer(protectedPlayer.getLowercaseName());
                    if (player != null) {
                        player.disconnect(config.getMessages().getAccountBanned());
                    }
                    return socialPlayer.sendPrivateMessage(messages.getAccountBanned());
                } else {
                    return socialPlayer.sendPrivateMessage(messages.getAccountUnbanned());
                }
            });
        });
    }

    private CompletableFuture<Void> handleResetPassword(SocialPlayer<?> socialPlayer, Social<?> social, String id) {
        final SocialConfig socialConfig = social.getSocialConfig();
        final SocialMessages messages = socialConfig.getMessages();

        if (social.isCooldown(socialPlayer.getID())) {
            return socialPlayer.sendPrivateMessage(socialConfig.getMessages().getCooldown());
        }
        social.createCooldown(socialPlayer.getID(), 500);

        return accountService.getProtectedPlayer(id).thenCompose(protectedPlayer -> {
            if (protectedPlayer == null || !socialPlayer.checkAccountLink(protectedPlayer)) {
                return socialPlayer.sendPrivateMessage(messages.getAccountNotLinked());
            }

            String password = CodeGenerator.generate(
                    socialConfig.getResetPasswordChars(),
                    socialConfig.getPasswordResetLength()
            );
            return accountService.changePassword(protectedPlayer, password).thenAccept(
                    ignored -> socialPlayer.sendPrivateMessage(messages.getAccountResetPassword()
                            .replace("%name%", protectedPlayer.getRealName())
                            .replace("%password%", password))
            );
        });
    }

    private CompletableFuture<Void> handleUnlink(SocialPlayer<?> socialPlayer, Social<?> social, String id) {
        final SocialConfig socialConfig = social.getSocialConfig();
        final SocialMessages messages = socialConfig.getMessages();

        return accountService.getProtectedPlayer(id).thenCompose(protectedPlayer -> {
            if (protectedPlayer == null || !socialPlayer.checkAccountLink(protectedPlayer)) {
                return socialPlayer.sendPrivateMessage(messages.getAccountNotLinked());
            }

            if (socialConfig.isDisableUnlink()) {
                return socialPlayer.sendPrivateMessage(messages.getUnlinkDisabled());
            }

            return social.unlinkPlayer(protectedPlayer).thenAccept(ignored ->
                    socialPlayer.sendPrivateMessage(messages.getAccountUnlinkSuccess()));
        });
    }
}
