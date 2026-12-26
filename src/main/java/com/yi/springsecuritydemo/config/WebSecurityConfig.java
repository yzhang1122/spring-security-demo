package com.yi.springsecuritydemo.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authorization.AuthorizationManagerFactories;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authorization.EnableMultiFactorAuthentication;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

/**
 * One filter chain per way of authenticating. The first chain whose matcher fits the request handles it.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
// No factor is required globally; this only lets a second login add to the first one instead of replacing it.
@EnableMultiFactorAuthentication(authorities = {})
public class WebSecurityConfig {

    /** Exchanges a username and password (HTTP Basic) for an access token. */
    @Bean
    @Order(1)
    SecurityFilterChain tokenFilterChain(HttpSecurity http) {
        return http
                .securityMatcher("/api/token")
                .authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Safe to disable: the endpoint changes no state and other origins cannot read its response.
                .csrf(csrf -> csrf.disable())
                .build();
    }

    /** Stateless REST API that accepts nothing but a bearer token. */
    @Bean
    @Order(2)
    SecurityFilterChain apiFilterChain(HttpSecurity http) {
        return http
                .securityMatcher("/api/**")
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/secret").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .build();
    }

    /** Browser pages with a session. The admin page needs a password and a one-time token. */
    @Bean
    @Order(3)
    SecurityFilterChain webFilterChain(HttpSecurity http) {
        var passwordAndOneTimeToken = AuthorizationManagerFactories.<RequestAuthorizationContext>multiFactor()
                .requireFactors(FactorGrantedAuthority.PASSWORD_AUTHORITY, FactorGrantedAuthority.OTT_AUTHORITY)
                .build();
        return http
                .authorizeHttpRequests(authorize -> authorize
                        // Otherwise an API error rendered by /error would turn into a redirect to the login page.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/").permitAll()
                        .requestMatchers("/admin").access(passwordAndOneTimeToken.hasRole("ADMIN"))
                        .anyRequest().authenticated())
                .formLogin(Customizer.withDefaults())
                .oneTimeTokenLogin(Customizer.withDefaults())
                .logout(logout -> logout.logoutSuccessUrl("/"))
                .build();
    }

    @Bean
    UserDetailsManager userDetailsManager(PasswordEncoder passwordEncoder,
            @Value("${demo.user-password}") String userPassword,
            @Value("${demo.admin-password}") String adminPassword) {
        return new InMemoryUserDetailsManager(
                User.withUsername("user").password(passwordEncoder.encode(userPassword)).roles("USER").build(),
                User.withUsername("admin").password(passwordEncoder.encode(adminPassword)).roles("USER", "ADMIN").build());
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

}
