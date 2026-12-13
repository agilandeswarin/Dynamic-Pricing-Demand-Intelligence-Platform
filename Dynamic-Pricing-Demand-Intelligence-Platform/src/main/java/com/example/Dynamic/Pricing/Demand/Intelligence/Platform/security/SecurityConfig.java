
package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.security;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service.CustomUserDetailsService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider daoAuthenticationProvider(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            DaoAuthenticationProvider provider) {

        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            DaoAuthenticationProvider provider) throws Exception {

        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authenticationProvider(provider)

                .authorizeHttpRequests(auth -> auth

                        // PUBLIC
                        .requestMatchers(HttpMethod.OPTIONS, "/**")
                        .permitAll()

                        .requestMatchers(HttpMethod.POST,
                                "/api/auth/register",
                                "/api/auth/login"
                        ).permitAll()

                        // ADMIN ONLY
                        .requestMatchers("/api/admin/**")
                        .hasRole("ADMIN")

                        // READ ACCESS - ALL ROLES
                        .requestMatchers(HttpMethod.GET,
                                "/api/businesses",
                                "/api/businesses/**",

                                "/api/outlets",
                                "/api/outlets/**",

                                "/api/products-services",
                                "/api/products-services/**",

                                "/api/sales-bookings",
                                "/api/sales-bookings/**",

                                "/api/inventory-capacity",
                                "/api/inventory-capacity/**",

                                "/api/demand-analytics",
                                "/api/demand-analytics/**",

                                "/api/demand-prediction",
                                "/api/demand-prediction/**",

                                "/api/dynamic-pricing",
                                "/api/dynamic-pricing/**",

                                "/api/price-approvals",
                                "/api/price-approvals/**"
                        ).hasAnyRole("ADMIN", "MANAGER", "ANALYST")

                        // CREATE - ADMIN & MANAGER
                        .requestMatchers(HttpMethod.POST,
                                "/api/businesses",
                                "/api/outlets/business/*",
                                "/api/products-services/outlet/*",
                                "/api/sales-bookings/outlet/*/product-service/*",
                                "/api/inventory-capacity/outlet/*/product-service/*"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // UPDATE - ADMIN & MANAGER
                        .requestMatchers(HttpMethod.PUT,
                                "/api/businesses/*",
                                "/api/outlets/*",
                                "/api/products-services/*",
                                "/api/sales-bookings/*",
                                "/api/inventory-capacity/*"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // DELETE - ADMIN ONLY
                        .requestMatchers(HttpMethod.DELETE,
                                "/api/businesses/*",
                                "/api/outlets/*",
                                "/api/products-services/*",
                                "/api/sales-bookings/*",
                                "/api/inventory-capacity/*"
                        ).hasRole("ADMIN")

                        // GENERATE PRICING RECOMMENDATIONS
                        .requestMatchers(HttpMethod.POST,
                                "/api/price-approvals/generate"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // APPROVE, REJECT AND APPLY
                        .requestMatchers(HttpMethod.PUT,
                                "/api/price-approvals/*/approve",
                                "/api/price-approvals/*/reject",
                                "/api/price-approvals/*/apply"
                        ).hasAnyRole("ADMIN", "MANAGER")

                        // DENY OTHER API OPERATIONS
                        .requestMatchers("/api/**").denyAll()

                        .anyRequest().authenticated()
                )

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}
