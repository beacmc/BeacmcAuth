package com.beacmc.beacmcauth.api.database;

import com.beacmc.beacmcauth.api.cache.Cache;
import com.beacmc.beacmcauth.api.database.account.AccountService;
import com.beacmc.beacmcauth.api.database.account.ProtectedPlayerDao;
import com.beacmc.beacmcauth.api.model.ProtectedPlayer;
import com.j256.ormlite.support.ConnectionSource;

import java.sql.SQLException;
import java.util.UUID;

public interface Database {

    void connect();

    void disconnect();

    ConnectionSource getConnectionSource();

    AccountService getAccountService();

    ProtectedPlayerDao getProtectedPlayerDao();

    Cache<ProtectedPlayer, UUID> getPlayersCache();

    boolean isColumnExists(String columnName);

    void updateDao() throws SQLException;
}
