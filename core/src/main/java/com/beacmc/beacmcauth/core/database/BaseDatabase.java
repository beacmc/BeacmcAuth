package com.beacmc.beacmcauth.core.database;

import com.beacmc.beacmcauth.api.BeacmcAuth;
import com.beacmc.beacmcauth.api.cache.Cache;
import com.beacmc.beacmcauth.api.cache.ConcurrentCache;
import com.beacmc.beacmcauth.api.config.settings.DatabaseSettings;
import com.beacmc.beacmcauth.api.database.Database;
import com.beacmc.beacmcauth.api.database.DatabaseExecutor;
import com.beacmc.beacmcauth.api.database.DatabaseType;
import com.beacmc.beacmcauth.api.database.account.ProtectedPlayerDao;
import com.beacmc.beacmcauth.api.library.LibraryProvider;
import com.beacmc.beacmcauth.api.logger.ServerLogger;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.beacmc.beacmcauth.core.database.account.BaseAccountService;
import com.beacmc.beacmcauth.core.database.account.BaseProtectPlayerDao;
import com.beacmc.beacmcauth.core.library.Libraries;
import com.j256.ormlite.jdbc.DataSourceConnectionSource;
import com.j256.ormlite.jdbc.JdbcConnectionSource;
import com.j256.ormlite.logger.Level;
import com.j256.ormlite.logger.Logger;
import com.j256.ormlite.support.ConnectionSource;
import com.j256.ormlite.table.TableUtils;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.AccessLevel;
import lombok.Getter;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

@Getter
public class BaseDatabase implements Database {

    @Getter(AccessLevel.NONE)
    private final ServerLogger logger;
    @Getter(AccessLevel.NONE)
    private final BeacmcAuth plugin;
    private final Cache<ProtectedPlayer, UUID> playersCache;
    private ConnectionSource connectionSource;
    private ProtectedPlayerDao protectedPlayerDao;
    private BaseAccountService accountService;

    public BaseDatabase(BeacmcAuth plugin) {
        this.plugin = plugin;
        this.logger = plugin.getServerLogger();
        this.playersCache = new ConcurrentCache<>();
    }

    @Override
    public void connect() {
        final DatabaseSettings databaseSettings = plugin.getConfig().getDatabaseSettings();
        final DatabaseType type = databaseSettings.getType();

        try {
            Logger.setGlobalLogLevel(Level.WARNING);

            loadDatabaseLibrary(type);
            String url = databaseSettings.getUrl(plugin);

            HikariConfig config = databaseSettings.getHikariSettings().createHikariInstance();
            config.setJdbcUrl(url);
            config.setUsername(databaseSettings.getUsername());
            config.setPassword(databaseSettings.getPassword());
            config.setDriverClassName(getDriverClassName(type));

            connectionSource = type != DatabaseType.SQLITE
                    ? new DataSourceConnectionSource(new HikariDataSource(config), url)
                    : new JdbcConnectionSource(url);
            protectedPlayerDao = new BaseProtectPlayerDao(plugin, connectionSource);
            TableUtils.createTableIfNotExists(connectionSource, ProtectedPlayer.class);
            new DatabaseVersionMigrator(this);

            accountService = new BaseAccountService(plugin, protectedPlayerDao);
        } catch (Exception e) {
            if (databaseSettings.isStopServerOnFailedConnection()) {
                logger.error("Database is not connected. Server stopping...");
                logger.error("error message: " + e.getMessage());
                if (plugin.getConfig().isDebugEnabled()) {
                    e.printStackTrace();
                }
                plugin.getProxy().shutdown();
            }
            return;
        }

        if (connectionSource == null && databaseSettings.isStopServerOnFailedConnection()) {
            logger.error("Database is not connected. Server stopping...");
            plugin.getProxy().shutdown();
        }
    }

    @Override
    public void disconnect() {
        if (connectionSource != null) {
            connectionSource.closeQuietly();
            connectionSource = null;
            protectedPlayerDao = null;
            playersCache.clear();

            DatabaseExecutor.shutdown();
        }
    }

    public boolean isColumnExists(String columnName) {
        try {
            Connection connection = connectionSource
                    .getReadOnlyConnection(ProtectedPlayer.TABLE_NAME)
                    .getUnderlyingConnection();
            DatabaseMetaData metaData = connection.getMetaData();
            try (ResultSet rs = metaData.getColumns(null, null, ProtectedPlayer.TABLE_NAME, columnName)) {
                return rs.next();
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void loadDatabaseLibrary(DatabaseType databaseType) {
        final LibraryProvider libraryLoader = plugin.getLibraryProvider();

        switch (databaseType) {
            case SQLITE -> libraryLoader.loadLibrary(Libraries.SQLITE);
            case MARIADB -> libraryLoader.loadLibrary(Libraries.MARIADB);
            case MYSQL -> libraryLoader.loadLibrary(Libraries.MYSQL);
            case POSTGRESQL -> libraryLoader.loadLibrary(Libraries.POSTGRESQL);
        }
    }

    private String getDriverClassName(DatabaseType type) {
        return switch (type) {
            case SQLITE -> "org.sqlite.JDBC";
            case MYSQL -> "com.mysql.cj.jdbc.Driver";
            case MARIADB -> "org.mariadb.jdbc.Driver";
            case POSTGRESQL -> "org.postgresql.Driver";
        };
    }

    @Override
    public void updateDao() throws SQLException {
        protectedPlayerDao = new BaseProtectPlayerDao(plugin, connectionSource);
    }
}
