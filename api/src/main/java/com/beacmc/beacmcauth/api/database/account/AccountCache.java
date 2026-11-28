package com.beacmc.beacmcauth.api.database.account;

import com.beacmc.beacmcauth.api.cache.ConcurrentCache;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.social.Social;
import com.beacmc.beacmcauth.api.social.SocialType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class AccountCache extends ConcurrentCache<ProtectedPlayer, UUID> {

    private final List<String> alternativeIps =
            Collections.synchronizedList(new ArrayList<>());
    private final Set<CachedSocialPlayer> cachedSocialPlayers =
            ConcurrentHashMap.newKeySet();

    public @NotNull List<ProtectedPlayer> getProtectedPlayersByIp(String ip) {
        if (ip == null) {
            return List.of();
        }

        return caches.values().stream()
                .filter(player -> player.hasIp(ip))
                .toList();
    }

    public @Nullable ProtectedPlayer getProtectedPlayerByName(String name) {
        if (name == null) {
            return null;
        }

        String lowerCaseName = name.toLowerCase();
        return caches.values().stream()
                .filter(player -> lowerCaseName.equals(player.getLowercaseName()))
                .findFirst()
                .orElse(null);
    }

    public @NotNull List<ProtectedPlayer> getProtectedPlayerBySocial(
            @NotNull SocialType socialType,
            long id
    ) {
        return caches.values().stream()
                .filter(player -> socialType.getId(player) == id)
                .toList();
    }

    public @NotNull List<ProtectedPlayer> getProtectedPlayerBySocial(
            @NotNull Social<?> social,
            long id
    ) {
        return getProtectedPlayerBySocial(social.getType(), id);
    }

    public boolean isIpCached(@NotNull String ip) {
        return alternativeIps.contains(ip);
    }

    public void addCachedIps(List<String> ips, List<ProtectedPlayer> players) {
        for (String ip : ips) {
            alternativeIps.add(ip);
            players.forEach(player -> {
                if (player.hasIp(ip)) {
                    caches.putIfAbsent(player.getUniqueId(), player);
                }
            });
        }
    }

    public boolean isSocialPlayerCached(
            @NotNull SocialType type,
            long id
    ) {
        return cachedSocialPlayers.contains(new CachedSocialPlayer(type, id));
    }

    public boolean addSocialPlayerCached(
            @NotNull SocialType type,
            long id
    ) {
        return cachedSocialPlayers.add(new CachedSocialPlayer(type, id));
    }

    public boolean removeSocialPlayerCached(
            @NotNull SocialType type,
            long id
    ) {
        return cachedSocialPlayers.remove(new CachedSocialPlayer(type, id));
    }

    record CachedSocialPlayer(
            @NotNull SocialType type,
            long id
    ) {
    }
}
