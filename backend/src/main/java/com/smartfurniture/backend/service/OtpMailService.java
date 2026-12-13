package com.smartfurniture.backend.service;

import com.smartfurniture.backend.exception.AuthException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class OtpMailService {
    private final JavaMailSender mail;
    private final String sender;

    public OtpMailService(JavaMailSender mail, @Value("${MAIL_FROM:${spring.mail.username}}") String sender) {
        this.mail = mail;
        this.sender = sender;
    }

    public void send(String email, String otp, String purpose, int minutes) {
        if (sender.isBlank()) {
            throw new AuthException(HttpStatus.SERVICE_UNAVAILABLE, "Chưa cấu hình email gửi mã OTP.");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(email);
        message.setSubject("Smart Furniture – Xác nhận " + purpose);
        message.setText("Mã OTP " + purpose + " của bạn là " + otp + ".\n"
                + "Mã có hiệu lực trong " + minutes + " phút. Không chia sẻ mã này với bất kỳ ai.");
        try {
            mail.send(message);
        } catch (MailException ex) {
            throw new AuthException(HttpStatus.SERVICE_UNAVAILABLE, "Không thể gửi mã OTP. Vui lòng thử lại.");
        }
    }
}
