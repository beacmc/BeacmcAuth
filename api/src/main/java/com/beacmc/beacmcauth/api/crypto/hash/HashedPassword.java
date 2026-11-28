package com.beacmc.beacmcauth.api.crypto.hash;

import lombok.*;
import lombok.experimental.Accessors;

@Getter
@Setter
@ToString
@EqualsAndHashCode
@AllArgsConstructor
@Accessors(chain = true)
public class HashedPassword {

    private String hashId;
    private String password;
}
