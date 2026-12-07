package com.virtuhub.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSender mailSender;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.port:587}")
    private int mailPort;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${virtuhub.mail.from:}")
    private String fromAddress;

    public boolean isConfigured() {
        return StringUtils.hasText(mailHost)
                && StringUtils.hasText(mailUsername)
                && StringUtils.hasText(mailPassword)
                && StringUtils.hasText(resolveFrom());
    }

    /** Human-readable config status for API errors (never includes password). */
    public String describeMissingConfig() {
        StringBuilder sb = new StringBuilder("Email/SMTP is not configured. Set these in backend/.env: ");
        if (!StringUtils.hasText(mailHost)) sb.append("MAIL_HOST ");
        if (!StringUtils.hasText(mailUsername)) sb.append("MAIL_USERNAME ");
        if (!StringUtils.hasText(mailPassword)) sb.append("MAIL_PASSWORD ");
        if (!StringUtils.hasText(resolveFrom())) sb.append("MAIL_FROM ");
        sb.append("(MAIL_PORT=").append(mailPort).append("). Restart the backend after saving.");
        return sb.toString().trim();
    }

    public void sendPlainText(String to, String subject, String body) {
        if (!isConfigured()) {
            log.error("SMTP send aborted — missing config. host='{}' port={} usernameSet={} passwordSet={} from='{}'",
                    mailHost, mailPort, StringUtils.hasText(mailUsername),
                    StringUtils.hasText(mailPassword), resolveFrom());
            throw new IllegalStateException(describeMissingConfig());
        }

        // Ensure runtime sender reflects env (in case bean was created before props were set).
        if (mailSender instanceof JavaMailSenderImpl impl) {
            impl.setHost(mailHost.trim());
            impl.setPort(mailPort);
            impl.setUsername(mailUsername.trim());
            impl.setPassword(mailPassword);
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(resolveFrom());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);

        try {
            mailSender.send(message);
            log.info("Sent email to {} subject={} via {}:{}", to, subject, mailHost, mailPort);
        } catch (MailException ex) {
            log.error("JavaMailSender failed sending to {} via {}:{} — {}", to, mailHost, mailPort, ex.getMessage(), ex);
            throw new IllegalStateException(
                    "Failed to send email via SMTP (" + mailHost + ":" + mailPort + "): " + ex.getMessage(),
                    ex
            );
        }
    }

    private String resolveFrom() {
        if (StringUtils.hasText(fromAddress)) {
            return fromAddress.trim();
        }
        return StringUtils.hasText(mailUsername) ? mailUsername.trim() : "";
    }
}
