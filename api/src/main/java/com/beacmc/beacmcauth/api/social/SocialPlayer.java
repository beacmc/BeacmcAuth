package com.beacmc.beacmcauth.api.social;

import com.beacmc.beacmcauth.api.model.ProtectedPlayer;

import java.util.concurrent.CompletableFuture;

public interface SocialPlayer<T> {

    CompletableFuture<Void> sendPrivateMessage(String message, Object keyboard);

    default CompletableFuture<Void> sendPrivateMessage(String message) {
        return sendPrivateMessage(message, null);
    }

    boolean checkAccountLink(ProtectedPlayer player);

    long getID();

    T getOriginalSocialPlayer();
}
