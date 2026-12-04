package com.college.inventory.service;

import com.college.inventory.entity.AdminUser;
import com.college.inventory.repository.AdminUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminUserInitializer implements CommandLineRunner {
    private final AdminUserRepository users;
    private final PasswordEncoder encoder;

    @Value("${app.admin.username}") private String username;
    @Value("${app.admin.password}") private String password;

    public AdminUserInitializer(AdminUserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (users.findByUsername(username).isEmpty()) {
            AdminUser admin = new AdminUser();
            admin.setUsername(username);
            admin.setPasswordHash(encoder.encode(password));
            users.save(admin);
            System.out.println("Initial admin account created from environment configuration.");
        }
    }
}
