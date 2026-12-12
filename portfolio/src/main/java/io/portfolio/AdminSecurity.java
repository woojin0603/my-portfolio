package io.portfolio;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class AdminSecurity {
    @Bean
    SecurityFilterChain portfolioSecurity(HttpSecurity http) {
        return http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/", "/portfolio.pdf", "/portfolio.css",
                                "/projects.js", "/admin.css", "/admin.js", "/images/**", "/skill-icons/*.svg",
                                "/login", "/favicon.ico").permitAll()
                        .anyRequest().denyAll())
                .formLogin(login -> login.loginPage("/login").defaultSuccessUrl("/admin", true))
                .logout(logout -> logout.logoutSuccessUrl("/"))
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return AdminAccountFile.passwordEncoder();
    }

    @Bean
    Administrator configuredAdmin(
            @Value("${portfolio-admin.username:}") String username,
            @Value("${portfolio-admin.password:}") String password,
            @Value("${portfolio-admin.file:" + AdminAccountFile.DEFAULT_PATH + "}") String file,
            PasswordEncoder encoder) throws IOException {
        if (!username.isBlank() && !password.isBlank()) {
            return new Administrator(Optional.of(new AdminAccountFile.Account(username, encoder.encode(password))));
        }
        return new Administrator(new AdminAccountFile(Path.of(file)).read());
    }

    @Bean
    UserDetailsService adminAccount(Administrator configuration) {
        var account = configuration.account();
        if (account.isEmpty()) {
            return ignored -> { throw new UsernameNotFoundException("Administrator unavailable"); };
        }
        var administrator = account.get();
        return new InMemoryUserDetailsManager(User.withUsername(administrator.username())
                .password(administrator.passwordHash())
                .roles("ADMIN")
                .build());
    }

    record Administrator(Optional<AdminAccountFile.Account> account) {}
}

