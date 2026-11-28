package com.beacmc.beacmcauth.api.social;

import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public enum SocialType {

    DISCORD {
        @Override
        public long getId(@NotNull ProtectedPlayer player) {
            return player.getDiscord();
        }

        @Override
        public boolean isTwoFaEnabled(@NotNull ProtectedPlayer player) {
            return player.isDiscordTwoFaEnabled();
        }

        @Override
        public void switchTwoFa(@NotNull ProtectedPlayer player, boolean enabled) {
            player.setDiscordTwoFaEnabled(enabled);
        }

        @Override
        public void setId(@NotNull ProtectedPlayer player, long id) {
            player.setDiscord(id);
        }

        @Override
        public String getDatabaseColumn() {
            return ProtectedPlayer.DISCORD_COLUMN;
        }
    },
    TELEGRAM {
        @Override
        public long getId(@NotNull ProtectedPlayer player) {
            return player.getTelegram();
        }

        @Override
        public boolean isTwoFaEnabled(@NotNull ProtectedPlayer player) {
            return player.isTelegramTwoFaEnabled();
        }

        @Override
        public void switchTwoFa(@NotNull ProtectedPlayer player, boolean enabled) {
            player.setTelegramTwoFaEnabled(enabled);
        }

        @Override
        public void setId(@NotNull ProtectedPlayer player, long id) {
            player.setTelegram(id);
        }

        @Override
        public String getDatabaseColumn() {
            return ProtectedPlayer.TELEGRAM_COLUMN;
        }
    };

    public abstract long getId(@NotNull ProtectedPlayer player);

    public abstract void setId(@NotNull ProtectedPlayer player, long id);

    public abstract boolean isTwoFaEnabled(@NotNull ProtectedPlayer player);

    public abstract void switchTwoFa(@NotNull ProtectedPlayer player, boolean enabled);

    public abstract String getDatabaseColumn();

    public static @Nullable SocialType getSocialType(@NotNull String socialType) {
        try {
            return SocialType.valueOf(socialType.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
