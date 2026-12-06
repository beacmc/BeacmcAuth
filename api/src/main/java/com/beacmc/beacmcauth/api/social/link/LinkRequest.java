package com.beacmc.beacmcauth.api.social.link;

import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.social.SocialType;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@ToString
@Builder
public class LinkRequest {

    private final SocialType socialType;
    private final ProtectedPlayer protectedPlayer;
    private final long id;
    private final String code;
}
