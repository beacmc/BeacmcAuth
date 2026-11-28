package com.beacmc.beacmcauth.api.config;

import com.beacmc.beacmcauth.api.config.settings.AccountLimiterSettings;
import com.beacmc.beacmcauth.api.config.settings.Argon2Settings;
import com.beacmc.beacmcauth.api.config.settings.ConfigMessages;
import com.beacmc.beacmcauth.api.config.settings.DatabaseSettings;
import com.beacmc.beacmcauth.api.crypto.hash.Hash;
import com.beacmc.beacmcauth.api.dialog.DialogCreator;
import com.beacmc.beacmcauth.api.server.Server;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

public interface Config {

    Server findServer(List<String> configServers);

    List<String> getDisabledServers();

    boolean isNameCaseControl();

    Hash getPasswordHash();

    int getBCryptRounds();

    Argon2Settings getArgon2Settings();

    Pattern getNicknameRegex();

    Pattern getPasswordRegex();

    String getLinkCommand();

    boolean isNbsSongSupport();

    String getRecoveryPasswordChars();

    List<String> getWhitelistCommands();

    int getPasswordAttempts();

    DatabaseSettings getDatabaseSettings();

    int getRegisterMessageSendDelaySeconds();

    int getLoginMessageSendDelaySeconds();

    int getSessionTime();

    int getTimePerLogin();

    int getTimePerRegister();

    boolean isRegisterRepeatPassword();

    List<String> getAuthServers();

    List<String> getLobbyServers();

    boolean isDebugEnabled();

    TimeUnit getPremiumCacheTimeUnit();

    long getPremiumCacheTimeUnitValue();

    long getLifetimeOfTemporaryPremiumVerificationTimeUnitValue();

    TimeUnit getLifetimeOfTemporaryPremiumVerificationTimeUnit();

    AccountLimiterSettings getAccountLimiterSettings();

    ConfigMessages getMessages();

    boolean isDialogEnabled();

    DialogCreator getRegisterDialogSettings();

    DialogCreator getLoginDialogSettings();
}
