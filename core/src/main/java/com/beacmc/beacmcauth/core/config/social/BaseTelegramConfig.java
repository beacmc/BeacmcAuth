package com.beacmc.beacmcauth.core.config.social;

import com.beacmc.beacmcauth.api.config.social.SocialMessages;
import com.beacmc.beacmcauth.api.config.social.TelegramConfig;
import com.beacmc.beacmcauth.core.config.social.settings.BaseKeyboardsSettings;
import de.exlll.configlib.Comment;
import de.exlll.configlib.Configuration;
import lombok.Getter;

@Getter
@Configuration
@SuppressWarnings("FieldMayBeFinal")
public class BaseTelegramConfig implements TelegramConfig {

    private String token = "TOKEN";
    private boolean enabled = false;
    private boolean disableUnlink = false;
    private Long guildID = 0L;
    private Integer codeLength = 6;
    private Integer passwordResetLength = 21;
    private Integer timePerConfirm = 60;
    @Comment({"", "Maximum number of links per social network user"})
    private Integer maxLink = 3;
    @Comment({"", "Command prefixes"})
    private String linkCommand = "!link";
    private String accountsCommand = "!accounts";
    @Comment({"", "Characters from which codes and passwords will be created"})
    private String codeChars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private String resetPasswordChars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789#+=-;:@!$%";
    private int messageSendDelaySeconds = 3;
    private BaseKeyboardsSettings keyboards = new BaseKeyboardsSettings();

    @Comment("")
    private Messages messages = new Messages();

    @Getter
    @Configuration
    @SuppressWarnings("FieldMayBeFinal")
    public static class Messages implements SocialMessages {

        String startMessage = "Usage: <code>!link &lt;player&gt;</code>";

        String confirmationMessage = """
            Your account <b>%name%</b> is being accessed from the following IP address:
            <code>%ip%</code>

            Choose an action below:
            """;

        String noConfirmation = "No login confirmation was received";
        String confirmationSuccess = "You have successfully confirmed your login";
        String confirmationDenied = "You have denied the login attempt";

        String playerOffline = "The player is currently offline";

        String linkCommandUsage = "Usage: <code>!link &lt;player&gt;</code>";
        String linkCommandPlayerOffline = "The player is currently offline";
        String linkCommandPlayerNotFound = "Player not found";
        String linkCommandAlreadyLinked = "This account is already linked to Telegram";
        String linkLimit = "You have reached the maximum number of linked accounts";

        String linkMessage = """
            You have generated a code to link the account <b>%name%</b>.
            <blockquote><code>%code%</code></blockquote>
            """;

        String chooseAccount = "Please choose an account";

        String accountInfo = """
            <b>Real name:</b> <code>%name%</code> (<code>%lowercase_name%</code>)
            <b>Last IP address:</b> <tg-spoiler><code>%last_ip%</code></tg-spoiler>
            <b>Registration IP:</b> <tg-spoiler><code>%reg_ip%</code></tg-spoiler>

            <b>Account status:</b> %is_online%
            """;

        String accountResetPassword = """
            You have successfully reset the password for your <b>%name%</b> account.

            <b>New password:</b> <tg-spoiler><code>%password%</code></tg-spoiler>
            """;

        String cooldown = "Please wait before using this command again";

        String accountUnlinkSuccess = "Your account has been successfully unlinked from Telegram";
        String unlinkDisabled = "Account unlinking is disabled by the administration";
        String accountNotLinked = "This account is not linked to your Telegram account";

        String playerInfoOnline = "Online";
        String playerInfoOffline = "Offline";

        String accountKickSuccess = "The account has been successfully kicked from the server";

        String account2faEnabled = "Two-factor authentication has been enabled";
        String account2faDisabled = "Two-factor authentication has been disabled";

        String accountBanned = "Account has been successfully banned";
        String accountUnbanned = "Account has been successfully unbanned";

        String accountsEmpty = "You don't have any linked accounts";
    }
}
