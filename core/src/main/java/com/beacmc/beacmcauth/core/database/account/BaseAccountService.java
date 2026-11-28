package com.beacmc.beacmcauth.core.database.account;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.crypto.hash.Hash;
import com.beacmc.beacmcauth.api.crypto.hash.HashedPassword;
import com.beacmc.beacmcauth.api.database.DatabaseExecutor;
import com.beacmc.beacmcauth.api.database.account.AccountCache;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.database.account.ProtectedPlayerDao;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.api.social.SocialType;
import com.beacmc.beacmcauth.core.auth.BaseAuthManager;
import com.j256.ormlite.stmt.SelectArg;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;

@RequiredArgsConstructor
public class BaseAccountService implements AccountService {

    private final BeacmcAuth plugin;
    private final ProtectedPlayerDao dao;
    private final AccountCache cache = new AccountCache();
    private static final ExecutorService EXECUTOR_SERVICE = DatabaseExecutor.getExecutor();

    @Override
    public CompletableFuture<Void> performLogin(
            @NotNull ServerPlayer player,
            @NotNull ProtectedPlayer protectedPlayer
    ) {
        return CompletableFuture.runAsync(() -> {
            try {
                String ip = player.getInetAddress().getHostAddress();
                long currentTime = System.currentTimeMillis();

                dao.createOrUpdate(protectedPlayer
                        .setSession(currentTime)
                        .setLastJoin(currentTime)
                        .setLastIp(ip)
                );
                BaseAuthManager authManager = (BaseAuthManager) plugin.getAuthManager();
                authManager.getAuthenticatedPlayers().add(protectedPlayer.getId());
                cache.addOrUpdateCache(protectedPlayer);
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }

    @Override
    public CompletableFuture<Void> register(ProtectedPlayer player, HashedPassword hashedPassword) {
        return changePassword(player, hashedPassword).thenAccept(ignored -> {
            BaseAuthManager authManager = (BaseAuthManager) plugin.getAuthManager();
            authManager.getAuthenticatedPlayers().add(player.getId());
        });
    }

    @Override
    public CompletableFuture<Void> register(ProtectedPlayer player, String password) {
        final Hash hash = plugin.getConfig().getPasswordHash();
        return hash.hash(password).thenCompose(
                hashed -> register(
                        player,
                        new HashedPassword(hash.id(), hashed)
                ));
    }

    @Override
    public CompletableFuture<Void> changePassword(ProtectedPlayer player, HashedPassword hashedPassword) {
        return CompletableFuture.runAsync(() -> {
            try {
                dao.createOrUpdate(player
                        .setPassword(hashedPassword)
                        .resetSession()
                );
                cache.addOrUpdateCache(player);
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }

    @Override
    public CompletableFuture<Void> changePassword(ProtectedPlayer player, String password) {
        final Hash hash = plugin.getConfig().getPasswordHash();
        return hash.hash(password).thenCompose(
                hashed -> changePassword(
                        player,
                        new HashedPassword(hash.id(), hashed)
                ));
    }

    @Override
    public CompletableFuture<Boolean> deleteAccount(ProtectedPlayer player) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                boolean deleted = dao.delete(player) > 0;
                cache.removeCache(player);
                return deleted;
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }

    @Override
    public CompletableFuture<ProtectedPlayer> getProtectedPlayer(UUID uuid) {
        return CompletableFuture.supplyAsync(() -> {
            if (uuid == null) return null;

            ProtectedPlayer cached = cache.getCacheData(uuid);
            if (cached != null) {
                return cached;
            }

            try {
                ProtectedPlayer protectedPlayer = dao.queryForId(uuid);
                if (protectedPlayer != null) {
                    cache.addOrUpdateCache(protectedPlayer);
                }

                return protectedPlayer;
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }

    @Override
    public CompletableFuture<ProtectedPlayer> getProtectedPlayer(String name) {
        return CompletableFuture.supplyAsync(() -> {
            if (name == null) return null;

            ProtectedPlayer cached = cache.getProtectedPlayerByName(name);
            if (cached != null) {
                return cached;
            }

            try {
                ProtectedPlayer protectedPlayer = dao.queryForEq(
                                ProtectedPlayer.LOWERCASE_NAME_COLUMN,
                                new SelectArg(name.toLowerCase())
                        )
                        .stream()
                        .findFirst()
                        .orElse(null);

                if (protectedPlayer != null) {
                    cache.addOrUpdateCache(protectedPlayer);
                }

                return protectedPlayer;
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }

    @Override
    public CompletableFuture<List<ProtectedPlayer>> getAlternativeAccounts(
            String regIp,
            String lastIp
    ) {
        return CompletableFuture.supplyAsync(() -> {
            Set<ProtectedPlayer> altAccounts = new LinkedHashSet<>();

            if (cache.isIpCached(regIp) && cache.isIpCached(lastIp)) {
                altAccounts.addAll(cache.getProtectedPlayersByIp(regIp));
                altAccounts.addAll(cache.getProtectedPlayersByIp(lastIp));
                return new ArrayList<>(altAccounts);
            }

            try {
                List<ProtectedPlayer> players = dao.queryBuilder()
                        .where()
                        .eq(ProtectedPlayer.REGISTER_IP_COLUMN, new SelectArg(regIp))
                        .or()
                        .eq(ProtectedPlayer.LAST_IP_COLUMN, new SelectArg(lastIp))
                        .query();

                players.forEach(cache::addOrUpdateCache);

                cache.addCachedIps(
                        List.of(regIp, lastIp),
                        players
                );

                altAccounts.addAll(players);

                return new ArrayList<>(altAccounts);
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }

    @Override
    public CompletableFuture<List<ProtectedPlayer>> getLinkedPlayers(
            @NotNull SocialType socialType,
            long id
    ) {
        return CompletableFuture.supplyAsync(() -> {
            if (cache.isSocialPlayerCached(socialType, id)) {
                return cache.getProtectedPlayerBySocial(socialType, id);
            }

            try {
                List<ProtectedPlayer> players = dao.queryForEq(
                        socialType.getDatabaseColumn(),
                        new SelectArg(id)
                );
                players.forEach(cache::addOrUpdateCache);
                cache.addSocialPlayerCached(socialType, id);
                return players;
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }

    @Override
    public CompletableFuture<Void> switchPlayerTwoFa(
            @NotNull ProtectedPlayer player,
            @NotNull SocialType socialType,
            boolean enabled
    ) {
        return CompletableFuture.runAsync(() -> {
            try {
                socialType.switchTwoFa(player, enabled);
                dao.createOrUpdate(player);
                cache.addOrUpdateCache(player);
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }

    @Override
    public CompletableFuture<Void> linkSocial(
            @NotNull ProtectedPlayer player,
            @NotNull SocialType socialType,
            long id
    ) {
        return CompletableFuture.runAsync(() -> {
            try {
                socialType.setId(player, id);
                dao.createOrUpdate(player);
                cache.addOrUpdateCache(player);
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }

    @Override
    public CompletableFuture<Void> unlinkSocial(
            @NotNull ProtectedPlayer player,
            @NotNull SocialType socialType
    ) {
        return CompletableFuture.runAsync(() -> {
            try {
                socialType.setId(player, 0);
                dao.createOrUpdate(player);
                cache.addOrUpdateCache(player);
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }

    @Override
    public CompletableFuture<ProtectedPlayer> createProtectedPlayer(ServerPlayer player) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                String name = player.getName();
                String ip = player.getInetAddress().getHostAddress();

                ProtectedPlayer execute = new ProtectedPlayer(
                        name.toLowerCase(),
                        name,
                        player.getUniqueId(),
                        null,
                        null,
                        null,
                        0,
                        System.currentTimeMillis(),
                        false,
                        true,
                        true,
                        ip,
                        ip,
                        0,
                        0,
                        null
                );
                dao.create(execute);
                return execute;
            } catch (Exception e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }

    @Override
    public CompletableFuture<Void> changeLicenseStatus(@NotNull ProtectedPlayer player,
                                                       @Nullable UUID onlineId) {
        return CompletableFuture.runAsync(() -> {
            try {
                player.setOnlineId(onlineId);
                dao.createOrUpdate(player);
                cache.addOrUpdateCache(player);
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }

    @Override
    public CompletableFuture<Void> resetSession(@NotNull ProtectedPlayer player) {
        return CompletableFuture.runAsync(() -> {
            try {
                player.resetSession();
                dao.createOrUpdate(player);
                cache.addOrUpdateCache(player);
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }

    @Override
    public CompletableFuture<Void> switchBan(@NotNull ProtectedPlayer player, boolean banned) {
        return CompletableFuture.runAsync(() -> {
            try {
                dao.createOrUpdate(player.setBanned(banned));
                cache.addOrUpdateCache(player);
            } catch (SQLException e) {
                throw new CompletionException(e);
            }
        }, EXECUTOR_SERVICE);
    }
}
