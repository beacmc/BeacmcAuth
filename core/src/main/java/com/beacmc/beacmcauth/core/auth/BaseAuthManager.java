package com.beacmc.beacmcauth.core.auth;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.auth.AuthManager;
import com.beacmc.beacmcauth.api.auth.AuthenticatingPlayer;
import com.beacmc.beacmcauth.api.auth.AuthenticatingStep;
import com.beacmc.beacmcauth.api.auth.action.AuthActionTypes;
import com.beacmc.beacmcauth.api.auth.premium.PremiumChangerProvider;
import com.beacmc.beacmcauth.api.auth.premium.PremiumPlayer;
import com.beacmc.beacmcauth.api.auth.protection.AntiBruteForceManager;
import com.beacmc.beacmcauth.api.auth.protection.ProtectionManager;
import com.beacmc.beacmcauth.api.cache.Cache;
import com.beacmc.beacmcauth.api.cache.ConcurrentCache;
import com.beacmc.beacmcauth.api.config.Config;
import com.beacmc.beacmcauth.api.config.settings.AccountLimiterSettings;
import com.beacmc.beacmcauth.api.config.settings.ConfigMessages;
import com.beacmc.beacmcauth.api.crypto.CryptoRegistry;
import com.beacmc.beacmcauth.api.crypto.hash.Hash;
import com.beacmc.beacmcauth.api.crypto.hash.HashedPassword;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.dialog.DialogManager;
import com.beacmc.beacmcauth.api.dialog.custom.DialogType;
import com.beacmc.beacmcauth.api.event.type.AuthPremiumLoginEvent;
import com.beacmc.beacmcauth.api.event.type.AuthSessionActiveEvent;
import com.beacmc.beacmcauth.api.logger.ServerLogger;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.server.Server;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.api.social.confirmation.ConfirmationPlayer;
import com.beacmc.beacmcauth.api.song.SongManager;
import com.beacmc.beacmcauth.core.util.runnable.LoginRunnable;
import com.beacmc.beacmcauth.core.util.runnable.RegisterRunnable;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

public class BaseAuthManager implements AuthManager {

    private final BeacmcAuth plugin;
    @Getter
    private final Cache<AuthenticatingPlayer, UUID> authenticatingPlayersCache;
    private final Cache<PremiumPlayer, String> premiumPlayers;
    private final ServerLogger logger;
    private final Cache<ProtectedPlayer, UUID> playerCache;
    private final AccountService accountService;
    @Getter
    private final List<UUID> authenticatedPlayers;

    public BaseAuthManager(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.authenticatingPlayersCache = new ConcurrentCache<>();
        this.logger = plugin.getServerLogger();
        this.playerCache = plugin.getDatabase().getPlayersCache();
        this.premiumPlayers = new ConcurrentCache<>();
        this.accountService = plugin.getDatabase().getAccountService();
        this.authenticatedPlayers = Collections.synchronizedList(new ArrayList<>());
    }

    @Override
    public void onServerConnect(ServerPlayer player) {
        plugin.getProxy().runTaskLater(() -> {
            if (!isAuthenticating(player)) {
                return;
            }

            final DialogManager dialogManager = plugin.getDialogManager();

            SongManager songManager = plugin.getSongManager();
            songManager.play(player, songManager.findRandomSong());
            AuthenticatingPlayer authPlayer = authenticatingPlayersCache.getCacheData(player.getUniqueId());

            if (!dialogManager.canShowDialog(player) || authPlayer == null) {
                return;
            }

            ProtectedPlayer protectedPlayer = authPlayer.getPlayer();

            if (protectedPlayer.isRegister()) {
                player.showDialog(dialogManager.getDialog(DialogType.LOGIN));
            } else {
                player.showDialog(dialogManager.getDialog(DialogType.REGISTER));
            }
        }, 100L, TimeUnit.MILLISECONDS);
    }

    @Override
    public CompletableFuture<Server> onConnect(@Nullable ServerPlayer player) {
        if (player == null) {
            return CompletableFuture.failedFuture(new IllegalStateException("ServerPlayer is null"));
        }

        authenticatingPlayersCache.removeById(player.getUniqueId());
        authenticatedPlayers.remove(player.getUniqueId());

        final Config config = plugin.getConfig();
        final InetAddress address = player.getInetAddress();
        final AccountLimiterSettings accountLimiter = config.getAccountLimiterSettings();
        final ProtectionManager protectionManager = plugin.getProtectionManager();
        final AntiBruteForceManager antiBruteForceManager = protectionManager.getAntiBruteForceManager();
        final ConfigMessages messages = config.getMessages();

        if (address == null || isAuthenticated(player)) {
            player.disconnect(messages.getInternalError());
            return CompletableFuture.completedFuture(null);
        }

        if (!config.getNicknameRegex().matcher(player.getName()).matches()) {
            player.disconnect(messages.getInvalidCharacterInName());
            return CompletableFuture.completedFuture(null);
        }

        if (antiBruteForceManager.isAccountLocked(player) || antiBruteForceManager.isIpLocked(player)) {
            player.disconnect(messages.getTemporaryBannedMessage());
            return CompletableFuture.completedFuture(null);
        }

        if (protectionManager.isBlockedAction(player, AuthActionTypes.LOGIN)) {
            player.disconnect(messages.getLoginBlockedDisconnect());
            return CompletableFuture.completedFuture(null);
        }

        return accountService.getProtectedPlayer(player.getUniqueId()).thenCompose(protectedPlayer -> {
            if (protectedPlayer == null) {
                logger.debug("Create ProtectedPlayer. Username: " + player.getName());
                return accountService.createProtectedPlayer(player);
            }
            return CompletableFuture.completedFuture(protectedPlayer);
        }).thenCompose(protectedPlayer -> {
            try {
                if (protectedPlayer == null) {
                    player.disconnect(messages.getInternalError());
                    return CompletableFuture.completedFuture(null);
                }

                if (protectedPlayer.isBanned()) {
                    player.disconnect(messages.getAccountBanned());
                    return CompletableFuture.completedFuture(null);
                }

                if (config.isNameCaseControl() && !protectedPlayer.getRealName().equals(player.getName())) {
                    player.disconnect(messages.getNameCaseFailed()
                            .replace("%current_name%", player.getName())
                            .replace("%need_name%", protectedPlayer.getRealName()));
                    return CompletableFuture.failedFuture(new SecurityException("The nicknames don't match"));
                }

                if (!protectedPlayer.isRegister()) {
                    if (protectionManager.isBlockedAction(player, AuthActionTypes.REGISTER)) {
                        player.disconnect(messages.getRegisterBlockedDisconnect());
                        return CompletableFuture.failedFuture(new IllegalStateException("Registration is unavailable."));
                    }

                    return accountService.getAlternativeAccounts(protectedPlayer).thenCompose(
                            altAccounts -> {
                                if (accountLimiter.isEnabled()
                                        && altAccounts != null
                                        && altAccounts.size() >= accountLimiter.getLimit()
                                ) {
                                    player.disconnect(messages.getAlternativeAccountsLimitReached());
                                    return CompletableFuture.completedFuture(null);
                                }

                                logger.debug("The player(" + player.getName() + ") has started registration");

                                authenticatingPlayersCache.addOrUpdateCache(new AuthenticatingPlayer(
                                        protectedPlayer,
                                        config.getPasswordAttempts(),
                                        AuthenticatingStep.REGISTER
                                ));
                                new RegisterRunnable(plugin, player);
                                return CompletableFuture.completedFuture(config.findServer(config.getAuthServers()));
                            });
                }

                PremiumPlayer premiumPlayer = getOnlinePremiumPlayer(player.getLowercaseName());
                if (premiumPlayer != null) {
                    if (premiumPlayer.isTemplate()) {
                        UUID onlineUuid = premiumPlayer.getUniqueId();
                        if (onlineUuid != null) {
                            protectedPlayer.setOnlineId(onlineUuid);
                        }
                        premiumPlayers.addOrUpdateCache(new PremiumPlayer(
                                premiumPlayer.getLowercaseName(),
                                onlineUuid,
                                false,
                                0
                        ));
                    }
                    logger.debug("Automatic login for player(%s) with premium status".formatted(player.getName()));
                    player.sendMessage(messages.getPremiumAccountAutoLogin());

                    plugin.getEventManager().fire(new AuthPremiumLoginEvent(protectedPlayer, player));

                    accountService.performLogin(
                            player,
                            protectedPlayer
                                    .setLowercaseName(player.getLowercaseName())
                                    .setRealName(player.getName()));
                    return CompletableFuture.completedFuture(config.findServer(config.getLobbyServers()));
                }

                logger.debug("Checking the player(" + player.getName() + ") for an active session(" + config.getSessionTime() + ") and a match in the IP-address(" + address.getHostAddress() + ")");

                if (protectedPlayer.isSessionActive(config.getSessionTime())
                        && protectedPlayer.isValidIp(address.getHostAddress())) {
                    logger.debug("the player(" + player.getName() + ") has an active session and a valid IP-address(" + address.getHostAddress() + ")");

                    player.sendMessage(messages.getSessionActive());
                    authenticatedPlayers.add(player.getUniqueId());
                    plugin.getEventManager().fire(new AuthSessionActiveEvent(protectedPlayer, player));
                    return CompletableFuture.completedFuture(config.findServer(config.getLobbyServers()));
                }

                logger.debug("The player(" + player.getName() + ") has started authorization");

                authenticatingPlayersCache.addOrUpdateCache(new AuthenticatingPlayer(
                        protectedPlayer,
                        config.getPasswordAttempts(),
                        AuthenticatingStep.LOGIN
                ));
                new LoginRunnable(plugin, player);
                return CompletableFuture.completedFuture(config.findServer(config.getAuthServers()));
            } catch (Exception e) {
                player.disconnect(messages.getInternalError());
                return CompletableFuture.failedFuture(new CompletionException(e));
            }
        }).exceptionally(e -> {
            logger.error("BaseAuthManager#onConnect have " + e.getClass().getSimpleName());
            logger.error("Message: " + e.getMessage());
            return null;
        });
    }

    @Override
    public <T> CompletableFuture<Void> onPremiumLogin(
            String playerName,
            PremiumChangerProvider<T> premiumChangerProvider,
            T obj
    ) {
        return accountService.getProtectedPlayer(playerName).thenCompose(protectedPlayer -> {
            if (playerName == null || protectedPlayer == null) {
                return CompletableFuture.completedFuture(null);
            }

            if (plugin.getProtectionManager().isBlockedAction(playerName, AuthActionTypes.PREMIUM_AUTHENTICATION)) {
                return CompletableFuture.completedFuture(null);
            }

            if (!protectedPlayer.isRegister()) {
                return CompletableFuture.completedFuture(null);
            }

            UUID storedOnlineUuid = protectedPlayer.getOnlineId();
            PremiumPlayer premiumPlayer =
                    getOnlinePremiumPlayer(playerName.toLowerCase());

            if (storedOnlineUuid != null) {
                premiumPlayers.addOrUpdateCache(
                        new PremiumPlayer(playerName, storedOnlineUuid, false, 0)
                );
                premiumChangerProvider.forceOnlineMode(obj);
            } else if (premiumPlayer != null && premiumPlayer.isTemplate()) {

                if (premiumPlayer.isValidTemplateTime()) {
                    premiumChangerProvider.forceOnlineMode(obj);
                } else {
                    getPremiumPlayerCache().removeCache(premiumPlayer);
                }
            }

            return CompletableFuture.completedFuture(null);
        });
    }


    @Override
    public void onDisconnect(@NotNull ServerPlayer player) {
        authenticatingPlayersCache.removeById(player.getUniqueId());
        authenticatedPlayers.remove(player.getUniqueId());
        PremiumPlayer premiumPlayer = premiumPlayers.getCacheData(player.getLowercaseName());

        plugin.getSongManager().stop(player.getUniqueId());
        plugin.getProtectionManager().clearPlayerCache(player);

        if (premiumPlayer == null || !premiumPlayer.isValidTemplateTime()) {
            premiumPlayers.removeCache(premiumPlayer);
        }

        ConfirmationPlayer confirmationPlayer = plugin.getSocialManager().getConfirmationByUniqueId(player.getUniqueId());
        plugin.getSocialManager().getConfirmationPlayers().remove(confirmationPlayer);
    }

    @Override
    public void connectPlayer(ServerPlayer player, Server server) {
        if (server == null || player == null) return;
        logger.debug("Try connect player(" + player + ") to server(" + server.getName() + ")");

        player.connect(server);
    }

    @Override
    public void connectAuthServer(ServerPlayer player) {
        final Config config = plugin.getConfig();
        connectPlayer(player, config.findServer(config.getAuthServers()));
    }

    @Override
    public void connectLobbyServer(ServerPlayer player) {
        final Config config = plugin.getConfig();
        connectPlayer(player, config.findServer(config.getLobbyServers()));
    }

    @Override
    public boolean isAuthenticating(@NotNull UUID uuid) {
        return !isAuthenticated(uuid);
    }

    @Override
    public boolean isAuthenticated(UUID uuid) {
        return authenticatedPlayers.contains(uuid);
    }

    @Override
    public @Nullable AuthenticatingStep getCurrentAuthStep(@NotNull UUID id) {
        AuthenticatingPlayer authenticatingPlayer = getAuthenticatingPlayer(id);
        return authenticatingPlayer != null
                ? authenticatingPlayer.getStep()
                : null;
    }

    @Override
    public void setAuthStep(@NotNull UUID id, AuthenticatingStep authenticatingStep) {
        AuthenticatingPlayer authenticatingPlayer = getAuthenticatingPlayer(id);
        if (authenticatingPlayer != null) {
            authenticatingPlayer.setStep(authenticatingStep);
        }
    }

    @Override
    public @Nullable AuthenticatingPlayer getAuthenticatingPlayer(@NotNull UUID uuid) {
        return authenticatingPlayersCache.getCacheData(uuid);
    }

    @Override
    public CompletableFuture<Boolean> checkPassword(ProtectedPlayer player, String password) {
        HashedPassword model = player.getHashedPassword();
        String hashedPassword = model.getPassword();
        String hashId = model.getHashId();

        Hash mainHash = plugin.getConfig().getPasswordHash();
        Hash currentHash = mainHash.id().equals(hashId)
                ? mainHash
                : CryptoRegistry.INSTANCE.findById(hashId);

        if (currentHash == null) {
            return CompletableFuture.failedFuture(new CompletionException(
                    "Unknown hash type: " + hashId,
                    new IllegalArgumentException()
            ));
        }

        return currentHash.matches(hashedPassword, password)
                .thenCompose(result -> {
                    if (result && mainHash.isMigrateAvailable(currentHash)) {
                        return mainHash.migrate(password)
                                .thenCompose(newPassword -> {
                                    player.setHashedPassword(newPassword);
                                    return accountService.changePassword(player, newPassword)
                                            .thenApply(ignored -> true);
                                });
                    }

                    return CompletableFuture.completedFuture(result);
                });
    }

    public PremiumPlayer getOnlinePremiumPlayer(String lowercaseName) {
        return premiumPlayers.getCacheData(lowercaseName);
    }

    public Cache<PremiumPlayer, String> getPremiumPlayerCache() {
        return premiumPlayers;
    }
}
