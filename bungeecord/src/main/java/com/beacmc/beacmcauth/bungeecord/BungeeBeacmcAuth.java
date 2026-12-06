package com.beacmc.beacmcauth.bungeecord;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.BeacmcAuthProvider;
import com.beacmc.beacmcauth.api.config.Config;
import com.beacmc.beacmcauth.bungeecord.auth.BungeePremiumChangerProvider;
import com.beacmc.beacmcauth.bungeecord.auth.protection.attack.NCXAttackProviderBootstrap;
import com.beacmc.beacmcauth.bungeecord.library.BungeeLibraryProvider;
import com.beacmc.beacmcauth.bungeecord.logger.BungeeServerLogger;
import com.beacmc.beacmcauth.bungeecord.message.BungeeMessageProvider;
import com.beacmc.beacmcauth.bungeecord.server.BungeeProxy;
import com.beacmc.beacmcauth.bungeecord.server.command.*;
import com.beacmc.beacmcauth.bungeecord.server.listener.AuthListener;
import com.beacmc.beacmcauth.core.BaseBeacmcAuth;
import lombok.Getter;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.api.plugin.PluginManager;
import org.bstats.bungeecord.Metrics;
import org.bstats.charts.SimplePie;
import org.bstats.charts.SingleLineChart;

@Getter
public final class BungeeBeacmcAuth extends Plugin {

    @Getter
    private static BungeeBeacmcAuth instance;
    private BeacmcAuth beacmcAuth;
    
    @Override
    public void onEnable() {
        instance = this;
        beacmcAuth = new BaseBeacmcAuth();
        beacmcAuth.setDataFolder(getDataFolder())
                .setProxy(new BungeeProxy(getProxy()))
                .setLibraryProvider(new BungeeLibraryProvider(this))
                .setMessageProvider(new BungeeMessageProvider())
                .setServerLogger(new BungeeServerLogger(beacmcAuth))
                .setPremiumProvider(new BungeePremiumChangerProvider());

        beacmcAuth.onEnable();
        BeacmcAuthProvider.setInstance(beacmcAuth);
        NCXAttackProviderBootstrap.bootstrap(beacmcAuth);

        Config config = beacmcAuth.getConfig();
        Metrics metrics = new Metrics(this, 23866);
        metrics.addCustomChart(new SimplePie("databaseType",
                () -> config.getDatabaseSettings().getType().name()));
        metrics.addCustomChart(new SimplePie("authServersCount",
                () -> String.valueOf(config.getAuthServers().size())));
        metrics.addCustomChart(new SingleLineChart("registeredPlayers",
                () -> Math.toIntExact(beacmcAuth.getDatabase().getProtectedPlayerDao().countOf())));

        this.getProxy().getPluginManager().registerListener(this, new AuthListener(beacmcAuth));
        initCommands();
    }

    private void initCommands() {
        final PluginManager pm = this.getProxy().getPluginManager();

        pm.registerCommand(this, new LoginCommand(beacmcAuth));
        pm.registerCommand(this, new RegisterCommand(beacmcAuth));
        pm.registerCommand(this, new AuthCommand(beacmcAuth));
        pm.registerCommand(this, new ChangepasswordCommand(beacmcAuth));
        pm.registerCommand(this, new LinkCommand(beacmcAuth));
        pm.registerCommand(this, new PremiumCommand(beacmcAuth));
        pm.registerCommand(this, new CrackCommand(beacmcAuth));
        pm.registerCommand(this, new AltsCommand(beacmcAuth));
        pm.registerCommand(this, new LogoutCommand(beacmcAuth));
    }

    @Override
    public void onDisable() {
        if (beacmcAuth != null) beacmcAuth.onDisable();
        instance = null;
    }
}
