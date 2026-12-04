package com.beacmc.beacmcauth.core.dialog.listener;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.auth.AuthManager;
import com.beacmc.beacmcauth.api.auth.AuthenticatingPlayer;
import com.beacmc.beacmcauth.api.config.Config;
import com.beacmc.beacmcauth.api.config.settings.ConfigMessages;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.dialog.DialogClickListener;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.api.song.SongManager;
import com.beacmc.beacmcauth.core.cache.cooldown.GameCooldown;
import com.beacmc.beacmcauth.core.config.dialog.RegisterDialogSettings;
import com.github.retrooper.packetevents.protocol.dialog.Dialog;
import com.github.retrooper.packetevents.protocol.nbt.NBTCompound;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.wrapper.common.client.WrapperCommonClientCustomClickAction;

import java.util.Map;

public class RegisterListener implements DialogClickListener {

    private final BeacmcAuth plugin;
    private final GameCooldown cooldown;
    private final AccountService accountService;
    private final AuthManager authManager;
    private final SongManager songManager;

    public RegisterListener(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.cooldown = GameCooldown.getInstance();
        this.accountService = plugin.getDatabase().getAccountService();
        this.authManager = plugin.getAuthManager();
        this.songManager = plugin.getSongManager();
    }

    @Override
    public void onClick(User user, WrapperCommonClientCustomClickAction<?> clickAction) {
        if (clickAction.getId().toString().equals("beacmcauth:confirm-register")
                && clickAction.getPayload() instanceof NBTCompound nbt) {

            final Config config = plugin.getConfig();
            final ConfigMessages messages = config.getMessages();

            ServerPlayer player = plugin.getProxy().getPlayer(user.getUUID());
            AuthenticatingPlayer authPlayer = authManager.getAuthenticatingPlayer(player);

            if (authPlayer == null) {
                player.closeDialog();
                return;
            }

            ProtectedPlayer protectedPlayer = authPlayer.getPlayer();

            if (protectedPlayer.isRegister()) return;

            boolean repeatPassword = config.isRegisterRepeatPassword();
            String firstPassword = nbt.getStringTagValueOrDefault("password", "");
            String secondPassword = nbt.getStringTagValueOrDefault("repeatPassword", "");

            if (cooldown.isCooldown(player.getLowercaseName())) {
                Dialog dialog = buildDialogWithError(messages.getDialogCooldown(), repeatPassword);
                player.showDialog(dialog);
                return;
            }
            cooldown.createCooldown(player.getLowercaseName(), 1_000);

            if (repeatPassword && secondPassword.isEmpty()) {
                player.showDialog(buildDialogWithError(
                        messages.getDialogConfirmPassword(),
                        true
                ));
                return;
            }

            if (repeatPassword && !firstPassword.equals(secondPassword)) {
                player.showDialog(buildDialogWithError(
                        messages.getDialogPasswordsDontMatch(),
                        true
                ));
                return;
            }

            if (firstPassword.isEmpty() || !config.getPasswordRegex().matcher(firstPassword).matches()) {
                player.showDialog(buildDialogWithError(
                        messages.getDialogInvalidPassword(),
                        repeatPassword
                ));
                return;
            }
            accountService.register(protectedPlayer, firstPassword).thenAccept(ignored -> {
                player.sendMessage(messages.getRegisterSuccess()
                        .replace("%password%", firstPassword));

                player.closeDialog();

                player.sendTitle("&7", "&7", 0, 25, 0);
                songManager.stop(player.getUniqueId());
                authManager.connectLobbyServer(player);
            }).exceptionally(e -> {
                player.disconnect(messages.getInternalError());
                e.printStackTrace();
                return null;
            });
        }
    }

    private Dialog buildDialogWithError(String error, boolean repeatPassword) {
        Map<String, ?> placeholders = Map.of("%error%", error);
        RegisterDialogSettings registerDialogSettings = (RegisterDialogSettings) plugin.getConfig()
                .getRegisterDialogSettings();

        return plugin.getDialogManager().getAndSaveDialog(
                getClass().getSimpleName(),
                (manager) -> registerDialogSettings.createDialog(
                        manager,
                        placeholders,
                        repeatPassword
                ),
                placeholders
        );
    }
}
