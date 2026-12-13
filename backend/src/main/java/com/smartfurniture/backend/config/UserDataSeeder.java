package com.smartfurniture.backend.config;

import com.smartfurniture.backend.entity.User;
import com.smartfurniture.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
@RequiredArgsConstructor
public class UserDataSeeder implements CommandLineRunner {
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder encoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            userRepository.saveAll(List.of(
                    new User("Sample User", "user@smartfurniture.vn", encoder.encode("123456"), User.Role.USER),
                    new User("Sample Admin", "admin@smartfurniture.vn", encoder.encode("123456"), User.Role.ADMIN)
            ));
        }
    }
}
