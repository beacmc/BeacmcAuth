package com.beacmc.beacmcauth.api.message;

import com.beacmc.beacmcauth.api.cache.CachedData;
import net.kyori.adventure.text.Component;
import net.md_5.bungee.api.chat.BaseComponent;

public interface Message extends CachedData<String> {

    String getContentRaw();

    BaseComponent toBaseComponent();

    Component toComponent();

    default String getId() {
        return getContentRaw();
    }
}
