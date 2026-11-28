package com.beacmc.beacmcauth.api.social;

import com.beacmc.beacmcauth.api.cache.cooldown.AbstractCooldown;
import com.beacmc.beacmcauth.api.config.social.SocialConfig;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.social.keyboard.Keyboard;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface Social<T> {

    boolean isEnabled();

    boolean isInit();

    Object createKeyboard(Keyboard keyboard);

    SocialType getType();

    CompletableFuture<Void> switchPlayerTwoFa(ProtectedPlayer player, boolean enabled);

    default boolean isPlayerTwoFaEnabled(ProtectedPlayer player) {
        return getType().isTwoFaEnabled(player);
    }

    default boolean isPlayerLinked(ProtectedPlayer player) {
        return getType().getId(player) != 0;
    }

    CompletableFuture<Void> linkPlayer(ProtectedPlayer player, long id);

    CompletableFuture<Void> unlinkPlayer(ProtectedPlayer player);

    SocialConfig getSocialConfig();

    AbstractCooldown<Long> getCooldownCache();

    boolean isCooldown(long id);

    void createCooldown(long id, long time);

    CompletableFuture<Boolean> startConfirmation(ProtectedPlayer player);

    CompletableFuture<List<ProtectedPlayer>> getLinkedPlayersById(long id);

    String createInfoMessage(ProtectedPlayer player);

    T getOriginalSocial();
}
