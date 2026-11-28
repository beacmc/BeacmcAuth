package com.beacmc.beacmcauth.core.social.types.telegram.listener;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.social.SocialManager;
import com.beacmc.beacmcauth.api.social.keyboard.button.Button;
import com.beacmc.beacmcauth.api.social.keyboard.button.ButtonType;
import com.beacmc.beacmcauth.core.social.types.telegram.TelegramExecutor;
import com.beacmc.beacmcauth.core.social.types.telegram.TelegramPlayer;
import com.beacmc.beacmcauth.core.social.types.telegram.TelegramSocial;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.CallbackQuery;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.AnswerCallbackQuery;
import lombok.AllArgsConstructor;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@AllArgsConstructor
public class TelegramUpdatesListener implements UpdatesListener {

    private final BeacmcAuth plugin;
    private final TelegramSocial telegram;

    @Override
    public int process(List<Update> updates) {
        final SocialManager manager = plugin.getSocialManager();

        if (telegram == null || updates.isEmpty())
            return CONFIRMED_UPDATES_NONE;

        CompletableFuture.supplyAsync(() -> {
            final Update update = updates.getFirst();
            final Message message = update.message();
            final CallbackQuery callbackQuery = update.callbackQuery();

            if (message != null && message.text() != null) {
                String text = message.text();
                String[] args = text.split("\\s+");
                if (args.length > 0) {
                    String replacedText = text.replace(args[0], "").trim();
                    manager.getSocialCommandRegistry().executeCommands(
                            new TelegramPlayer(telegram, message.from()),
                            telegram,
                            args[0],
                            replacedText.split("\\s+")
                    );
                }
            }

            if (callbackQuery != null && callbackQuery.data() != null) {
                String callbackId = callbackQuery.id();
                telegram.getTelegramBot().execute(new AnswerCallbackQuery(callbackId));
                Button button = Button.builder()
                        .type(ButtonType.SECONDARY)
                        .label("")
                        .callbackData(callbackQuery.data())
                        .build();

                manager.getButtonClickRegistry().executeListeners(
                        new TelegramPlayer(
                                telegram,
                                callbackQuery.from()
                        ),
                        telegram,
                        button);
            }
            return null;
        }, TelegramExecutor.EXECUTOR_SERVICE).exceptionally(error -> {
            plugin.getServerLogger().error("TelegramUpdatesListener#process have " + error.getClass().getSimpleName());
            plugin.getServerLogger().error("Message: " + error.getMessage());
            return null;
        });
        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }
}
