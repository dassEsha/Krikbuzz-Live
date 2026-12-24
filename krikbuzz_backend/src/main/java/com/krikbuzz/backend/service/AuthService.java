package com.krikbuzz.backend.service;

import com.krikbuzz.backend.dto.request.AuthRequest;
import com.krikbuzz.backend.dto.response.AuthResponse;
import com.krikbuzz.backend.dto.response.UserView;
import com.krikbuzz.backend.entity.AppUser;
import com.krikbuzz.backend.entity.Role;
import com.krikbuzz.backend.repository.UserRepository;
import com.krikbuzz.backend.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository u, PasswordEncoder e, JwtService j) {
        users = u;
        encoder = e;
        jwt = j;
    }

    @Transactional
    public AuthResponse signup(AuthRequest r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }
        AppUser u = users.save(new AppUser(email, encoder.encode(r.password()), r.name().trim(), Role.FAN));
        return response(u);
    }

    public AuthResponse login(AuthRequest r) {
        AppUser u = users.findByEmail(r.email().trim().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
        if (!encoder.matches(r.password(), u.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }
        return response(u);
    }

    private AuthResponse response(AppUser u) {
        String token = jwt.generate(u.getEmail(), u.getRole().name());
        UserView userView = new UserView(u.getId(), u.getName(), u.getEmail(), u.getRole().name());
        return new AuthResponse(token, userView);
    }
}
