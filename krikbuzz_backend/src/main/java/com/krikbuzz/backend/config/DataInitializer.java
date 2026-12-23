package com.krikbuzz.backend.config;

import com.krikbuzz.backend.match.CricketMatch;
import com.krikbuzz.backend.match.MatchRepository;
import com.krikbuzz.backend.user.AppUser;
import com.krikbuzz.backend.user.Role;
import com.krikbuzz.backend.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner init(
            MatchRepository matches,
            UserRepository users,
            PasswordEncoder encoder,
            @Value("${app.admin.email:admin@krikbuzz.local}") String email,
            @Value("${app.admin.password:ChangeMe123!}") String password
    ) {
        return args -> {
            if (!matches.existsById("demo")) {
                matches.save(new CricketMatch("demo", "India", "Australia"));
            }
            if (!users.existsByEmail(email)) {
                users.save(new AppUser(email, encoder.encode(password), "Krikbuzz Admin", Role.ADMIN));
            }
        };
    }
}
