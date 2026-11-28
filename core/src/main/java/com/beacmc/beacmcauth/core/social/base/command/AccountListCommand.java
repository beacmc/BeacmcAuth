package com.beacmc.beacmcauth.core.social.base.command;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.config.social.SocialConfig;
import com.beacmc.beacmcauth.api.config.social.SocialMessages;
import com.beacmc.beacmcauth.api.social.Social;
import com.beacmc.beacmcauth.api.social.SocialPlayer;
import com.beacmc.beacmcauth.api.social.command.SocialCommand;
import com.beacmc.beacmcauth.api.social.keyboard.Keyboard;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class AccountListCommand implements SocialCommand {

    private final BeacmcAuth plugin;

    @Override
    public void execute(SocialPlayer<?> socialPlayer, Social<?> social, String prefix, String[] args) {
        if (!social.getSocialConfig().getAccountsCommand().equals(prefix)) return;

        final SocialConfig socialConfig = social.getSocialConfig();
        final SocialMessages messages = socialConfig.getMessages();

        if (social.isCooldown(socialPlayer.getID())) {
            socialPlayer.sendPrivateMessage(messages.getCooldown());
            return;
        }
        social.createCooldown(socialPlayer.getID(), 500L);

        social.getLinkedPlayersById(socialPlayer.getID()).thenCompose(links -> {
            if (links.isEmpty()) {
                return socialPlayer.sendPrivateMessage(messages.getAccountsEmpty());
            }

            Keyboard keyboard = socialConfig.getKeyboards().createAccountsListKeyboard(links, 0);
            return socialPlayer.sendPrivateMessage(
                    messages.getChooseAccount(),
                    social.createKeyboard(keyboard)
            );
        }).exceptionally(e -> {
            e.printStackTrace();
            return null;
        });
    }
}
