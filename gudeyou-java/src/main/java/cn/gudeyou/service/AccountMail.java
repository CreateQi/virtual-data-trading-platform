package cn.gudeyou.service;

import java.time.Duration;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;

@Service
public class AccountMail {
    private static final Logger log = LoggerFactory.getLogger(AccountMail.class);
    private static final long PRIMARY_COOLDOWN_MS = Duration.ofMinutes(3).toMillis();
    private static final long BACKUP_COOLDOWN_MS = Duration.ofMinutes(5).toMillis();
    private final JavaMailSender primary;
    private final JavaMailSenderImpl backup = new JavaMailSenderImpl();
    private volatile long primaryRetryAt;
    private volatile long backupRetryAt;

    public AccountMail(JavaMailSender primary, @Value("${spring.mail.host1}") String host,
                       @Value("${spring.mail.username1}") String user, @Value("${spring.mail.password1}") String password) {
        this.primary = primary;
        backup.setHost(host);
        backup.setPort(465);
        backup.setUsername(user);
        backup.setPassword(password);
        backup.setDefaultEncoding("UTF-8");
        Properties smtp = backup.getJavaMailProperties();
        smtp.setProperty("mail.smtp.auth", "true");
        smtp.setProperty("mail.smtp.ssl.enable", "true");
        smtp.setProperty("mail.smtp.ssl.checkserveridentity", "true");
        smtp.setProperty("mail.smtp.connectiontimeout", "5000");
        smtp.setProperty("mail.smtp.timeout", "10000");
        smtp.setProperty("mail.smtp.writetimeout", "10000");
    }

    public void send(SimpleMailMessage message) {
        if (System.currentTimeMillis() >= primaryRetryAt) {
            try {
                primary.send(message);
                return;
            } catch (MailAuthenticationException ex) {
                primaryRetryAt = System.currentTimeMillis() + PRIMARY_COOLDOWN_MS;
                log.warn("主邮箱认证失败，暂停使用三分钟");
            }
        }
        if (!backup.getPassword().isEmpty() && System.currentTimeMillis() >= backupRetryAt) {
            SimpleMailMessage copy = new SimpleMailMessage(message);
            copy.setFrom(backup.getUsername());
            try {
                backup.send(copy);
                return;
            } catch (MailAuthenticationException ex) {
                backupRetryAt = System.currentTimeMillis() + BACKUP_COOLDOWN_MS;
                log.warn("备用邮箱认证失败，暂停使用五分钟");
            }
        }
        throw Store.error(503, "邮件服务暂时不可用，请稍后再试");
    }
}
