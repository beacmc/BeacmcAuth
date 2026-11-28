package com.beacmc.beacmcauth.api.social.confirmation;

import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.social.Social;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
@EqualsAndHashCode
public class ConfirmationPlayer {

    private ProtectedPlayer player;
    private List<Social<?>> confirmations;
    private Social<?> currentConfirmation;


}
