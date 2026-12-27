package com.meganar.hrms.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

/**
 * Builds the mail sender explicitly instead of leaving it to auto-configuration.
 *
 * The reason is credential hygiene. SMTP credentials arrive through environment variables
 * and properties files, both of which happily preserve whitespace and quote characters
 * that the user never intended to include:
 *
 *   - Google displays app passwords as "abcd efgh ijkl mnop"; pasted verbatim, those
 *     spaces are sent to the server and rejected.
 *   - MAIL_PASSWORD="abcd..." in a .properties file keeps the quotes as part of the value.
 *   - Trailing spaces at the end of a properties line are part of the value.
 *
 * Every one of those produces the same opaque "535-5.7.8 Username and Password not
 * accepted", so they are stripped here rather than left as a trap. A Gmail app password is
 * 16 characters with no whitespace, so nothing legitimate is lost.
 *
 * Only defined when a host is configured, so an unconfigured install still starts and
 * reports "no mail server configured" instead of failing at boot.
 */
@Configuration
@ConditionalOnProperty(name = "spring.mail.host")
public class MailConfig {

    private static final Logger log = LoggerFactory.getLogger(MailConfig.class);

    @Value("${spring.mail.host}")
    private String host;

    @Value("${spring.mail.port:587}")
    private int port;

    @Value("${spring.mail.username:}")
    private String username;

    @Value("${spring.mail.password:}")
    private String password;

    @Value("${spring.mail.properties.mail.smtp.auth:true}")
    private String smtpAuth;

    @Value("${spring.mail.properties.mail.smtp.starttls.enable:true}")
    private String startTls;

    @Bean
    public JavaMailSender javaMailSender() {
        String cleanUsername = clean(username);
        String cleanPassword = clean(password);

        if (!cleanPassword.equals(password)) {
            log.warn("SMTP password contained whitespace or quote characters; they were "
                    + "removed before authenticating. Length now {}.", cleanPassword.length());
        }

        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(host.trim());
        sender.setPort(port);
        sender.setUsername(cleanUsername);
        sender.setPassword(cleanPassword);
        sender.setDefaultEncoding("UTF-8");

        Properties props = sender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", smtpAuth);
        props.put("mail.smtp.starttls.enable", startTls);
        // Fail fast rather than hanging the HR request behind an unreachable mail server.
        props.put("mail.smtp.connectiontimeout", "5000");
        props.put("mail.smtp.timeout", "5000");
        props.put("mail.smtp.writetimeout", "5000");

        return sender;
    }

    /** Removes surrounding quotes and every whitespace character. Never logs the value. */
    private String clean(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim();
        if (trimmed.length() >= 2
                && ((trimmed.startsWith("\"") && trimmed.endsWith("\""))
                 || (trimmed.startsWith("'") && trimmed.endsWith("'")))) {
            trimmed = trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed.replaceAll("\\s", "");
    }
}
