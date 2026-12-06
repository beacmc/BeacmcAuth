package com.beacmc.beacmcauth.core.social.base;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.config.social.SocialMessages;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.social.Social;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public abstract class BaseSocial<T> implements Social<T> {

    protected final BeacmcAuth plugin;
    protected final AccountService accountService;

    public BaseSocial(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.accountService = plugin.getDatabase().getAccountService();
    }

    @Override
    public CompletableFuture<Void> unlinkPlayer(ProtectedPlayer player) {
        return accountService.unlinkSocial(player, getType());
    }

    @Override
    public CompletableFuture<Void> linkPlayer(ProtectedPlayer player, long id) {
        return accountService.linkSocial(player, getType(), id);
    }

    @Override
    public CompletableFuture<List<ProtectedPlayer>> getLinkedPlayersById(long id) {
        return accountService.getLinkedPlayers(getType(), id);
    }

    @Override
    public CompletableFuture<Void> switchPlayerTwoFa(ProtectedPlayer player, boolean enabled) {
        return accountService.switchPlayerTwoFa(player, getType(), enabled);
    }

    @Override
    public String createInfoMessage(ProtectedPlayer player) {
        final SocialMessages messages = getSocialConfig().getMessages();

        String playerOnline = messages.getPlayerInfoOnline();
        String playerOffline = messages.getPlayerInfoOffline();

        String lastIp = player.getLastIp();
        String registerIp = player.getRegisterIp();

       return messages.getAccountInfo()
                .replace("%name%", player.getRealName())
                .replace("%lowercase_name%", player.getLowercaseName())
                .replace("%last_ip%", lastIp != null ? lastIp : "-")
                .replace("%reg_ip%", registerIp != null ? registerIp : "-")
                .replace("%is_online%", plugin.getProxy().isOnline(player)
                        ? playerOnline
                        : playerOffline);
    }
}
