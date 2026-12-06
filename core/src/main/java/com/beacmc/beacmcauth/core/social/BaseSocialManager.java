package com.beacmc.beacmcauth.core.social;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.auth.AuthManager;
import com.beacmc.beacmcauth.api.auth.AuthenticatingStep;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.event.EventManager;
import com.beacmc.beacmcauth.api.event.type.AuthLoginEvent;
import com.beacmc.beacmcauth.api.logger.ServerLogger;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.api.social.Social;
import com.beacmc.beacmcauth.api.social.SocialManager;
import com.beacmc.beacmcauth.api.social.command.SocialCommand;
import com.beacmc.beacmcauth.api.social.command.SocialCommandRegistry;
import com.beacmc.beacmcauth.api.social.confirmation.ConfirmationPlayer;
import com.beacmc.beacmcauth.api.social.keyboard.button.listener.ButtonClickListener;
import com.beacmc.beacmcauth.api.social.keyboard.button.listener.ButtonClickRegistry;
import com.beacmc.beacmcauth.api.social.link.LinkManager;
import com.beacmc.beacmcauth.core.social.base.button.AccountPageClick;
import com.beacmc.beacmcauth.core.social.base.button.AccountSettingClick;
import com.beacmc.beacmcauth.core.social.base.button.BaseButtonClickRegistry;
import com.beacmc.beacmcauth.core.social.base.button.ConfirmationButtonClick;
import com.beacmc.beacmcauth.core.social.base.command.AccountListCommand;
import com.beacmc.beacmcauth.core.social.base.command.BaseSocialCommandRegistry;
import com.beacmc.beacmcauth.core.social.base.command.LinkCommand;
import com.beacmc.beacmcauth.core.social.base.command.StartCommand;
import com.beacmc.beacmcauth.core.social.link.BaseLinkManager;
import lombok.ToString;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@ToString
public class BaseSocialManager implements SocialManager {

    private final List<ConfirmationPlayer> confirmationPlayers;
    private final List<Social<?>> socials;
    private final BeacmcAuth plugin;
    private final SocialCommandRegistry socialCommandRegistry;
    private final ButtonClickRegistry buttonClickRegistry;
    private final LinkManager linkManager;
    private final AuthManager authManager;
    private final AccountService accountService;
    private final EventManager eventManager;

    public BaseSocialManager(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.eventManager = plugin.getEventManager();
        this.authManager = plugin.getAuthManager();
        this.accountService = plugin.getDatabase().getAccountService();
        this.confirmationPlayers = Collections.synchronizedList(new ArrayList<>());
        this.socials = Collections.synchronizedList(new ArrayList<>());
        this.socialCommandRegistry = new BaseSocialCommandRegistry();
        this.buttonClickRegistry = new BaseButtonClickRegistry();
        this.linkManager = new BaseLinkManager();
        List<SocialCommand> commandToRegister = List.of(
                new AccountListCommand(plugin),
                new LinkCommand(plugin, this),
                new StartCommand()
        );

        List<ButtonClickListener> listenerToRegister = List.of(
                new AccountPageClick(plugin),
                new AccountSettingClick(plugin),
                new ConfirmationButtonClick(plugin, this)
        );

        buttonClickRegistry.getListeners().addAll(listenerToRegister);
        socialCommandRegistry.getCommands().addAll(commandToRegister);
    }

    @Override
    public @NotNull List<ConfirmationPlayer> getConfirmationPlayers() {
        return confirmationPlayers;
    }

    @Override
    public @NotNull List<Social<?>> getSocials() {
        return socials;
    }

    @Override
    public CompletableFuture<Boolean> startPlayerConfirmations(ProtectedPlayer player) {
        final ServerLogger logger = plugin.getServerLogger();
        final List<Social<?>> linkedSocials = getPlayerLinkedSocials(player).stream()
                .filter(social -> social.isInit() && social.isPlayerTwoFaEnabled(player))
                .collect(Collectors.toList());

        logger.debug("The player(" + player.getRealName() + ") started the login confirmation: " + linkedSocials);

        if (!linkedSocials.isEmpty()) {
            authManager.setAuthStep(player.getId(), AuthenticatingStep.SOCIAL_CONFIRMATION);
            ConfirmationPlayer confirmationPlayerTemplate = getConfirmationByPlayer(player);
            ConfirmationPlayer confirmationPlayer = confirmationPlayerTemplate == null
                    ? new ConfirmationPlayer(player, linkedSocials, null)
                    : confirmationPlayerTemplate;

            getConfirmationPlayers().add(confirmationPlayer);
            return nextConfirmationSocial(confirmationPlayer);
        }
        return CompletableFuture.completedFuture(false);
    }

    @Override
    public @NotNull List<Social<?>> getPlayerLinkedSocials(ProtectedPlayer player) {
        synchronized (socials) {
            return socials.stream()
                    .filter(social -> social.isPlayerLinked(player))
                    .collect(Collectors.toList());
        }
    }

    @Override
    public ButtonClickRegistry getButtonClickRegistry() {
        return buttonClickRegistry;
    }

    @Override
    public SocialCommandRegistry getSocialCommandRegistry() {
        return socialCommandRegistry;
    }

    @Override
    public LinkManager getLinkManager() {
        return linkManager;
    }

    public CompletableFuture<Boolean> nextConfirmationSocial(
            ConfirmationPlayer confirmationPlayer
    ) {
        final List<Social<?>> confirmations = confirmationPlayer.getConfirmations();
        final Social<?> currentConfirmation = confirmationPlayer.getCurrentConfirmation();
        final ProtectedPlayer player = confirmationPlayer.getPlayer();
        final ServerLogger logger = plugin.getServerLogger();

        if (confirmations == null || confirmations.isEmpty()) {
            return completeLogin(player);
        }

        final int lastIndex = currentConfirmation != null
                ? confirmations.lastIndexOf(currentConfirmation)
                : -1;

        final int nextIndex = currentConfirmation == null
                ? 0
                : lastIndex + 1;

        if (nextIndex < confirmations.size()) {
            final Social<?> social = confirmations.get(nextIndex);

            logger.debug(
                    "%s confirmation(%s) for player(%s)".formatted(
                            currentConfirmation == null ? "First" : "Next",
                            social,
                            player.getLowercaseName()
                    )
            );

            if (social != null) {
                confirmationPlayer.setCurrentConfirmation(social);
                return social.startConfirmation(player)
                        .thenCompose(result -> {
                            if (result) {
                                return CompletableFuture.completedFuture(true);
                            }

                            return nextConfirmationSocial(confirmationPlayer);
                        });
            }
        }

        return completeLogin(player);
    }

    private CompletableFuture<Boolean> completeLogin(ProtectedPlayer player) {
        final ServerPlayer serverPlayer = plugin.getProxy().getPlayer(player);

        if (serverPlayer != null) {
            return accountService.performLogin(serverPlayer, player).thenCompose(ignored -> {
                authManager.connectLobbyServer(serverPlayer);
                eventManager.fire(new AuthLoginEvent(player, serverPlayer));
                return CompletableFuture.completedFuture(true);
            });
        }

        return CompletableFuture.completedFuture(false);
    }
}
