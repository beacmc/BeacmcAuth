package com.beacmc.beacmcauth.bungeecord.player;

import com.beacmc.beacmcauth.api.logger.ServerLogger;
import com.beacmc.beacmcauth.api.message.MessageProvider;
import com.beacmc.beacmcauth.api.server.Server;
import com.beacmc.beacmcauth.api.server.player.ServerPlayer;
import com.beacmc.beacmcauth.bungeecord.BungeeBeacmcAuth;
import com.beacmc.beacmcauth.bungeecord.server.BungeeServer;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import net.md_5.bungee.api.ServerConnectRequest;
import net.md_5.bungee.api.Title;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.ServerConnectEvent;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.UUID;

@ToString
@EqualsAndHashCode
public class BungeeServerPlayer implements ServerPlayer {

    private final ProxiedPlayer player;
    private final ServerLogger logger;
    private final MessageProvider messageProvider;

    public BungeeServerPlayer(ProxiedPlayer player) {
        this.player = player;
        this.logger = BungeeBeacmcAuth.getInstance().getBeacmcAuth().getServerLogger();
        this.messageProvider = BungeeBeacmcAuth.getInstance().getBeacmcAuth().getMessageProvider();
    }

    @Override
    public String getName() {
        return player.getName();
    }

    @Override
    public UUID getUniqueId() {
        return player.getUniqueId();
    }

    @Override
    public void sendMessage(String message) {
        if (isConnected()) {
            player.sendMessage(messageProvider.createMessage(message).toBaseComponent());
        }
    }

    @Override
    public void sendMessage(String message, boolean cache) {
        if (isConnected()) {
            player.sendMessage(messageProvider.createMessage(message, cache).toBaseComponent());
        }
    }

    @Override
    public boolean isConnected() {
        return player.isConnected();
    }

    @Override
    public boolean isServerConnected() {
        return player.getServer() != null && player.getServer().isConnected();
    }

    @Override
    public void connect(Server server) {
        logger.debug("Create connection request. Player(" + player.getName() + "), Server(" + server.getName() + ")");
        player.connect(ServerConnectRequest.builder()
                .reason(ServerConnectEvent.Reason.PLUGIN)
                .target(server.getOriginalServer())
                .callback((result, error) -> {
                    if (error != null) {
                        logger.warn("%s failed connect to server %s"
                                .formatted(player.getName(), server.getName()));
                        logger.warn(error.getMessage());
                    }

                    if (result == null)
                        return;

                    switch (result) {
                        case EVENT_CANCEL, FAIL -> logger.warn("%s failed connect to server %s"
                                .formatted(player.getName(), server.getName()));
                    }
                })
                .build());
    }

    @Override
    public void disconnect(String message, boolean cache) {
        logger.debug("Player( "+ getName() + ") disconnect for message: " + message);
        player.disconnect(messageProvider.createMessage(message, cache).toBaseComponent());
    }

    @Override
    public void sendTitle(String title, String subtitle, long in, long stay, long out) {
        if (!isConnected()) return;

        Title execute = BungeeBeacmcAuth.getInstance().getProxy().createTitle()
                .title(messageProvider.createMessage(title).toBaseComponent())
                .subTitle(messageProvider.createMessage(subtitle).toBaseComponent())
                .fadeIn((int) in)
                .stay((int) stay)
                .fadeOut((int) out);
        player.sendTitle(execute);
    }

    @Override
    public InetAddress getInetAddress() {
        SocketAddress socket = player.getSocketAddress();
        if (socket instanceof InetSocketAddress socketAddress) {
            return socketAddress.getAddress();
        }
        return null;
    }

    @Override
    public <T> T getOriginalPlayer() {
        return (T) player;
    }

    @Override
    public boolean hasPermission(String perm) {
        boolean result = player.hasPermission(perm);
        logger.debug("Check permission(" + perm + ") for player(" + player.getName() + "). Result: " + result);
        return result;
    }

    @Override
    public Server getCurrentServer() {
        net.md_5.bungee.api.connection.Server connection = player.getServer();
        return connection != null ? new BungeeServer(connection.getInfo()) : null;
    }
}
