package com.beacmc.beacmcauth.core.social.types.telegram;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.cache.cooldown.AbstractCooldown;
import com.beacmc.beacmcauth.api.config.settings.ConfigMessages;
import com.beacmc.beacmcauth.api.config.social.SocialMessages;
import com.beacmc.beacmcauth.api.config.social.TelegramConfig;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.logger.ServerLogger;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.api.social.SocialManager;
import com.beacmc.beacmcauth.api.social.SocialType;
import com.beacmc.beacmcauth.api.social.confirmation.ConfirmationPlayer;
import com.beacmc.beacmcauth.api.social.keyboard.Keyboard;
import com.beacmc.beacmcauth.api.social.keyboard.button.ButtonType;
import com.beacmc.beacmcauth.core.cache.cooldown.TelegramCooldown;
import com.beacmc.beacmcauth.core.social.base.BaseSocial;
import com.beacmc.beacmcauth.core.social.types.telegram.listener.TelegramUpdatesListener;
import com.beacmc.beacmcauth.core.util.runnable.TelegramRunnable;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.request.InlineKeyboardButton;
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import com.pengrad.telegrambot.model.request.ParseMode;
import com.pengrad.telegrambot.request.BaseRequest;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.response.BaseResponse;
import lombok.Getter;

import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class TelegramSocial extends BaseSocial<TelegramBot> {

    @Getter
    private final TelegramBot telegramBot;
    private final ServerLogger logger;
    private final AccountService accountService;
    private final SocialManager socialManager;

    public TelegramSocial(BeacmcAuth plugin) {
        super(plugin);
        this.logger = plugin.getServerLogger();
        this.telegramBot = new TelegramBot(plugin.getTelegramConfig().getToken());
        this.telegramBot.setUpdatesListener(new TelegramUpdatesListener(plugin, this));
        this.accountService = plugin.getDatabase().getAccountService();
        this.socialManager = plugin.getSocialManager();
    }

    @Override
    public boolean isEnabled() {
        return plugin.getTelegramConfig().isEnabled();
    }

    @Override
    public boolean isInit() {
        return isEnabled();
    }

    @Override
    public Object createKeyboard(Keyboard keyboard) {
        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        keyboard.getButtons().forEach(lines -> {
            List<InlineKeyboardButton> line = new LinkedList<>();
            lines.forEach(button -> {
                InlineKeyboardButton inlineKeyboardButton = new InlineKeyboardButton(button.getLabel())
                        .callbackData(button.getCallbackData());

                ButtonType type = button.getType();
                if (type != null && type != ButtonType.SECONDARY) {
                    inlineKeyboardButton.style(type.name().toLowerCase());
                }
                line.add(inlineKeyboardButton);
            });
            markup.addRow(line.toArray(new InlineKeyboardButton[0]));
        });
        return markup;
    }

    @Override
    public TelegramBot getOriginalSocial() {
        return telegramBot;
    }

    @Override
    public SocialType getType() {
        return SocialType.TELEGRAM;
    }

    @Override
    public boolean isPlayerTwoFaEnabled(ProtectedPlayer player) {
        return isPlayerLinked(player) && player.isTelegramTwoFaEnabled();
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
    public CompletableFuture<Void> linkPlayer(ProtectedPlayer player, long id) {
        if (player.getTelegram() != 0) {
            return CompletableFuture.completedFuture(null);
        }

        return accountService.linkSocial(player, getType(), id).thenCompose(ignored ->
                new TelegramPlayer(this, id)
                        .sendPrivateMessage(
                                createInfoMessage(player),
                                createKeyboard(getSocialConfig()
                                        .getKeyboards()
                                        .createAccountManageKeyboard(player))
                        ));
    }

    @Override
    public AbstractCooldown<Long> getCooldownCache() {
        return TelegramCooldown.getInstance();
    }

    @Override
    public CompletableFuture<Boolean> startConfirmation(ProtectedPlayer player) {
        return CompletableFuture.supplyAsync(() -> {
            final SocialMessages messages = getSocialConfig().getMessages();
            final ConfigMessages gameMessages = plugin.getConfig().getMessages();

            ConfirmationPlayer confirmationPlayer = socialManager.getConfirmationByPlayer(player);
            ServerPlayer serverPlayer = plugin.getProxy().getPlayer(player.getLowercaseName());

            if (serverPlayer == null) {
                logger.debug("ServerPlayer for name(%s) is null".formatted(player.getLowercaseName()));
                return false;
            }

            if (confirmationPlayer == null || player.getTelegram() == 0) {
                serverPlayer.disconnect(gameMessages.getInternalError());
                return false;
            }

            new TelegramRunnable(plugin, serverPlayer, player);
            SendMessage sendMessage = new SendMessage(player.getTelegram(), messages.getConfirmationMessage()
                    .replace("%name%", player.getLowercaseName())
                    .replace("%ip%", serverPlayer.getInetAddress().getHostAddress()))
                    .parseMode(ParseMode.HTML);

            Keyboard keyboard = getSocialConfig().getKeyboards().createConfirmationKeyboard(player);
            Object objectKeyboard = createKeyboard(keyboard);
            if (objectKeyboard instanceof InlineKeyboardMarkup markup) {
                sendMessage.replyMarkup(markup);
            }

            if (execute(sendMessage) == 403) {
                serverPlayer.disconnect(gameMessages.getTelegramPrivateMessagesClosed());
                return false;
            }
            return true;
        }, TelegramExecutor.EXECUTOR_SERVICE);
    }

    @Override
    public TelegramConfig getSocialConfig() {
        return plugin.getTelegramConfig();
    }


    public int execute(BaseRequest<?, ?> request) {
        BaseResponse response = telegramBot.execute(request);
        if (!response.isOk()) {
            plugin.getServerLogger().warn("Error on request to Telegram. (%d): %s".formatted(response.errorCode(), response.description()));
            return response.errorCode();
        }
        return -1;
    }
}
