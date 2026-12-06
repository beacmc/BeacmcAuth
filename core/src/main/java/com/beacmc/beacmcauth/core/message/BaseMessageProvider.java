package com.beacmc.beacmcauth.core.message;

import com.beacmc.beacmcauth.api.cache.Cache;
import com.beacmc.beacmcauth.api.cache.ConcurrentCache;
import com.beacmc.beacmcauth.api.message.Message;
import com.beacmc.beacmcauth.api.message.MessageProvider;

public abstract class BaseMessageProvider implements MessageProvider {

    protected final Cache<Message, String> cache = new ConcurrentCache<>();

    @Override
    public boolean isMessageCached(String message) {
        return cache.contains(message);
    }
}
