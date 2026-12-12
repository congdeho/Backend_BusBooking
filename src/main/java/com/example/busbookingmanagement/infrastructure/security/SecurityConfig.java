package com.example.busbookingmanagement.infrastructure.security;

import com.example.busbookingmanagement.application.service.AdminDepotAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.http.HttpMethod;

@Configuration
@RequiredArgsConstructor
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final CorsConfigurationSource corsConfigurationSource;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // pick up the CorsConfigurationSource bean
                .cors(c -> c.configurationSource(corsConfigurationSource))
                .csrf(AbstractHttpConfigurer::disable)
                // use stateless session for JWT
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // allow preflight
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // allow websocket/sockjs endpoints (handshake)
                        .requestMatchers("/ws/**", "/ws/seats/**").permitAll()
                        // public auth endpoints explicitly
                        .requestMatchers(
                                "/api/auth/login",
                                "/api/auth/register",
                                "/api/auth/google"
                        ).permitAll()
                        // open API docs / swagger
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        // public read endpoints (GET only)
                        .requestMatchers(HttpMethod.GET,
                                "/api/routes/**",
                                "/api/buses/**",
                                "/api/schedules/**",
                                "/api/seats/**",
                                "/api/promotions/**",
                                "/api/notifications/**"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/bookings").hasAnyRole("ADMIN", "SUPER_ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/bookings/**").hasAnyRole("ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/api/bookings", "/api/bookings/**").authenticated()

                        // VNPay callbacks must be public and are protected by HMAC verification.
                        .requestMatchers(HttpMethod.GET, "/api/payments/vnpay/ipn").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/payments/vnpay/confirm", "/api/payment/vnpay/confirm").permitAll()

                        .requestMatchers("/api/payments/**").authenticated()
                        // admin-only endpoints
                        .requestMatchers("/api/admin/overview", "/api/admin/bookings").hasAnyRole("ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/api/admin/**").hasAnyAuthority(AdminDepotAccess.CONSOLE,
                                "ROLE_ADMIN", "ROLE_SUPER_ADMIN", "ROLE_OPERATIONS_MANAGER", "ROLE_DEPOT_MANAGER",
                                "ROLE_DISPATCHER", "ROLE_CASHIER", "ROLE_ACCOUNTANT", "ROLE_CUSTOMER_SUPPORT",
                                "ROLE_FLEET_MAINTENANCE", "ROLE_AUDITOR")
                        // Legacy admin CRUD has separate URLs from the authenticated customer profile.
                        .requestMatchers("/api/users/**", "/api/roles/**", "/api/drivers/**")
                            .hasAnyRole("ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/api/routes/**", "/api/buses/**", "/api/schedules/**",
                                "/api/seats/**", "/api/promotions/**")
                            .hasAnyRole("ADMIN", "SUPER_ADMIN")
                        // everything else requires authentication
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
