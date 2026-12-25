package lk.lumina.library.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lk.lumina.library.repository.UserAccountRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration @EnableMethodSecurity
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder(){ return new BCryptPasswordEncoder(); }

    @Bean UserDetailsService userDetailsService(UserAccountRepository users){
        return username -> users.findByEmailIgnoreCase(username)
                .map(u -> User.withUsername(u.getEmail()).password(u.getPassword())
                        .roles(u.getRole().name()).disabled(!u.isActive()).build())
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
    }

    @Bean AuthenticationSuccessHandler loginSuccessHandler(){
        return (HttpServletRequest req, HttpServletResponse res, Authentication auth) -> {
            boolean isCoordinator = auth.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_EVENT_COORDINATOR"));
            res.sendRedirect(req.getContextPath() + (isCoordinator ? "/events" : "/dashboard"));
        };
    }

    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/register", "/css/**", "/js/**", "/images/**", "/error").permitAll()
                        // Catalogue-management URLs are protected at the HTTP layer so only Head Librarians can create, edit, save, or delete records.
                        .requestMatchers("/catalog/manage/**").hasRole("HEAD_LIBRARIAN")
                        .requestMatchers("/inventory/**").hasRole("LIBRARY_ASSISTANT")
                        .requestMatchers("/circulation/**").hasRole("CIRCULATION_STAFF")
                        .requestMatchers("/events/manage/**").hasRole("EVENT_COORDINATOR")
                        .requestMatchers("/feedback/manage/**").hasRole("LIBRARY_MANAGER")
                        .requestMatchers("/reports/**", "/audit/**").hasRole("LIBRARY_MANAGER")
                        .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").successHandler(loginSuccessHandler()).permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/?logout").permitAll())
                .exceptionHandling(ex -> ex.accessDeniedPage("/access-denied"));
        return http.build();
    }
}
