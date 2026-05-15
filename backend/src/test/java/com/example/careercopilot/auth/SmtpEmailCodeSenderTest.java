package com.example.careercopilot.auth;

import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SmtpEmailCodeSenderTest {

    @Test
    void sendsVerificationCodeThroughConfiguredSmtpAccount() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);

        SmtpEmailCodeSender sender = new SmtpEmailCodeSender(
            mailSender,
            "sender@163.com",
            "Java Career Copilot"
        );

        sender.send("candidate@example.com", "123456");

        verify(mailSender).send(message);
        InternetAddress from = (InternetAddress) message.getFrom()[0];
        assertEquals("sender@163.com", from.getAddress());
        assertEquals("Java Career Copilot", from.getPersonal());
        assertEquals("candidate@example.com", message.getRecipients(Message.RecipientType.TO)[0].toString());
        assertTrue(message.getSubject().contains("验证码"));
        assertTrue(message.getContent().toString().contains("123456"));
    }
}
