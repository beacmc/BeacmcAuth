package com.beacmc.beacmcauth.core.util.runnable;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.auth.AuthManager;
import com.beacmc.beacmcauth.api.auth.AuthenticatingStep;
import com.beacmc.beacmcauth.api.config.Config;
import com.beacmc.beacmcauth.api.config.social.TelegramConfig;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.scheduler.TaskScheduler;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.api.social.SocialManager;
import com.beacmc.beacmcauth.api.social.SocialType;
import com.beacmc.beacmcauth.api.social.confirmation.ConfirmationPlayer;

import java.util.concurrent.TimeUnit;

public class TelegramRunnable implements Runnable {

    private final String title;
    private final String subtitle;
    private final Integer in, stay, out;
    private final String message;
    private final Integer maxTimeAuth;
    private final SocialManager manager;
    private final AuthManager authManager;
    private final ServerPlayer player;
    private final BeacmcAuth plugin;
    private final TaskScheduler task;
    private final ProtectedPlayer protectedPlayer;
    private final int messageSendDelay;
    private Integer timer;

    public TelegramRunnable(BeacmcAuth plugin, ServerPlayer player, ProtectedPlayer protectedPlayer) {
        this.player = player;
        this.plugin = plugin;
        this.manager = plugin.getSocialManager();
        this.authManager = plugin.getAuthManager();
        this.protectedPlayer = protectedPlayer;
        Config config = plugin.getConfig();
        TelegramConfig telegramConfig = plugin.getTelegramConfig();

        timer = 0;

        maxTimeAuth = telegramConfig.getTimePerConfirm();
        title = config.getMessages().getTelegramConfirmationTitle();
        subtitle = config.getMessages().getTelegramConfirmationSubtitle();
        message = config.getMessages().getTelegramConfirmationChat();

        messageSendDelay = telegramConfig.getMessageSendDelaySeconds();
        in = 0;
        stay = messageSendDelay * 20 + 5;
        out = 0;

        task = player != null
                ? plugin.getProxy().runTask(this, 1, TimeUnit.SECONDS)
                : null;
    }

    @Override
    public void run() {
        final Config config = plugin.getConfig();
        final ConfirmationPlayer confirmationPlayer = manager.getConfirmationByPlayer(protectedPlayer);

        if (confirmationPlayer == null
                || authManager.isAuthenticated(player)
                || authManager.getCurrentAuthStep(player.getUniqueId()) != AuthenticatingStep.SOCIAL_CONFIRMATION
                || confirmationPlayer.getCurrentConfirmation() == null
                || !manager.getConfirmationPlayers().contains(confirmationPlayer)
                || confirmationPlayer.getCurrentConfirmation().getType() != SocialType.TELEGRAM
                || !player.isConnected()) {
            task.cancel();
            player.sendTitle("", "", 0, 10, 0);
            plugin.getSongManager().stop(player.getUniqueId());
            return;
        }

        timer += 1;

        if (timer >= maxTimeAuth) {
            player.disconnect(config.getMessages().getTimeIsUp());
            manager.getConfirmationPlayers().remove(confirmationPlayer);
            task.cancel();
            plugin.getSongManager().stop(player.getUniqueId());
            return;
        }

        if (timer % messageSendDelay == 0) {
            player.sendMessage(message);
            player.sendTitle(title, subtitle, in, stay, out);
        }
    }
}
