package com.clausequeue.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Role model for the slice: INTAKE submits, REVIEWER claims and reviews,
 * APPROVER approves or rejects. Authorization on individual transitions is
 * enforced with @PreAuthorize on QueueService; these chains only decide how
 * callers authenticate.
 *
 * Users are in-memory with passwords from the environment so the slice runs
 * standalone. Production replaces this with the firm's identity provider;
 * the roles and method checks stay the same.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain apiChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher("/api/**")
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain pageChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .formLogin(Customizer.withDefaults())
                .logout(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    public InMemoryUserDetailsManager users(
            @Value("${CLAUSEQUEUE_INTAKE_PASSWORD:intake-dev}") String intakePassword,
            @Value("${CLAUSEQUEUE_REVIEWER_PASSWORD:reviewer-dev}") String reviewerPassword,
            @Value("${CLAUSEQUEUE_APPROVER_PASSWORD:approver-dev}") String approverPassword) {
        UserDetails intake = User.withDefaultPasswordEncoder()
                .username("intake").password(intakePassword).roles("INTAKE").build();
        UserDetails reviewer = User.withDefaultPasswordEncoder()
                .username("reviewer").password(reviewerPassword).roles("REVIEWER").build();
        UserDetails approver = User.withDefaultPasswordEncoder()
                .username("approver").password(approverPassword).roles("APPROVER").build();
        return new InMemoryUserDetailsManager(intake, reviewer, approver);
    }
}
