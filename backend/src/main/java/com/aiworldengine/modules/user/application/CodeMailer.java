package com.aiworldengine.modules.user.application;

import com.aiworldengine.shared.error.BusinessException;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Sends the codes. As long as spring.mail.host is not set, they are written to the log of the backend instead. */
@Component
public class CodeMailer {
    private static final Logger log = LoggerFactory.getLogger(CodeMailer.class);
    private final JavaMailSender sender;
    private final String from;

    public CodeMailer(ObjectProvider<JavaMailSender> sender, @Value("${spring.mail.username:}") String from) {
        this.sender = sender.getIfAvailable();
        this.from = from;
    }

    public boolean ready() {
        return sender != null;
    }

    /** @param wait true to report a failure to the caller, false to go on at once */
    void send(String email, String purpose, String code, boolean wait) {
        if (sender == null) {
            log.info("还没有配置邮箱，验证码只显示在这里：{}，{}，{}", purpose, email, code);
            return;
        }
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("AI 情景英语：" + purpose + "的验证码");
        message.setText("你正在" + purpose + "，验证码是 " + code + "，" + EmailCodeService.LIFE.toMinutes()
                + " 分钟内有效。\n\n如果不是你本人操作，不用理会这封邮件，也不要把验证码告诉别人。");
        if (wait) {
            deliver(message);
        } else {
            CompletableFuture.runAsync(() -> deliver(message));
        }
    }

    private void deliver(SimpleMailMessage message) {
        try {
            sender.send(message);
        } catch (MailException ex) {
            log.warn("Mail could not be sent: {}", ex.getMessage());
            throw new BusinessException("MAIL_FAILED", "邮件没有发出去，请检查邮箱地址，稍后再试");
        }
    }
}
