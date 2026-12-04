package vn.edu.vju.lms.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.edu.vju.lms.config.LmsProperties;

/** Sends the temporary password of an admin reset (mục 6.4); without SMTP it only logs that nothing was sent. */
@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final ObjectProvider<JavaMailSender> sender;
    private final LmsProperties properties;
    private final String host;

    public MailService(ObjectProvider<JavaMailSender> sender, LmsProperties properties,
            @org.springframework.beans.factory.annotation.Value("${spring.mail.host:}") String host) {
        this.sender = sender;
        this.properties = properties;
        this.host = host;
    }

    public boolean configured() {
        return StringUtils.hasText(host) && sender.getIfAvailable() != null;
    }

    /** True when the mail server accepted the message. */
    public boolean send(String to, String subject, String body) {
        if (!configured() || !StringUtils.hasText(to)) {
            log.info("Mail skipped (no SMTP): {} -> {}", subject, to);
            return false;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(properties.getMailFrom());
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            sender.getObject().send(message);
            return true;
        } catch (RuntimeException e) {
            log.warn("Mail to {} failed: {}", to, e.getMessage());
            return false;
        }
    }
}
