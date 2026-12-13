package com.smartfurniture.backend.service;

import com.smartfurniture.backend.dto.auth.AuthResponse;
import com.smartfurniture.backend.dto.auth.ForgotPasswordRequest;
import com.smartfurniture.backend.dto.auth.LoginRequest;
import com.smartfurniture.backend.dto.auth.MessageResponse;
import com.smartfurniture.backend.dto.auth.ResetPasswordRequest;
import com.smartfurniture.backend.entity.PasswordResetToken;
import com.smartfurniture.backend.entity.User;
import com.smartfurniture.backend.exception.AuthException;
import com.smartfurniture.backend.repository.PasswordResetTokenRepository;
import com.smartfurniture.backend.repository.UserRepository;
import com.smartfurniture.backend.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PasswordResetTokenRepository resetTokens;
    private final OtpMailService mail;
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder encoder;
    private final JwtService jwtService;

    private User requireUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "Tài khoản không tồn tại"));
    }

    public AuthResponse login(LoginRequest request) {
        User user = requireUser(request.email());
        if (user.getPasswordHash() == null || !encoder.matches(request.password(), user.getPasswordHash())) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Sai tài khoản hoặc mật khẩu");
        }
        return authResponse(user);
    }

    private AuthResponse authResponse(User user) {
        return new AuthResponse(jwtService.generateToken(user), "Bearer", user.getId(),
                user.getFullName(), user.getEmail(), user.getRole().name());
    }

    @Transactional
    public MessageResponse requestPasswordReset(ForgotPasswordRequest request) {
        User user = requireUser(request.email());
        String otp = Integer.toString(100_000 + RANDOM.nextInt(900_000));
        resetTokens.save(new PasswordResetToken(user.getEmail(), otp, LocalDateTime.now().plusMinutes(10)));
        mail.send(user.getEmail(), otp, "đặt lại mật khẩu", 10);
        return new MessageResponse("Mã xác nhận đặt lại mật khẩu đã được gửi");
    }

    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        PasswordResetToken token = resetTokens
                .findLatestValidForUpdate(request.email(), request.otpCode(), LocalDateTime.now())
                .filter(candidate -> candidate.getOtpCode().equals(request.otpCode()))
                .orElseThrow(() -> new AuthException(HttpStatus.BAD_REQUEST, "Mã OTP không hợp lệ hoặc đã hết hạn"));
        User user = requireUser(token.getEmail());
        token.markUsed();
        user.changePasswordHash(encoder.encode(request.newPassword()));
        return new MessageResponse("Đặt lại mật khẩu thành công");
    }
}
