package com.bharathgowda.expenses.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * HTTP Basic Auth for public hosting. The username comes from APP_USERNAME
 * (default "admin") and the password from APP_PASSWORD. If APP_PASSWORD is
 * not set, all requests are allowed so local development just works — a
 * warning is logged. /api/health is always public (Render health checks).
 */
@Configuration
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private final String username;
    private final String password;

    public SecurityConfig(@Value("${app.username:admin}") String username,
                          @Value("${app.password:}") String password) {
        this.username = username;
        this.password = password;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        if (password == null || password.isBlank()) {
            log.warn("APP_PASSWORD is not set: login protection is DISABLED. "
                    + "Set APP_PASSWORD before exposing this app publicly.");
            http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        } else {
            http.authorizeHttpRequests(auth -> auth
                    .requestMatchers("/api/health").permitAll()
                    .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults());
        }
        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        String effective = (password == null || password.isBlank()) ? "unused" : password;
        return new InMemoryUserDetailsManager(
                User.withUsername(username)
                        .password(encoder.encode(effective))
                        .roles("USER")
                        .build());
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
