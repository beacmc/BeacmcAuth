package com.beacmc.beacmcauth.core.social.link;

import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.social.SocialType;
import com.beacmc.beacmcauth.api.social.link.LinkManager;
import com.beacmc.beacmcauth.api.social.link.LinkRequest;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class BaseLinkManager implements LinkManager {

    private final List<LinkRequest> linkRequests = Collections.synchronizedList(new ArrayList<>());

    @Override
    public List<LinkRequest> getLinkRequestsById(@NotNull UUID id) {
        synchronized (getLinkPlayers()) {
            return getLinkPlayers().stream()
                    .filter(execute -> execute.getProtectedPlayer().getUniqueId().equals(id))
                    .collect(Collectors.toList());
        }
    }

    @Override
    public void createLinkRequest(@NotNull ProtectedPlayer player,
                                  long id,
                                  @NotNull String code,
                                  @NotNull SocialType socialType) {
        getLinkPlayers().add(new LinkRequest(socialType, player, id, code));
    }

    @Override
    public @Nullable LinkRequest getLinkRequest(@NotNull UUID id, String code) {
        return getLinkRequestsById(id)
                .stream()
                .filter(rq -> rq.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }

    @Override
    public List<LinkRequest> getLinkPlayers() {
        return linkRequests;
    }
}
