package com.beacmc.beacmcauth.velocity.message;

import com.beacmc.beacmcauth.api.message.Message;
import com.beacmc.beacmcauth.core.message.BaseMessageProvider;

public class VelocityMessageProvider extends BaseMessageProvider {

    @Override
    public Message createMessage(String content, boolean cache) {
        if (isMessageCached(content)) {
            return this.cache.getCacheData(content);
        }

        Message message = new VelocityMessage(content);
        if (cache) {
            this.cache.addOrUpdateCache(message);
        }
        return message;
    }
}
