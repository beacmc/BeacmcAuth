package com.beacmc.beacmcauth.api.message;

public interface MessageProvider {

    Message createMessage(String content, boolean cache);

    default Message createMessage(String content) {
        return createMessage(content, true);
    }

    boolean isMessageCached(String message);

    default boolean isMessageCached(Message message) {
        return isMessageCached(message.getContentRaw());
    }
}
