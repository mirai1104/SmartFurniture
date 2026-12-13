package com.smartfurniture.backend.service;

import com.smartfurniture.backend.dto.auth.MessageResponse;
import com.smartfurniture.backend.dto.auth.Registration.*;
import com.smartfurniture.backend.entity.User;
import com.smartfurniture.backend.exception.AuthException;
import com.smartfurniture.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistrationService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final OtpMailService mail;
    private final Map<String, Session> sessions = new HashMap<>();

    private record Session(Identity identity, String otpHash, int attempts, String token, Instant expires) {
        boolean expired() {
            return !Instant.now().isBefore(expires);
        }
    }

    private AuthException conflict() {
        return new AuthException(HttpStatus.CONFLICT, "Email hoặc tên đăng nhập đã được sử dụng");
    }

    private void checkAvailable(Identity identity) {
        if (users.existsByEmailOrUsername(identity.email(), identity.username())) throw conflict();
    }

    public MessageResponse requestOtp(Identity identity) {
        checkAvailable(identity);
        String otp = Integer.toString(100000 + RANDOM.nextInt(900000));
        String hash = encoder.encode(otp);
        Session session = new Session(identity, hash, 5, null, Instant.now().plusSeconds(300));
        synchronized (sessions) {
            sessions.values().removeIf(Session::expired);
            if (sessions.size() >= 10000) {
                throw new AuthException(HttpStatus.TOO_MANY_REQUESTS, "Vui lòng thử lại sau");
            }
            sessions.put(identity.email(), session);
        }
        try {
            mail.send(identity.email(), otp, "đăng ký", 5);
        } catch (AuthException ex) {
            synchronized (sessions) {
                sessions.remove(identity.email(), session);
            }
            throw ex;
        }
        return new MessageResponse("Đã gửi mã OTP qua email");
    }

    public Verified verify(Verification request) {
        Session session;
        synchronized (sessions) {
            session = sessions.get(request.email());
        }
        AuthException invalid = new AuthException(HttpStatus.BAD_REQUEST, "Mã OTP không hợp lệ hoặc đã hết hạn");
        if (session == null || session.expired() || session.otpHash() == null) throw invalid;
        boolean matches = encoder.matches(request.otpCode(), session.otpHash());
        synchronized (sessions) {
            if (sessions.get(request.email()) != session || session.expired()) throw invalid;
            if (!matches) {
                if (session.attempts() == 1) {
                    sessions.remove(request.email());
                    throw new AuthException(HttpStatus.BAD_REQUEST, "Đã hết lượt thử. Vui lòng lấy mã mới.");
                }
                sessions.put(request.email(), new Session(session.identity(), session.otpHash(),
                        session.attempts() - 1, null, session.expires()));
                throw invalid;
            }
            String token = UUID.randomUUID().toString();
            sessions.put(request.email(), new Session(session.identity(), null, 0, token, Instant.now().plusSeconds(300)));
            return new Verified(token);
        }
    }

    public MessageResponse create(Account request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Mật khẩu xác nhận không khớp");
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Mật khẩu vượt quá giới hạn 72 byte");
        }
        Identity identity;
        synchronized (sessions) {
            Session session = sessions.get(request.email());
            if (session == null || session.expired() || !request.registrationToken().equals(session.token())) {
                throw new AuthException(HttpStatus.BAD_REQUEST, "Phiên xác nhận không hợp lệ hoặc đã hết hạn. Vui lòng lấy mã mới.");
            }
            identity = session.identity();
            sessions.remove(request.email());
        }
        checkAvailable(identity);
        try {
            users.saveAndFlush(User.registered(identity.username(), identity.email(), encoder.encode(request.password())));
        } catch (DataIntegrityViolationException ex) {
            checkAvailable(identity);
            throw ex;
        }
        return new MessageResponse("Đăng ký tài khoản thành công");
    }
}
