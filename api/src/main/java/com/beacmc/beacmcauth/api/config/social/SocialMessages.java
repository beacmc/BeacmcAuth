package com.beacmc.beacmcauth.api.config.social;

public interface SocialMessages {

    String getStartMessage();

    String getConfirmationMessage();

    String getNoConfirmation();

    String getConfirmationSuccess();

    String getConfirmationDenied();

    String getPlayerOffline();

    String getLinkCommandUsage();

    String getLinkCommandPlayerOffline();

    String getLinkCommandPlayerNotFound();

    String getLinkCommandAlreadyLinked();

    String getLinkLimit();

    String getLinkMessage();

    String getChooseAccount();

    String getAccountInfo();

    String getAccountResetPassword();

    String getCooldown();

    String getAccountUnlinkSuccess();

    String getUnlinkDisabled();

    String getAccountNotLinked();

    String getPlayerInfoOnline();

    String getPlayerInfoOffline();

    String getAccountKickSuccess();

    String getAccount2faEnabled();

    String getAccount2faDisabled();

    String getAccountBanned();

    String getAccountUnbanned();

    String getAccountsEmpty();
}
