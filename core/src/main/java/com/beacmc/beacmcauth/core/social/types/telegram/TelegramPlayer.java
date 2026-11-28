package com.beacmc.beacmcauth.core.social.types.telegram;

import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.social.SocialPlayer;
import com.pengrad.telegrambot.model.User;
import com.pengrad.telegrambot.model.request.InlineKeyboardMarkup;
import com.pengrad.telegrambot.model.request.ParseMode;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.ToString;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

@ToString
public class TelegramPlayer implements SocialPlayer<User> {

    private final User user;
    private final TelegramSocial social;

    public TelegramPlayer(TelegramSocial social, User user) {
        this.user = user;
        this.social = social;
    }

    public TelegramPlayer(TelegramSocial social, long userId) {
        this(social, new User(userId));
    }

    @Override
    public CompletableFuture<Void> sendPrivateMessage(String message, @Nullable Object keyboard) {
        return CompletableFuture.runAsync(() -> {
            SendMessage sendMessage = new SendMessage(getID(), message)
                    .parseMode(ParseMode.HTML);
            if (keyboard instanceof InlineKeyboardMarkup markup) {
                sendMessage.replyMarkup(markup);
            }
            social.execute(sendMessage);
        }, TelegramExecutor.EXECUTOR_SERVICE);
    }

    @Override
    public boolean checkAccountLink(ProtectedPlayer player) {
        return player != null && getID() == player.getTelegram();
    }

    @Override
    public long getID() {
        return user.id();
    }

    @Override
    public User getOriginalSocialPlayer() {
        return user;
    }
}
