package com.beacmc.beacmcauth.core.social.base.command;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.config.social.SocialConfig;
import com.beacmc.beacmcauth.api.config.social.SocialMessages;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.api.social.Social;
import com.beacmc.beacmcauth.api.social.SocialManager;
import com.beacmc.beacmcauth.api.social.SocialPlayer;
import com.beacmc.beacmcauth.api.social.command.SocialCommand;
import com.beacmc.beacmcauth.api.social.link.LinkManager;
import com.beacmc.beacmcauth.core.util.CodeGenerator;

public class LinkCommand implements SocialCommand {

    private final BeacmcAuth plugin;
    private final AccountService accountService;
    private final LinkManager linkManager;

    public LinkCommand(BeacmcAuth plugin, SocialManager socialManager) {
        this.plugin = plugin;
        this.accountService = plugin.getDatabase().getAccountService();
        this.linkManager = socialManager.getLinkManager();
    }

    public void execute(SocialPlayer<?> socialPlayer, Social<?> social, String prefix, String[] args) {
        final SocialConfig socialConfig = social.getSocialConfig();
        final SocialMessages messages = socialConfig.getMessages();

        if (!socialConfig.getLinkCommand().equals(prefix)) return;

        if (args.length < 1) {
            socialPlayer.sendPrivateMessage(messages.getLinkCommandUsage());
            return;
        }

        if (social.isCooldown(socialPlayer.getID())) {
            socialPlayer.sendPrivateMessage(messages.getCooldown());
            return;
        }
        social.createCooldown(socialPlayer.getID(), 3000L);

        String playerName = args[0].toLowerCase();
        accountService.getProtectedPlayer(playerName).thenCompose(protectedPlayer -> {
            if (protectedPlayer == null) {
                return socialPlayer.sendPrivateMessage(messages.getLinkCommandPlayerNotFound());
            }

            ServerPlayer player = plugin.getProxy().getPlayer(protectedPlayer.getLowercaseName());

            if (player == null) {
                return socialPlayer.sendPrivateMessage(messages.getLinkCommandPlayerOffline());
            }

            if (social.isPlayerLinked(protectedPlayer)) {
                return socialPlayer.sendPrivateMessage(messages.getLinkCommandAlreadyLinked());
            }

            return social.getLinkedPlayersById(socialPlayer.getID())
                    .thenCompose(links -> {
                        if (links.size() < socialConfig.getMaxLink()) {
                            String code = CodeGenerator.generate(
                                    socialConfig.getCodeChars(),
                                    socialConfig.getCodeLength()
                            );

                            return socialPlayer.sendPrivateMessage(messages.getLinkMessage()
                                            .replace("%name%", player.getName())
                                            .replace("%code%", code))
                                    .thenAccept(ignored ->
                                            linkManager.createLinkRequest(
                                                    protectedPlayer,
                                                    socialPlayer.getID(),
                                                    code,
                                                    social.getType()
                                            ));
                        }
                        return socialPlayer.sendPrivateMessage(messages.getLinkLimit());
                    });
        });
    }
}
