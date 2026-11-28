package com.beacmc.beacmcauth.api.auth;

import com.beacmc.beacmcauth.api.cache.CachedData;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Getter
@Setter
@ToString
@EqualsAndHashCode
@Accessors(chain = true)
public class AuthenticatingPlayer implements CachedData<UUID> {

    private final ProtectedPlayer player;
    private final AtomicInteger attempts;
    private AuthenticatingStep step;

    public AuthenticatingPlayer(@NotNull ProtectedPlayer player,
                                int attempts,
                                @NotNull AuthenticatingStep step) {
        this.player = player;
        this.attempts = new AtomicInteger(attempts);
        this.step = step;
    }

    @Override
    public UUID getId() {
        return player.getUniqueId();
    }

    public boolean useAttempt() {
        return attempts.decrementAndGet() > 0;
    }

    public int getAttempts() {
        return attempts.get();
    }
}
