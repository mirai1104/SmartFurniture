package com.smartfurniture.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.ColumnDefault;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
@Getter
public class User {
    public enum Role { USER, ADMIN }
    public enum AuthProvider { LOCAL, GOOGLE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fullName;

    private String phone;

    @ElementCollection
    @CollectionTable(name = "user_addresses", joinColumns = @JoinColumn(name = "user_id"))
    @OrderColumn(name = "position_index")
    @Column(name = "address", length = 500, nullable = false)
    private List<String> addresses = new ArrayList<>();

    public void updateProfile(String fullName, String phone, List<String> addresses) {
        this.fullName = fullName;
        this.phone = phone;
        this.addresses.clear();
        this.addresses.addAll(addresses);
    }

    @Column(nullable = false, unique = true)
    private String email;

    @Column(unique = true)
    private String username;

    private String passwordHash;

    public static User registered(String username, String email, String hash) {
        User user = new User(username, email, hash, Role.USER);
        user.username = username;
        return user;
    }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @ColumnDefault("'LOCAL'")
    private AuthProvider authProvider = AuthProvider.LOCAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected User() {}

    public void changePasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public User(String fullName, String email, String passwordHash, Role role) {
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }
}
