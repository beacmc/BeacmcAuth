package com.beacmc.beacmcauth.core.social.base.button;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.config.social.SocialConfig;
import com.beacmc.beacmcauth.api.config.social.SocialMessages;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.social.Social;
import com.beacmc.beacmcauth.api.social.SocialPlayer;
import com.beacmc.beacmcauth.api.social.keyboard.Keyboard;
import com.beacmc.beacmcauth.api.social.keyboard.button.Button;
import com.beacmc.beacmcauth.api.social.keyboard.button.listener.ButtonClickListener;

public class AccountPageClick implements ButtonClickListener {

    private final BeacmcAuth plugin;
    private final AccountService accountService;

    public AccountPageClick(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.accountService = plugin.getDatabase().getAccountService();
    }

    @Override
    public void execute(SocialPlayer<?> socialPlayer, Social<?> social, Button button) {
        final SocialConfig socialConfig = social.getSocialConfig();
        final SocialMessages messages = socialConfig.getMessages();

        final long id = socialPlayer.getID();

        if (button.getCallbackData().startsWith("previous") || button.getCallbackData().startsWith("next")) {
            String[] args = button.getCallbackData().split(":");
            if (args.length < 2) return;

            if (social.isCooldown(id)) {
                socialPlayer.sendPrivateMessage(messages.getCooldown());
                return;
            }
            social.createCooldown(id, 500);

            social.getLinkedPlayersById(id).thenAccept(links -> {
                final int currentPage = Integer.parseInt(args[1]);
                final int page = button.getCallbackData().startsWith("previous") ? currentPage - 1 : currentPage + 1;

                Keyboard keyboard = socialConfig.getKeyboards().createAccountsListKeyboard(links, page);
                if (keyboard != null) {
                    socialPlayer.sendPrivateMessage(
                            messages.getChooseAccount(),
                            social.createKeyboard(keyboard)
                    );
                }
            });
        }

        if (button.getCallbackData().startsWith("account")) {
            String[] args = button.getCallbackData().split(":");
            if (args.length < 2) return;

            String accountName = args[1];

            if (social.isCooldown(id)) {
                socialPlayer.sendPrivateMessage(messages.getCooldown());
                return;
            }
            social.createCooldown(id, 500);

            accountService.getProtectedPlayer(accountName).thenAccept(player -> {
                if (!socialPlayer.checkAccountLink(player)) {
                    socialPlayer.sendPrivateMessage(messages.getAccountNotLinked());
                    return;
                }

                Keyboard keyboard = socialConfig.getKeyboards().createAccountManageKeyboard(player);
                socialPlayer.sendPrivateMessage(
                        social.createInfoMessage(player),
                        social.createKeyboard(keyboard)
                );
            });
        }
    }
}
