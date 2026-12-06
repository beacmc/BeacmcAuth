package com.beacmc.beacmcauth.api.social.link;

import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.social.SocialType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.print.DocFlavor;
import java.util.List;
import java.util.UUID;

public interface LinkManager {

    void createLinkRequest(@NotNull final ProtectedPlayer player,
                           final long id,
                           @NotNull final String code,
                           @NotNull final SocialType socialType);

    @Nullable LinkRequest getLinkRequest(@NotNull UUID id, String code);

    List<LinkRequest> getLinkRequestsById(@NotNull UUID id);

    List<LinkRequest> getLinkPlayers();
}
