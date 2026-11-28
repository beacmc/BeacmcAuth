package com.beacmc.beacmcauth.core.social.types.discord;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.cache.cooldown.AbstractCooldown;
import com.beacmc.beacmcauth.api.config.social.DiscordConfig;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.logger.ServerLogger;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.api.social.SocialManager;
import com.beacmc.beacmcauth.api.social.SocialType;
import com.beacmc.beacmcauth.api.social.confirmation.ConfirmationPlayer;
import com.beacmc.beacmcauth.api.social.keyboard.Keyboard;
import com.beacmc.beacmcauth.api.social.keyboard.button.ButtonType;
import com.beacmc.beacmcauth.core.cache.cooldown.DiscordCooldown;
import com.beacmc.beacmcauth.core.social.base.BaseSocial;
import com.beacmc.beacmcauth.core.social.types.discord.listener.DiscordListener;
import com.beacmc.beacmcauth.core.util.runnable.DiscordRunnable;
import lombok.ToString;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.internal.utils.JDALogger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@ToString
public class DiscordSocial extends BaseSocial<JDA> {

    private final ServerLogger logger;
    private final AccountService accountService;

    private final JDA jda;
    private final Guild guild;

    public DiscordSocial(BeacmcAuth plugin) {
        super(plugin);
        this.logger = plugin.getServerLogger();
        this.accountService = plugin.getDatabase().getAccountService();
        try {
            JDALogger.setFallbackLoggerEnabled(false);
            this.jda = JDABuilder.createDefault(
                            plugin.getDiscordConfig().getToken(),
                            Arrays.asList(GatewayIntent.values())
                    )
                    .addEventListeners(new DiscordListener(plugin, this))
                    .build()
                    .awaitReady();

            if (getSocialConfig().isActivityEnabled()) {
                jda.getPresence().setActivity(Activity.of(
                        plugin.getDiscordConfig().getActivityType(),
                        plugin.getDiscordConfig().getActivityText(),
                        plugin.getDiscordConfig().getActivityUrl()
                ));
            }
            this.guild = jda.getGuildById(plugin.getDiscordConfig().getGuildID());
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean isEnabled() {
        return plugin.getDiscordConfig().isEnabled();
    }

    @Override
    public boolean isInit() {
        return isEnabled();
    }

    @Override
    public Object createKeyboard(Keyboard keyboard) {
        List<ActionRow> items = new ArrayList<>();
        keyboard.getButtons().forEach(buttons -> {
            List<Button> row = new ArrayList<>();
            buttons.forEach(button -> row.add(
                    Button.of(
                            getButtonStyle(button.getType()),
                            button.getCallbackData(),
                            button.getLabel()
                    )
            ));
            if (!row.isEmpty()) {
                items.add(ActionRow.of(row));
            }
        });
        return items;
    }

    @Override
    public JDA getOriginalSocial() {
        return jda;
    }

    @Override
    public SocialType getType() {
        return SocialType.DISCORD;
    }

    @Override
    public boolean isPlayerTwoFaEnabled(ProtectedPlayer player) {
        return isPlayerLinked(player) && player.isDiscordTwoFaEnabled();
    }

    @Override
    public CompletableFuture<Void> linkPlayer(ProtectedPlayer player, long id) {
        if (player.getDiscord() != 0) {
            return CompletableFuture.completedFuture(null);
        }

        return accountService.linkSocial(player, getType(), id).thenCompose(ignored ->
                DiscordPlayer.create(jda, id).thenAccept(discordPlayer -> {
                    if (discordPlayer != null) {
                        discordPlayer.sendPrivateMessage(
                                createInfoMessage(player),
                                createKeyboard(getSocialConfig()
                                        .getKeyboards()
                                        .createAccountManageKeyboard(player))
                        );
                    }
                }));
    }

    @Override
    public DiscordConfig getSocialConfig() {
        return plugin.getDiscordConfig();
    }

    @Override
    public AbstractCooldown<Long> getCooldownCache() {
        return DiscordCooldown.getInstance();
    }

    @Override
    public boolean isCooldown(long id) {
        return getCooldownCache().isCooldown(id);
    }

    @Override
    public void createCooldown(long id, long time) {
        getCooldownCache().createCooldown(id, time);
    }

    @Override
    public CompletableFuture<Boolean> startConfirmation(ProtectedPlayer protectedPlayer) {
        SocialManager manager = plugin.getSocialManager();
        ConfirmationPlayer confirmationPlayer = manager.getConfirmationByPlayer(protectedPlayer);
        ServerPlayer player = plugin.getProxy().getPlayer(protectedPlayer.getLowercaseName());

        if (player == null) {
            logger.debug("ServerPlayer for name(%s) is null".formatted(protectedPlayer.getLowercaseName()));
            return CompletableFuture.completedFuture(false);
        }

        return DiscordPlayer.create(jda, protectedPlayer.getDiscord()).thenCompose(discordPlayer -> {
            if (confirmationPlayer == null || protectedPlayer.getDiscord() == 0) {
                player.disconnect(plugin.getConfig().getMessages().getInternalError());
                return CompletableFuture.completedFuture(false);
            }

            new DiscordRunnable(plugin, player, protectedPlayer);
            String message = getSocialConfig().getMessages().getConfirmationMessage()
                    .replace("%name%", protectedPlayer.getLowercaseName())
                    .replace("%ip%", player.getInetAddress().getHostAddress());

            Object objectKeyboard = createKeyboard(getSocialConfig()
                    .getKeyboards()
                    .createConfirmationKeyboard(protectedPlayer));
            return discordPlayer.sendPrivateMessage(message, objectKeyboard)
                    .thenApply(ignored -> true);
        }).exceptionally(e -> {
            e.printStackTrace();
            player.disconnect(plugin.getConfig().getMessages().getInternalError());
            return false;
        });
    }

    private ButtonStyle getButtonStyle(ButtonType type) {
        return switch (type) {
            case DANGER -> ButtonStyle.DANGER;
            case PRIMARY -> ButtonStyle.PRIMARY;
            case SUCCESS -> ButtonStyle.SUCCESS;
            default -> ButtonStyle.SECONDARY;
        };
    }
}
