package com.beacmc.beacmcauth.core.social.types.discord;

import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.api.social.SocialPlayer;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class DiscordPlayer implements SocialPlayer<User> {

    private final User user;

    public DiscordPlayer(@NotNull User user) {
        this.user = user;
    }

    @Override
    public CompletableFuture<Void> sendPrivateMessage(
            String message,
            @Nullable Object keyboard
    ) {
        return user.openPrivateChannel()
                .flatMap(channel -> {
                    MessageCreateAction action = channel.sendMessage(message);
                    if (keyboard instanceof List<?> list) {
                        List<ActionRow> rows = list.stream()
                                .filter(ActionRow.class::isInstance)
                                .map(ActionRow.class::cast)
                                .toList();
                        if (!rows.isEmpty()) {
                            action.setComponents(rows);
                        }
                    }
                    return action;
                })
                .submit()
                .thenApply(ignored -> null);
    }

    @Override
    public long getID() {
        return user.getIdLong();
    }

    @Override
    public boolean checkAccountLink(ProtectedPlayer player) {
        return player != null && getID() == player.getDiscord();
    }

    @Override
    public User getOriginalSocialPlayer() {
        return user;
    }

    public static CompletableFuture<DiscordPlayer> create(@NotNull Guild guild, long id) {
        return guild.retrieveMemberById(id).submit()
                .thenApply(member -> new DiscordPlayer(member.getUser()));
    }

    public static CompletableFuture<DiscordPlayer> create(@NotNull JDA jda, long id) {
        CompletableFuture<DiscordPlayer> future = new CompletableFuture<>();
        jda.retrieveUserById(id).queue(user -> future.complete(new DiscordPlayer(user)));
        return future;
    }
}
