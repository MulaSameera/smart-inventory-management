package com.college.inventory.controller;

import com.college.inventory.config.AuthInterceptor;
import com.college.inventory.dto.LoginRequest;
import com.college.inventory.repository.AdminUserRepository;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AdminUserRepository users;
    private final PasswordEncoder encoder;

    public AuthController(AdminUserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @PostMapping("/login")
    public Map<String, String> login(@Valid @RequestBody LoginRequest request, HttpSession session) {
        var admin = users.findByUsername(request.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        if (!encoder.matches(request.password(), admin.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        session.setAttribute(AuthInterceptor.ADMIN_SESSION_KEY, true);
        session.setAttribute("ADMIN_USERNAME", admin.getUsername());
        return Map.of("message", "Login successful", "username", admin.getUsername());
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpSession session) {
        session.invalidate();
        return Map.of("message", "Logged out successfully");
    }

    @GetMapping("/me")
    public Map<String, String> me(HttpSession session) {
        if (!Boolean.TRUE.equals(session.getAttribute(AuthInterceptor.ADMIN_SESSION_KEY))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not logged in");
        }
        return Map.of("username", String.valueOf(session.getAttribute("ADMIN_USERNAME")));
    }
}
